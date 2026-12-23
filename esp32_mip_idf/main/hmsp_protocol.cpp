/*
 * hmsp_protocol.cpp — Implementación del parser/constructor HMSP
 */
#include "hmsp_protocol.h"
#include <string.h>

// ---------------------------------------------------------------------------
// Tabla de Message IDs verificada contra com.airbiquity.b.c.f y b.c.c
// ---------------------------------------------------------------------------
const char* hmspMsgName(uint16_t id) {
  switch (id) {
    // HU -> App (aplicación)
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
    case 0x010C: return "TTS_CONTROL_RSP";
    case 0x0110: return "HANDSFREE_DIAL_RSP";
    case 0x0111: return "OFFBOARD_VR";
    case 0x0115: return "TEMPLATE_UPDATE_RSP";
    case 0x1002: return "AUDIO_DATA_TX";
    case 0x2001: return "DISPLAY_TEXT_DATA_REQ";   // HU -> App (GET_TEXT)
    case 0x2002: return "DISPLAY_IMAGE_DATA_REQ";  // HU -> App (GET_IMAGE)

    // App -> HU (comandos y respuestas de aplicación)
    case 0x0004: return "SET_HUP_SCREEN";
    case 0x0010: return "HANDSFREE_DIAL_REQ";
    case 0x0015: return "TEMPLATE_UPDATE_REQ";
    case 0x0016: return "SET_METER_SCREEN";
    case 0x0017: return "SET_SYSTEM_SCREEN";
    case 0x0101: return "SET_LANGUAGE_RSP";
    case 0x0103: return "EXIT_APP_RSP";
    case 0x0112: return "RESUME_APP_RSP";
    case 0x2101: return "DISPLAY_TEXT_DATA_RSP";   // App -> HU (updateText)

    // Capa de transporte MspLayer (com.airbiquity.b.c.c método b)
    case 0x8001: return "MSP_CTRL_REQ_1";
    case 0x8002: return "MSP_CTRL_REQ_2";
    case 0x8003: return "MSP_CTRL_REQ_3";
    case 0x8101: return "MSP_CTRL_RSP_1";
    case 0x8102: return "MSP_CTRL_RSP_2";
    case 0x8103: return "MSP_CTRL_RSP_3";

    default:     return "UNKNOWN";
  }
}

// ---------------------------------------------------------------------------
// CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF, sin reflexión, sin XOR final)
// ---------------------------------------------------------------------------
uint16_t hmspCrcUpdate(uint16_t crc, uint8_t b) {
  crc ^= (uint16_t)b << 8;
  for (int bit = 0; bit < 8; bit++) {
    if (crc & 0x8000) crc = (uint16_t)((crc << 1) ^ 0x1021);
    else              crc = (uint16_t)(crc << 1);
  }
  return crc;
}

uint16_t hmspCrcUpdateBuf(uint16_t crc, const uint8_t* data, size_t len) {
  for (size_t i = 0; i < len; i++) {
    crc = hmspCrcUpdate(crc, data[i]);
  }
  return crc;
}

uint16_t hmspCrc16(const uint8_t* data, size_t len) {
  return hmspCrcUpdateBuf(hmspCrcInit(), data, len);
}

// ---------------------------------------------------------------------------
// Construcción de cabecera y cálculo de CRC sin buffers grandes
// ---------------------------------------------------------------------------
void hmspBuildHeader(uint8_t hdr[HMSP_HEADER_SIZE],
                     uint32_t payloadLen,
                     uint16_t msgId,
                     uint16_t segIndex,
                     uint16_t segTotal,
                     uint16_t tranId) {
  hdr[0]  = HMSP_MAGIC[0];
  hdr[1]  = HMSP_MAGIC[1];
  hdr[2]  = HMSP_MAGIC[2];
  hdr[3]  = HMSP_MAGIC[3];
  hdr[4]  = (uint8_t)((HMSP_PROTO_VER >> 8) & 0xFF);
  hdr[5]  = (uint8_t)(HMSP_PROTO_VER & 0xFF);
  hdr[6]  = (uint8_t)((payloadLen >> 24) & 0xFF);
  hdr[7]  = (uint8_t)((payloadLen >> 16) & 0xFF);
  hdr[8]  = (uint8_t)((payloadLen >> 8) & 0xFF);
  hdr[9]  = (uint8_t)(payloadLen & 0xFF);
  hdr[10] = (uint8_t)((msgId >> 8) & 0xFF);
  hdr[11] = (uint8_t)(msgId & 0xFF);
  hdr[12] = (uint8_t)((segIndex >> 8) & 0xFF);
  hdr[13] = (uint8_t)(segIndex & 0xFF);
  hdr[14] = (uint8_t)((segTotal >> 8) & 0xFF);
  hdr[15] = (uint8_t)(segTotal & 0xFF);
  hdr[16] = (uint8_t)((tranId >> 8) & 0xFF);
  hdr[17] = (uint8_t)(tranId & 0xFF);
}

uint16_t hmspComputeFrameCrc(const uint8_t hdr[HMSP_HEADER_SIZE],
                             const uint8_t* payload,
                             size_t payloadLen) {
  uint16_t crc = hmspCrcUpdateBuf(hmspCrcInit(), hdr, HMSP_HEADER_SIZE);
  if (payload && payloadLen > 0) {
    crc = hmspCrcUpdateBuf(crc, payload, payloadLen);
  }
  return crc;
}

// ---------------------------------------------------------------------------
// Decodificador de 0x0014 HEAD_UNIT_INFORMATION_INDICATION (20 bytes binarios)
// Verificado en com.airbiquity.b.c.f método k(d) línea 1027.
// ---------------------------------------------------------------------------
bool hmspDecodeHuInfo(const uint8_t* payload, size_t len, HmspHuInfo& out) {
  memset(&out, 0, sizeof(out));
  if (!payload || len < 20) return false;

  for (int i = 0; i < 5; i++) {
    uint8_t c = payload[i];
    out.huType[i] = (c >= 0x20 && c <= 0x7E) ? (char)c : '.';
  }
  out.huType[5] = '\0';

  for (int i = 0; i < 12; i++) {
    uint8_t c = payload[5 + i];
    out.huSerial[i] = (c >= 0x20 && c <= 0x7E) ? (char)c : '.';
  }
  out.huSerial[12] = '\0';

  out.templateMask   = (uint16_t)(((uint16_t)payload[17] << 8) | payload[18]);
  out.meterAvailable = (payload[19] == 1);
  out.valid          = true;
  return true;
}

// ---------------------------------------------------------------------------
// Auto-respuestas obligatorias de capa de transporte y sesión
//   - c.java:115-131  -> 0x8001, 0x8002, 0x8003
//   - f.java:881-883  -> 0x0001 (SET_LANGUAGE)
//   - f.java:1134-1136 -> 0x0012 (RESUME_APP)
// ---------------------------------------------------------------------------
bool hmspGetAutoReply(const HmspFrame& frame, HmspAutoReply& reply) {
  if (!frame.crcOk) return false;

  memset(&reply, 0, sizeof(reply));
  reply.tranId = frame.tranId;

  switch (frame.msgId) {
    case 0x8001: // MspLayer control req 1 -> 0x8101 con payload 0x8200 (-32256)
      reply.msgId      = 0x8101;
      reply.payload[0] = 0x82;
      reply.payload[1] = 0x00;
      reply.payloadLen = 2;
      return true;

    case 0x8002: // MspLayer control req 2 -> 0x8102 con payload 0x8200 (-32256)
      reply.msgId      = 0x8102;
      reply.payload[0] = 0x82;
      reply.payload[1] = 0x00;
      reply.payloadLen = 2;
      return true;

    case 0x8003: // MspLayer control req 3 -> 0x8103 payload vacío
      reply.msgId      = 0x8103;
      reply.payloadLen = 0;
      return true;

    case 0x0001: // SET_LANGUAGE -> 0x0101 (257) payload [0x02, 0x00, 0x00, 0x00]
      reply.msgId      = 0x0101;
      reply.payload[0] = 0x02;
      reply.payload[1] = 0x00;
      reply.payload[2] = 0x00;
      reply.payload[3] = 0x00;
      reply.payloadLen = 4;
      return true;

    case 0x0012: // RESUME_APP -> 0x0112 (274) payload [0x00, 0x00]
      reply.msgId      = 0x0112;
      reply.payload[0] = 0x00;
      reply.payload[1] = 0x00;
      reply.payloadLen = 2;
      return true;

    default:
      return false;
  }
}

// ---------------------------------------------------------------------------
// Utilidades hex / MAC
// ---------------------------------------------------------------------------
static int hexNibble(char c) {
  if (c >= '0' && c <= '9') return c - '0';
  if (c >= 'a' && c <= 'f') return c - 'a' + 10;
  if (c >= 'A' && c <= 'F') return c - 'A' + 10;
  return -1;
}

bool hmspParseHex(const char* hexStr, uint8_t* outBuf, size_t maxOut, size_t& outLen) {
  outLen = 0;
  if (!hexStr || !outBuf) return false;

  int high = -1;
  for (const char* p = hexStr; *p != '\0'; ++p) {
    char c = *p;
    // Ignorar separadores comunes (espacios, ':', '-', tab, saltos)
    if (c == ' ' || c == ':' || c == '-' || c == '\t' || c == '\r' || c == '\n') {
      continue;
    }
    int v = hexNibble(c);
    if (v < 0) return false; // carácter inválido

    if (high < 0) {
      high = v;
    } else {
      if (outLen >= maxOut) return false; // excede capacidad destino
      outBuf[outLen++] = (uint8_t)((high << 4) | v);
      high = -1;
    }
  }
  // Si quedó un nibble suelto, la cadena hex estaba incompleta
  return (high < 0);
}

bool hmspParseMac(const char* macStr, uint8_t out[6]) {
  size_t n = 0;
  return hmspParseHex(macStr, out, 6, n) && (n == 6);
}

// ---------------------------------------------------------------------------
// Implementación de HmspParser
// ---------------------------------------------------------------------------
HmspParser::HmspParser()
    : state_(WAIT_MAGIC),
      magicIdx_(0),
      hdrIdx_(0),
      protoVer_(0),
      payloadLen_(0),
      msgId_(0),
      segIndex_(0),
      segTotal_(0),
      tranId_(0),
      payloadIdx_(0),
      crcIdx_(0),
      runningCrc_(0xFFFF),
      rxFrames_(0),
      crcErrors_(0),
      oversizeDrops_(0) {
  memset(magicBuf_, 0, sizeof(magicBuf_));
  memset(hdrBuf_, 0, sizeof(hdrBuf_));
  memset(crcBuf_, 0, sizeof(crcBuf_));
}

void HmspParser::reset() {
  state_      = WAIT_MAGIC;
  magicIdx_   = 0;
  hdrIdx_     = 0;
  payloadLen_ = 0;
  payloadIdx_ = 0;
  crcIdx_     = 0;
  runningCrc_ = hmspCrcInit();
}

void HmspParser::feedByte(uint8_t b,
                          FrameCallback onFrame,
                          void* ctx,
                          NoiseCallback onNoise,
                          OversizeCallback onOversize) {
  switch (state_) {
    case WAIT_MAGIC:
      magicBuf_[magicIdx_++] = b;
      if (magicIdx_ == 4) {
        if (magicBuf_[0] == HMSP_MAGIC[0] && magicBuf_[1] == HMSP_MAGIC[1] &&
            magicBuf_[2] == HMSP_MAGIC[2] && magicBuf_[3] == HMSP_MAGIC[3]) {
          // Magic encontrado: copiamos los 4 bytes al inicio de hdrBuf_
          memcpy(hdrBuf_, magicBuf_, 4);
          hdrIdx_   = 4;
          magicIdx_ = 0;
          state_    = WAIT_HEADER;
        } else {
          // Ventana deslizante de 1 byte: descartamos solo magicBuf_[0] para no
          // perder un "HMSP" que haya empezado en los bytes 1..3.
          uint8_t dropped = magicBuf_[0];
          memmove(magicBuf_, magicBuf_ + 1, 3);
          magicIdx_ = 3;
          if (onNoise) onNoise(dropped, ctx);
        }
      }
      break;

    case WAIT_HEADER:
      hdrBuf_[hdrIdx_++] = b;
      if (hdrIdx_ == HMSP_HEADER_SIZE) {
        protoVer_   = (uint16_t)(((uint16_t)hdrBuf_[4] << 8) | hdrBuf_[5]);
        payloadLen_ = ((uint32_t)hdrBuf_[6] << 24) | ((uint32_t)hdrBuf_[7] << 16) |
                      ((uint32_t)hdrBuf_[8] << 8)  | (uint32_t)hdrBuf_[9];
        msgId_      = (uint16_t)(((uint16_t)hdrBuf_[10] << 8) | hdrBuf_[11]);
        segIndex_   = (uint16_t)(((uint16_t)hdrBuf_[12] << 8) | hdrBuf_[13]);
        segTotal_   = (uint16_t)(((uint16_t)hdrBuf_[14] << 8) | hdrBuf_[15]);
        tranId_     = (uint16_t)(((uint16_t)hdrBuf_[16] << 8) | hdrBuf_[17]);

        if (payloadLen_ > HMSP_MAX_PAYLOAD) {
          oversizeDrops_++;
          uint32_t badLen = payloadLen_;
          reset();
          if (onOversize) onOversize(badLen, ctx);
          return;
        }

        // Calculamos CRC sobre los 18 bytes exactos de cabecera recibidos
        runningCrc_ = hmspCrcUpdateBuf(hmspCrcInit(), hdrBuf_, HMSP_HEADER_SIZE);
        payloadIdx_ = 0;
        crcIdx_     = 0;
        state_      = (payloadLen_ == 0) ? WAIT_CRC : WAIT_PAYLOAD;
      }
      break;

    case WAIT_PAYLOAD:
      payloadBuf_[payloadIdx_++] = b;
      runningCrc_ = hmspCrcUpdate(runningCrc_, b);
      if (payloadIdx_ == payloadLen_) {
        state_ = WAIT_CRC;
      }
      break;

    case WAIT_CRC:
      crcBuf_[crcIdx_++] = b;
      if (crcIdx_ == 2) {
        uint16_t recvCrc = (uint16_t)(((uint16_t)crcBuf_[0] << 8) | crcBuf_[1]);
        bool crcOk = (runningCrc_ == recvCrc);

        rxFrames_++;
        if (!crcOk) crcErrors_++;

        HmspFrame frame;
        frame.protoVer   = protoVer_;
        frame.payloadLen = payloadLen_;
        frame.msgId      = msgId_;
        frame.segIndex   = segIndex_;
        frame.segTotal   = segTotal_;
        frame.tranId     = tranId_;
        frame.payload    = (payloadLen_ > 0) ? payloadBuf_ : nullptr;
        frame.calcCrc    = runningCrc_;
        frame.recvCrc    = recvCrc;
        frame.crcOk      = crcOk;

        // Invocamos callback antes de reiniciar estado (payloadBuf_ sigue intacto)
        if (onFrame) onFrame(frame, ctx);
        reset();
      }
      break;
  }
}
