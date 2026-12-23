# Nissan Pathfinder (R52) — Integración head unit Clarion IT Gen 5

Proyecto para expandir las funcionalidades del head unit de un Nissan Pathfinder
2017 (Exclusive AWD R52, Clarion IT Gen 5, Android 2.3.7 / API 10), sin modificar
el módulo piggyback de Android Auto ya instalado (el sistema OEM conserva la
cámara 360°, clima y controles de fábrica).

## Enfoque

- **Vector de entrada:** Bluetooth Classic RFCOMM (protocolo Airbiquity HAP/MIP).
  Un ESP32 actúa como emulador remoto en el garage con dashboard web, API REST
  y actualización OTA.
- **Protocolo verificado en vivo (`DENSO_SD`):** sobre el
  canal RFCOMM `"MIP"` (UUID `3d92d640-ad7f-11e0-b780-0002a5d5c51b`), esta Pathfinder
  usa **SLIP RFC 1055 (`0xC0`) + TCP/IP** (`HU 192.168.0.2 <-> ESP32 192.168.0.3`)
  con API HTTP HAP en `:8080`/`:8090` y proxy SOCKS4/5 en `:1080` (y el firmware
  también soporta HMSP binario `0x484D5350` para unidades Panasonic).
  Especificación completa verificada en [`protocolo_bt_hap.md`](protocolo_bt_hap.md).
- **Red:** Ethernet (CDC-ECM) como ruta principal; Wi-Fi 2.4 GHz plan B.
- **Sideload:** APKs con API vieja (Google Maps ~7.x, Waze antiguo, OsmAnd,
  Sygic) vía `adb tcpip`.

## Contenido

| Archivo / carpeta | Descripción |
|---|---|
| `BITACORA.md` | Log cronológico: objetivos, decisiones, estado, problemas/soluciones |
| `protocolo_bt_hap.md` | Especificación del protocolo BT/MIP (framing HMSP, handshakes `0x8001`–`0x8003`, msg `0x0014` HU_INFO, mensajes binarios) |
| `menu_ingenieria.md` | Menú de ingeniería, `build.prop`, UART y checklist de sideload |
| `esp32_mip_idf/` | **Firmware principal ESP-IDF 5.3.1 (v2.2.0-idf, PlatformIO):** emulador completo de Smartphone (`CoD 0x5A020C`, A2DP Source, HFP AG, servidor RFCOMM `"MIP"` + UUID SDP 128-bit `3d92d640-ad7f-11e0-b780-0002a5d5c51b`), interfaz LwIP SLIP (`192.168.0.3/24`), servidor HAP `:8080`/`:8090`, proxy SOCKS4/5 `:1080`, parser HMSP y OTA nativo con rollback |
| `esp32_mip_emulator/` | Firmware Arduino legacy (v1.3.0, SPP estándar `0x1101`) |
| `deploy.ps1` | Automatización de compilación, USB upload y OTA HTTP (`-Target Idf` por defecto o `-Target Arduino`) |
| `requirements.txt` | Dependencias Python (`pyserial`, `androguard`) |
| `apk_analysis.py`, `apk_deep.py` | Análisis estático de APKs NissanConnect con androguard |
| `apk_report*.txt`, `apk_deep_report.txt` | Resultados del análisis de la app NissanConnect |
| `esp32_capture.py`, `esp32_web_capture.py`, `scan_esp32.py` | Captura de logs por USB serial, HTTP incremental (`/api/log?since=`) y escaneo de subred |
| `backup_sd.ps1` | Imagen 1:1 (raw) de la SD del HU: maestra solo-lectura + copia de trabajo para ingeniería inversa + metadatos + verificación opcional (`-Verify`) |
| `com.nissan.nissanconnect_*.apk` | APKs de referencia analizados (v1.3.8 API 10, v1.5.0 API 16) |
| `apk_extracted/` | APK desempaquetada + fuentes Java decompiladas (jadx) |

## Firmware ESP32 principal (`esp32_mip_idf/`, v2.2.0-idf)

- **Configuración local:** copia `esp32_mip_idf/main/config.h.example` a
  `esp32_mip_idf/main/config.h` (ignorado por Git) y define WiFi, MAC del HU y clave OTA.
- **Emulador completo de Smartphone:** CoD `0x5A020C`, SSP DisplayYesNo auto-confirm + PIN `0000`,
  A2DP Source, HFP AG con respuestas AT completas, servidor RFCOMM `"MIP"` (sin ERTM) y
  registro SDP 128-bit (`3d92d640-ad7f-11e0-b780-0002a5d5c51b`).
- **Túnel SLIP + HAP + SOCKS4/5:** interfaz LwIP `sl0` en `192.168.0.3/24`, servidor HTTP HAP
  (`:8080`, `:8090`), puente SOCKS4/5 (`:1080` hacia WiFi) y fallback HMSP (`0x484D5350`).
- **HTTP puerto 80 & OTA nativo:** dashboard `/`, `/api/status`, `/api/status.json`,
  `/api/log[?since=N]`, `POST /api/hu/probe`, `POST /api/hap/config`, y OTA streaming
  `POST /api/firmware` (particiones duales de 1.93 MB con protección anti-rollback).

### Compilación y despliegue rápido

```powershell
# Compilar firmware ESP-IDF (usa junction %TEMP%\mip_idf por el espacio en la ruta)
.\deploy.ps1 -Target Idf -Action Compile

# Flashear por OTA HTTP (lee ESP32_HOST y OTA_PASSWORD de config.h local)
.\deploy.ps1 -Target Idf -Action OtaHttp

# Flashear por USB (CH340)
.\deploy.ps1 -Target Idf -Action UploadUsb -Port COM4

# Instalar dependencias Python y capturar log remoto
pip install -r requirements.txt
python scan_esp32.py
python esp32_web_capture.py http://<ESP32_IP>
```
