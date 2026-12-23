/*
 * ring_log.cpp — Implementación del buffer circular thread-safe para ESP-IDF
 */
#include "ring_log.h"

#include <stdarg.h>
#include <stdio.h>
#include <string.h>
#include "freertos/FreeRTOS.h"
#include "freertos/semphr.h"
#include "esp_timer.h"
#include "esp_log.h"

struct RingEntry {
  uint32_t seq;
  uint16_t len;
  char     text[RING_LOG_LINE_MAX];
};

static RingEntry         s_entries[RING_LOG_CAPACITY];
static int               s_head    = 0;
static int               s_count   = 0;
static uint32_t          s_nextSeq = 1;
static SemaphoreHandle_t s_mutex   = nullptr;

void ringLogInit() {
  if (!s_mutex) {
    s_mutex = xSemaphoreCreateMutex();
  }
}

void ringLogf(const char* fmt, ...) {
  char body[RING_LOG_LINE_MAX - 24];
  va_list args;
  va_start(args, fmt);
  vsnprintf(body, sizeof(body), fmt, args);
  va_end(args);

  uint32_t uptimeSec = (uint32_t)(esp_timer_get_time() / 1000000ULL);
  char stamped[RING_LOG_LINE_MAX];
  int  written = 0;

  if (s_mutex && xSemaphoreTake(s_mutex, pdMS_TO_TICKS(100)) == pdTRUE) {
    uint32_t seq = s_nextSeq++;
    written = snprintf(stamped, sizeof(stamped), "#%lu [%7lu] %s",
                       (unsigned long)seq, (unsigned long)uptimeSec, body);
    if (written < 0) written = 0;
    if (written >= (int)sizeof(stamped)) written = sizeof(stamped) - 1;

    s_entries[s_head].seq = seq;
    s_entries[s_head].len = (uint16_t)written;
    memcpy(s_entries[s_head].text, stamped, (size_t)written + 1);

    s_head = (s_head + 1) % RING_LOG_CAPACITY;
    if (s_count < RING_LOG_CAPACITY) s_count++;
    xSemaphoreGive(s_mutex);
  } else {
    snprintf(stamped, sizeof(stamped), "[%7lu] %s", (unsigned long)uptimeSec, body);
  }

  // Espejo por consola UART USB (115200)
  printf("%s\n", stamped);
}

void ringLogClear() {
  if (s_mutex && xSemaphoreTake(s_mutex, pdMS_TO_TICKS(100)) == pdTRUE) {
    for (int i = 0; i < RING_LOG_CAPACITY; i++) {
      s_entries[i].seq = 0;
      s_entries[i].len = 0;
      s_entries[i].text[0] = '\0';
    }
    s_head  = 0;
    s_count = 0;
    xSemaphoreGive(s_mutex);
  }
}

uint32_t ringLogLatestSeq() {
  uint32_t seq = 0;
  if (s_mutex && xSemaphoreTake(s_mutex, pdMS_TO_TICKS(50)) == pdTRUE) {
    seq = (s_nextSeq > 1) ? (s_nextSeq - 1) : 0;
    xSemaphoreGive(s_mutex);
  }
  return seq;
}

int ringLogCount() {
  int c = 0;
  if (s_mutex && xSemaphoreTake(s_mutex, pdMS_TO_TICKS(50)) == pdTRUE) {
    c = s_count;
    xSemaphoreGive(s_mutex);
  }
  return c;
}

esp_err_t ringLogStreamHttp(httpd_req_t* req, uint32_t sinceSeq) {
  int      snapStart = 0;
  int      snapCount = 0;
  uint32_t lastSeq   = 0;

  if (s_mutex && xSemaphoreTake(s_mutex, pdMS_TO_TICKS(100)) == pdTRUE) {
    snapCount = s_count;
    snapStart = (s_count < RING_LOG_CAPACITY) ? 0 : s_head;
    lastSeq   = (s_nextSeq > 1) ? (s_nextSeq - 1) : 0;
    xSemaphoreGive(s_mutex);
  }

  char seqHdr[16];
  snprintf(seqHdr, sizeof(seqHdr), "%lu", (unsigned long)lastSeq);
  httpd_resp_set_type(req, "text/plain; charset=utf-8");
  httpd_resp_set_hdr(req, "X-Log-Last-Seq", seqHdr);
  httpd_resp_set_hdr(req, "Cache-Control", "no-store");

  char lineBuf[RING_LOG_LINE_MAX + 2];
  for (int i = 0; i < snapCount; i++) {
    size_t copyLen = 0;
    if (s_mutex && xSemaphoreTake(s_mutex, pdMS_TO_TICKS(50)) == pdTRUE) {
      const RingEntry& e = s_entries[(snapStart + i) % RING_LOG_CAPACITY];
      if (e.seq > sinceSeq && e.len > 0) {
        copyLen = e.len;
        memcpy(lineBuf, e.text, copyLen);
        lineBuf[copyLen++] = '\n';
      }
      xSemaphoreGive(s_mutex);
    }
    if (copyLen > 0) {
      esp_err_t err = httpd_resp_send_chunk(req, lineBuf, (ssize_t)copyLen);
      if (err != ESP_OK) return err;
    }
  }
  // Cierre estándar de respuesta chunked en esp_http_server (envía 0\r\n\r\n)
  return httpd_resp_send_chunk(req, nullptr, 0);
}
