# Nissan Pathfinder (R52) — Integración head unit Clarion IT Gen 5

Proyecto para expandir las funcionalidades del head unit de un Nissan Pathfinder
2017 (Exclusive AWD R52, Clarion IT Gen 5, Android 2.3.7 / API 10), sin modificar
el módulo piggyback de Android Auto ya instalado (el sistema OEM conserva la
cámara 360°, clima y controles de fábrica).

## Enfoque

- **Vector de entrada:** Bluetooth SPP/RFCOMM. Un ESP32 actúa como cliente
  ("MIP", PIN `0000`) y se conecta por MAC a la HU (`Nissan Pathfinder`).
- **Protocolo:** HMSP — framing `magic 0x4843504D ("HCMP") + version + length +
  msg_id + seq + version + flags + payload + checksum` (CRC-16/CCITT-FALSE).
  Especificación completa en [`protocolo_bt_hap.md`](protocolo_bt_hap.md).
- **Red:** Ethernet (CDC-ECM) como ruta principal; Wi-Fi 2.4 GHz plan B.
- **Sideload:** APKs con API vieja (Google Maps ~7.x, Waze antiguo, OsmAnd,
  Sygic) vía `adb tcpip`.

## Contenido

| Archivo / carpeta | Descripción |
|---|---|
| `BITACORA.md` | Log cronológico: objetivos, decisiones, estado, problemas/soluciones |
| `protocolo_bt_hap.md` | Especificación del protocolo BT/MIP (framing HMSP, msg 0x0014 HU_INFO, handlers) |
| `menu_ingegneria.md` | Menú de ingeniería, build.prop, UART y checklist de sideload |
| `esp32_mip_emulator/` | Firmware del ESP32: WiFi STA+AP, HTTP server (dashboard/API), OTA HTTP+UDP, stack BT cliente, decodificador HMSP |
| `apk_analysis.py`, `apk_deep.py` | Análisis de APK con androguard |
| `apk_report*.txt`, `apk_deep_report.txt` | Resultados del análisis de la app NissanConnect |
| `esp32_capture.py`, `esp32_web_capture.py`, `scan_esp32.py` | Captura de logs por USB serial, por HTTP y escaneo de subred |
| `com.nissan.nissanconnect_*.apk` | APKs de referencia analizados (v1.3.8 API 10, v1.5.0 API 16) |
| `apk_extracted/` | APK desempaquetada + fuentes Java decompiladas (jadx) |

## Firmware ESP32 (v1.1.1)

- WiFi STA (`Tatooine`) + AP fallback (`MIP-ESP32`, 192.168.4.1).
- HTTP server puerto 80: dashboard `/`, `/api/status`, `/api/log`,
  `/api/send`, `/api/raw`.
- OTA: ArduinoOTA UDP puerto 8266 + respaldo `POST /api/firmware`
  (header `X-Key`, body `.bin`, streaming por chunks vía `server.raw()`).
- Stack BT cliente ("MIP", PIN `0000`), reconexión automática cada 30 s.
- Compilar: `arduino-cli compile --fqbn "esp32:esp32:esp32:PartitionScheme=huge_app" esp32_mip_emulator`
- Core: `esp32:esp32@3.3.12`.
