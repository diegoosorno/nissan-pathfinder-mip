/*
 * ESP32 MIP Emulator v1.2.0 — Nissan Connect head unit (Clarion IT Gen 5)
 *
 * Emula la capa de comunicación Airbiquity HAP/MIP sobre Bluetooth Classic RFCOMM:
 *   - Parser HMSP robusto (ventana deslizante, CRC-16 incremental, 32-bit payloadIdx)
 *   - Auto-respuestas de transporte/sesión verificadas contra com.nissan.nissanconnect 1.3.8:
 *       0x8001 -> 0x8101 (82 00), 0x8002 -> 0x8102 (82 00), 0x8003 -> 0x8103 (vacío),
 *       0x0001 -> 0x0101 (02 00 00 00), 0x0012 -> 0x0112 (00 00)
 *   - Tarea FreeRTOS dedicada a Bluetooth en Core 0: `SerialBT.connect()` nunca bloquea
 *     el servidor HTTP ni el OTA en Core 1
 *   - Dashboard web (HTTP :80), API REST (texto + JSON), log incremental chunked
 *   - OTA dual: ArduinoOTA (UDP :8266) + HTTP streaming (`POST /api/firmware`, header `X-Key`)
 *   - Consola USB serie (115200) de respaldo
 *
 * Módulos:
 *   - config.h          : credenciales locales (ignorado por Git; ver config.h.example)
 *   - hmsp_protocol.h/cpp: parser, CRC-16, segmentación MTU 964 B, auto-respuestas, HU_INFO
 *   - ring_log.h        : log circular thread-safe con secuencia monotónica y streaming HTTP
 *   - web_ui.h          : dashboard HTML en PROGMEM
 */

#include "config.h"
#include "hmsp_protocol.h"
#include "ring_log.h"
#include "web_ui.h"

#include <WiFi.h>
#include <WebServer.h>
#include <Update.h>
#include "BluetoothSerial.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "freertos/semphr.h"

// En ESP32 sin PSRAM con WiFi + BT Classic simultáneos, mDNS (~10 KB) y
// ArduinoOTA (~5 KB) pueden bajar el heap libre por debajo del umbral de LwIP.
// Quedan desactivados por defecto (usar IP + OTA HTTP) y activables en config.h.
#ifndef ENABLE_MDNS
#define ENABLE_MDNS 0
#endif
#ifndef ENABLE_ARDUINO_OTA
#define ENABLE_ARDUINO_OTA 0
#endif

#if ENABLE_MDNS
#include <ESPmDNS.h>
#endif
#if ENABLE_ARDUINO_OTA
#include <ArduinoOTA.h>
#endif

// Versión del firmware — se incrementa en cada cambio para confirmar OTAs vía /api/status
#define FW_VERSION "1.3.0"

// ---------------------------------------------------------------------------
// Instancias globales y sincronización entre Core 0 (BT) y Core 1 (WiFi/HTTP)
// ---------------------------------------------------------------------------
BluetoothSerial   SerialBT;
WebServer         server(80);
RingLog           logger;
HmspParser        hmspParser;

SemaphoreHandle_t btTxMutex    = nullptr;
SemaphoreHandle_t stateMutex   = nullptr;

uint8_t           huMacAddr[6] = {0};
bool              huMacValid   = false;
uint16_t          nextTranId   = 1;

// Estado compartido (protegido por volatile / stateMutex)
// Por defecto arranca en modo servidor pasivo ("MIP" visible y escuchando)
// sin ráfagas automáticas de connect() que degraden la coexistencia WiFi+BT.
volatile bool     btPaused         = true;
volatile bool     btConnecting     = false;
volatile bool     btForceReconnect = false;
volatile bool     btScanRequested  = false;
volatile uint8_t  btTargetChannel  = 0;   // 0 = auto SDP SPP; 1..30 = canal RFCOMM directo
volatile uint8_t  btFailStreak     = 0;   // auto-pausa tras 3 fallos seguidos
volatile bool     autoReplyEnabled = HMSP_AUTO_REPLY_DEFAULT;
volatile bool     otaInProgress    = false;
volatile bool     apFallbackActive = false;

HmspHuInfo        lastHuInfo       = {false, "", "", 0, false};

// ---------------------------------------------------------------------------
// Utilidades de log y volcado hexadecimal
// ---------------------------------------------------------------------------
static void logHexLine(const char* label, const uint8_t* data, size_t len) {
  char line[256];
  int pos = snprintf(line, sizeof(line), "%s (%u B): ", label, (unsigned)len);
  size_t limit = (len < 48) ? len : 48;
  for (size_t i = 0; i < limit && pos < (int)sizeof(line) - 6; i++) {
    pos += snprintf(line + pos, sizeof(line) - pos, "%02X ", data[i]);
  }
  if (len > limit && pos < (int)sizeof(line) - 16) {
    snprintf(line + pos, sizeof(line) - pos, "... (+%u)", (unsigned)(len - limit));
  }
  logger.logf("%s", line);
}

static uint16_t allocTranId() {
  uint16_t id = 1;
  if (stateMutex && xSemaphoreTake(stateMutex, pdMS_TO_TICKS(50)) == pdTRUE) {
    id = nextTranId++;
    if (nextTranId == 0 || nextTranId > 0x7FFF) nextTranId = 1;
    xSemaphoreGive(stateMutex);
  }
  return id;
}

// ---------------------------------------------------------------------------
// Envío de frames HMSP (con segmentación automática MTU 964 B y CRC incremental)
// Si `tranId == 0`, asigna un ID de transacción nuevo automáticamente.
// ---------------------------------------------------------------------------
bool sendHmspBinary(uint16_t msgId,
                    const uint8_t* payload,
                    size_t payloadLen,
                    uint16_t tranId = 0) {
  if (!SerialBT.hasClient()) {
    logger.logf("[TX] Sin vínculo BT activo. Frame 0x%04X (%s) NO enviado.",
                msgId, hmspMsgName(msgId));
    return false;
  }
  if (payloadLen > HMSP_MAX_PAYLOAD) {
    logger.logf("[TX] Payload excede máximo (%u > %u)",
                (unsigned)payloadLen, (unsigned)HMSP_MAX_PAYLOAD);
    return false;
  }

  if (tranId == 0) tranId = allocTranId();

  // Según com.airbiquity.b.c.c:98, el MTU de payload por segmento es 964 bytes.
  uint16_t segTotal = (payloadLen == 0)
                          ? 1
                          : (uint16_t)((payloadLen + HMSP_SEGMENT_MTU - 1) / HMSP_SEGMENT_MTU);

  if (btTxMutex && xSemaphoreTake(btTxMutex, pdMS_TO_TICKS(500)) != pdTRUE) {
    logger.logf("[TX] Timeout adquiriendo mutex BT para 0x%04X", msgId);
    return false;
  }

  size_t offset = 0;
  size_t totalWireBytes = 0;

  for (uint16_t segIdx = 1; segIdx <= segTotal; segIdx++) {
    size_t chunkLen = 0;
    if (payloadLen > offset) {
      size_t rem = payloadLen - offset;
      chunkLen = (rem > HMSP_SEGMENT_MTU) ? HMSP_SEGMENT_MTU : rem;
    }

    uint8_t hdr[HMSP_HEADER_SIZE];
    hmspBuildHeader(hdr, (uint32_t)chunkLen, msgId, segIdx, segTotal, tranId);

    const uint8_t* chunkPtr = (chunkLen > 0) ? (payload + offset) : nullptr;
    uint16_t crc = hmspComputeFrameCrc(hdr, chunkPtr, chunkLen);
    uint8_t crcBytes[2] = {
      (uint8_t)((crc >> 8) & 0xFF),
      (uint8_t)(crc & 0xFF)
    };

    // Escritura directa por partes: cero buffers grandes en el stack
    SerialBT.write(hdr, HMSP_HEADER_SIZE);
    if (chunkLen > 0) SerialBT.write(chunkPtr, chunkLen);
    SerialBT.write(crcBytes, 2);

    offset += chunkLen;
    totalWireBytes += HMSP_HEADER_SIZE + chunkLen + HMSP_CRC_SIZE;
  }

  if (btTxMutex) xSemaphoreGive(btTxMutex);

  logger.logf("[TX] 0x%04X (%s) payload=%u B segs=%u tranId=0x%04X (%u B wire)",
              msgId, hmspMsgName(msgId), (unsigned)payloadLen,
              (unsigned)segTotal, tranId, (unsigned)totalWireBytes);
  return true;
}

bool sendRawHex(const String& hexStr) {
  if (!SerialBT.hasClient()) {
    logger.logf("[TX] Sin vínculo BT activo (RAW cancelado).");
    return false;
  }
  uint8_t buf[512];
  size_t cnt = 0;
  if (!hmspParseHex(hexStr.c_str(), buf, sizeof(buf), cnt) || cnt == 0) {
    logger.logf("[TX] RAW hex inválido o vacío.");
    return false;
  }

  if (btTxMutex && xSemaphoreTake(btTxMutex, pdMS_TO_TICKS(500)) != pdTRUE) {
    logger.logf("[TX] Timeout mutex BT (RAW).");
    return false;
  }
  SerialBT.write(buf, cnt);
  if (btTxMutex) xSemaphoreGive(btTxMutex);

  logHexLine("[TX] RAW", buf, cnt);
  return true;
}

// ---------------------------------------------------------------------------
// Callbacks del parser HMSP (invocados desde btWorkerTask en Core 0)
// ---------------------------------------------------------------------------
static void onHmspFrame(const HmspFrame& f, void*) {
  logger.logf(">>> RX 0x%04X (%s) ver=0x%04X len=%u seg=%u/%u tranId=0x%04X CRC=%s (0x%04X/0x%04X)",
              f.msgId, hmspMsgName(f.msgId), f.protoVer, (unsigned)f.payloadLen,
              f.segIndex, f.segTotal, f.tranId,
              f.crcOk ? "OK" : "MISMATCH", f.calcCrc, f.recvCrc);

  if (f.payload && f.payloadLen > 0) {
    // Volcado hex siempre útil porque la mayoría de payloads HMSP son binarios
    logHexLine("    HEX", f.payload, f.payloadLen);

    // Si además es texto imprimible (ASCII/JSON), mostrarlo legible
    bool printable = true;
    for (uint32_t i = 0; i < f.payloadLen; i++) {
      uint8_t c = f.payload[i];
      if ((c < 0x20 || c > 0x7E) && c != '\n' && c != '\r' && c != '\t') {
        printable = false;
        break;
      }
    }
    if (printable) {
      size_t showLen = (f.payloadLen < 256) ? f.payloadLen : 256;
      logger.logf("    TXT: %.*s%s", (int)showLen, (const char*)f.payload,
                  (f.payloadLen > showLen) ? "..." : "");
    }
  }

  // Decodificación específica de 0x0014 HEAD_UNIT_INFORMATION_INDICATION (20 B binarios)
  if (f.msgId == 0x0014 && f.payload && f.payloadLen >= 20) {
    HmspHuInfo info;
    if (hmspDecodeHuInfo(f.payload, f.payloadLen, info)) {
      if (stateMutex && xSemaphoreTake(stateMutex, pdMS_TO_TICKS(50)) == pdTRUE) {
        lastHuInfo = info;
        xSemaphoreGive(stateMutex);
      }
      logger.logf("    HU_INFO: tipo='%s' serial='%s' templates=0x%04X meter=%u",
                  info.huType, info.huSerial, info.templateMask,
                  info.meterAvailable ? 1 : 0);
    }
  }

  // Auto-respuesta de handshake/control si está habilitada
  if (autoReplyEnabled) {
    HmspAutoReply reply;
    if (hmspGetAutoReply(f, reply)) {
      logger.logf("    [AUTO-REPLY] -> 0x%04X (%s) tranId=0x%04X (%u B)",
                  reply.msgId, hmspMsgName(reply.msgId),
                  reply.tranId, (unsigned)reply.payloadLen);
      sendHmspBinary(reply.msgId, reply.payload, reply.payloadLen, reply.tranId);
    }
  }
}

static void onHmspNoise(uint8_t b, void*) {
  // Evitar inundar el log si llega ruido continuo; registrar los primeros y luego resumen
  static uint32_t noiseCount = 0;
  static unsigned long lastNoiseLog = 0;
  noiseCount++;
  unsigned long now = millis();
  if (noiseCount <= 8 || (now - lastNoiseLog) > 5000UL) {
    logger.logf("[RAW] Byte fuera de frame HMSP: 0x%02X (descartados acumulados=%lu)",
                b, (unsigned long)noiseCount);
    lastNoiseLog = now;
  }
}

static void onHmspOversize(uint32_t badLen, void*) {
  logger.logf("[WARN] Frame HMSP rechazado: payloadLen=%lu > max=%u",
              (unsigned long)badLen, (unsigned)HMSP_MAX_PAYLOAD);
}

// ---------------------------------------------------------------------------
// Callbacks de eventos Bluetooth Classic (SSP / Auth / SPP)
// Permiten ver en /api/log exactamente qué pasa durante el emparejamiento
// y al recibir conexiones entrantes de la HU hacia nuestro servidor "MIP".
// ---------------------------------------------------------------------------
static void onBtConfirmRequest(uint32_t numVal) {
  logger.logf("[BT-SSP] Solicitud de confirmación SSP código=%06lu -> ACEPTADO",
              (unsigned long)numVal);
  SerialBT.confirmReply(true);
}

static void onBtAuthComplete(bool success) {
  logger.logf("[BT-AUTH] Emparejamiento %s", success ? "EXITOSO" : "FALLIDO");
}

static void onBtSppEvent(esp_spp_cb_event_t event, esp_spp_cb_param_t* param) {
  switch (event) {
    case ESP_SPP_START_EVT:
      logger.logf("[BT-SPP] Servidor 'MIP' escuchando en canal RFCOMM=%u (status=%d)",
                  param->start.scn, param->start.status);
      break;
    case ESP_SPP_SRV_OPEN_EVT:
      logger.logf("[BT-SPP] Conexión ENTRANTE de HU aceptada (status=%d, handle=%lu)",
                  param->srv_open.status, (unsigned long)param->srv_open.handle);
      break;
    case ESP_SPP_OPEN_EVT:
      logger.logf("[BT-SPP] Conexión SALIENTE abierta (status=%d, handle=%lu)",
                  param->open.status, (unsigned long)param->open.handle);
      break;
    case ESP_SPP_DISCOVERY_COMP_EVT:
      logger.logf("[BT-SPP] SDP discovery completado: status=%d canales=%u",
                  param->disc_comp.status, param->disc_comp.scn_num);
      for (uint8_t i = 0; i < param->disc_comp.scn_num; i++) {
        logger.logf("[BT-SPP]   Canal RFCOMM=%u servicio='%s'",
                    param->disc_comp.scn[i],
                    param->disc_comp.service_name[i] ? param->disc_comp.service_name[i] : "");
      }
      break;
    case ESP_SPP_CLOSE_EVT:
      logger.logf("[BT-SPP] Vínculo cerrado (status=%d, async=%d)",
                  param->close.status, param->close.async);
      break;
    default:
      break;
  }
}

// ---------------------------------------------------------------------------
// Tarea FreeRTOS de Bluetooth (Core 1)
// Aísla el bloqueo de `SerialBT.connect()` / `discover()` para que HTTP y OTA
// sigan respondiendo.
// ---------------------------------------------------------------------------
static void runBtDiscoveryAndSdp() {
  btConnecting = true;
  logger.logf("[BT-SCAN] Iniciando escaneo BT Classic (6 s)...");

  BTScanResults* res = SerialBT.discover(6000);
  if (!res) {
    logger.logf("[BT-SCAN] Error al iniciar discover()");
  } else {
    int n = res->getCount();
    logger.logf("[BT-SCAN] Dispositivos encontrados: %d", n);
    for (int i = 0; i < n; i++) {
      BTAdvertisedDevice* dev = res->getDevice(i);
      if (dev) {
        logger.logf("[BT-SCAN]   #%d '%s' MAC=%s RSSI=%d COD=0x%06lX",
                    i + 1,
                    dev->getName().c_str(),
                    dev->getAddress().toString().c_str(),
                    dev->getRSSI(),
                    (unsigned long)dev->getCOD());
      }
    }
    SerialBT.discoverClear();
  }

  if (huMacValid) {
    logger.logf("[BT-SDP] Consultando canales SPP/RFCOMM en HU %s...", HU_BT_MAC);
    BTAddress addr(huMacAddr);
    std::map<int, std::string> channels = SerialBT.getChannels(addr);
    if (channels.empty()) {
      logger.logf("[BT-SDP] La HU no reportó canales SPP estándar (0x1101)");
    } else {
      for (const auto& kv : channels) {
        logger.logf("[BT-SDP]   HU canal RFCOMM=%d -> '%s'",
                    kv.first, kv.second.c_str());
      }
    }
  }
  btConnecting = false;
}

static void attemptConnectToHU(uint8_t channel) {
  if (!huMacValid) {
    logger.logf("[BT] ERROR: HU_BT_MAC '%s' inválida en config.h", HU_BT_MAC);
    return;
  }
  btConnecting = true;
  if (channel == 0) {
    logger.logf("[BT] Conectando a HU '%s' (%s, SDP auto)...", HU_BT_NAME, HU_BT_MAC);
  } else {
    logger.logf("[BT] Conectando a HU '%s' (%s, canal RFCOMM=%u directo)...",
                HU_BT_NAME, HU_BT_MAC, channel);
  }

  bool ok = (channel == 0)
                ? SerialBT.connect(huMacAddr)
                : SerialBT.connect(huMacAddr, channel, ESP_SPP_SEC_NONE, ESP_SPP_ROLE_MASTER);
  btConnecting = false;

  if (ok) {
    btFailStreak = 0;
    logger.logf("[BT] Conectado al HU por RFCOMM — esperando handshake / HU_INFO");
  } else {
    btFailStreak++;
    if (!btPaused && btFailStreak >= 3) {
      btPaused = true;
      logger.logf("[BT] 3 fallos seguidos (ch=%u) -> auto-pausa para proteger WiFi/OTA (servidor 'MIP' sigue activo)",
                  channel);
    } else {
      logger.logf("[BT] Sin respuesta del HU (ch=%u, fallo %u/3)",
                  channel, (unsigned)btFailStreak);
    }
  }
}

static void btWorkerTask(void*) {
  bool wasConnected = false;
  unsigned long lastTry = 0;
  bool firstAttemptDone = false;

  // Espera inicial para dejar estabilizar WiFi/HTTP antes del primer page BT
  vTaskDelay(pdMS_TO_TICKS(4000));

  for (;;) {
    bool connected = SerialBT.hasClient();

    if (connected && !wasConnected) {
      wasConnected = true;
      hmspParser.reset();
      logger.logf("[BT] Vínculo RFCOMM activo — escuchando tramas HMSP");
    } else if (!connected && wasConnected) {
      wasConnected = false;
      hmspParser.reset(); // Limpia cualquier frame parcial al caerse el enlace
      lastTry = millis(); // Respeta la ventana de enfriamiento antes de reintentar
      logger.logf("[BT] Vínculo RFCOMM cerrado. Parser reseteado.");
    }

    if (connected) {
      // Drenar todos los bytes recibidos del HU
      int burst = 0;
      while (SerialBT.available() && burst < 256) {
        uint8_t b = (uint8_t)SerialBT.read();
        hmspParser.feedByte(b, onHmspFrame, nullptr, onHmspNoise, onHmspOversize);
        burst++;
      }
      lastTry = millis();
    } else if (!otaInProgress) {
      if (btScanRequested) {
        btScanRequested = false;
        runBtDiscoveryAndSdp();
        lastTry = millis();
      } else if (btForceReconnect || (!btPaused && (!firstAttemptDone ||
                 (millis() - lastTry >= BT_RECONNECT_INTERVAL_MS)))) {
        uint8_t ch = btTargetChannel;
        btForceReconnect = false;
        firstAttemptDone = true;
        lastTry = millis();
        attemptConnectToHU(ch);
        // Actualizamos lastTry al terminar connect() (que pudo tardar 10-20 s)
        lastTry = millis();
      }
    }

    vTaskDelay(pdMS_TO_TICKS(5));
  }
}

// ---------------------------------------------------------------------------
// Consola USB serie (respaldo local a 115200 baud)
// ---------------------------------------------------------------------------
static String handleUsbCommand(const String& rawCmd) {
  String cmd = rawCmd;
  cmd.trim();

  if (cmd.startsWith("SENDHEX ")) {
    int sp = cmd.indexOf(' ', 8);
    String idStr  = (sp < 0) ? cmd.substring(8) : cmd.substring(8, sp);
    String hexPay = (sp < 0) ? "" : cmd.substring(sp + 1);
    uint16_t id = (uint16_t)strtoul(idStr.c_str(), nullptr, 16);
    uint8_t bin[1024];
    size_t binLen = 0;
    if (hexPay.length() > 0 && !hmspParseHex(hexPay.c_str(), bin, sizeof(bin), binLen)) {
      return "Payload hex inválido";
    }
    return sendHmspBinary(id, bin, binLen) ? "Frame binario enviado" : "No enviado (sin BT)";
  }
  if (cmd.startsWith("SEND ")) {
    int sp = cmd.indexOf(' ', 5);
    String idStr   = (sp < 0) ? cmd.substring(5) : cmd.substring(5, sp);
    String payload = (sp < 0) ? "" : cmd.substring(sp + 1);
    uint16_t id = (uint16_t)strtoul(idStr.c_str(), nullptr, 16);
    return sendHmspBinary(id, (const uint8_t*)payload.c_str(), payload.length())
               ? "Frame texto enviado"
               : "No enviado (sin BT)";
  }
  if (cmd.startsWith("RAW ")) {
    return sendRawHex(cmd.substring(4)) ? "Bytes crudos enviados" : "Error/Sin BT";
  }
  if (cmd == "PAUSE") {
    btPaused = true;
    return "BT pausado";
  }
  if (cmd == "RESUME") {
    btPaused = false;
    return "BT reanudado";
  }
  if (cmd == "RECONNECT") {
    btPaused = false;
    btForceReconnect = true;
    return "Reconexión BT solicitada";
  }
  if (cmd == "AUTOREPLY ON") {
    autoReplyEnabled = true;
    return "Auto-reply HMSP activado";
  }
  if (cmd == "AUTOREPLY OFF") {
    autoReplyEnabled = false;
    return "Auto-reply HMSP desactivado";
  }
  if (cmd == "STATUS") {
    char buf[200];
    snprintf(buf, sizeof(buf),
             "FW: %s | BT: %s | Pausado: %s | WiFi: %s | IP: %s | Heap: %u B | Uptime: %lu s",
             FW_VERSION,
             SerialBT.hasClient() ? "CONECTADO" : (btConnecting ? "conectando" : "esperando"),
             btPaused ? "SI" : "NO",
             WiFi.status() == WL_CONNECTED ? "OK" : "sin red",
             WiFi.status() == WL_CONNECTED ? WiFi.localIP().toString().c_str() : "-",
             (unsigned)ESP.getFreeHeap(),
             (unsigned long)(millis() / 1000UL));
    return String(buf);
  }
  return "Comandos: SENDHEX <id> [hex] | SEND <id> [txt] | RAW <hex> | PAUSE | RESUME | RECONNECT | AUTOREPLY ON|OFF | STATUS";
}

// ---------------------------------------------------------------------------
// Handlers HTTP (Core 1)
// ---------------------------------------------------------------------------
static void handleRoot() {
  server.send_P(200, "text/html; charset=utf-8", INDEX_HTML);
}

// Endpoint compatible con texto plano (`scan_esp32.py` y `Invoke-RestMethod`)
static void handleStatusText() {
  char buf[280];
  snprintf(buf, sizeof(buf),
           "FW: %s | BT: %s%s | WiFi: %s | IP: %s | RSSI: %d dBm | Heap: %u B | Uptime: %lu s | RX: %lu (err:%lu)",
           FW_VERSION,
           SerialBT.hasClient() ? "CLIENTE HU CONECTADO"
                                : (btPaused ? "PAUSADO" : (btConnecting ? "conectando..." : "esperando HU")),
           autoReplyEnabled ? " [auto-reply]" : "",
           WiFi.status() == WL_CONNECTED ? "OK" : (apFallbackActive ? "AP fallback" : "sin red"),
           WiFi.status() == WL_CONNECTED ? WiFi.localIP().toString().c_str()
                                         : (apFallbackActive ? WiFi.softAPIP().toString().c_str() : "-"),
           WiFi.status() == WL_CONNECTED ? WiFi.RSSI() : 0,
           (unsigned)ESP.getFreeHeap(),
           (unsigned long)(millis() / 1000UL),
           (unsigned long)hmspParser.rxFrames(),
           (unsigned long)hmspParser.crcErrors());
  server.send(200, "text/plain; charset=utf-8", buf);
}

// Endpoint JSON estructurado para el dashboard y automatización
static void handleStatusJson() {
  HmspHuInfo huSnap = {false, "", "", 0, false};
  if (stateMutex && xSemaphoreTake(stateMutex, pdMS_TO_TICKS(50)) == pdTRUE) {
    huSnap = lastHuInfo;
    xSemaphoreGive(stateMutex);
  }

  char huField[112];
  if (huSnap.valid) {
    snprintf(huField, sizeof(huField), "\"%s / %s (tpl=0x%04X meter=%u)\"",
             huSnap.huType, huSnap.huSerial, huSnap.templateMask,
             huSnap.meterAvailable ? 1 : 0);
  } else {
    snprintf(huField, sizeof(huField), "null");
  }

  bool wifiOk = (WiFi.status() == WL_CONNECTED);
  IPAddress ipObj = wifiOk ? WiFi.localIP()
                           : (apFallbackActive ? WiFi.softAPIP() : IPAddress(0, 0, 0, 0));
  char ipStr[20];
  if (wifiOk || apFallbackActive) {
    snprintf(ipStr, sizeof(ipStr), "%u.%u.%u.%u", ipObj[0], ipObj[1], ipObj[2], ipObj[3]);
  } else {
    snprintf(ipStr, sizeof(ipStr), "-");
  }

  char json[400];
  snprintf(json, sizeof(json),
           "{\"fw\":\"%s\",\"bt_connected\":%s,\"bt_connecting\":%s,\"bt_paused\":%s,"
           "\"auto_reply\":%s,\"wifi_ok\":%s,\"ip\":\"%s\",\"rssi\":%d,"
           "\"uptime_s\":%lu,\"free_heap\":%u,\"log_seq\":%lu,"
           "\"rx_frames\":%lu,\"crc_errors\":%lu,\"hu_info\":%s}",
           FW_VERSION,
           SerialBT.hasClient() ? "true" : "false",
           btConnecting ? "true" : "false",
           btPaused ? "true" : "false",
           autoReplyEnabled ? "true" : "false",
           wifiOk ? "true" : "false",
           ipStr,
           wifiOk ? WiFi.RSSI() : 0,
           (unsigned long)(millis() / 1000UL),
           (unsigned)ESP.getFreeHeap(),
           (unsigned long)logger.latestSeq(),
           (unsigned long)hmspParser.rxFrames(),
           (unsigned long)hmspParser.crcErrors(),
           huField);
  server.sendHeader("Cache-Control", "no-store");
  server.send(200, "application/json", json);
}

static void handleLog() {
  uint32_t sinceSeq = 0;
  if (server.hasArg("since")) {
    sinceSeq = (uint32_t)strtoul(server.arg("since").c_str(), nullptr, 10);
  }
  logger.streamTo(server, sinceSeq);
}

static void handleLogClear() {
  logger.clear();
  logger.logf("[LOG] Buffer limpiado por usuario");
  server.send(200, "text/plain", "Log limpiado");
}

static void handleSend() {
  String idStr = server.arg("id");
  if (idStr.length() == 0) {
    server.send(400, "text/plain",
                "Falta parámetro 'id' (hex). Ej: /api/send?id=2101&hex=00010000 o &payload=texto");
    return;
  }

  uint16_t msgId = (uint16_t)strtoul(idStr.c_str(), nullptr, 16);
  bool ok = false;

  if (server.hasArg("hex")) {
    String hexStr = server.arg("hex");
    uint8_t bin[1024];
    size_t binLen = 0;
    if (hexStr.length() > 0 && !hmspParseHex(hexStr.c_str(), bin, sizeof(bin), binLen)) {
      server.send(400, "text/plain", "Parámetro 'hex' inválido (usa pares hexadecimales)");
      return;
    }
    ok = sendHmspBinary(msgId, bin, binLen);
  } else {
    String payload = server.arg("payload");
    ok = sendHmspBinary(msgId, (const uint8_t*)payload.c_str(), payload.length());
  }

  char buf[128];
  snprintf(buf, sizeof(buf), "%s: 0x%04X (%s)",
           ok ? "ENVIADO" : "NO ENVIADO (sin BT)", msgId, hmspMsgName(msgId));
  server.send(ok ? 200 : 503, "text/plain", buf);
}

static void handleRaw() {
  String hex = server.arg("hex");
  if (hex.length() == 0) {
    server.send(400, "text/plain", "Falta parámetro 'hex'. Ej: /api/raw?hex=484D5350");
    return;
  }
  bool ok = sendRawHex(hex);
  server.send(ok ? 200 : 400, "text/plain", ok ? "RAW enviado" : "RAW rechazado o sin BT");
}

static void handleBtPause() {
  btPaused = true;
  logger.logf("[BT] Reconexión automática PAUSADA vía HTTP");
  server.send(200, "text/plain", "BT pausado (ventana libre para OTA)");
}

static void handleBtResume() {
  btFailStreak = 0;
  btPaused = false;
  logger.logf("[BT] Reconexión automática REANUDADA vía HTTP (máx 3 fallos antes de auto-pausa)");
  server.send(200, "text/plain", "BT reanudado");
}

static void handleBtReconnect() {
  uint8_t ch = 0;
  if (server.hasArg("channel")) {
    ch = (uint8_t)strtoul(server.arg("channel").c_str(), nullptr, 10);
  }
  btTargetChannel = ch;
  btFailStreak = 0;
  btForceReconnect = true;
  logger.logf("[BT] Intento único de conexión solicitado vía HTTP (ch=%u)", ch);
  char msg[64];
  snprintf(msg, sizeof(msg), "Conexión BT única programada (canal=%u)", ch);
  server.send(200, "text/plain", msg);
}

static void handleBtScan() {
  btScanRequested = true;
  logger.logf("[BT-SCAN] Escaneo BT + SDP HU solicitado vía HTTP");
  server.send(200, "text/plain", "Escaneo BT + SDP HU iniciado (revisa /api/log en ~10 s)");
}

static void handleBtAutoReply() {
  String en = server.arg("enabled");
  autoReplyEnabled = (en != "0" && en != "false");
  logger.logf("[HMSP] Auto-reply %s vía HTTP", autoReplyEnabled ? "ACTIVADO" : "DESACTIVADO");
  server.send(200, "text/plain", autoReplyEnabled ? "Auto-reply: ON" : "Auto-reply: OFF");
}

// ---------------------------------------------------------------------------
// OTA vía HTTP streaming: POST /api/firmware
//   - Header requerido: `X-Key` (igual a OTA_PASSWORD; nunca se revela en errores)
//   - Body: binario de aplicación `.ino.bin` (NO `.merged.bin`; verifica magic 0xE9)
//   - IMPORTANTE (WebServer 3.x): NO llamar `server.send()` dentro del callback
//     `raw` (RAW_START/RAW_WRITE/RAW_END), porque corrompe las cabeceras HTTP.
//     En su lugar se guarda el resultado y se responde en `handleFirmwareComplete`.
// ---------------------------------------------------------------------------
static bool   otaHttpReject       = false;
static bool   otaHttpShouldReboot = false;
static int    otaHttpStatus       = 500;
static String otaHttpMessage;
static size_t otaHttpTotal        = 0;

static void handleFirmwareUpdate() {
  HTTPRaw& raw = server.raw();

  if (raw.status == RAW_START) {
    otaHttpReject       = false;
    otaHttpShouldReboot = false;
    otaHttpStatus       = 500;
    otaHttpMessage      = "Error interno OTA";
    otaHttpTotal        = 0;

    String key = server.header("X-Key");
    if (key.length() == 0) key = server.arg("key"); // fallback query/form

    if (key != String(OTA_PASSWORD)) {
      otaHttpReject  = true;
      otaHttpStatus  = 401;
      otaHttpMessage = "No autorizado: clave incorrecta (envía header 'X-Key')";
      logger.logf("[OTA-HTTP] Rechazado: clave inválida");
      return;
    }

    otaInProgress = true;
    if (!Update.begin(UPDATE_SIZE_UNKNOWN, U_FLASH)) {
      otaHttpReject  = true;
      otaInProgress  = false;
      otaHttpStatus  = 500;
      otaHttpMessage = "Update.begin falló: " + String(Update.errorString());
      logger.logf("[OTA-HTTP] %s", otaHttpMessage.c_str());
      return;
    }
    logger.logf("[OTA-HTTP] Recibiendo firmware...");
    return;
  }

  if (raw.status == RAW_ABORTED) {
    if (!otaHttpReject) {
      Update.abort();
      logger.logf("[OTA-HTTP] Transferencia abortada tras %u bytes", (unsigned)otaHttpTotal);
    }
    otaHttpReject  = true;
    otaInProgress  = false;
    otaHttpStatus  = 499;
    otaHttpMessage = "Transferencia OTA abortada";
    return;
  }

  if (otaHttpReject) return; // ignorar chunks restantes tras error

  if (raw.status == RAW_WRITE) {
    if (raw.currentSize == 0) return;

    // Validar magic byte del binario de aplicación ESP32 (0xE9).
    // Evita flashear accidentalmente un .merged.bin (que empieza en 0xFF) o texto.
    if (otaHttpTotal == 0 && raw.buf[0] != 0xE9) {
      Update.abort();
      otaHttpReject  = true;
      otaInProgress  = false;
      otaHttpStatus  = 400;
      otaHttpMessage = "Binario inválido (magic != 0xE9). Sube el .ino.bin, NO el .merged.bin";
      logger.logf("[OTA-HTTP] Rechazado: primer byte=0x%02X (esperado 0xE9 de .ino.bin)",
                  raw.buf[0]);
      return;
    }

    if (Update.write(raw.buf, raw.currentSize) != raw.currentSize) {
      String err = Update.errorString();
      Update.abort();
      otaHttpReject  = true;
      otaInProgress  = false;
      otaHttpStatus  = 500;
      otaHttpMessage = "Error escribiendo flash: " + err;
      logger.logf("[OTA-HTTP] %s", otaHttpMessage.c_str());
      return;
    }
    otaHttpTotal += raw.currentSize;
    return;
  }

  if (raw.status == RAW_END) {
    if (otaHttpTotal == 0) {
      Update.abort();
      otaHttpReject  = true;
      otaInProgress  = false;
      otaHttpStatus  = 400;
      otaHttpMessage = "Body vacío. Envía el archivo .ino.bin en el cuerpo del POST";
      return;
    }

    if (!Update.end(true)) {
      String err = Update.errorString();
      Update.abort();
      otaHttpReject  = true;
      otaInProgress  = false;
      otaHttpStatus  = 500;
      otaHttpMessage = String("OTA HTTP falló tras ") + otaHttpTotal + " bytes: " + err;
      logger.logf("[OTA-HTTP] %s", otaHttpMessage.c_str());
      return;
    }

    otaHttpStatus       = 200;
    otaHttpMessage      = String("OK: ") + otaHttpTotal + " bytes escritos. Reiniciando...";
    otaHttpShouldReboot = true;
    logger.logf("[OTA-HTTP] %s", otaHttpMessage.c_str());
  }
}

static void handleFirmwareComplete() {
  server.sendHeader("Connection", "close");
  server.send(otaHttpStatus, "text/plain; charset=utf-8", otaHttpMessage);
  if (otaHttpShouldReboot) {
    delay(400);
    ESP.restart();
  }
}

// ---------------------------------------------------------------------------
// WiFi + mDNS + ArduinoOTA
// ---------------------------------------------------------------------------
static void startApFallback() {
  apFallbackActive = true;
  WiFi.mode(WIFI_AP);
  // Proteger el AP de respaldo con WPA2 (mínimo 8 caracteres)
  if (strlen(AP_FALLBACK_PASS) >= 8) {
    WiFi.softAP(AP_FALLBACK_SSID, AP_FALLBACK_PASS);
    logger.logf("[WiFi] Modo AP de respaldo WPA2 '%s' (IP %s)",
                AP_FALLBACK_SSID, WiFi.softAPIP().toString().c_str());
  } else {
    WiFi.softAP(AP_FALLBACK_SSID);
    logger.logf("[WiFi] WARN: AP_FALLBACK_PASS < 8 chars; AP '%s' abierto (IP %s)",
                AP_FALLBACK_SSID, WiFi.softAPIP().toString().c_str());
  }
}

static void setupNetwork() {
  WiFi.mode(WIFI_STA);
  WiFi.setAutoReconnect(true);
  WiFi.persistent(false);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  logger.logf("[WiFi] Conectando a '%s'...", WIFI_SSID);

  unsigned long t0 = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - t0 < 20000UL) {
    delay(250);
  }

  if (WiFi.status() == WL_CONNECTED) {
    apFallbackActive = false;
    logger.logf("[WiFi] OK. IP: %s (RSSI %d dBm)",
                WiFi.localIP().toString().c_str(), WiFi.RSSI());
  } else {
    logger.logf("[WiFi] STA sin conexión tras 20 s -> activando AP de respaldo");
    startApFallback();
  }

#if ENABLE_MDNS
  if (MDNS.begin(OTA_HOSTNAME)) {
    MDNS.addService("http", "tcp", 80);
    logger.logf("[mDNS] http://%s.local", OTA_HOSTNAME);
  }
#endif

#if ENABLE_ARDUINO_OTA
  ArduinoOTA.setPort(8266);
  ArduinoOTA.setHostname(OTA_HOSTNAME);
  ArduinoOTA.setPassword(OTA_PASSWORD);
  ArduinoOTA.onStart([]() {
    otaInProgress = true;
    logger.logf("[OTA-UDP] Iniciando (%s)",
                ArduinoOTA.getCommand() == U_FLASH ? "flash" : "filesystem");
  });
  ArduinoOTA.onEnd([]() {
    logger.logf("[OTA-UDP] Completado. Reiniciando...");
  });
  ArduinoOTA.onError([](ota_error_t e) {
    otaInProgress = false;
    logger.logf("[OTA-UDP] Error código %u", (unsigned)e);
  });
  ArduinoOTA.begin();
  logger.logf("[OTA] Listo en %s.local:8266 y HTTP POST /api/firmware", OTA_HOSTNAME);
#else
  logger.logf("[OTA] HTTP listo en POST /api/firmware (mDNS/UDP desactivados para ahorrar RAM)");
#endif
}

// ---------------------------------------------------------------------------
// Setup / Loop (Core 1)
// ---------------------------------------------------------------------------
void setup() {
  Serial.begin(115200);
  delay(400);

  logger.begin();
  btTxMutex  = xSemaphoreCreateMutex();
  stateMutex = xSemaphoreCreateMutex();

  logger.logf("=== ESP32 MIP Emulator v%s (Clarion IT Gen 5) ===", FW_VERSION);

  huMacValid = hmspParseMac(HU_BT_MAC, huMacAddr);
  if (!huMacValid) {
    logger.logf("[WARN] HU_BT_MAC '%s' no pudo parsearse", HU_BT_MAC);
  }

  setupNetwork();

  // Stack Bluetooth Classic (SSP + PIN 4 dígitos de config.h).
  // IMPORTANTE: disableBLE=true usa BT_MODE_CLASSIC_BT en vez de BT_MODE_BTDM,
  // liberando ~35-45 KB de DRAM críticos para coexistencia estable con WiFi/LwIP.
  SerialBT.enableSSP();
  SerialBT.onConfirmRequest(onBtConfirmRequest);
  SerialBT.onAuthComplete(onBtAuthComplete);
  SerialBT.register_callback(onBtSppEvent);
  SerialBT.setPin(HU_BT_PIN, (uint8_t)strlen(HU_BT_PIN));
  if (!SerialBT.begin("MIP", true, true)) {
    logger.logf("[BT] ERROR: no se pudo iniciar BluetoothSerial");
  } else {
    logger.logf("[BT] Stack activo ('MIP' SSP+PIN %s, destino %s)",
                HU_BT_PIN, HU_BT_MAC);
  }

  // Registrar header personalizado que WebServer debe capturar en peticiones raw
  const char* headerKeys[] = {"X-Key"};
  server.collectHeaders(headerKeys, 1);

  // Rutas HTTP
  server.on("/",                 HTTP_GET,  handleRoot);
  server.on("/api/status",       HTTP_GET,  handleStatusText);
  server.on("/api/status.json",  HTTP_GET,  handleStatusJson);
  server.on("/api/log",          HTTP_GET,  handleLog);
  server.on("/api/log/clear",    HTTP_POST, handleLogClear);
  server.on("/api/send",         HTTP_GET,  handleSend);
  server.on("/api/raw",          HTTP_GET,  handleRaw);
  server.on("/api/bt/pause",     HTTP_POST, handleBtPause);
  server.on("/api/bt/resume",    HTTP_POST, handleBtResume);
  server.on("/api/bt/reconnect", HTTP_POST, handleBtReconnect);
  server.on("/api/bt/scan",      HTTP_POST, handleBtScan);
  server.on("/api/bt/autoreply", HTTP_POST, handleBtAutoReply);
  server.on("/api/firmware",     HTTP_POST,
            handleFirmwareComplete,
            handleFirmwareUpdate);
  server.onNotFound([]() {
    server.send(404, "text/plain",
                "Rutas: /, /api/status, /api/status.json, /api/log[?since=N], "
                "POST /api/log/clear, /api/send?id=<hex>&hex=<bin>|payload=<txt>, "
                "/api/raw?hex=<hex>, POST /api/bt/{pause,resume,reconnect,autoreply}, "
                "POST /api/firmware (header X-Key)");
  });
  server.begin();
  logger.logf("[HTTP] Servidor listo en puerto 80 (Heap libre: %u B)",
              (unsigned)ESP.getFreeHeap());

  // Lanzar tarea Bluetooth en Core 1 (junto a loop()) para dejar Core 0
  // libre para los drivers WiFi/LwIP/BT y ahorrar stack (~3.5 KB).
  xTaskCreatePinnedToCore(
      btWorkerTask,
      "bt_worker",
      3584,
      nullptr,
      1,
      nullptr,
      1);        // Core 1
}

void loop() {
#if ENABLE_ARDUINO_OTA
  ArduinoOTA.handle();
#endif
  server.handleClient();

  // --- Supervisión de WiFi STA (reconexión si el router se reinició) ---
  static unsigned long lastWifiCheck = 0;
  static bool wifiWasUp = true;
  if (!apFallbackActive && (millis() - lastWifiCheck >= 15000UL)) {
    lastWifiCheck = millis();
    bool up = (WiFi.status() == WL_CONNECTED);
    if (!up && wifiWasUp) {
      wifiWasUp = false;
      logger.logf("[WiFi] Señal perdida; reintentando reconexión a '%s'...", WIFI_SSID);
      WiFi.reconnect();
    } else if (up && !wifiWasUp) {
      wifiWasUp = true;
      logger.logf("[WiFi] Reconectado. IP: %s (RSSI %d dBm)",
                  WiFi.localIP().toString().c_str(), WiFi.RSSI());
    } else if (!up) {
      WiFi.reconnect();
    }
  }

  // --- Comandos de consola USB serie (respaldo) ---
  static String usbCmd;
  while (Serial.available()) {
    char c = (char)Serial.read();
    if (c == '\n' || c == '\r') {
      if (usbCmd.length() > 0) {
        String resp = handleUsbCommand(usbCmd);
        logger.logf("[USB] %s -> %s", usbCmd.c_str(), resp.c_str());
        usbCmd = "";
      }
    } else if (usbCmd.length() < 512) {
      usbCmd += c;
    }
  }

  delay(2);
}
