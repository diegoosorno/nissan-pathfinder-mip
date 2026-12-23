#pragma once
/*
 * ring_log.h — Buffer circular de logs thread-safe en C/C++ puro para ESP-IDF
 *
 * Características:
 *   - Sin `Arduino String` (usa buffers fijos compactos para cero fragmentación de heap)
 *   - Protegido con mutex FreeRTOS (seguro entre callbacks Bluedroid y tareas HTTPD)
 *   - Número de secuencia monotónico (`#seq`) para `/api/log?since=<seq>` + `X-Log-Last-Seq`
 *   - Streaming HTTP con `Content-Length` exacto vía `esp_http_server`
 */

#include <stdint.h>
#include <stddef.h>
#include "esp_http_server.h"

#define RING_LOG_CAPACITY 128
#define RING_LOG_LINE_MAX 160

void     ringLogInit();
void     ringLogf(const char* fmt, ...) __attribute__((format(printf, 1, 2)));
void     ringLogClear();
uint32_t ringLogLatestSeq();
int      ringLogCount();

// Envía todas las líneas con seq > sinceSeq al cliente HTTP con Content-Length exacto
esp_err_t ringLogStreamHttp(httpd_req_t* req, uint32_t sinceSeq);
