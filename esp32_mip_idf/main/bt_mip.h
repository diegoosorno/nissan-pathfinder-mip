#pragma once
/*
 * bt_mip.h — Emulador Bluetooth de Smartphone + Servidor RFCOMM/SDP MIP 128-bit (ESP-IDF)
 *
 * Emula exactamente un teléfono Android conectado al head unit Nissan Pathfinder (Clarion IT Gen 5):
 *   1. Class of Device (CoD) Smartphone: 0x5A020C (Phone / Smartphone / Audio / Telephony)
 *   2. Emparejamiento dual: SSP (DisplayYesNo con auto-confirmación) + PIN legacy "0000"
 *   3. Perfiles de teléfono/audio: A2DP Source (0x110A) + HFP Audio Gateway (0x111F)
 *      para pasar el flujo de emparejamiento de audio Bluetooth del vehículo
 *   4. Servidor RFCOMM "MIP" + registro SDP custom con el UUID propietario de 128 bits:
 *      3d92d640-ad7f-11e0-b780-0002a5d5c51b (verificado en com.airbiquity.e.a.a.a)
 *   5. Parser HMSP integrado + auto-respuestas (0x8001-0x8003, 0x0001, 0x0012) + HU_INFO (0x0014)
 */

#include <stdint.h>
#include <stddef.h>
#include "hmsp_protocol.h"

struct BtMipStatus {
  bool       mipConnected;
  bool       a2dpConnected;
  bool       hfpConnected;
  bool       scanning;
  bool       autoReply;
  uint8_t    mipScn;
  int        mipSdpHandle;
  uint32_t   rxFrames;
  uint32_t   crcErrors;
  HmspHuInfo huInfo;
};

// Inicializa BT Classic (sin BLE), CoD Smartphone, GAP, A2DP Source, HFP AG, SDP y SPP "MIP"
bool btMipInit();

// Acciones bajo demanda desde HTTP / consola USB
bool btMipStartScan();                    // Inquiry BT Classic + consulta de UUIDs remotos de la HU
bool btMipPairAsPhone();                  // Conecta A2DP + HFP hacia la HU (como tocar la HU en un teléfono)
bool btMipConnectRfcomm(uint8_t channel); // Conexión RFCOMM saliente opcional (0=auto, 1..30=canal directo)
void btMipDisconnectAll();                // Cierra enlaces activos (A2DP/HFP/SPP)
void btMipSetAutoReply(bool enabled);

// Envío de frames HMSP o bytes crudos sobre el canal RFCOMM "MIP"
bool btMipIsConnected();
bool btMipSendHmsp(uint16_t msgId, const uint8_t* payload, size_t len, uint16_t tranId = 0);
bool btMipSendRaw(const uint8_t* data, size_t len);
bool btMipSendSlip(const uint8_t* data, size_t len); // Ruta silenciosa de alta velocidad para SLIP LwIP

// Snapshot thread-safe del estado Bluetooth y HMSP
BtMipStatus btMipGetStatus();
