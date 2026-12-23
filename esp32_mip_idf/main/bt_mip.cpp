/*
 * bt_mip.cpp — Implementación ESP-IDF 5.3.1 del emulador Smartphone + MIP 128-bit
 */
#include "bt_mip.h"
#include "config.h"
#include "ring_log.h"
#include "slip_netif.h"

#include <stdio.h>
#include <string.h>
#include "freertos/FreeRTOS.h"
#include "freertos/semphr.h"
#include "esp_bt.h"
#include "esp_bt_main.h"
#include "esp_bt_device.h"
#include "esp_coexist.h"
#include "esp_gap_bt_api.h"
#include "esp_spp_api.h"
#include "esp_sdp_api.h"
#include "esp_a2dp_api.h"
#include "esp_hf_ag_api.h"

// ---------------------------------------------------------------------------
// UUID propietario de 128 bits del servicio Airbiquity MIP:
//   3d92d640-ad7f-11e0-b780-0002a5d5c51b
// Verificado en com.airbiquity.e.a.a.a (BtConManager.AcceptThread).
// En ESP-IDF Bluedroid SDP (ESP_SDP_TYPE_RAW), uuid128 se pasa en orden
// big-endian (MSB primero).
// ---------------------------------------------------------------------------
static const uint8_t MIP_UUID_128_BE[ESP_UUID_LEN_128] = {
  0x3d, 0x92, 0xd6, 0x40, 0xad, 0x7f, 0x11, 0xe0,
  0xb7, 0x80, 0x00, 0x02, 0xa5, 0xd5, 0xc5, 0x1b
};

static char s_mipServiceName[] = "MIP";

// Estado interno protegido por mutex
static SemaphoreHandle_t s_stateMutex    = nullptr;
static SemaphoreHandle_t s_txMutex       = nullptr;
static HmspParser        s_parser;

static uint8_t           s_huMac[6]      = {0};
static bool              s_huMacValid    = false;

static volatile uint32_t s_sppHandle     = 0;
static volatile uint8_t  s_mipScn        = 0;
static volatile bool     s_sdpReady      = false;
static volatile bool     s_sdpRegistered = false;
static volatile int      s_mipSdpHandle  = -1;

static volatile bool     s_a2dpConnected = false;
static volatile bool     s_hfpConnected  = false;
static volatile bool     s_scanning      = false;
static volatile bool     s_autoReply     = HMSP_AUTO_REPLY_DEFAULT;
static volatile bool     s_slipMode      = false; // true cuando la HU envía SLIP (0xC0) como Clarion IT Gen 5
static volatile bool     s_sppCongested  = false; // true cuando la cola RFCOMM reporta congestión

static uint16_t          s_nextTranId    = 1;
static HmspHuInfo        s_lastHuInfo    = {false, "", "", 0, false};

// ---------------------------------------------------------------------------
// Utilidades
// ---------------------------------------------------------------------------
static void formatMac(const esp_bd_addr_t bda, char out[18]) {
  snprintf(out, 18, "%02X:%02X:%02X:%02X:%02X:%02X",
           bda[0], bda[1], bda[2], bda[3], bda[4], bda[5]);
}

static void logHexLine(const char* label, const uint8_t* data, size_t len) {
  char line[196];
  int pos = snprintf(line, sizeof(line), "%s (%u B): ", label, (unsigned)len);
  size_t limit = (len < 44) ? len : 44;
  for (size_t i = 0; i < limit && pos < (int)sizeof(line) - 6; i++) {
    pos += snprintf(line + pos, sizeof(line) - pos, "%02X ", data[i]);
  }
  if (len > limit && pos < (int)sizeof(line) - 16) {
    snprintf(line + pos, sizeof(line) - pos, "... (+%u)", (unsigned)(len - limit));
  }
  ringLogf("%s", line);
}

static uint16_t allocTranId() {
  uint16_t id = 1;
  if (s_stateMutex && xSemaphoreTake(s_stateMutex, pdMS_TO_TICKS(50)) == pdTRUE) {
    id = s_nextTranId++;
    if (s_nextTranId == 0 || s_nextTranId > 0x7FFF) s_nextTranId = 1;
    xSemaphoreGive(s_stateMutex);
  }
  return id;
}

// ---------------------------------------------------------------------------
// Registro del servicio SDP custom "MIP" (UUID 128-bit) sobre el canal RFCOMM
// Se ejecuta una vez que tanto `esp_sdp_init()` como `esp_spp_start_srv()`
// hayan completado y conozcamos el canal RFCOMM real (`s_mipScn`).
// ---------------------------------------------------------------------------
static void tryRegisterMipSdpRecord() {
  if (s_sdpRegistered || !s_sdpReady || s_mipScn == 0) return;
  s_sdpRegistered = true;

  esp_bluetooth_sdp_record_t rec;
  memset(&rec, 0, sizeof(rec));
  rec.hdr.type                  = ESP_SDP_TYPE_RAW;
  rec.hdr.uuid.len              = ESP_UUID_LEN_128;
  memcpy(rec.hdr.uuid.uuid.uuid128, MIP_UUID_128_BE, ESP_UUID_LEN_128);
  // ESP-IDF esp_sdp_api.c:89 exige incluir el terminador '\0' (strlen + 1)
  rec.hdr.service_name_length   = (uint32_t)strlen(s_mipServiceName) + 1;
  rec.hdr.service_name          = s_mipServiceName;
  rec.hdr.rfcomm_channel_number = (int32_t)s_mipScn;
  rec.hdr.l2cap_psm             = -1;
  rec.hdr.profile_version       = 0x0102;

  esp_err_t err = esp_sdp_create_record(&rec);
  ringLogf("[BT-SDP] Registrando servicio 'MIP' UUID=3d92d640-...-0002a5d5c51b en RFCOMM ch=%u -> %s",
           (unsigned)s_mipScn, esp_err_to_name(err));
}

// ---------------------------------------------------------------------------
// Callbacks HMSP (invocados cuando llegan bytes por SPP RFCOMM "MIP")
// ---------------------------------------------------------------------------
static void onHmspFrame(const HmspFrame& f, void*) {
  ringLogf(">>> RX 0x%04X (%s) ver=0x%04X len=%u seg=%u/%u tranId=0x%04X CRC=%s",
           f.msgId, hmspMsgName(f.msgId), f.protoVer, (unsigned)f.payloadLen,
           f.segIndex, f.segTotal, f.tranId, f.crcOk ? "OK" : "MISMATCH");

  if (f.payload && f.payloadLen > 0) {
    logHexLine("    HEX", f.payload, f.payloadLen);

    bool printable = true;
    for (uint32_t i = 0; i < f.payloadLen; i++) {
      uint8_t c = f.payload[i];
      if ((c < 0x20 || c > 0x7E) && c != '\n' && c != '\r' && c != '\t') {
        printable = false;
        break;
      }
    }
    if (printable) {
      size_t show = (f.payloadLen < 160) ? f.payloadLen : 160;
      ringLogf("    TXT: %.*s%s", (int)show, (const char*)f.payload,
               (f.payloadLen > show) ? "..." : "");
    }
  }

  // Decodificar 0x0014 HEAD_UNIT_INFORMATION_INDICATION (20 B binarios)
  if (f.msgId == 0x0014 && f.payload && f.payloadLen >= 20) {
    HmspHuInfo info;
    if (hmspDecodeHuInfo(f.payload, f.payloadLen, info)) {
      if (s_stateMutex && xSemaphoreTake(s_stateMutex, pdMS_TO_TICKS(50)) == pdTRUE) {
        s_lastHuInfo = info;
        xSemaphoreGive(s_stateMutex);
      }
      ringLogf("    HU_INFO: tipo='%s' serial='%s' templates=0x%04X meter=%u",
               info.huType, info.huSerial, info.templateMask,
               info.meterAvailable ? 1 : 0);
    }
  }

  // Auto-respuesta de handshakes de transporte (0x8001-0x8003) y sesión (0x0001, 0x0012)
  if (s_autoReply) {
    HmspAutoReply reply;
    if (hmspGetAutoReply(f, reply)) {
      ringLogf("    [AUTO-REPLY] -> 0x%04X (%s) tranId=0x%04X (%u B)",
               reply.msgId, hmspMsgName(reply.msgId),
               reply.tranId, (unsigned)reply.payloadLen);
      btMipSendHmsp(reply.msgId, reply.payload, reply.payloadLen, reply.tranId);
    }
  }
}

static void onHmspNoise(uint8_t b, void*) {
  static uint32_t noiseCnt = 0;
  noiseCnt++;
  if (noiseCnt <= 8 || (noiseCnt % 32 == 0)) {
    ringLogf("[RAW] Byte fuera de frame HMSP: 0x%02X (acum=%lu)",
             b, (unsigned long)noiseCnt);
  }
}

static void onHmspOversize(uint32_t badLen, void*) {
  ringLogf("[WARN] Frame HMSP descartado: payloadLen=%lu > max=%u",
           (unsigned long)badLen, (unsigned)HMSP_MAX_PAYLOAD);
}

// ---------------------------------------------------------------------------
// Callback GAP: discovery, nombres, RSSI, emparejamiento SSP/PIN, UUIDs remotos
// ---------------------------------------------------------------------------
static void btGapCallback(esp_bt_gap_cb_event_t event, esp_bt_gap_cb_param_t* param) {
  char mac[18];

  switch (event) {
    case ESP_BT_GAP_DISC_RES_EVT: {
      formatMac(param->disc_res.bda, mac);
      char name[64] = "";
      int  rssi = 0;
      uint32_t cod = 0;
      for (int i = 0; i < param->disc_res.num_prop; i++) {
        esp_bt_gap_dev_prop_t* p = &param->disc_res.prop[i];
        if (p->type == ESP_BT_GAP_DEV_PROP_BDNAME && p->val && p->len > 0) {
          size_t n = (p->len < (int)sizeof(name) - 1) ? (size_t)p->len : sizeof(name) - 1;
          memcpy(name, p->val, n);
          name[n] = '\0';
        } else if (p->type == ESP_BT_GAP_DEV_PROP_EIR && p->val && name[0] == '\0') {
          uint8_t len = 0;
          uint8_t* rname = esp_bt_gap_resolve_eir_data((uint8_t*)p->val,
                                                       ESP_BT_EIR_TYPE_CMPL_LOCAL_NAME, &len);
          if (!rname) {
            rname = esp_bt_gap_resolve_eir_data((uint8_t*)p->val,
                                                ESP_BT_EIR_TYPE_SHORT_LOCAL_NAME, &len);
          }
          if (rname && len > 0) {
            size_t n = (len < sizeof(name) - 1) ? len : sizeof(name) - 1;
            memcpy(name, rname, n);
            name[n] = '\0';
          }
        } else if (p->type == ESP_BT_GAP_DEV_PROP_RSSI && p->val) {
          rssi = *(int8_t*)p->val;
        } else if (p->type == ESP_BT_GAP_DEV_PROP_COD && p->val) {
          cod = *(uint32_t*)p->val;
        }
      }
      ringLogf("[BT-SCAN] '%s' MAC=%s RSSI=%d COD=0x%06lX",
               name[0] ? name : "(sin nombre)", mac, rssi, (unsigned long)cod);
      break;
    }

    case ESP_BT_GAP_DISC_STATE_CHANGED_EVT:
      if (param->disc_st_chg.state == ESP_BT_GAP_DISCOVERY_STOPPED) {
        s_scanning = false;
        ringLogf("[BT-SCAN] Escaneo finalizado");
        // Al terminar el inquiry, consultamos la lista completa de UUIDs de la HU
        if (s_huMacValid) {
          ringLogf("[BT-GAP] Consultando servicios UUID remotos de HU %s...", HU_BT_MAC);
          esp_bt_gap_get_remote_services(s_huMac);
        }
      } else {
        s_scanning = true;
      }
      break;

    case ESP_BT_GAP_RMT_SRVCS_EVT: {
      formatMac(param->rmt_srvcs.bda, mac);
      ringLogf("[BT-GAP] Servicios remotos de %s: status=%d count=%d",
               mac, param->rmt_srvcs.stat, param->rmt_srvcs.num_uuids);
      for (int i = 0; i < param->rmt_srvcs.num_uuids; i++) {
        const esp_bt_uuid_t& u = param->rmt_srvcs.uuid_list[i];
        if (u.len == ESP_UUID_LEN_16) {
          ringLogf("[BT-GAP]   UUID16: 0x%04X", u.uuid.uuid16);
        } else if (u.len == ESP_UUID_LEN_32) {
          ringLogf("[BT-GAP]   UUID32: 0x%08lX", (unsigned long)u.uuid.uuid32);
        } else if (u.len == ESP_UUID_LEN_128) {
          const uint8_t* b = u.uuid.uuid128;
          ringLogf("[BT-GAP]   UUID128: %02x%02x%02x%02x-%02x%02x-%02x%02x-%02x%02x-%02x%02x%02x%02x%02x%02x",
                   b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7],
                   b[8], b[9], b[10], b[11], b[12], b[13], b[14], b[15]);
        }
      }
      break;
    }

    case ESP_BT_GAP_CFM_REQ_EVT:
      formatMac(param->cfm_req.bda, mac);
      ringLogf("[BT-SSP] Confirmación numérica con %s código=%06lu -> ACEPTADO",
               mac, (unsigned long)param->cfm_req.num_val);
      esp_bt_gap_ssp_confirm_reply(param->cfm_req.bda, true);
      break;

    case ESP_BT_GAP_PIN_REQ_EVT: {
      formatMac(param->pin_req.bda, mac);
      esp_bt_pin_code_t pin;
      memset(pin, 0, sizeof(pin));
      size_t pinLen = strlen(HU_BT_PIN);
      if (pinLen > sizeof(pin)) pinLen = sizeof(pin);
      memcpy(pin, HU_BT_PIN, pinLen);
      ringLogf("[BT-PIN] Solicitud PIN legacy de %s -> enviando '%s'", mac, HU_BT_PIN);
      esp_bt_gap_pin_reply(param->pin_req.bda, true, (uint8_t)pinLen, pin);
      break;
    }

    case ESP_BT_GAP_AUTH_CMPL_EVT:
      formatMac(param->auth_cmpl.bda, mac);
      if (param->auth_cmpl.stat == ESP_BT_STATUS_SUCCESS) {
        ringLogf("[BT-AUTH] Emparejamiento EXITOSO con '%s' (%s)",
                 param->auth_cmpl.device_name, mac);
      } else {
        ringLogf("[BT-AUTH] Emparejamiento FALLIDO con %s (status=%d)",
                 mac, param->auth_cmpl.stat);
      }
      break;

    case ESP_BT_GAP_ACL_CONN_CMPL_STAT_EVT:
      formatMac(param->acl_conn_cmpl_stat.bda, mac);
      ringLogf("[BT-ACL] Conexión ACL con %s (status=%d)",
               mac, param->acl_conn_cmpl_stat.stat);
      break;

    case ESP_BT_GAP_ACL_DISCONN_CMPL_STAT_EVT:
      formatMac(param->acl_disconn_cmpl_stat.bda, mac);
      ringLogf("[BT-ACL] Desconexión ACL de %s (reason=0x%02X)",
               mac, param->acl_disconn_cmpl_stat.reason);
      break;

    case ESP_BT_GAP_MODE_CHG_EVT:
      formatMac(param->mode_chg.bda, mac);
      ringLogf("[BT-GAP] Modo enlace %s: mode=%u",
               mac, (unsigned)param->mode_chg.mode);
      break;

    default:
      break;
  }
}

// ---------------------------------------------------------------------------
// Callback SDP Common: registra nuestro UUID MIP de 128 bits
// ---------------------------------------------------------------------------
static void btSdpCallback(esp_sdp_cb_event_t event, esp_sdp_cb_param_t* param) {
  switch (event) {
    case ESP_SDP_INIT_EVT:
      ringLogf("[BT-SDP] SDP inicializado (status=%d)", param->init.status);
      if (param->init.status == ESP_SDP_SUCCESS) {
        s_sdpReady = true;
        tryRegisterMipSdpRecord();
      }
      break;

    case ESP_SDP_CREATE_RECORD_COMP_EVT:
      if (param->create_record.status == ESP_SDP_SUCCESS) {
        s_mipSdpHandle = param->create_record.record_handle;
        ringLogf("[BT-SDP] Registro 'MIP' 128-bit ACTIVO (handle=%d, RFCOMM ch=%u)",
                 s_mipSdpHandle, (unsigned)s_mipScn);
      } else {
        ringLogf("[BT-SDP] ERROR creando registro 'MIP' (status=%d)",
                 param->create_record.status);
      }
      break;

    default:
      break;
  }
}

// ---------------------------------------------------------------------------
// Callback SPP: servidor RFCOMM "MIP" + recepción de frames HMSP
// ---------------------------------------------------------------------------
static void btSppCallback(esp_spp_cb_event_t event, esp_spp_cb_param_t* param) {
  char mac[18];

  switch (event) {
    case ESP_SPP_INIT_EVT:
      ringLogf("[BT-SPP] SPP inicializado (status=%d) -> arrancando servidor 'MIP'",
               param->init.status);
      if (param->init.status == ESP_SPP_SUCCESS) {
        // Servidor RFCOMM autenticado (como listenUsingRfcommWithServiceRecord en Android)
        esp_spp_start_srv(ESP_SPP_SEC_AUTHENTICATE, ESP_SPP_ROLE_SLAVE, 0, s_mipServiceName);
      }
      break;

    case ESP_SPP_START_EVT:
      if (param->start.status == ESP_SPP_SUCCESS) {
        s_mipScn = param->start.scn;
        ringLogf("[BT-SPP] Servidor RFCOMM 'MIP' escuchando en canal=%u",
                 (unsigned)s_mipScn);
        tryRegisterMipSdpRecord();
      } else {
        ringLogf("[BT-SPP] ERROR arrancando servidor 'MIP' (status=%d)",
                 param->start.status);
      }
      break;

    case ESP_SPP_SRV_OPEN_EVT:
      formatMac(param->srv_open.rem_bda, mac);
      if (param->srv_open.status == ESP_SPP_SUCCESS) {
        s_sppHandle = param->srv_open.handle;
        s_sppCongested = false;
        s_parser.reset();
        s_slipMode = false;
        slipNetifResetRx();
        ringLogf("[BT-MIP] *** HU CONECTADA AL SERVIDOR 'MIP' *** peer=%s handle=%lu",
                 mac, (unsigned long)s_sppHandle);
      } else {
        ringLogf("[BT-MIP] Falló conexión entrante de %s (status=%d)",
                 mac, param->srv_open.status);
      }
      break;

    case ESP_SPP_OPEN_EVT:
      if (param->open.status == ESP_SPP_SUCCESS) {
        s_sppHandle = param->open.handle;
        s_parser.reset();
        ringLogf("[BT-MIP] Conexión RFCOMM saliente abierta (handle=%lu)",
                 (unsigned long)s_sppHandle);
      } else {
        ringLogf("[BT-MIP] Falló conexión RFCOMM saliente (status=%d)",
                 param->open.status);
      }
      break;

    case ESP_SPP_DISCOVERY_COMP_EVT:
      ringLogf("[BT-SPP] Discovery SPP: status=%d canales=%u",
               param->disc_comp.status, param->disc_comp.scn_num);
      if (param->disc_comp.status == ESP_SPP_SUCCESS && param->disc_comp.scn_num > 0) {
        uint8_t ch = param->disc_comp.scn[0];
        ringLogf("[BT-SPP] Conectando a canal descubierto %u...", (unsigned)ch);
        esp_spp_connect(ESP_SPP_SEC_NONE, ESP_SPP_ROLE_MASTER, ch, s_huMac);
      }
      break;

    case ESP_SPP_DATA_IND_EVT:
      // DetectorLayer (igual que com.airbiquity.b.b.a.a):
      // si la HU envía 0xC0 (SLIP RFC 1055), enrutamos directo a la interfaz LwIP sl0 (192.168.0.3).
      if (!s_slipMode && param->data_ind.len > 0 && param->data_ind.data[0] == 0xC0) {
        s_slipMode = true;
        ringLogf("[BT-MIP] Protocolo SLIP+TCP/IP detectado (Clarion IT Gen 5) -> LwIP sl0");
      }
      if (s_slipMode) {
        slipNetifFeedBytes(param->data_ind.data, param->data_ind.len);
      } else {
        for (uint16_t i = 0; i < param->data_ind.len; i++) {
          s_parser.feedByte(param->data_ind.data[i], onHmspFrame, nullptr,
                            onHmspNoise, onHmspOversize);
        }
      }
      break;

    case ESP_SPP_CLOSE_EVT:
      ringLogf("[BT-MIP] Vínculo RFCOMM 'MIP' cerrado (handle=%lu status=%d)",
               (unsigned long)param->close.handle, param->close.status);
      if (s_sppHandle == param->close.handle) {
        s_sppHandle    = 0;
        s_sppCongested = false;
        s_slipMode     = false;
        s_parser.reset();
        slipNetifResetRx();
      }
      break;

    case ESP_SPP_CONG_EVT:
      s_sppCongested = param->cong.cong;
      break;

    case ESP_SPP_WRITE_EVT:
      s_sppCongested = param->write.cong;
      break;

    default:
      break;
  }
}

// ---------------------------------------------------------------------------
// Callbacks A2DP Source (emula audio Bluetooth de un smartphone)
// ---------------------------------------------------------------------------
static int32_t btA2dpDataCallback(uint8_t* data, int32_t len) {
  if (!data || len <= 0) return 0;
  // Audio silencioso PCM 16-bit estéreo mientras la HU mantiene el perfil de música
  memset(data, 0, (size_t)len);
  return len;
}

static void btA2dpCallback(esp_a2d_cb_event_t event, esp_a2d_cb_param_t* param) {
  char mac[18];
  switch (event) {
    case ESP_A2D_CONNECTION_STATE_EVT:
      formatMac(param->conn_stat.remote_bda, mac);
      s_a2dpConnected = (param->conn_stat.state == ESP_A2D_CONNECTION_STATE_CONNECTED);
      ringLogf("[BT-A2DP] Estado audio con %s: %d (connected=%d)",
               mac, (int)param->conn_stat.state, s_a2dpConnected ? 1 : 0);
      break;
    case ESP_A2D_AUDIO_STATE_EVT:
      ringLogf("[BT-A2DP] Stream audio estado=%d", (int)param->audio_stat.state);
      break;
    default:
      break;
  }
}

// ---------------------------------------------------------------------------
// Callback HFP AG (emula teléfono manos libres completo para pasar SLC)
// Responde AT+CIND?, AT+COPS?, AT+CLCC, AT+CNUM y comandos AT desconocidos
// para que la HU complete SLC_CONNECTED (barras de señal + batería en pantalla).
// ---------------------------------------------------------------------------
static void btHfpAgCallback(esp_hf_cb_event_t event, esp_hf_cb_param_t* param) {
  char mac[18];
  switch (event) {
    case ESP_HF_CONNECTION_STATE_EVT:
      formatMac(param->conn_stat.remote_bda, mac);
      s_hfpConnected = (param->conn_stat.state == ESP_HF_CONNECTION_STATE_CONNECTED ||
                        param->conn_stat.state == ESP_HF_CONNECTION_STATE_SLC_CONNECTED);
      ringLogf("[BT-HFP] Estado manos libres con %s: %d (connected=%d)",
               mac, (int)param->conn_stat.state, s_hfpConnected ? 1 : 0);
      break;

    case ESP_HF_CIND_RESPONSE_EVT:
      ringLogf("[BT-HFP] AT+CIND? -> señal=4, red=OK, batería=5");
      esp_hf_ag_cind_response(param->cind_rep.remote_addr,
                              ESP_HF_CALL_STATUS_NO_CALLS,
                              ESP_HF_CALL_SETUP_STATUS_IDLE,
                              ESP_HF_NETWORK_STATE_AVAILABLE,
                              4,
                              ESP_HF_ROAMING_STATUS_INACTIVE,
                              5,
                              ESP_HF_CALL_HELD_STATUS_NONE);
      break;

    case ESP_HF_COPS_RESPONSE_EVT: {
      static char opName[] = "MIP-NET";
      ringLogf("[BT-HFP] AT+COPS? -> '%s'", opName);
      esp_hf_ag_cops_response(param->cops_rep.remote_addr, opName);
      break;
    }

    case ESP_HF_CLCC_RESPONSE_EVT: {
      // index = 0 indica "sin llamadas activas, OK"
      static char emptyNum[] = "";
      ringLogf("[BT-HFP] AT+CLCC -> OK (sin llamadas)");
      esp_hf_ag_clcc_response(param->clcc_rep.remote_addr, 0,
                              ESP_HF_CURRENT_CALL_DIRECTION_OUTGOING,
                              ESP_HF_CURRENT_CALL_STATUS_ACTIVE,
                              ESP_HF_CURRENT_CALL_MODE_VOICE,
                              ESP_HF_CURRENT_CALL_MPTY_TYPE_SINGLE,
                              emptyNum, ESP_HF_CALL_ADDR_TYPE_UNKNOWN);
      break;
    }

    case ESP_HF_CNUM_RESPONSE_EVT: {
      static char subNum[] = "5550100";
      ringLogf("[BT-HFP] AT+CNUM -> '%s'", subNum);
      esp_hf_ag_cnum_response(param->cnum_rep.remote_addr, subNum, 129,
                              ESP_HF_SUBSCRIBER_SERVICE_TYPE_VOICE);
      break;
    }

    case ESP_HF_UNAT_RESPONSE_EVT:
      ringLogf("[BT-HFP] AT custom de HU: '%s' -> OK",
               param->unat_rep.unat ? param->unat_rep.unat : "");
      esp_hf_ag_unknown_at_send(param->unat_rep.remote_addr, nullptr);
      break;

    default:
      ringLogf("[BT-HFP] Evento=%d", (int)event);
      break;
  }
}

// ---------------------------------------------------------------------------
// API pública
// ---------------------------------------------------------------------------
bool btMipInit() {
  if (!s_stateMutex) s_stateMutex = xSemaphoreCreateMutex();
  if (!s_txMutex)    s_txMutex    = xSemaphoreCreateMutex();

  s_huMacValid = hmspParseMac(HU_BT_MAC, s_huMac);
  if (!s_huMacValid) {
    ringLogf("[BT] WARN: HU_BT_MAC '%s' inválida", HU_BT_MAC);
  }

  // Liberar memoria BLE (solo usamos Bluetooth Classic BR/EDR)
  esp_bt_controller_mem_release(ESP_BT_MODE_BLE);

  esp_bt_controller_config_t btCfg = BT_CONTROLLER_INIT_CONFIG_DEFAULT();
  esp_err_t err = esp_bt_controller_init(&btCfg);
  if (err != ESP_OK) {
    ringLogf("[BT] esp_bt_controller_init falló: %s", esp_err_to_name(err));
    return false;
  }
  err = esp_bt_controller_enable(ESP_BT_MODE_CLASSIC_BT);
  if (err != ESP_OK) {
    ringLogf("[BT] esp_bt_controller_enable falló: %s", esp_err_to_name(err));
    return false;
  }

  // Máxima potencia TX BT Classic (+9 dBm) y prioridad BT en coexistencia WiFi+BT
  // para evitar Supervision Timeouts (HCI 0x08) en la cabina del vehículo.
  esp_bredr_tx_power_set(ESP_PWR_LVL_P9, ESP_PWR_LVL_P9);
  esp_coex_preference_set(ESP_COEX_PREFER_BT);

  esp_bluedroid_config_t bdCfg = BT_BLUEDROID_INIT_CONFIG_DEFAULT();
  err = esp_bluedroid_init_with_cfg(&bdCfg);
  if (err != ESP_OK) {
    ringLogf("[BT] esp_bluedroid_init falló: %s", esp_err_to_name(err));
    return false;
  }
  err = esp_bluedroid_enable();
  if (err != ESP_OK) {
    ringLogf("[BT] esp_bluedroid_enable falló: %s", esp_err_to_name(err));
    return false;
  }

  // 1) GAP: nombre, CoD Smartphone (0x5A020C), SSP + PIN legacy "0000"
  esp_bt_gap_register_callback(btGapCallback);
  esp_bt_gap_set_device_name(BT_DEVICE_NAME);

  esp_bt_cod_t cod;
  memset(&cod, 0, sizeof(cod));
  cod.major   = ESP_BT_COD_MAJOR_DEV_PHONE; // 0x02 Phone
  cod.minor   = 0x03;                       // Smartphone
  cod.service = ESP_BT_COD_SRVC_AUDIO | ESP_BT_COD_SRVC_TELEPHONY | ESP_BT_COD_SRVC_RENDERING;
  esp_bt_gap_set_cod(cod, ESP_BT_SET_COD_ALL);

  // SSP con DisplayYesNo (como un teléfono real; auto-confirma en btGapCallback)
  esp_bt_sp_param_t paramType = ESP_BT_SP_IOCAP_MODE;
  esp_bt_io_cap_t   ioCap     = ESP_BT_IO_CAP_IO;
  esp_bt_gap_set_security_param(paramType, &ioCap, sizeof(uint8_t));

  // PIN fijo legacy "0000" para unidades BT 2.0/2.1 que pidan PIN
  esp_bt_pin_code_t pinCode;
  memset(pinCode, 0, sizeof(pinCode));
  size_t pinLen = strlen(HU_BT_PIN);
  if (pinLen > sizeof(pinCode)) pinLen = sizeof(pinCode);
  memcpy(pinCode, HU_BT_PIN, pinLen);
  esp_bt_gap_set_pin(ESP_BT_PIN_TYPE_FIXED, (uint8_t)pinLen, pinCode);

  // 2) Perfiles de teléfono/audio: A2DP Source + HFP Audio Gateway
  esp_a2d_register_callback(btA2dpCallback);
  esp_a2d_source_register_data_callback(btA2dpDataCallback);
  esp_err_t eA2d = esp_a2d_source_init();

  esp_hf_ag_register_callback(btHfpAgCallback);
  esp_err_t eHfp = esp_hf_ag_init();

  // 3) SDP custom (UUID MIP 128-bit) + servidor SPP RFCOMM "MIP"
  esp_sdp_register_callback(btSdpCallback);
  esp_err_t eSdp = esp_sdp_init();

  esp_spp_register_callback(btSppCallback);
  esp_spp_cfg_t sppCfg = {};
  sppCfg.mode              = ESP_SPP_MODE_CB;
  sppCfg.enable_l2cap_ertm = false; // Android 2.3.7 / Clarion IT Gen 5 no usa ERTM en RFCOMM
  sppCfg.tx_buffer_size    = 0;
  esp_err_t eSpp = esp_spp_enhanced_init(&sppCfg);

  ringLogf("[BT] Perfiles init: A2DP=%s HFP=%s SDP=%s SPP=%s",
           esp_err_to_name(eA2d), esp_err_to_name(eHfp),
           esp_err_to_name(eSdp), esp_err_to_name(eSpp));

  // Visible y conectable para que la HU (o un teléfono) pueda emparejar
  esp_bt_gap_set_scan_mode(ESP_BT_CONNECTABLE, ESP_BT_GENERAL_DISCOVERABLE);

  const uint8_t* ownMac = esp_bt_dev_get_address();
  if (ownMac) {
    char m[18];
    formatMac(ownMac, m);
    ringLogf("[BT] Smartphone '%s' (%s) CoD=Smartphone + A2DP + HFP + MIP 128-bit listo",
             BT_DEVICE_NAME, m);
  }
  return true;
}

bool btMipStartScan() {
  if (s_scanning) {
    ringLogf("[BT-SCAN] Ya hay un escaneo en curso");
    return false;
  }
  ringLogf("[BT-SCAN] Iniciando discovery BT Classic (~7.6 s)...");
  esp_err_t err = esp_bt_gap_start_discovery(ESP_BT_INQ_MODE_GENERAL_INQUIRY, 6, 0);
  if (err != ESP_OK) {
    ringLogf("[BT-SCAN] Error: %s", esp_err_to_name(err));
    return false;
  }
  return true;
}

bool btMipPairAsPhone() {
  if (!s_huMacValid) {
    ringLogf("[BT-PAIR] HU_BT_MAC inválida en config.h");
    return false;
  }
  ringLogf("[BT-PAIR] Iniciando emparejamiento como Smartphone hacia HU %s (HFP + A2DP)...",
           HU_BT_MAC);
  // Conectar HFP AG y A2DP Source hacia la HU: dispara el emparejamiento GAP/SSP
  // exacto de un teléfono al conectarse por primera vez al audio del auto.
  esp_err_t e1 = esp_hf_ag_slc_connect(s_huMac);
  esp_err_t e2 = esp_a2d_source_connect(s_huMac);
  ringLogf("[BT-PAIR] HFP connect=%s | A2DP connect=%s",
           esp_err_to_name(e1), esp_err_to_name(e2));
  return (e1 == ESP_OK || e2 == ESP_OK);
}

bool btMipConnectRfcomm(uint8_t channel) {
  if (!s_huMacValid) {
    ringLogf("[BT-SPP] HU_BT_MAC inválida en config.h");
    return false;
  }
  if (channel == 0) {
    ringLogf("[BT-SPP] Discovery SPP hacia HU %s...", HU_BT_MAC);
    return esp_spp_start_discovery(s_huMac) == ESP_OK;
  }
  ringLogf("[BT-SPP] Conectando RFCOMM directo a HU %s canal=%u...",
           HU_BT_MAC, (unsigned)channel);
  return esp_spp_connect(ESP_SPP_SEC_NONE, ESP_SPP_ROLE_MASTER, channel, s_huMac) == ESP_OK;
}

void btMipDisconnectAll() {
  if (s_sppHandle) esp_spp_disconnect(s_sppHandle);
  if (s_huMacValid) {
    if (s_a2dpConnected) esp_a2d_source_disconnect(s_huMac);
    if (s_hfpConnected)  esp_hf_ag_slc_disconnect(s_huMac);
  }
  ringLogf("[BT] Solicitud de desconexión enviada");
}

void btMipSetAutoReply(bool enabled) {
  s_autoReply = enabled;
  ringLogf("[HMSP] Auto-reply %s", enabled ? "ACTIVADO" : "DESACTIVADO");
}

bool btMipSendHmsp(uint16_t msgId, const uint8_t* payload, size_t len, uint16_t tranId) {
  uint32_t handle = s_sppHandle;
  if (handle == 0) {
    ringLogf("[TX] Sin vínculo MIP activo. Frame 0x%04X (%s) NO enviado.",
             msgId, hmspMsgName(msgId));
    return false;
  }
  if (len > HMSP_MAX_PAYLOAD) {
    ringLogf("[TX] Payload demasiado largo (%u > %u)",
             (unsigned)len, (unsigned)HMSP_MAX_PAYLOAD);
    return false;
  }

  if (tranId == 0) tranId = allocTranId();
  uint16_t segTotal = (len == 0)
                          ? 1
                          : (uint16_t)((len + HMSP_SEGMENT_MTU - 1) / HMSP_SEGMENT_MTU);

  if (s_txMutex && xSemaphoreTake(s_txMutex, pdMS_TO_TICKS(500)) != pdTRUE) {
    ringLogf("[TX] Timeout mutex BT para 0x%04X", msgId);
    return false;
  }

  // Buffer estático de 1 segmento máximo (18 + 964 + 2 = 984 B) para esp_spp_write atómico
  static uint8_t wireBuf[HMSP_HEADER_SIZE + HMSP_SEGMENT_MTU + HMSP_CRC_SIZE];
  size_t offset = 0;
  size_t totalWire = 0;
  bool allOk = true;

  for (uint16_t segIdx = 1; segIdx <= segTotal; segIdx++) {
    size_t chunkLen = 0;
    if (len > offset) {
      size_t rem = len - offset;
      chunkLen = (rem > HMSP_SEGMENT_MTU) ? HMSP_SEGMENT_MTU : rem;
    }

    hmspBuildHeader(wireBuf, (uint32_t)chunkLen, msgId, segIdx, segTotal, tranId);
    if (chunkLen > 0) {
      memcpy(wireBuf + HMSP_HEADER_SIZE, payload + offset, chunkLen);
    }
    uint16_t crc = hmspComputeFrameCrc(wireBuf, (chunkLen > 0) ? (payload + offset) : nullptr, chunkLen);
    wireBuf[HMSP_HEADER_SIZE + chunkLen]     = (uint8_t)((crc >> 8) & 0xFF);
    wireBuf[HMSP_HEADER_SIZE + chunkLen + 1] = (uint8_t)(crc & 0xFF);

    size_t segWireLen = HMSP_HEADER_SIZE + chunkLen + HMSP_CRC_SIZE;
    esp_err_t err = esp_spp_write(handle, (int)segWireLen, wireBuf);
    if (err != ESP_OK) {
      ringLogf("[TX] esp_spp_write error: %s", esp_err_to_name(err));
      allOk = false;
      break;
    }

    offset += chunkLen;
    totalWire += segWireLen;
  }

  if (s_txMutex) xSemaphoreGive(s_txMutex);

  if (allOk) {
    ringLogf("[TX] 0x%04X (%s) payload=%u B segs=%u tranId=0x%04X (%u B wire)",
             msgId, hmspMsgName(msgId), (unsigned)len,
             (unsigned)segTotal, tranId, (unsigned)totalWire);
  }
  return allOk;
}

bool btMipIsConnected() {
  return (s_sppHandle != 0);
}

bool btMipSendSlip(const uint8_t* data, size_t len) {
  uint32_t handle = s_sppHandle;
  if (handle == 0 || !data || len == 0) {
    return false;
  }
  // Esperar brevemente si RFCOMM está congestionado para no tirar paquetes IP/TCP
  for (int wait = 0; wait < 40 && s_sppCongested && s_sppHandle == handle; wait++) {
    vTaskDelay(pdMS_TO_TICKS(10));
  }
  if (s_sppHandle != handle) return false;

  if (s_txMutex && xSemaphoreTake(s_txMutex, pdMS_TO_TICKS(500)) != pdTRUE) {
    return false;
  }
  esp_err_t err = esp_spp_write(handle, (int)len, (uint8_t*)data);
  if (s_txMutex) xSemaphoreGive(s_txMutex);
  return (err == ESP_OK);
}

bool btMipSendRaw(const uint8_t* data, size_t len) {
  uint32_t handle = s_sppHandle;
  if (handle == 0 || !data || len == 0) {
    ringLogf("[TX] RAW cancelado (sin vínculo MIP o datos vacíos)");
    return false;
  }
  if (s_txMutex && xSemaphoreTake(s_txMutex, pdMS_TO_TICKS(500)) != pdTRUE) {
    return false;
  }
  // esp_spp_write toma uint8_t* no-const
  esp_err_t err = esp_spp_write(handle, (int)len, (uint8_t*)data);
  if (s_txMutex) xSemaphoreGive(s_txMutex);

  if (err == ESP_OK) {
    logHexLine("[TX] RAW", data, len);
    return true;
  }
  ringLogf("[TX] RAW error: %s", esp_err_to_name(err));
  return false;
}

BtMipStatus btMipGetStatus() {
  BtMipStatus st = {};
  st.mipConnected  = (s_sppHandle != 0);
  st.a2dpConnected = s_a2dpConnected;
  st.hfpConnected  = s_hfpConnected;
  st.scanning      = s_scanning;
  st.autoReply     = s_autoReply;
  st.mipScn        = s_mipScn;
  st.mipSdpHandle  = s_mipSdpHandle;
  st.rxFrames      = s_parser.rxFrames();
  st.crcErrors     = s_parser.crcErrors();

  if (s_stateMutex && xSemaphoreTake(s_stateMutex, pdMS_TO_TICKS(50)) == pdTRUE) {
    st.huInfo = s_lastHuInfo;
    xSemaphoreGive(s_stateMutex);
  }
  return st;
}
