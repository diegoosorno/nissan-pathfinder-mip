#pragma once
/*
 * slip_netif.h — Interfaz LwIP SLIP (192.168.0.3/24) + servidor HAP HTTP (:8080, :8090) + proxy SOCKS4/5 (:1080)
 *
 * Implementa la pila de red que usa el head unit Denso/Clarion IT Gen 5 (Nissan Pathfinder 2017, DENSO_SD)
 * sobre el canal Bluetooth RFCOMM "MIP" (ver com.airbiquity.b.b.a.a "DetectorLayer"):
 *   - Encapsulación SLIP RFC 1055 (0xC0 END, 0xDB 0xDC -> 0xC0, 0xDB 0xDD -> 0xDB)
 *   - Interfaz IPv4 `sl0` en LwIP con IP 192.168.0.3/24 (la HU toma 192.168.0.2)
 *   - Listeners TCP reales en 192.168.0.3:8080 (HAP API + página HTML5 de prueba),
 *     :8090 (getEvent) y :1080 (proxy SOCKS5/SOCKS4 con puente real hacia WiFi/Internet)
 */

#include <stdint.h>
#include <stddef.h>

// Inicializa la interfaz LwIP SLIP (192.168.0.3/24) y la tarea servidora :8080/:8090/:1080
bool slipNetifStart();

// Reinicia el decodificador SLIP al abrir/cerrar una sesión RFCOMM "MIP"
void slipNetifResetRx();

// Alimenta bytes crudos recibidos desde ESP_SPP_DATA_IND_EVT hacia el decodificador SLIP -> LwIP
void slipNetifFeedBytes(const uint8_t* data, size_t len);

// Permite cambiar en caliente las URLs/país de handsetProfile sin recompilar
void slipNetifSetConfig(const char* gatewayUrl, const char* tetherUrl, const char* country);

// Escanea puertos TCP comunes en la IP de la HU (192.168.0.2) en una tarea asíncrona
bool slipNetifProbeHu();

// Estadísticas para telemetría
uint32_t slipNetifRxPackets();
uint32_t slipNetifTxPackets();
void     slipNetifGetHuIp(char out[20]);
