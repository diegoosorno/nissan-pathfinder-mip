# Bitácora del proyecto — Nissan Pathfinder 2017 (R52) Head Unit

> Registro cronológico de trabajo, decisiones, estado y pendientes.
> Última actualización: 2026-12-22 14:05 (hora local).

## 1. Objetivo general

Ampliar la funcionalidad del head unit **Clarion IT Gen 5** (Nissan Connect,
Part No. 283855ZA0A, región MEX EC, Android 2.3.7 / API 10, OS BB.3110,
Navi SW 106, SD 25920 4GT0C) explotando sobre todo la vía **Bluetooth** y
habilitando acceso al sistema (menú de ingeniería, shell root, sideload de
mapas/apps).

**Restricción**: NO tocar el módulo piggyback con Android Auto ya instalado
(el sistema OEM queda intacto para cámara 360°, clima y controles de fábrica).

## 2. Decisiones de arquitectura

| Decisión | Detalle |
|----------|---------|
| Vía principal de red | Ethernet (adaptador USB↔Ethernet CDC-ECM); WiFi como plan B (drivers difíciles en API 10) |
| Vector de entrada | Bluetooth SPP/RFCOMM como canal de control separado del HTTPS con pinning |
| Rol del ESP32 | Modo **cliente/teléfono**: el HU no escanea, espera que el "teléfono" inicie. ESP32 se anuncia como "MIP", conecta por MAC directa al HU `AC:7A:4D:53:C9:CF`, PIN `0000`, reintento automático |
| Ubicación del ESP32 | Garage, junto al HU (lejos de la laptop). Control/captura remotos vía WiFi 2.4 GHz `Tatooine`, HTTP y OTA |
| Sideload | APKs antiguos compatibles con API 10: Google Maps ~7.x, Waze viejo, OsmAnd/OsmDrive old, Sygic viejas |
| Orden de ataque | 1) desmontar/fotografiar parte trasera → 2) menú de ingeniería con config en USB → 3) UART serie para shell root → `adb tcpip` por Ethernet → 4) instalar APKs old |

## 3. Trabajo completado

### 3.1 Identificación y entorno
- HU identificado: Clarion IT Gen 5, Android 2.3.7 (API 10).
- Laptop: Intel BT con RFCOMM/PAN y puertos COM7/COM8 (SPP); Python 3.12.10,
  ADB 1.0.41, OpenJDK 17.0.20.1.
- Instalados `pyserial`, `androguard`; scripts `apk_analysis.py`, `apk_deep.py`
  ejecutados; informes `apk_report.txt`, `apk_report2.txt`, `apk_deep_report.txt`.

### 3.2 Análisis del APK
- **jadx v1.5.1** (en `jadx/`) descompiló exitosamente el APK v1.3.8.
- Código Java en `apk_extracted/v138_jadx/sources/`.
- **Protocolo Bluetooth reconstruido** (ver `protocolo_bt_hap.md`):
  - Framing HMSP: `int magic "HMSP" + short 0x0101 + int len + short msg_id +
    short campo3 + short campo4 + short flags + payload + short CRC-16/CCITT-FALSE`.
  - IDs de mensaje confirmados contra `PanAppManager.handleMessage()` (tabla
    completa en la bitácora de protocolo).
  - TCP/IP emulado sobre RFCOMM (MTU 536, TTL 55).
  - JsonMaker con payloads JSON; assets de certificados BKS en
    `apk_extracted/v138/assets/certs/` (gateway viaaq.net).
- **NUEVO (2026-12-22)**: estructura binaria exacta del msg 0x0014
  `HEAD_UNIT_INFORMATION_INDICATION` confirmada leyendo `f.java` línea 1027
  (método `k`): payload de **20 bytes binarios** (no JSON):
  `[0..4]` tipo HU (5 bytes ASCII), `[5..16]` serial (12 bytes),
  `[17..18]` bitmask templateInfo, `[19]` meterStatus. Detalle en
  `protocolo_bt_hap.md` sección 3.1.

### 3.3 Firmware ESP32 (emulador MIP)
- Sketch: `esp32_mip_emulator/esp32_mip_emulator.ino` + `config.h`.
- Compilado con `arduino-cli` v1.1.1 (`%TEMP%\opencode\arduino-cli-bin\`),
  core `esp32:esp32@3.3.12`, FQBN `esp32:esp32:esp32:PartitionScheme=huge_app`
  (sketch ~1.7 MB). Build en `%TEMP%\opencode\mip_build`.
- **Flasheado inicial por USB (COM4) exitoso**: 1,710,576 bytes, hash OK.
- Funcionalidad: WiFi STA (`Tatooine`) + AP fallback (`MIP-ESP32`, 192.168.4.1),
  HTTP server puerto 80 (dashboard + API), ArduinoOTA puerto 8266
  (clave `mip2017`, hostname `mip-esp32`), stack BT cliente ("MIP", PIN 0000),
  parser HMSP, log circular por HTTP.
- **v1.1.1 (2026-12-22)**:
  - `FW_VERSION` visible en `/api/status` y en el dashboard HTML.
  - **OTA por HTTP**: `POST /api/firmware` con header `X-Key: mip2017` y el
    `.bin` en el body (raw u octet-stream). Streaming por chunks vía
    `server.raw()` (RAW_START/RAW_WRITE/RAW_END) — no buffering el body
    completo en RAM (merged bin = 4 MB, heap ~250 KB).
    **Nota WebServer 3.x**: en la ruta raw NO se parsea la query string, por
    eso la clave va en header `X-Key` (la query `?key=` solo funciona con
    body multipart). Respaldo si ArduinoOTA (UDP) falla.
  - Decodificador de `0x0014` en `handleFrame()`: muestra
    `HU_INFO: tipo=… serial=… templates=0x… meter=…` (payload binario 20 B).
  - Reintento de conexión BT cada 30 s (antes 15 s) para dejar ventanas HTTP/OTA.

## 4. Estado ACTUAL (2026-12-22 ~14:00)

- ESP32 **en línea** en la red: IP `192.168.30.110`, WiFi `Tatooine`,
  RSSI -51 dBm. MAC `e4:65:b8:25:2e:80` (ESP32-D0WD-V3 rev 3.1, flash 4 MB).
- `/api/status` responde: "BT: esperando HU | WiFi: OK | IP: 192.168.30.110".
- El HU está en modo emparejamiento en el garage; el ESP32 intenta conectarse
  por RFCOMM cada 30 s ( firmware corregido en proceso de OTA ).

## 5. Problemas encontrados y soluciones

| Problema | Causa | Solución |
|----------|-------|----------|
| ESP32 inalcanzable tras desconectar USB | Alimentación insuficiente / boot loop | Reinicio de alimentación (desconectar/reconectar USB del auto) |
| `/api/log` y `/api/status` timeout intermitente | `connectToHU()` bloqueaba el loop (READY_TIMEOUT ~10-20 s por intento, sin ventanas libres) | Firmware corregido: `connectToHU()` se llama DESPUÉS de `server.begin()` y el reintento es cada 30 s |
| OTA falló con "No response from device" | Loop bloqueado en intento BT (firmware viejo aún corriendo) | Reintentos con `-t 60` hasta que el loop deje ventana |
| ArduinoOTA UDP: auth OK pero "No response" en 5/5 intentos (2026-12-22) | Invitación UDP autentica pero el canal TCP de datos no responde (BT bloqueando / red) | **Fallback OTA HTTP** en v1.1.0: `POST /api/firmware?key=mip2017` con `.bin` en el body (mismo servidor que ya funciona) |
| `espota.exe` no encontrado en `tools\` | La ruta real es `hardware\esp32\3.3.12\tools\espota.exe` | Usar ruta completa |
| `espota.exe -P mip2017` inválido | En esta versión `-P` es host_port; la clave va con `-a` | `espota.exe -i <IP> -p 8266 -a mip2017 -f <bin>` |
| `BluetoothSerial.setPin` / `connect` no compilaban | `setPin` exige 2 args; `connect(uint8_t[])` no acepta `const` | `setPin(HU_BT_PIN, 4)`; `static uint8_t huAddr[6]` (sin const) |

## 6. Pendientes / próximos pasos

1. **OTA del firmware corregido** (en curso): confirmar reboot y que el nuevo
   loop deja ventanas HTTP/OTA.
2. **Emparejamiento**: HU en modo pairing ↔ "MIP" (ESP32) con PIN `0000`;
   validar en log `[BT] Conectado al HU por RFCOMM` y captura del mensaje
   `HEAD_UNIT_INFORMATION_INDICATION` (0x0014, payload binario 20 bytes).
3. **Probar inyección de comandos**: `SEND 2001 {"data":{"text":"..."}}`
   (DISPLAY_TEXT_DATA) y/o PAN para `adb tcpip 5555` + sideload.
4. **Menú de ingeniería**: ver `menu_ingegneria.md` (checklist USB, build.prop,
   UART, sideload).
5. **SDP browse** del HU para listar servicios (confirmar si el HU también
   escucha o solo es cliente hacia la app).

## 7. Archivos clave del proyecto

| Archivo | Propósito |
|---------|-----------|
| `esp32_mip_emulator/esp32_mip_emulator.ino` | Firmware del emulador MIP |
| `esp32_mip_emulator/config.h` | Parámetros de red/BT/OTA |
| `protocolo_bt_hap.md` | Especificación del protocolo BT/MIP |
| `menu_ingegneria.md` | Checklist menú de ingeniería + sideload |
| `scan_esp32.py` | Escaneo paralelo de subred por `/api/status` |
| `esp32_web_capture.py` | Captura remota del log por HTTP |
| `esp32_capture.py` | Captura por USB serie |
| `apk_extracted/v138_jadx/sources/` | Código Java descompilado (jadx) |
| `BITACORA.md` | Este registro |

## 8. Comandos útiles

```powershell
# Compilar
& "$env:TEMP\opencode\arduino-cli-bin\arduino-cli.exe" compile --fqbn "esp32:esp32:esp32:PartitionScheme=huge_app" "C:\Users\ieyo\nissan pathfinder\esp32_mip_emulator" --output-dir "$env:TEMP\opencode\mip_build"

# OTA (nota: -a para clave, -p puerto del ESP32)
& "$env:LOCALAPPDATA\Arduino15\packages\esp32\hardware\esp32\3.3.12\tools\espota.exe" -i 192.168.30.110 -p 8266 -a mip2017 -f "$env:TEMP\opencode\mip_build\esp32_mip_emulator.ino.merged.bin"

# Repositorio remoto
# https://github.com/diegoosorno/nissan-pathfinder-mip (privado)
git push origin main

# Estado / log remotos
Invoke-RestMethod http://192.168.30.110/api/status
Invoke-RestMethod http://192.168.30.110/api/log

# OTA por HTTP (respaldo si ArduinoOTA UDP falla)
Invoke-RestMethod -Method Post http://192.168.30.110/api/firmware `
  -Headers @{"X-Key"="mip2017"} `
  -Body ([System.IO.File]::ReadAllBytes("$env:TEMP\opencode\mip_v111\esp32_mip_emulator.ino.bin")) `
  -ContentType "application/octet-stream"

# Escaneo de subred
python "C:\Users\ieyo\nissan pathfinder\scan_esp32.py"
```