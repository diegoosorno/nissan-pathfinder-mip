/*
 * web_server.cpp — Dashboard, API REST y OTA streaming (`esp_http_server` + `esp_ota_ops`)
 */
#include "web_server.h"
#include "bt_mip.h"
#include "config.h"
#include "hmsp_protocol.h"
#include "ring_log.h"
#include "slip_netif.h"

#include <ctype.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "esp_http_server.h"
#include "esp_ota_ops.h"
#include "esp_system.h"
#include "esp_timer.h"

static WifiInfoProvider s_wifiProvider = nullptr;
static httpd_handle_t   s_server       = nullptr;

// ---------------------------------------------------------------------------
// Dashboard HTML embebido (Flash .rodata)
// ---------------------------------------------------------------------------
static const char INDEX_HTML[] = R"HTML(<!doctype html>
<html lang="es"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>ESP32 MIP Smartphone Emulator (ESP-IDF)</title>
<style>
 body{font-family:system-ui,sans-serif;margin:16px;background:#111;color:#eee}
 h1{font-size:1.15em;margin:0 0 6px}
 .meta{margin:0 0 12px;color:#8ab4f8;font-size:.85em}
 .grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:8px;margin-bottom:12px}
 .card{background:#1c1c1e;border:1px solid #2c2c2e;border-radius:8px;padding:8px 10px;font-size:.84em}
 .card b{display:block;color:#999;font-size:.75em;margin-bottom:2px}
 .ok{color:#34c759} .warn{color:#ff9f0a} .err{color:#ff453a}
 .toolbar{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin-bottom:10px}
 form{margin:8px 0;display:flex;gap:8px;flex-wrap:wrap;align-items:center}
 input,select,button{padding:6px 8px;font-size:13px;border-radius:6px;border:1px solid #3a3a3c;background:#1c1c1e;color:#eee}
 input[type=text]{flex:1;min-width:180px}
 button{background:#0a84ff;border:0;color:#fff;cursor:pointer;font-weight:500}
 button.sec{background:#3a3a3c} button.okbtn{background:#30d158;color:#111} button.warnbtn{background:#ff9f0a;color:#111}
 #msg{font-size:.85em;min-height:1.2em;color:#8ab4f8;margin:4px 0}
 #log{background:#000;border:1px solid #333;border-radius:6px;padding:8px;height:46vh;
      overflow-y:auto;font-family:ui-monospace,Consolas,monospace;font-size:12px;white-space:pre-wrap;line-height:1.35}
 label.chk{font-size:.85em;display:flex;align-items:center;gap:4px;cursor:pointer}
</style></head><body>
<h1>ESP32 MIP Smartphone Emulator — Nissan Connect (Clarion IT Gen 5)</h1>
<p class="meta">Firmware <b id="fw">...</b> (ESP-IDF · CoD Smartphone + A2DP + HFP + SDP MIP 128-bit) ·
 <a href="/api/status.json" style="color:#8ab4f8">status.json</a> ·
 <a href="/api/log" style="color:#8ab4f8">log</a></p>

<div class="grid">
 <div class="card"><b>Canal MIP (RFCOMM)</b><span id="mip">cargando...</span></div>
 <div class="card"><b>Teléfono (HFP / A2DP)</b><span id="phone">-</span></div>
 <div class="card"><b>SDP MIP 128-bit</b><span id="sdp">-</span></div>
 <div class="card"><b>WiFi / Heap / Uptime</b><span id="sys">-</span></div>
 <div class="card"><b>HMSP RX / CRC err</b><span id="hmsp">-</span></div>
 <div class="card"><b>Head Unit (0x0014)</b><span id="hu">sin capturar</span></div>
</div>

<div class="toolbar">
 <button class="okbtn" onclick="postAction('/api/bt/pair')">Emparejar como Teléfono (HFP+A2DP)</button>
 <button onclick="postAction('/api/bt/scan')">Escanear BT + UUIDs HU</button>
 <button class="sec" onclick="postAction('/api/bt/connect')">Conectar RFCOMM</button>
 <button class="warnbtn" onclick="postAction('/api/bt/disconnect')">Desconectar BT</button>
 <button id="btnAuto" class="sec" onclick="toggleAutoReply()">Auto-Reply: ON</button>
 <button class="sec" onclick="clearLog()">Limpiar log</button>
 <label class="chk"><input type="checkbox" id="autoscroll" checked> Auto-scroll</label>
</div>

<form onsubmit="return sendCmd(event)">
 <select id="preset" onchange="onPresetChange()">
  <option value="2101">0x2101 DISPLAY_TEXT_DATA_RSP (bin)</option>
  <option value="0004">0x0004 SET_HUP_SCREEN (bin)</option>
  <option value="0017">0x0017 SET_SYSTEM_SCREEN (bin)</option>
  <option value="0010">0x0010 HANDSFREE_DIAL_REQ (bin)</option>
  <option value="0103">0x0103 EXIT_APP_RSP (vacío)</option>
  <option value="1002">0x1002 AUDIO_DATA_TX</option>
  <option value="">ID personalizado...</option>
 </select>
 <input type="text" id="msgid" value="2101" style="flex:0 0 80px" placeholder="ID hex">
 <select id="mode">
  <option value="hex">Payload HEX (binario)</option>
  <option value="text">Payload Texto UTF-8</option>
 </select>
 <input type="text" id="payload" placeholder="ej. 00 01 00 00 (hex) o texto">
 <button type="submit">SEND HMSP</button>
</form>

<form onsubmit="return sendRaw(event)">
 <input type="text" id="rawhex" placeholder="RAW bytes hex: 48 4D 53 50 01 01 ...">
 <button type="submit" class="sec">SEND RAW</button>
</form>

<div id="msg"></div>
<div id="log"></div>

<script>
let lastSeq = 0;
let autoReply = true;

function onPresetChange(){
  const v = document.getElementById('preset').value;
  if(v) document.getElementById('msgid').value = v;
}
async function postAction(url){
  try{
    const r = await fetch(url, {method:'POST'});
    document.getElementById('msg').textContent = await r.text();
    refresh();
  }catch(e){ document.getElementById('msg').textContent = 'Error: ' + e; }
}
async function toggleAutoReply(){
  await postAction('/api/bt/autoreply?enabled=' + (autoReply ? '0' : '1'));
}
async function clearLog(){
  await postAction('/api/log/clear');
  document.getElementById('log').textContent = '';
}
async function refresh(){
  try{
    const st = await (await fetch('/api/status.json')).json();
    document.getElementById('fw').textContent = 'v' + st.fw;
    autoReply = !!st.auto_reply;

    const mipEl = document.getElementById('mip');
    if(st.bt_connected){ mipEl.textContent = 'CONECTADO (HU <-> MIP)'; mipEl.className = 'ok'; }
    else if(st.bt_scanning){ mipEl.textContent = 'escaneando BT...'; mipEl.className = 'warn'; }
    else { mipEl.textContent = 'escuchando (ch ' + st.mip_scn + ')'; mipEl.className = ''; }

    document.getElementById('phone').textContent =
      'HFP: ' + (st.hfp_connected ? 'OK' : '-') + ' · A2DP: ' + (st.a2dp_connected ? 'OK' : '-');
    document.getElementById('sdp').textContent =
      st.mip_sdp_handle >= 0 ? ('ACTIVO (handle ' + st.mip_sdp_handle + ')') : 'iniciando...';
    document.getElementById('sys').textContent =
      st.ip + ' (' + st.rssi + ' dBm) · ' + Math.round(st.free_heap / 1024) + ' KB · ' + st.uptime_s + ' s';
    document.getElementById('hmsp').textContent = st.rx_frames + ' frames / ' + st.crc_errors + ' err';
    document.getElementById('hu').textContent = st.hu_info ? st.hu_info : 'sin capturar';
    document.getElementById('btnAuto').textContent = 'Auto-Reply: ' + (autoReply ? 'ON' : 'OFF');

    if(st.log_seq < lastSeq){ lastSeq = 0; document.getElementById('log').textContent = ''; }

    const lr = await fetch('/api/log?since=' + lastSeq);
    const hdrSeq = parseInt(lr.headers.get('X-Log-Last-Seq') || '0', 10);
    const chunk = await lr.text();
    if(hdrSeq > lastSeq) lastSeq = hdrSeq;

    if(chunk.length > 0){
      const el = document.getElementById('log');
      const nearBottom = (el.scrollHeight - el.scrollTop - el.clientHeight) < 40;
      el.textContent += chunk;
      if(el.textContent.length > 100000) el.textContent = el.textContent.slice(-80000);
      if(document.getElementById('autoscroll').checked && nearBottom) el.scrollTop = el.scrollHeight;
    }
  }catch(e){
    document.getElementById('mip').textContent = 'sin conexión HTTP';
    document.getElementById('mip').className = 'err';
  }
}
async function sendCmd(ev){
  ev.preventDefault();
  const id = document.getElementById('msgid').value.trim();
  const mode = document.getElementById('mode').value;
  const p = document.getElementById('payload').value;
  const param = (mode === 'hex') ? ('hex=' + encodeURIComponent(p)) : ('payload=' + encodeURIComponent(p));
  const r = await fetch('/api/send?id=' + encodeURIComponent(id) + '&' + param);
  document.getElementById('msg').textContent = await r.text();
  refresh(); return false;
}
async function sendRaw(ev){
  ev.preventDefault();
  const h = document.getElementById('rawhex').value;
  const r = await fetch('/api/raw?hex=' + encodeURIComponent(h));
  document.getElementById('msg').textContent = await r.text();
  refresh(); return false;
}
refresh();
setInterval(refresh, 2000);
</script></body></html>)HTML";

// ---------------------------------------------------------------------------
// Utilidad: decodificar %XX y '+' de parámetros de query string
// ---------------------------------------------------------------------------
static void urlDecode(const char* src, char* dst, size_t maxDst) {
  size_t di = 0;
  for (size_t si = 0; src[si] != '\0' && di + 1 < maxDst; si++) {
    if (src[si] == '%' && isxdigit((unsigned char)src[si + 1]) && isxdigit((unsigned char)src[si + 2])) {
      char hex[3] = {src[si + 1], src[si + 2], '\0'};
      dst[di++] = (char)strtoul(hex, nullptr, 16);
      si += 2;
    } else if (src[si] == '+') {
      dst[di++] = ' ';
    } else {
      dst[di++] = src[si];
    }
  }
  dst[di] = '\0';
}

static bool getQueryParam(httpd_req_t* req, const char* key, char* out, size_t outSize) {
  out[0] = '\0';
  size_t qlen = httpd_req_get_url_query_len(req);
  if (qlen == 0 || qlen >= 512) return false;
  char query[512];
  if (httpd_req_get_url_query_str(req, query, sizeof(query)) != ESP_OK) return false;
  char rawVal[384];
  if (httpd_query_key_value(query, key, rawVal, sizeof(rawVal)) != ESP_OK) return false;
  urlDecode(rawVal, out, outSize);
  return true;
}

static void rebootLaterTask(void*) {
  vTaskDelay(pdMS_TO_TICKS(500));
  esp_restart();
}

// ---------------------------------------------------------------------------
// Handlers HTTP
// ---------------------------------------------------------------------------
static esp_err_t handleRoot(httpd_req_t* req) {
  httpd_resp_set_type(req, "text/html; charset=utf-8");
  return httpd_resp_send(req, INDEX_HTML, HTTPD_RESP_USE_STRLEN);
}

static esp_err_t handleStatusText(httpd_req_t* req) {
  BtMipStatus bt = btMipGetStatus();
  WifiNetInfo wn = s_wifiProvider ? s_wifiProvider() : WifiNetInfo{false, false, "-", 0};
  uint32_t up = (uint32_t)(esp_timer_get_time() / 1000000ULL);

  char huIp[20];
  slipNetifGetHuIp(huIp);
  char buf[360];
  snprintf(buf, sizeof(buf),
           "FW: %s | BT: %s (HFP:%d A2DP:%d ch:%u sdp:%d)%s | SLIP: %s rx:%lu tx:%lu | WiFi: %s | IP: %s | RSSI: %d dBm | Heap: %lu B | Uptime: %lu s",
           FW_VERSION,
           bt.mipConnected ? "MIP CONECTADO" : (bt.scanning ? "escaneando" : "esperando HU"),
           bt.hfpConnected ? 1 : 0,
           bt.a2dpConnected ? 1 : 0,
           (unsigned)bt.mipScn,
           bt.mipSdpHandle,
           bt.autoReply ? " [auto-reply]" : "",
           huIp,
           (unsigned long)slipNetifRxPackets(),
           (unsigned long)slipNetifTxPackets(),
           wn.staConnected ? "OK" : (wn.apFallback ? "AP" : "sin red"),
           wn.ip,
           (int)wn.rssi,
           (unsigned long)esp_get_free_heap_size(),
           (unsigned long)up);

  httpd_resp_set_type(req, "text/plain; charset=utf-8");
  return httpd_resp_send(req, buf, HTTPD_RESP_USE_STRLEN);
}

static esp_err_t handleStatusJson(httpd_req_t* req) {
  BtMipStatus bt = btMipGetStatus();
  WifiNetInfo wn = s_wifiProvider ? s_wifiProvider() : WifiNetInfo{false, false, "-", 0};
  uint32_t up = (uint32_t)(esp_timer_get_time() / 1000000ULL);

  char huField[112];
  if (bt.huInfo.valid) {
    snprintf(huField, sizeof(huField), "\"%s / %s (tpl=0x%04X meter=%u)\"",
             bt.huInfo.huType, bt.huInfo.huSerial,
             bt.huInfo.templateMask, bt.huInfo.meterAvailable ? 1 : 0);
  } else {
    snprintf(huField, sizeof(huField), "null");
  }

  char huIp[20];
  slipNetifGetHuIp(huIp);

  char json[540];
  snprintf(json, sizeof(json),
           "{\"fw\":\"%s\",\"bt_connected\":%s,\"bt_scanning\":%s,\"bt_paused\":false,"
           "\"hfp_connected\":%s,\"a2dp_connected\":%s,\"mip_scn\":%u,\"mip_sdp_handle\":%d,"
           "\"auto_reply\":%s,\"wifi_ok\":%s,\"ip\":\"%s\",\"rssi\":%d,"
           "\"uptime_s\":%lu,\"free_heap\":%lu,\"log_seq\":%lu,"
           "\"rx_frames\":%lu,\"crc_errors\":%lu,\"hu_ip\":\"%s\",\"slip_rx\":%lu,\"slip_tx\":%lu,\"hu_info\":%s}",
           FW_VERSION,
           bt.mipConnected ? "true" : "false",
           bt.scanning ? "true" : "false",
           bt.hfpConnected ? "true" : "false",
           bt.a2dpConnected ? "true" : "false",
           (unsigned)bt.mipScn,
           bt.mipSdpHandle,
           bt.autoReply ? "true" : "false",
           wn.staConnected ? "true" : "false",
           wn.ip,
           (int)wn.rssi,
           (unsigned long)up,
           (unsigned long)esp_get_free_heap_size(),
           (unsigned long)ringLogLatestSeq(),
           (unsigned long)bt.rxFrames,
           (unsigned long)bt.crcErrors,
           huIp,
           (unsigned long)slipNetifRxPackets(),
           (unsigned long)slipNetifTxPackets(),
           huField);

  httpd_resp_set_type(req, "application/json");
  httpd_resp_set_hdr(req, "Cache-Control", "no-store");
  return httpd_resp_send(req, json, HTTPD_RESP_USE_STRLEN);
}

static esp_err_t handleLog(httpd_req_t* req) {
  char sinceStr[16];
  uint32_t sinceSeq = 0;
  if (getQueryParam(req, "since", sinceStr, sizeof(sinceStr))) {
    sinceSeq = (uint32_t)strtoul(sinceStr, nullptr, 10);
  }
  return ringLogStreamHttp(req, sinceSeq);
}

static esp_err_t handleLogClear(httpd_req_t* req) {
  ringLogClear();
  ringLogf("[LOG] Buffer limpiado por usuario");
  httpd_resp_set_type(req, "text/plain");
  return httpd_resp_sendstr(req, "Log limpiado");
}

static esp_err_t handleSend(httpd_req_t* req) {
  char idStr[16];
  if (!getQueryParam(req, "id", idStr, sizeof(idStr)) || idStr[0] == '\0') {
    httpd_resp_set_status(req, "400 Bad Request");
    return httpd_resp_sendstr(req, "Falta parámetro 'id' (hex)");
  }
  uint16_t msgId = (uint16_t)strtoul(idStr, nullptr, 16);

  char hexStr[384];
  char txtStr[384];
  bool ok = false;

  if (getQueryParam(req, "hex", hexStr, sizeof(hexStr))) {
    uint8_t bin[256];
    size_t binLen = 0;
    if (hexStr[0] != '\0' && !hmspParseHex(hexStr, bin, sizeof(bin), binLen)) {
      httpd_resp_set_status(req, "400 Bad Request");
      return httpd_resp_sendstr(req, "Parámetro 'hex' inválido");
    }
    ok = btMipSendHmsp(msgId, bin, binLen);
  } else {
    getQueryParam(req, "payload", txtStr, sizeof(txtStr));
    ok = btMipSendHmsp(msgId, (const uint8_t*)txtStr, strlen(txtStr));
  }

  char resp[128];
  snprintf(resp, sizeof(resp), "%s: 0x%04X (%s)",
           ok ? "ENVIADO" : "NO ENVIADO (sin MIP)", msgId, hmspMsgName(msgId));
  if (!ok) httpd_resp_set_status(req, "503 Service Unavailable");
  return httpd_resp_sendstr(req, resp);
}

static esp_err_t handleRaw(httpd_req_t* req) {
  char hexStr[384];
  if (!getQueryParam(req, "hex", hexStr, sizeof(hexStr)) || hexStr[0] == '\0') {
    httpd_resp_set_status(req, "400 Bad Request");
    return httpd_resp_sendstr(req, "Falta parámetro 'hex'");
  }
  uint8_t bin[256];
  size_t binLen = 0;
  if (!hmspParseHex(hexStr, bin, sizeof(bin), binLen) || binLen == 0) {
    httpd_resp_set_status(req, "400 Bad Request");
    return httpd_resp_sendstr(req, "Hex inválido");
  }
  bool ok = btMipSendRaw(bin, binLen);
  if (!ok) httpd_resp_set_status(req, "503 Service Unavailable");
  return httpd_resp_sendstr(req, ok ? "RAW enviado" : "Sin vínculo MIP");
}

static esp_err_t handleBtScan(httpd_req_t* req) {
  bool ok = btMipStartScan();
  return httpd_resp_sendstr(req, ok ? "Escaneo BT + UUIDs HU iniciado" : "Ya hay escaneo activo");
}

static esp_err_t handleBtPair(httpd_req_t* req) {
  bool ok = btMipPairAsPhone();
  return httpd_resp_sendstr(req, ok ? "Emparejamiento Smartphone (HFP+A2DP) iniciado"
                                    : "Error iniciando emparejamiento");
}

static esp_err_t handleBtConnect(httpd_req_t* req) {
  char chStr[8];
  uint8_t ch = 0;
  if (getQueryParam(req, "channel", chStr, sizeof(chStr))) {
    ch = (uint8_t)strtoul(chStr, nullptr, 10);
  }
  bool ok = btMipConnectRfcomm(ch);
  return httpd_resp_sendstr(req, ok ? "Conexión RFCOMM iniciada" : "Error iniciando RFCOMM");
}

static esp_err_t handleBtDisconnect(httpd_req_t* req) {
  btMipDisconnectAll();
  return httpd_resp_sendstr(req, "Desconexión BT enviada");
}

static esp_err_t handleBtAutoReply(httpd_req_t* req) {
  char en[8];
  bool enabled = true;
  if (getQueryParam(req, "enabled", en, sizeof(en))) {
    enabled = (strcmp(en, "0") != 0 && strcmp(en, "false") != 0);
  }
  btMipSetAutoReply(enabled);
  return httpd_resp_sendstr(req, enabled ? "Auto-reply: ON" : "Auto-reply: OFF");
}

// Compatibilidad con deploy.ps1 (en ESP-IDF no hay loop bloqueante de paging BT)
static esp_err_t handleBtPauseCompat(httpd_req_t* req) {
  return httpd_resp_sendstr(req, "OK (ESP-IDF pasivo listo para OTA)");
}

// ---------------------------------------------------------------------------
// OTA HTTP streaming nativo (`POST /api/firmware`, header `X-Key`, body `.bin`)
// ---------------------------------------------------------------------------
static esp_err_t handleFirmwareOta(httpd_req_t* req) {
  char key[64] = {0};
  if (httpd_req_get_hdr_value_str(req, "X-Key", key, sizeof(key)) != ESP_OK ||
      strcmp(key, OTA_PASSWORD) != 0) {
    ringLogf("[OTA-HTTP] Rechazado: clave inválida");
    httpd_resp_set_status(req, "401 Unauthorized");
    return httpd_resp_sendstr(req, "No autorizado: envía header 'X-Key' válido");
  }

  if (req->content_len <= 0) {
    httpd_resp_set_status(req, "400 Bad Request");
    return httpd_resp_sendstr(req, "Body vacío. Envía el binario .bin de aplicación");
  }

  const esp_partition_t* updatePart = esp_ota_get_next_update_partition(nullptr);
  if (!updatePart) {
    httpd_resp_set_status(req, "500 Internal Server Error");
    return httpd_resp_sendstr(req, "No se encontró partición OTA destino");
  }

  esp_ota_handle_t otaHandle = 0;
  esp_err_t err = esp_ota_begin(updatePart, OTA_WITH_SEQUENTIAL_WRITES, &otaHandle);
  if (err != ESP_OK) {
    ringLogf("[OTA-HTTP] esp_ota_begin falló: %s", esp_err_to_name(err));
    httpd_resp_set_status(req, "500 Internal Server Error");
    return httpd_resp_sendstr(req, "esp_ota_begin falló");
  }

  ringLogf("[OTA-HTTP] Recibiendo %d bytes hacia partición '%s'...",
           req->content_len, updatePart->label);

  uint8_t* buf = (uint8_t*)malloc(2048);
  if (!buf) {
    esp_ota_abort(otaHandle);
    httpd_resp_set_status(req, "500 Internal Server Error");
    return httpd_resp_sendstr(req, "Sin memoria para buffer OTA");
  }

  int remaining = req->content_len;
  size_t totalWritten = 0;
  bool firstChunk = true;

  while (remaining > 0) {
    int toRead = (remaining > 2048) ? 2048 : remaining;
    int r = httpd_req_recv(req, (char*)buf, (size_t)toRead);
    if (r == HTTPD_SOCK_ERR_TIMEOUT) {
      continue;
    }
    if (r <= 0) {
      ringLogf("[OTA-HTTP] Conexión interrumpida tras %u B", (unsigned)totalWritten);
      free(buf);
      esp_ota_abort(otaHandle);
      httpd_resp_set_status(req, "500 Internal Server Error");
      return httpd_resp_sendstr(req, "Transferencia OTA interrumpida");
    }

    // Validar magic byte 0xE9 de imagen de aplicación ESP32
    if (firstChunk) {
      firstChunk = false;
      if (buf[0] != 0xE9) {
        ringLogf("[OTA-HTTP] Magic inválido 0x%02X (esperado 0xE9)", buf[0]);
        free(buf);
        esp_ota_abort(otaHandle);
        httpd_resp_set_status(req, "400 Bad Request");
        return httpd_resp_sendstr(req, "Binario inválido (magic != 0xE9)");
      }
    }

    err = esp_ota_write(otaHandle, buf, (size_t)r);
    if (err != ESP_OK) {
      ringLogf("[OTA-HTTP] esp_ota_write error: %s", esp_err_to_name(err));
      free(buf);
      esp_ota_abort(otaHandle);
      httpd_resp_set_status(req, "500 Internal Server Error");
      return httpd_resp_sendstr(req, "Error escribiendo flash");
    }

    totalWritten += (size_t)r;
    remaining -= r;
  }

  free(buf);

  err = esp_ota_end(otaHandle);
  if (err != ESP_OK) {
    ringLogf("[OTA-HTTP] esp_ota_end falló: %s", esp_err_to_name(err));
    httpd_resp_set_status(req, "500 Internal Server Error");
    return httpd_resp_sendstr(req, "Validación OTA falló");
  }

  err = esp_ota_set_boot_partition(updatePart);
  if (err != ESP_OK) {
    ringLogf("[OTA-HTTP] esp_ota_set_boot_partition falló: %s", esp_err_to_name(err));
    httpd_resp_set_status(req, "500 Internal Server Error");
    return httpd_resp_sendstr(req, "No se pudo fijar partición de arranque");
  }

  char okMsg[96];
  snprintf(okMsg, sizeof(okMsg), "OK: %u bytes escritos en %s. Reiniciando...",
           (unsigned)totalWritten, updatePart->label);
  ringLogf("[OTA-HTTP] %s", okMsg);
  httpd_resp_set_type(req, "text/plain; charset=utf-8");
  httpd_resp_sendstr(req, okMsg);

  // Reinicio asíncrono para garantizar que el cliente reciba el HTTP 200 completo
  xTaskCreate(rebootLaterTask, "ota_reboot", 2048, nullptr, 5, nullptr);
  return ESP_OK;
}

static esp_err_t handleHuProbe(httpd_req_t* req) {
  bool ok = slipNetifProbeHu();
  httpd_resp_set_type(req, "text/plain; charset=utf-8");
  return httpd_resp_sendstr(req, ok ? "Escaneo de puertos HU iniciado (ver /api/log)" : "Sin vínculo MIP o escaneo en curso");
}

static esp_err_t handleHapConfig(httpd_req_t* req) {
  char gw[128] = {0}, tether[128] = {0}, country[8] = {0};
  getQueryParam(req, "gw", gw, sizeof(gw));
  getQueryParam(req, "tether", tether, sizeof(tether));
  getQueryParam(req, "country", country, sizeof(country));
  slipNetifSetConfig(gw, tether, country);
  httpd_resp_set_type(req, "text/plain; charset=utf-8");
  return httpd_resp_sendstr(req, "Configuración HAP actualizada");
}

// ---------------------------------------------------------------------------
// Registro de rutas
// ---------------------------------------------------------------------------
bool webServerStart(WifiInfoProvider wifiProvider) {
  s_wifiProvider = wifiProvider;

  httpd_config_t cfg = HTTPD_DEFAULT_CONFIG();
  cfg.max_uri_handlers  = 20;
  cfg.max_open_sockets  = 5;
  cfg.stack_size        = 4608;
  cfg.recv_wait_timeout = 20;
  cfg.send_wait_timeout = 20;
  cfg.lru_purge_enable  = true;

  if (httpd_start(&s_server, &cfg) != ESP_OK) {
    ringLogf("[HTTP] ERROR iniciando esp_http_server");
    return false;
  }

  const httpd_uri_t routes[] = {
    {"/",                   HTTP_GET,  handleRoot,          nullptr},
    {"/api/status",         HTTP_GET,  handleStatusText,    nullptr},
    {"/api/status.json",    HTTP_GET,  handleStatusJson,    nullptr},
    {"/api/log",            HTTP_GET,  handleLog,           nullptr},
    {"/api/log/clear",      HTTP_POST, handleLogClear,      nullptr},
    {"/api/send",           HTTP_GET,  handleSend,          nullptr},
    {"/api/raw",            HTTP_GET,  handleRaw,           nullptr},
    {"/api/bt/scan",        HTTP_POST, handleBtScan,        nullptr},
    {"/api/bt/pair",        HTTP_POST, handleBtPair,        nullptr},
    {"/api/bt/connect",     HTTP_POST, handleBtConnect,     nullptr},
    {"/api/bt/reconnect",   HTTP_POST, handleBtConnect,     nullptr},
    {"/api/bt/disconnect",  HTTP_POST, handleBtDisconnect,  nullptr},
    {"/api/bt/autoreply",   HTTP_POST, handleBtAutoReply,   nullptr},
    {"/api/bt/pause",       HTTP_POST, handleBtPauseCompat, nullptr},
    {"/api/bt/resume",      HTTP_POST, handleBtPauseCompat, nullptr},
    {"/api/hu/probe",       HTTP_POST, handleHuProbe,       nullptr},
    {"/api/hap/config",     HTTP_POST, handleHapConfig,     nullptr},
    {"/api/firmware",       HTTP_POST, handleFirmwareOta,   nullptr},
  };

  for (size_t i = 0; i < sizeof(routes) / sizeof(routes[0]); i++) {
    httpd_register_uri_handler(s_server, &routes[i]);
  }

  ringLogf("[HTTP] Servidor listo en puerto 80 (Heap libre: %lu B)",
           (unsigned long)esp_get_free_heap_size());
  return true;
}
