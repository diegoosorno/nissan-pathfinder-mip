/*
 * ESP32 MIP Emulator — Nissan Connect head unit (Clarion IT Gen 5)
 *
 * Emula el rol de "teléfono" en el protocolo Airbiquity HAP/MIP:
 *   - Servidor RFCOMM/SPP con nombre de servicio "MIP"
 *   - Parsea frames "HMSP" con CRC-16/CCITT-FALSE
 *   - Interfaz web (HTTP :80): dashboard + API REST + log en vivo
 *   - OTA por red (ArduinoOTA, hostname mip-esp32.local, puerto 8266)
 *   - Consola USB serie (115200) como respaldo: SEND/RAW/STATUS
 *
 * Protocolo reconstruido de com.nissan.nissanconnect 1.3.8
 * (ver protocolo_bt_hap.md)
 */

#include "config.h"

#include <WiFi.h>
#include <WebServer.h>
#include <ESPmDNS.h>
#include <ArduinoOTA.h>
#include <Update.h>
#include "BluetoothSerial.h"

// Versión del firmware — se incrementa en cada cambio para poder
// verificar por HTTP que un OTA quedó realmente aplicado.
#define FW_VERSION "1.1.1"

BluetoothSerial SerialBT;
WebServer server(80);

// ---------------------------------------------------------------------------
// Log circular (se muestra en el dashboard y en /api/log)
// ---------------------------------------------------------------------------
#define LOG_LINES 400
String logbuf[LOG_LINES];
int logHead = 0;
int logCount = 0;

void logf(const char* fmt, ...) {
  char line[512];
  va_list args;
  va_start(args, fmt);
  vsnprintf(line, sizeof(line), fmt, args);
  va_end(args);

  // Timestamp relativo (millis) — suficiente para correlacionar eventos
  char stamped[540];
  snprintf(stamped, sizeof(stamped), "[%7lu] %s", millis() / 1000, line);

  logbuf[logHead] = String(stamped);
  logHead = (logHead + 1) % LOG_LINES;
  if (logCount < LOG_LINES) logCount++;

  // Espejo por USB serie (si está conectado)
  Serial.println(stamped);
}

// ---------------------------------------------------------------------------
// Nombres de mensajes conocidos (Message ID → nombre)
// ---------------------------------------------------------------------------
const char* msgName(uint16_t id) {
  switch (id) {
    case 0x0001: return "SET_LANGUAGE";
    case 0x0003: return "EXIT_APPLICATION_MODE";
    case 0x0005: return "DISPLAY_CHANGE_END_INDICATION";
    case 0x0006: return "HARD_KEY_OPERATION_INDICATION";
    case 0x0007: return "SOFT_KEY_OPERATION_INDICATION";
    case 0x0008: return "HANDSFREE_INTERRUPT_INDICATION";
    case 0x000B: return "STREAM_AUDIO_PERMITTED_INDICATION";
    case 0x0012: return "RESUME_APP";
    case 0x0014: return "HEAD_UNIT_INFORMATION_INDICATION";
    case 0x0018: return "RESUME_AUDIO_APP";
    case 0x0103: return "EXIT";
    case 0x010C: return "TTS_CONTROL_RSP";
    case 0x0110: return "HANDSFREE_DIAL_RSP";
    case 0x0111: return "OFFBOARD_VR";
    case 0x0115: return "TEMPLATE_UPDATE_RSP";
    case 0x1002: return "AUDIO_DATA_TX";
    case 0x2001: return "DISPLAY_TEXT_DATA";
    case 0x2002: return "DISPLAY_IMAGE_DATA";
    default:     return "UNKNOWN";
  }
}

// ---------------------------------------------------------------------------
// CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF, no reflect, no xorout)
// ---------------------------------------------------------------------------
uint16_t crc16_ccitt_false(const uint8_t* data, size_t len) {
  uint16_t crc = 0xFFFF;
  for (size_t i = 0; i < len; i++) {
    crc ^= (uint16_t)data[i] << 8;
    for (int b = 0; b < 8; b++) {
      if (crc & 0x8000) crc = (crc << 1) ^ 0x1021;
      else              crc <<= 1;
    }
  }
  return crc;
}

// ---------------------------------------------------------------------------
// Parser de frames HMSP (máquina de estados por byte)
// Header: magic "HMSP"(4) | 0x0101(2) | payloadLen(4) | msgID(2) | f3(2) |
//         f4(2) | flags(2) | payload(N) | crc16(2)
// ---------------------------------------------------------------------------
enum ParserState { WAIT_MAGIC, WAIT_LEN, WAIT_FIELDS, WAIT_PAYLOAD, WAIT_CRC };

ParserState pstate = WAIT_MAGIC;
uint8_t  magicBuf[4];
uint8_t  magicIdx = 0;
uint32_t payloadLen = 0;
uint16_t msgId = 0, f3 = 0, f4 = 0, flags = 0;
uint8_t* payloadBuf = nullptr;
uint8_t  payloadIdx = 0;
uint8_t  crcBuf[2];
uint8_t  crcIdx = 0;

void hexLine(const char* label, const uint8_t* data, size_t len) {
  String s = String(label) + " (" + String((unsigned)len) + " bytes): ";
  for (size_t i = 0; i < len && i < 64; i++) {
    char b[4];
    snprintf(b, sizeof(b), "%02X ", data[i]);
    s += b;
  }
  if (len > 64) s += String("... (+") + String((unsigned)(len - 64)) + ")";
  logf("%s", s.c_str());
}

void handleFrame() {
  logf("");
  logf(">>> FRAME msgID=0x%04X (%s) len=%u f3=0x%04X f4=0x%04X flags=0x%04X",
       msgId, msgName(msgId), payloadLen, f3, f4, flags);
  if (payloadBuf && payloadLen) {
    // ¿Payload imprimible (JSON/texto)?
    bool printable = true;
    for (uint32_t i = 0; i < payloadLen; i++) {
      uint8_t c = payloadBuf[i];
      if (c < 0x20 && c != '\n' && c != '\r' && c != '\t') { printable = false; break; }
    }
    if (printable) {
      logf("PAYLOAD: %.*s", (int)payloadLen, (const char*)payloadBuf);
    } else {
      hexLine("payload", payloadBuf, payloadLen);
    }
  }
  // Decodificación especial: 0x0014 HEAD_UNIT_INFORMATION_INDICATION
  // Payload binario de 20 bytes (verificado en f.java k(dVar)):
  //   [0..4]   huType (5 B ASCII)
  //   [5..16]  huSN   (12 B ASCII)
  //   [17..18] templateInfo (short BE, bitmask 16 templates)
  //   [19]     meterStatus (1 = cluster disponible)
  if (msgId == 0x0014 && payloadBuf && payloadLen >= 20) {
    char huType[6] = {0}, huSN[13] = {0};
    memcpy(huType, &payloadBuf[0], 5);
    memcpy(huSN, &payloadBuf[5], 12);
    uint16_t tpl = ((uint16_t)payloadBuf[17] << 8) | payloadBuf[18];
    logf("HU_INFO: tipo='%s' serial='%s' templates=0x%04X meter=%u",
         huType, huSN, tpl, payloadBuf[19] ? 1 : 0);
  }
  logf("");
}

void feedByte(uint8_t b) {
  switch (pstate) {
    case WAIT_MAGIC:
      magicBuf[magicIdx++] = b;
      if (magicIdx == 4) {
        if (magicBuf[0] == 0x48 && magicBuf[1] == 0x4D &&
            magicBuf[2] == 0x53 && magicBuf[3] == 0x50) {
          magicIdx = 0;
          pstate = WAIT_LEN;
        } else {
          logf("[RAW] 0x%02X (no es magic HMSP)", b);
          magicIdx = 0;
          pstate = WAIT_MAGIC;
        }
      }
      break;

    case WAIT_LEN:
      // Constante 0x0101 (2 bytes) + longitud payload (4 bytes)
      {
        static uint8_t lenBuf[6];
        static uint8_t lenIdx = 0;
        lenBuf[lenIdx++] = b;
        if (lenIdx == 6) {
          lenIdx = 0;
          payloadLen = ((uint32_t)lenBuf[2] << 24) | ((uint32_t)lenBuf[3] << 16) |
                       ((uint32_t)lenBuf[4] << 8) | lenBuf[5];
          pstate = WAIT_FIELDS;
        }
      }
      break;

    case WAIT_FIELDS:
      // msgID(2) + campo3(2) + campo4(2) + flags(2) = 8 bytes
      {
        static uint8_t fldBuf[8];
        static uint8_t fldIdx = 0;
        fldBuf[fldIdx++] = b;
        if (fldIdx == 8) {
          fldIdx = 0;
          msgId = ((uint16_t)fldBuf[0] << 8) | fldBuf[1];
          f3    = ((uint16_t)fldBuf[2] << 8) | fldBuf[3];
          f4    = ((uint16_t)fldBuf[4] << 8) | fldBuf[5];
          flags = ((uint16_t)fldBuf[6] << 8) | fldBuf[7];
          if (payloadLen == 0) {
            payloadBuf = nullptr;
            pstate = WAIT_CRC;
          } else if (payloadLen <= 4096) {
            payloadBuf = (uint8_t*)malloc(payloadLen);
            payloadIdx = 0;
            pstate = WAIT_PAYLOAD;
          } else {
            logf("[WARN] payloadLen=%u demasiado grande, reset", payloadLen);
            pstate = WAIT_MAGIC;
          }
        }
      }
      break;

    case WAIT_PAYLOAD:
      payloadBuf[payloadIdx++] = b;
      if (payloadIdx == payloadLen) {
        pstate = WAIT_CRC;
      }
      break;

    case WAIT_CRC:
      crcBuf[crcIdx++] = b;
      if (crcIdx == 2) {
        crcIdx = 0;
        // Reconstruir frame para verificar CRC
        uint8_t full[18 + 4096];
        size_t n = 0;
        full[n++] = 0x48; full[n++] = 0x4D; full[n++] = 0x53; full[n++] = 0x50;
        full[n++] = 0x01; full[n++] = 0x01;
        full[n++] = (payloadLen >> 24) & 0xFF; full[n++] = (payloadLen >> 16) & 0xFF;
        full[n++] = (payloadLen >> 8) & 0xFF;  full[n++] = payloadLen & 0xFF;
        full[n++] = (msgId >> 8) & 0xFF;  full[n++] = msgId & 0xFF;
        full[n++] = (f3 >> 8) & 0xFF;    full[n++] = f3 & 0xFF;
        full[n++] = (f4 >> 8) & 0xFF;    full[n++] = f4 & 0xFF;
        full[n++] = (flags >> 8) & 0xFF; full[n++] = flags & 0xFF;
        if (payloadLen && payloadBuf) {
          memcpy(&full[n], payloadBuf, payloadLen);
          n += payloadLen;
        }
        uint16_t calc = crc16_ccitt_false(full, n);
        uint16_t recv = ((uint16_t)crcBuf[0] << 8) | crcBuf[1];
        logf("CRC: calc=0x%04X recv=0x%04X %s", calc, recv,
             calc == recv ? "OK" : "MISMATCH");
        handleFrame();
        free(payloadBuf);
        payloadBuf = nullptr;
        pstate = WAIT_MAGIC;
      }
      break;
  }
}

// ---------------------------------------------------------------------------
// Construcción y envío de frames HMSP (usado por USB y por la API HTTP)
// ---------------------------------------------------------------------------
bool sendHmspFrame(uint16_t id, const String& payload) {
  if (!SerialBT.hasClient()) {
    logf("[TX] Sin cliente BT conectado. Frame 0x%04X preparado pero NO enviado.", id);
    return false;
  }
  size_t plen = payload.length();
  uint8_t full[18 + 2048];
  if (plen > 2048) {
    logf("[TX] Payload demasiado largo (%u > 2048)", plen);
    return false;
  }
  size_t n = 0;
  full[n++] = 0x48; full[n++] = 0x4D; full[n++] = 0x53; full[n++] = 0x50;
  full[n++] = 0x01; full[n++] = 0x01;
  full[n++] = (plen >> 24) & 0xFF; full[n++] = (plen >> 16) & 0xFF;
  full[n++] = (plen >> 8) & 0xFF;  full[n++] = plen & 0xFF;
  full[n++] = (id >> 8) & 0xFF;  full[n++] = id & 0xFF;
  full[n++] = 0x00; full[n++] = 0x01;   // campo 3
  full[n++] = 0x00; full[n++] = 0x01;   // campo 4
  full[n++] = 0x00; full[n++] = 0x01;   // flags
  if (plen) { memcpy(&full[n], payload.c_str(), plen); n += plen; }
  uint16_t crc = crc16_ccitt_false(full, n);
  full[n++] = (crc >> 8) & 0xFF; full[n++] = crc & 0xFF;

  SerialBT.write(full, n);
  logf("[TX] SEND 0x%04X (%s) %u bytes -> HU", id, msgName(id), (unsigned)n);
  return true;
}

bool sendRawBytes(const String& hex) {
  if (!SerialBT.hasClient()) {
    logf("[TX] Sin cliente BT conectado.");
    return false;
  }
  String h = hex;
  h.replace(" ", "");
  uint8_t buf[256];
  size_t cnt = 0;
  for (size_t i = 0; i + 1 < h.length() && cnt < sizeof(buf); i += 2) {
    buf[cnt++] = (uint8_t)strtoul(h.substring(i, i + 2).c_str(), nullptr, 16);
  }
  SerialBT.write(buf, cnt);
  logf("[TX] RAW %u bytes -> HU", (unsigned)cnt);
  return true;
}

// ---------------------------------------------------------------------------
// Comandos de texto (consola USB y API HTTP comparten el mismo parser)
// Sintaxis:  SEND <msgID_hex> <payload>   |   RAW <hex>   |   STATUS
// ---------------------------------------------------------------------------
String handleCommand(const String& cmd) {
  if (cmd.startsWith("SEND ")) {
    int sp = cmd.indexOf(' ', 5);
    if (sp < 0) return "Uso: SEND <msgID_hex> <payload>";
    String idStr = cmd.substring(5, sp);
    String payload = cmd.substring(sp + 1);
    uint16_t id = (uint16_t)strtoul(idStr.c_str(), nullptr, 16);
    bool ok = sendHmspFrame(id, payload);
    return ok ? "Frame enviado" : "Frame preparado (sin cliente BT)";
  } else if (cmd.startsWith("RAW ")) {
    bool ok = sendRawBytes(cmd.substring(4));
    return ok ? "Bytes crudos enviados" : "Sin cliente BT";
  } else if (cmd == "STATUS") {
    char buf[160];
    snprintf(buf, sizeof(buf),
             "BT cliente: %s | WiFi: %s | IP: %s | Uptime: %lu s",
             SerialBT.hasClient() ? "CONECTADO" : "ninguno",
             WiFi.status() == WL_CONNECTED ? "OK" : "sin red",
             WiFi.status() == WL_CONNECTED ? WiFi.localIP().toString().c_str() : "-",
             millis() / 1000);
    return String(buf);
  }
  return "Comandos: SEND <msgID_hex> <payload> | RAW <hex> | STATUS";
}

// ---------------------------------------------------------------------------
// Dashboard HTML
// ---------------------------------------------------------------------------
const char INDEX_HTML[] = R"HTML(<!doctype html>
<html lang="es"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>ESP32 MIP Emulator</title>
<style>
 body{font-family:system-ui,sans-serif;margin:16px;background:#111;color:#eee}
 h1{font-size:1.2em} #status{padding:8px;background:#222;border-radius:6px;margin-bottom:12px}
 #log{background:#000;border:1px solid #333;border-radius:6px;padding:8px;height:50vh;
      overflow-y:auto;font-family:monospace;font-size:12px;white-space:pre-wrap}
 form{margin:12px 0;display:flex;gap:8px;flex-wrap:wrap}
 input,select,button{padding:6px;font-size:14px} input[type=text]{flex:1;min-width:200px}
 button{background:#0a84ff;color:#fff;border:0;border-radius:6px;cursor:pointer}
</style></head><body>
<h1>ESP32 MIP Emulator — Nissan Connect (Clarion IT Gen 5)</h1>
<p style="margin:0 0 10px;color:#8ab4f8;font-size:0.85em">Firmware <b>v")HTML" FW_VERSION "\"</b>" R"HTML( ·
<a href="/" style="color:#8ab4f8">dashboard</a> ·
OTA: <code>POST /api/firmware</code> header <code>X-Key</code> + .bin en body</p>
<div id="status">cargando...</div>
<form onsubmit="return sendCmd(event)">
  <select id="msgid">
    <option value="2001">0x2001 DISPLAY_TEXT_DATA</option>
    <option value="2002">0x2002 DISPLAY_IMAGE_DATA</option>
    <option value="0103">0x0103 EXIT</option>
    <option value="1002">0x1002 AUDIO_DATA_TX</option>
  </select>
  <input type="text" id="payload" placeholder='payload JSON, ej. {"data":{"text":"Hola"}}'>
  <button type="submit">SEND</button>
</form>
<form onsubmit="return sendRaw(event)">
  <input type="text" id="rawhex" placeholder="RAW hex: 48 4D 53 50 ...">
  <button type="submit">RAW</button>
</form>
<div id="log">...</div>
<script>
function esc(s){return s.replace(/&/g,'&amp;').replace(/</g,'&lt;')}
async function refresh(){
  try{
    const st=await(await fetch('/api/status')).text();
    document.getElementById('status').textContent=st;
    const lg=await(await fetch('/api/log')).text();
    const el=document.getElementById('log');
    el.textContent=lg; el.scrollTop=el.scrollHeight;
  }catch(e){document.getElementById('status').textContent='sin conexión: '+e}
}
async function sendCmd(ev){ev.preventDefault();
  const id=document.getElementById('msgid').value,
        p=document.getElementById('payload').value;
  const r=await fetch('/api/send?id='+encodeURIComponent(id)+'&payload='+encodeURIComponent(p));
  document.getElementById('status').textContent=await r.text(); refresh(); return false;}
async function sendRaw(ev){ev.preventDefault();
  const h=document.getElementById('rawhex').value;
  const r=await fetch('/api/raw?hex='+encodeURIComponent(h));
  document.getElementById('status').textContent=await r.text(); refresh(); return false;}
refresh(); setInterval(refresh,2000);
</script></body></html>)HTML";

// ---------------------------------------------------------------------------
// Handlers HTTP
// ---------------------------------------------------------------------------
void handleRoot()  { server.send(200, "text/html", INDEX_HTML); }

void handleStatus() {
  char buf[240];
  snprintf(buf, sizeof(buf),
           "FW: %s | BT: %s | WiFi: %s | IP: %s | RSSI: %d dBm | Uptime: %lu s | Frames log: %d",
           FW_VERSION,
           SerialBT.hasClient() ? "CLIENTE HU CONECTADO" : "esperando HU",
           WiFi.status() == WL_CONNECTED ? "OK" : "sin red",
           WiFi.status() == WL_CONNECTED ? WiFi.localIP().toString().c_str() : "-",
           WiFi.status() == WL_CONNECTED ? WiFi.RSSI() : 0,
           millis() / 1000, logCount);
  server.send(200, "text/plain", buf);
}

void handleLog() {
  String out;
  int start = (logCount < LOG_LINES) ? 0 : logHead;  // orden cronológico
  for (int i = 0; i < logCount; i++) {
    out += logbuf[(start + i) % LOG_LINES];
    out += "\n";
  }
  server.send(200, "text/plain", out);
}

void handleSend() {
  String id = server.arg("id");
  String payload = server.arg("payload");
  if (id.length() == 0) {
    server.send(400, "text/plain", "Falta parámetro 'id' (hex). Ej: /api/send?id=2001&payload=...");
    return;
  }
  uint16_t msgId = (uint16_t)strtoul(id.c_str(), nullptr, 16);
  bool ok = sendHmspFrame(msgId, payload);
  char buf[120];
  snprintf(buf, sizeof(buf), "%s: 0x%04X (%s)", ok ? "ENVIADO" : "PREPARADO",
           msgId, msgName(msgId));
  server.send(200, "text/plain", buf);
}

void handleRaw() {
  String hex = server.arg("hex");
  if (hex.length() == 0) {
    server.send(400, "text/plain", "Falta parámetro 'hex'. Ej: /api/raw?hex=484D5350");
    return;
  }
  bool ok = sendRawBytes(hex);
  server.send(200, "text/plain", ok ? "RAW enviado" : "Sin cliente BT");
}

// OTA vía HTTP: POST /api/firmware con el body = .bin de firmware (raw u
// octet-stream). WebServer entrega el body por chunks vía server.raw():
//   RAW_START → validar clave + Update.begin
//   RAW_WRITE → Update.write(chunk)
//   RAW_END   → Update.end + respuesta + reinicio
// Streaming por chunks: no buffering el body completo en RAM (el .bin merged
// hace 4 MB; el heap del ESP32 es ~250 KB).
// Alternativa al OTA por ArduinoOTA (UDP) cuando ese falla.
//
// OJO: en la ruta raw, WebServer NO parsea la query string, así que la clave
// debe ir en el header X-Key (o en la query si el body es multipart).
static bool _otaReject = false;
static size_t _otaTotal = 0;

void handleFirmwareUpdate() {
  HTTPRaw& raw = server.raw();

  if (raw.status == RAW_START) {
    _otaReject = false;
    _otaTotal = 0;
    String key = server.header("X-Key");
    if (key.length() == 0) key = server.arg("key");  // multipart/form
    if (key != String(OTA_PASSWORD)) {
      _otaReject = true;
      server.send(401, "text/plain",
                  "Clave incorrecta. Usa header 'X-Key: " OTA_PASSWORD "' "
                  "o query '?key=" OTA_PASSWORD "' con el .bin en el body");
      return;
    }
    if (!Update.begin(UPDATE_SIZE_UNKNOWN, U_FLASH)) {
      _otaReject = true;
      server.send(500, "text/plain",
                  String("Update.begin falló: ") + Update.errorString());
      return;
    }
    return;
  }

  if (_otaReject) return;  // ya se respondió el error; ignorar chunks restantes

  if (raw.status == RAW_WRITE) {
    if (raw.currentSize > 0 &&
        Update.write(raw.buf, raw.currentSize) != raw.currentSize) {
      Update.abort();
      _otaReject = true;
      server.send(500, "text/plain",
                  String("Error escribiendo flash: ") + Update.errorString());
    }
    _otaTotal += raw.currentSize;
    return;
  }

  if (raw.status == RAW_END) {
    if (_otaTotal == 0) {
      _otaReject = true;
      server.send(400, "text/plain",
                  "Body vacío. POST /api/firmware con X-Key y .bin en el body");
      return;
    }
    if (!Update.end(true)) {
      String err = Update.errorString();
      Update.abort();
      _otaReject = true;
      server.send(500, "text/plain",
                  String("OTA HTTP falló tras ") + _otaTotal + " bytes: " + err);
      return;
    }
    logf("OTA HTTP: %u bytes escritos. Reiniciando...", (unsigned)_otaTotal);
    server.send(200, "text/plain",
                String("OK: ") + _otaTotal + " bytes escritos. Reiniciando...");
    delay(300);
    ESP.restart();
  }
}

// ---------------------------------------------------------------------------
// WiFi + OTA
// ---------------------------------------------------------------------------
void setupNetwork() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  logf("WiFi: conectando a '%s'...", WIFI_SSID);

  unsigned long t0 = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - t0 < 20000) {
    delay(500);
  }

  if (WiFi.status() == WL_CONNECTED) {
    logf("WiFi OK. IP: %s (RSSI %d dBm)", WiFi.localIP().toString().c_str(), WiFi.RSSI());
  } else {
    // Fallback: AP abierto para poder reachedesde cualquier equipo y flashear OTA
    logf("WiFi STA falló → modo AP de respaldo '%s' (IP 192.168.4.1)", AP_FALLBACK_SSID);
    WiFi.mode(WIFI_AP);
    WiFi.softAP(AP_FALLBACK_SSID);
  }

  // mDNS: mip-esp32.local
  if (MDNS.begin(OTA_HOSTNAME)) {
    logf("mDNS: http://%s.local", OTA_HOSTNAME);
  }

  // OTA por red (ArduinoOTA: invite UDP + datos TCP, puerto 8266)
  ArduinoOTA.setPort(8266);
  ArduinoOTA.setHostname(OTA_HOSTNAME);
  ArduinoOTA.setPassword(OTA_PASSWORD);
  ArduinoOTA.onStart([]() { logf("OTA: iniciando (%s)",
      ArduinoOTA.getCommand() == U_FLASH ? "flash" : "sketch"); });
  ArduinoOTA.onEnd([]()   { logf("OTA: terminado. Reiniciando..."); });
  ArduinoOTA.onError([](ota_error_t e) { logf("OTA error %u", e); });
  ArduinoOTA.begin();
  logf("OTA listo: %s.local:8266 (clave '%s')", OTA_HOSTNAME, OTA_PASSWORD);
}

// ---------------------------------------------------------------------------
// Setup / Loop
// ---------------------------------------------------------------------------
void connectToHU() {
  // MAC del HU: AC:7A:4D:53:C9:CF ("Nissan Pathfinder")
  static uint8_t huAddr[6] = {0xAC, 0x7A, 0x4D, 0x53, 0xC9, 0xCF};
  logf("BT cliente: conectando a HU '%s' (%s)...", HU_BT_NAME, HU_BT_MAC);
  // channel=0 → la librería hace SDP browse automático del servicio SPP
  if (SerialBT.connect(huAddr)) {
    logf("[BT] Conectado al HU por RFCOMM — listo para recibir HU_INFO");
  } else {
    logf("[BT] Falló la conexión al HU; se reintentará cada 30 s");
  }
}

void setup() {
  Serial.begin(115200);
  delay(500);
  logf("=== ESP32 MIP Emulator (Nissan Connect / Clarion IT Gen 5) ===");

  setupNetwork();

  // El ESP32 hace de "teléfono": inicia el emparejamiento contra el HU
  SerialBT.setPin(HU_BT_PIN, 4);
  if (!SerialBT.begin("MIP", true)) {
    logf("ERROR: no se pudo iniciar el stack Bluetooth");
  } else {
    logf("Stack BT activo como cliente. PIN de emparejamiento: %s", HU_BT_PIN);
  }

  // Rutas HTTP
  server.on("/", handleRoot);
  server.on("/api/status", handleStatus);
  server.on("/api/log", handleLog);
  server.on("/api/send", handleSend);
  server.on("/api/raw", handleRaw);
  server.on("/api/firmware", HTTP_POST,
            []() { /* la respuesta se envía en handleFirmwareUpdate */ },
            handleFirmwareUpdate);
  server.onNotFound([]() {
    server.send(404, "text/plain", "Rutas: / (dashboard), /api/status, /api/log, "
                "/api/send?id=<hex>&payload=<texto>, /api/raw?hex=<hex>, "
                "POST /api/firmware (header X-Key: " OTA_PASSWORD ", .bin en el body)");
  });
  server.begin();
  logf("HTTP servidor en puerto 80");

  // Primer intento de conexión al HU (cuando el HTTP ya responde)
  connectToHU();
}

void loop() {
  ArduinoOTA.handle();
  server.handleClient();

  // --- Comandos de la laptop por USB serie (respaldo) ---
  static String usbCmd;
  while (Serial.available()) {
    char c = (char)Serial.read();
    if (c == '\n' || c == '\r') {
      if (usbCmd.length()) {
        String resp = handleCommand(usbCmd);
        logf("[USB] %s → %s", usbCmd.c_str(), resp.c_str());
        usbCmd = "";
      }
    } else if (usbCmd.length() < 512) {
      usbCmd += c;
    }
  }

  // --- Datos del head unit por BT ---
  static bool wasConnected = false;
  bool connected = SerialBT.hasClient();
  if (connected && !wasConnected) {
    wasConnected = true;
    logf("[BT] Cliente conectado — el HU debe estar mandando HU_INFO (0x0014)");
  } else if (!connected && wasConnected) {
    wasConnected = false;
    logf("[BT] Cliente desconectado. Reintentando conexión al HU...");
    connectToHU();
  }

  // Reintento periódico si nunca llegó a conectar (o se perdió el vínculo).
  // connect() bloquea ~10-20 s (READY_TIMEOUT), así que el intervalo deja
  // ventanas libres para que el servidor HTTP y el OTA sigan respondiendo.
  static unsigned long lastTry = 0;
  if (!connected) {
    if (millis() - lastTry > 30000UL) {
      lastTry = millis();
      connectToHU();
    }
  } else {
    lastTry = millis(); // ventana reiniciada mientras hay vínculo
  }

  while (connected && SerialBT.available()) {
    feedByte((uint8_t)SerialBT.read());
  }

  delay(2);
}
