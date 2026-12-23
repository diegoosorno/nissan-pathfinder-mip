#pragma once
/*
 * hmsp_protocol.h — Parser, constructor y utilidades del protocolo Airbiquity HMSP/MIP
 *
 * Especificación reconstruida de com.nissan.nissanconnect v1.3.8:
 *   - com.airbiquity.b.c.e (MspSegment): formato de trama de 18 B header + N B payload + 2 B CRC
 *   - com.airbiquity.b.c.c (MspLayer):   fragmentación (MTU 964 B) y control 0x8001..0x8003
 *   - com.airbiquity.b.c.f (PanAppManager): handlers de aplicación (HU_INFO 0x0014, etc.)
 *   - com.airbiquity.b.d.a:              CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF)
 *
 * Estructura del frame (big-endian):
 *   Offset  Tam  Campo
 *   0       4    Magic: 0x484D5350 ("HMSP")
 *   4       2    Versión/constante: 0x0101
 *   6       4    Payload length (uint32)
 *   10      2    Message ID (uint16)
 *   12      2    segIndex (índice de segmento / fragmento)
 *   14      2    segTotal (total de segmentos; MTU por segmento = 964 bytes)
 *   16      2    tranId (ID de transacción para correlacionar request <-> response)
 *   18      N    Payload (binario en la mayoría de mensajes; ver protocolo_bt_hap.md)
 *   18+N    2    CRC-16/CCITT-FALSE sobre bytes [0, 18+N)
 *
 * Este módulo no depende de Arduino para poder compilarse y probarse también en PC.
 */

#include <stdint.h>
#include <stddef.h>

// Constantes del protocolo HMSP
static constexpr uint8_t  HMSP_MAGIC[4]    = {0x48, 0x4D, 0x53, 0x50}; // "HMSP"
static constexpr uint16_t HMSP_PROTO_VER   = 0x0101;
static constexpr size_t   HMSP_HEADER_SIZE = 18;
static constexpr size_t   HMSP_CRC_SIZE    = 2;
static constexpr uint32_t HMSP_SEGMENT_MTU = 964;  // MTU exacto en com.airbiquity.b.c.c
static constexpr uint32_t HMSP_MAX_PAYLOAD = 1024; // Cubre 100% del MTU real (964 B) ahorrando DRAM

// Frame HMSP decodificado entregado al callback del parser
struct HmspFrame {
  uint16_t       protoVer;
  uint32_t       payloadLen;
  uint16_t       msgId;
  uint16_t       segIndex;
  uint16_t       segTotal;
  uint16_t       tranId;
  const uint8_t* payload;
  uint16_t       calcCrc;
  uint16_t       recvCrc;
  bool           crcOk;
};

// Información decodificada del mensaje 0x0014 (HEAD_UNIT_INFORMATION_INDICATION)
struct HmspHuInfo {
  bool     valid;
  char     huType[6];      // 5 bytes ASCII + '\0'
  char     huSerial[13];   // 12 bytes ASCII + '\0'
  uint16_t templateMask;   // bitmask de 16 templates soportados
  bool     meterAvailable; // byte 19 == 1
};

// Auto-respuesta calculada para mensajes de handshake/control del HU
struct HmspAutoReply {
  uint16_t msgId;
  uint16_t tranId;
  uint8_t  payload[8];
  size_t   payloadLen;
};

// Nombre legible de un Message ID conocido
const char* hmspMsgName(uint16_t id);

// CRC-16/CCITT-FALSE incremental (evita copiar el frame entero en un buffer de stack)
inline uint16_t hmspCrcInit() { return 0xFFFF; }
uint16_t hmspCrcUpdate(uint16_t crc, uint8_t b);
uint16_t hmspCrcUpdateBuf(uint16_t crc, const uint8_t* data, size_t len);
uint16_t hmspCrc16(const uint8_t* data, size_t len);

// Construye los 18 bytes de cabecera big-endian de un segmento HMSP
void hmspBuildHeader(uint8_t hdr[HMSP_HEADER_SIZE],
                     uint32_t payloadLen,
                     uint16_t msgId,
                     uint16_t segIndex,
                     uint16_t segTotal,
                     uint16_t tranId);

// Calcula el CRC-16 sobre cabecera (18 B) + payload (N B) sin buffer intermedio
uint16_t hmspComputeFrameCrc(const uint8_t hdr[HMSP_HEADER_SIZE],
                             const uint8_t* payload,
                             size_t payloadLen);

// Decodifica el payload binario de 20 bytes de 0x0014 (HEAD_UNIT_INFORMATION_INDICATION)
bool hmspDecodeHuInfo(const uint8_t* payload, size_t len, HmspHuInfo& out);

// Devuelve true y rellena `reply` si `frame` requiere respuesta automática según el APK
bool hmspGetAutoReply(const HmspFrame& frame, HmspAutoReply& reply);

// Parsea una cadena hexadecimal (ignora espacios, ':' y '-') a bytes.
// Devuelve true si todos los caracteres son hex válidos y hay cantidad par de nibbles.
bool hmspParseHex(const char* hexStr, uint8_t* outBuf, size_t maxOut, size_t& outLen);

// Parsea una dirección MAC "AA:BB:CC:DD:EE:FF" a 6 bytes
bool hmspParseMac(const char* macStr, uint8_t out[6]);

// ---------------------------------------------------------------------------
// HmspParser — Máquina de estados por byte para stream RFCOMM
//
// Características de seguridad/robustez:
//   - Ventana deslizante de 1 byte en WAIT_MAGIC (no pierde frames tras basura)
//   - Índice payloadIdx de 32 bits (corrige bug uint8_t > 255 bytes)
//   - Buffer estático interno de 4096 B (cero malloc/free, cero fugas de memoria)
//   - CRC incremental sobre los bytes exactos recibidos (cero arrays grandes en stack)
//   - Método reset() para limpiar estado al desconectarse Bluetooth
// ---------------------------------------------------------------------------
class HmspParser {
public:
  typedef void (*FrameCallback)(const HmspFrame& frame, void* ctx);
  typedef void (*NoiseCallback)(uint8_t droppedByte, void* ctx);
  typedef void (*OversizeCallback)(uint32_t payloadLen, void* ctx);

  HmspParser();

  void reset();
  void feedByte(uint8_t b,
                FrameCallback onFrame,
                void* ctx = nullptr,
                NoiseCallback onNoise = nullptr,
                OversizeCallback onOversize = nullptr);

  uint32_t rxFrames() const      { return rxFrames_; }
  uint32_t crcErrors() const     { return crcErrors_; }
  uint32_t oversizeDrops() const { return oversizeDrops_; }

private:
  enum State : uint8_t {
    WAIT_MAGIC = 0,
    WAIT_HEADER,
    WAIT_PAYLOAD,
    WAIT_CRC
  };

  State    state_;
  uint8_t  magicBuf_[4];
  uint8_t  magicIdx_;

  uint8_t  hdrBuf_[HMSP_HEADER_SIZE];
  uint8_t  hdrIdx_;

  uint16_t protoVer_;
  uint32_t payloadLen_;
  uint16_t msgId_;
  uint16_t segIndex_;
  uint16_t segTotal_;
  uint16_t tranId_;

  uint8_t  payloadBuf_[HMSP_MAX_PAYLOAD];
  uint32_t payloadIdx_;

  uint8_t  crcBuf_[2];
  uint8_t  crcIdx_;
  uint16_t runningCrc_;

  uint32_t rxFrames_;
  uint32_t crcErrors_;
  uint32_t oversizeDrops_;
};
