# Nissan Pathfinder (R52) — Integración head unit Clarion IT Gen 5

Proyecto para expandir las funcionalidades del head unit de un Nissan Pathfinder
2017 (Exclusive AWD R52, IT Gen 5 / `DENSO_SD`, Intel Atom `x86` i686, 2 GB RAM,
Host Linux `systemd` + Android 2.3.7 / API 10), sin modificar el módulo piggyback
de Android Auto ya instalado (el sistema OEM conserva la cámara 360°, clima y
controles de fábrica).

## Enfoque verificado en vivo

- **Apps nativas por USB (`App Garage` `.epk`):** el menú *App Garage → App Garage
  Settings → Install App from USB* acepta paquetes `.epk` cifrados con el certificado
  público OBU `IT5.YGOMI.COM CA` desde una USB FAT32 — permite ejecutar apps Android
  2.3.7 (Java puro / x86) de forma 100% reversible y leer sensores CAN-bus (`Ygomi`)
  sin dongle OBD-II.
- **Puente inalámbrico de consola (`ESP32` + Bluetooth SLIP):** el firmware ESP-IDF
  ([`esp32_mip_idf/`](esp32_mip_idf/)) emula un Smartphone completo (HFP + A2DP + SDP
  `"MIP"` 128-bit) y levanta una interfaz IPv4 SLIP (`192.168.0.3/24` ↔ HU `192.168.0.2`)
  con puente TCP bidireccional (`SLIP :9009 ↔ WiFi :9010`). Combinado con
  [`pathfinder_inspector/`](pathfinder_inspector/) y [`hu_console.py`](hu_console.py),
  permite consola interactiva `/system/bin/sh` desde la PC por WiFi.
- **Red directa de alta velocidad:** el kernel (`2.6.37.6 i686`) ya trae cargados
  `cdc_ether` + `usbnet` + `connmand`, y `/usr/sbin/sshd` ya escucha en `0.0.0.0:22`.
  Especificación completa del protocolo BT/SLIP/HMSP en [`protocolo_bt_hap.md`](protocolo_bt_hap.md).

## Contenido

| Archivo / carpeta | Descripción |
|---|---|
| `BITACORA.md` | Log cronológico: objetivos, decisiones, estado, problemas/soluciones |
| `protocolo_bt_hap.md` | Especificación del protocolo BT/MIP (framing HMSP, handshakes `0x8001`–`0x8003`, msg `0x0014` HU_INFO, mensajes binarios) |
| `menu_ingenieria.md` | Menú de ingeniería, `build.prop`, UART y checklist de sideload |
| `esp32_mip_idf/` | **Firmware principal ESP-IDF 5.3.1 (v2.3.0-idf, PlatformIO):** emulador completo de Smartphone (`CoD 0x5A020C`, A2DP Source, HFP AG, servidor RFCOMM `"MIP"` + UUID SDP 128-bit), interfaz LwIP SLIP (`192.168.0.3/24`), servidor HAP `:8080`/`:8090`, proxy SOCKS4/5 `:1080`, puente TCP `:9009<->:9010` y OTA nativo con rollback |
| `pathfinder_inspector/` | **App Android 2.3.7 (API 10, Java puro, v1.1) + `build.ps1`:** diagnóstico de arquitectura, red/USB, sensores CAN-bus `Ygomi`, envío de reportes y consola `/system/bin/sh` vía puente ESP32 (empaquetada en `.epk` para USB FAT32) |
| `hu_console.py` | Cliente PC del puente ESP32 `:9010` (guarda reportes `pathfinder_inspector_report.txt` y abre terminal interactiva `/system/bin/sh`) |
| `esp32_mip_emulator/` | Firmware Arduino legacy (v1.3.0, SPP estándar `0x1101`) |
| `deploy.ps1` | Automatización de compilación, USB upload y OTA HTTP (`-Target Idf` por defecto o `-Target Arduino`) |
| `requirements.txt` | Dependencias Python (`pyserial`, `androguard`) |
| `apk_analysis.py`, `apk_deep.py` | Análisis estático de APKs NissanConnect con androguard |
| `apk_report*.txt`, `apk_deep_report.txt` | Resultados del análisis de la app NissanConnect |
| `esp32_capture.py`, `esp32_web_capture.py`, `scan_esp32.py` | Captura de logs por USB serial, HTTP incremental (`/api/log?since=`) y escaneo de subred |
| `backup_sd.ps1` | Imagen 1:1 (raw) de la SD del HU: maestra solo-lectura + copia de trabajo para ingeniería inversa + metadatos + verificación opcional (`-Verify`) |
| `com.nissan.nissanconnect_*.apk` | APKs de referencia analizados (v1.3.8 API 10, v1.5.0 API 16) |
| `apk_extracted/` | APK desempaquetada + fuentes Java decompiladas (jadx) |

## Firmware ESP32 principal (`esp32_mip_idf/`, v2.3.0-idf)

- **Configuración local:** copia `esp32_mip_idf/main/config.h.example` a
  `esp32_mip_idf/main/config.h` (ignorado por Git) y define WiFi, IP/hostname del ESP32,
  MAC del HU y clave OTA.
- **Emulador completo de Smartphone:** CoD `0x5A020C`, SSP DisplayYesNo auto-confirm + PIN `0000`,
  A2DP Source, HFP AG con respuestas AT completas, servidor RFCOMM `"MIP"` (sin ERTM) y
  registro SDP 128-bit (`3d92d640-ad7f-11e0-b780-0002a5d5c51b`).
- **Túnel SLIP + HAP + SOCKS4/5 + Puente Consola:** interfaz LwIP `sl0` en `192.168.0.3/24`,
  servidor HTTP HAP (`:8080`, `:8090`), proxy SOCKS4/5 (`:1080`), puente TCP bidireccional
  (`SLIP :9009 <-> WiFi :9010` para `hu_console.py`) y fallback HMSP (`0x484D5350`).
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
