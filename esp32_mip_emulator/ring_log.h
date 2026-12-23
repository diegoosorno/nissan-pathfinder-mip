#pragma once
/*
 * ring_log.h — Buffer circular de logs thread-safe con número de secuencia monotónico
 *
 * Mejoras frente a v1.1.1:
 *   - Protegido por mutex FreeRTOS para que la tarea BT (Core 0) y el servidor HTTP
 *     (Core 1) puedan escribir/leer sin corromper Strings en el heap.
 *   - Cada línea lleva un número de secuencia monotónico (#seq) para permitir
 *     consultas incrementales `GET /api/log?since=<seq>` sin duplicados al rotar.
 *   - Streaming HTTP chunked línea por línea (no concatena todo el ring buffer
 *     en un solo String gigante en RAM).
 */

#include <Arduino.h>
#include <WebServer.h>
#include <stdarg.h>
#include "freertos/FreeRTOS.h"
#include "freertos/semphr.h"

#define RING_LOG_CAPACITY 80

struct RingLogEntry {
  uint32_t seq;
  String   text;
};

class RingLog {
public:
  RingLog() : head_(0), count_(0), nextSeq_(1), mutex_(nullptr) {}

  void begin() {
    if (!mutex_) {
      mutex_ = xSemaphoreCreateMutex();
    }
  }

  // Registra una línea formateada con número de secuencia y uptime en segundos
  void logf(const char* fmt, ...) {
    char line[384];
    va_list args;
    va_start(args, fmt);
    vsnprintf(line, sizeof(line), fmt, args);
    va_end(args);

    uint32_t assignedSeq = 0;
    char stamped[424];

    if (mutex_ && xSemaphoreTake(mutex_, pdMS_TO_TICKS(100)) == pdTRUE) {
      assignedSeq = nextSeq_++;
      snprintf(stamped, sizeof(stamped), "#%lu [%7lu] %s",
               (unsigned long)assignedSeq,
               (unsigned long)(millis() / 1000UL),
               line);

      entries_[head_].seq  = assignedSeq;
      entries_[head_].text = stamped;
      head_ = (head_ + 1) % RING_LOG_CAPACITY;
      if (count_ < RING_LOG_CAPACITY) count_++;
      xSemaphoreGive(mutex_);
    } else {
      // Fallback sin lock (p.ej. antes de begin())
      snprintf(stamped, sizeof(stamped), "[%7lu] %s",
               (unsigned long)(millis() / 1000UL), line);
    }

    // Espejo por consola USB serie
    Serial.println(stamped);
  }

  // Vacía el buffer conservando la secuencia monotónica (evita confusión en clientes)
  void clear() {
    if (mutex_ && xSemaphoreTake(mutex_, pdMS_TO_TICKS(100)) == pdTRUE) {
      for (int i = 0; i < RING_LOG_CAPACITY; i++) {
        entries_[i].seq  = 0;
        entries_[i].text = "";
      }
      head_  = 0;
      count_ = 0;
      xSemaphoreGive(mutex_);
    }
  }

  uint32_t latestSeq() {
    uint32_t seq = 0;
    if (mutex_ && xSemaphoreTake(mutex_, pdMS_TO_TICKS(50)) == pdTRUE) {
      seq = (nextSeq_ > 1) ? (nextSeq_ - 1) : 0;
      xSemaphoreGive(mutex_);
    }
    return seq;
  }

  int count() {
    int c = 0;
    if (mutex_ && xSemaphoreTake(mutex_, pdMS_TO_TICKS(50)) == pdTRUE) {
      c = count_;
      xSemaphoreGive(mutex_);
    }
    return c;
  }

  // Envía las líneas con seq > sinceSeq por HTTP haciendo streaming línea por línea
  // con Content-Length exacto (evita concatenar todo el buffer en un String gigante
  // y evita problemas de terminación chunked en ESP32 WebServer 3.x).
  void streamTo(WebServer& server, uint32_t sinceSeq) {
    int snapStart = 0;
    int snapCount = 0;
    uint32_t lastSeq = 0;
    size_t totalBytes = 0;

    if (mutex_ && xSemaphoreTake(mutex_, pdMS_TO_TICKS(100)) == pdTRUE) {
      snapCount = count_;
      snapStart = (count_ < RING_LOG_CAPACITY) ? 0 : head_;
      lastSeq   = (nextSeq_ > 1) ? (nextSeq_ - 1) : 0;
      for (int i = 0; i < snapCount; i++) {
        const RingLogEntry& e = entries_[(snapStart + i) % RING_LOG_CAPACITY];
        if (e.seq > sinceSeq && e.text.length() > 0) {
          totalBytes += e.text.length() + 1; // + '\n'
        }
      }
      xSemaphoreGive(mutex_);
    }

    server.sendHeader("X-Log-Last-Seq", String((unsigned long)lastSeq));
    server.sendHeader("Cache-Control", "no-store");
    server.setContentLength(totalBytes);
    server.send(200, "text/plain; charset=utf-8", "");

    size_t sent = 0;
    for (int i = 0; i < snapCount && sent < totalBytes; i++) {
      String lineCopy;
      bool include = false;

      if (mutex_ && xSemaphoreTake(mutex_, pdMS_TO_TICKS(50)) == pdTRUE) {
        const RingLogEntry& e = entries_[(snapStart + i) % RING_LOG_CAPACITY];
        if (e.seq > sinceSeq && e.text.length() > 0) {
          lineCopy = e.text;
          include  = true;
        }
        xSemaphoreGive(mutex_);
      }

      if (include) {
        lineCopy += "\n";
        size_t rem = totalBytes - sent;
        if (lineCopy.length() > rem) {
          lineCopy = lineCopy.substring(0, rem);
        }
        server.sendContent(lineCopy);
        sent += lineCopy.length();
      }
    }
  }

private:
  RingLogEntry      entries_[RING_LOG_CAPACITY];
  int               head_;
  int               count_;
  uint32_t          nextSeq_;
  SemaphoreHandle_t mutex_;
};
