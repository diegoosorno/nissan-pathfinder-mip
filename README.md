# OpenIT5 — Ecosistema Open-Source para Nissan e Infiniti IT Gen 5 (Pathfinder R52)

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Head%20Unit-IT%20Gen%205%20%7C%20Android%202.3.7%20(API%2010)%20x86-00b8e6.svg)](re_apks_fabrica.md)
[![Companion](https://img.shields.io/badge/Companion-Android%208--16%20(API%2026--34)-e87e3a.svg)](openit5_companion/)

**OpenIT5** es un ecosistema abierto para expandir de forma **100 % reversible** las unidades principales **Clarion / `DENSO_SD` IT Gen 5** (Intel Atom `x86` i686, 2 GB RAM, Host Linux `systemd` + Android 2.3.7 / API 10, App Garage / InTouch) presentes en vehículos **Nissan** (Pathfinder R52, Murano, Altima, Maxima, Frontier, Titan…) e **Infiniti** (Q50, Q60, QX60, QX80).

Nació de la ingeniería inversa en vivo de un **Nissan Pathfinder 2017 (Exclusive AWD R52)** sin modificar el módulo piggyback de Android Auto ni alterar ningún sistema OEM (cámara 360°, clima y controles de fábrica permanecen intactos).

---

## Arquitectura del ecosistema OpenIT5

```text
  GitHub Releases + catalog.json (Internet)
                 │ HTTPS
                 ▼
   ┌───────────────────────────────────────┐
   │  OpenIT5 Companion (Android 8–16)     │  ← Teléfono Android (sin root, sin ESP32)
   │  Pila SLIP/IPv4/TCP/HTTP en Java puro │    RFCOMM "MIP" (UUID 3d92d640-...)
   │  HAP :8080/:8090 · Store API :8088    │    IP túnel: 192.168.0.3
   └──────────────────┬────────────────────┘
                      │ Bluetooth Classic (RFCOMM "MIP" + RFC 1055 SLIP)
                      ▼
   ┌───────────────────────────────────────┐
   │  Head Unit Nissan/Infiniti IT Gen 5   │  ← 192.168.0.2 (Android 2.3.7 / x86)
   │  • OpenIT5 Store (.epk instalado 1x)  │    Descarga APKs + SHA-256 + PackageInstaller OEM
   │  • OpenIT5 Dash v2.2 (42 CAN + TPMS)  │    Lectura directa CAN-bus (Ygomi HAL, sin OBD-II)
   │  • OpenIT5 Inspector                  │
   └───────────────────────────────────────┘
```

### Componentes principales de OpenIT5

| Módulo | Paquete / Target | Descripción |
|---|---|---|
| [`openit5_store/`](openit5_store/) | `org.openit5.store` (API 10, `.epk`/`.apk`) | **Tienda comunitaria en el vehículo** (estética *Timeless Japanese Futurism*, ES/EN automático). Se instala **una sola vez** por USB FAT32 (`.epk`) y después descarga, verifica por SHA-256 e instala/actualiza apps vía Bluetooth desde `192.168.0.3:8088` usando el `PackageInstaller` nativo silencioso del HU. |
| [`openit5_companion/`](openit5_companion/) | `org.openit5.companion` (API 26–34, `.apk`) | **App puente para teléfono Android moderno.** Implementa en espacio de usuario (`SlipTcpStack.java`) la pila completa **RFC 1055 SLIP + IPv4 + ICMP + TCP/HTTP** sobre Bluetooth Classic RFCOMM `"MIP"`, atendiendo el handshake HAP OEM (`:8080`/`:8090`) y sirviendo el catálogo comunitario de GitHub Releases (`catalog.json`) + APKs locales en `:8088` sin necesidad de ESP32 ni USB. |
| [`dashboard_r52/`](dashboard_r52/) | `com.pathfinder.dashboardr52` (v2.2, API 10) | **OpenIT5 Dash (*Timeless Japanese Futurism*)** (ver [`dashboard_r52/README.md`](dashboard_r52/README.md)): vistas `CLÁSICA` y `ENHANCED` (Nissan 2025) con tacómetro a la izquierda y velocímetro `0–260 km/h` a la derecha, relojes analógicos de temperatura (`C–H`), vista **`TPMS`** con giro real de ruedas (`TYPE_STEERING_ANGLE = 25`), puertas y direccionales, pestaña **`RAW DATA`** con las **42 señales CAN**, `FACTORY SPECS` (`FactoryConfigProvider`), `ABOUT` (GPS nativo `"ivi"`, diagnóstico de sensores) e idioma ES/EN automático. |
| [`catalog.json`](catalog.json) | Schema v1 | **Catálogo comunitario de aplicaciones OpenIT5** (OpenIT5 Dash, OpenIT5 Store, OpenIT5 Inspector, AppGarage Dash y futuras contribuciones). |
| [`re_apks_fabrica.md`](re_apks_fabrica.md) | Documentación técnica | **Ingeniería inversa de `/system` (`p5`):** mapa completo de los **42 sensores CAN** (`Sensor.TYPE_*` `12..53`) en `sensors.default.so`, los 6 permisos `com.ygomi.permission.*` (`dangerous`), metadatos `ivi.*`, proveedor GPS `"ivi"`, `FactoryConfigProvider`, pantallas nativas Clarion y descubrimiento de `Term.apk`. |

### Inicio rápido OpenIT5 (instalación en el vehículo)

1. **Una sola vez por USB:** compila [`openit5_store/build.ps1`](openit5_store/build.ps1) (o descarga el release `openit5_store.epk`), cópialo a la raíz de una memoria USB FAT32 e instálalo desde **App Garage → App Garage Settings → Install App from USB**.
2. **En tu teléfono Android (8–16):** instala `openit5_companion.apk` (compilado con [`openit5_companion/build.ps1`](openit5_companion/build.ps1)), empareja el teléfono por Bluetooth con el vehículo y activa el puente MIP.
3. **Sin volver a usar USB:** abre **OpenIT5 Store** en la pantalla del vehículo, pulsa **ACTUALIZAR** e instala o actualiza **OpenIT5 Dash** y cualquier app del catálogo comunitario directamente por Bluetooth.

```powershell
# Compilar aplicaciones OpenIT5 (Java puro, sin Gradle ni Android Studio)
powershell -ExecutionPolicy Bypass -File .\dashboard_r52\build.ps1
powershell -ExecutionPolicy Bypass -File .\openit5_store\build.ps1
powershell -ExecutionPolicy Bypass -File .\openit5_companion\build.ps1
```

---

## Investigación Pathfinder 2017 (R52), Puente ESP32, VM y Mapas SD

Todo el trabajo base de ingeniería inversa, hardware ESP32, emulación offline y diagnóstico permanece integrado en este repositorio:

### Enfoques verificados en vivo

- **Apps nativas por USB (`App Garage` `.epk`):** el menú *App Garage → App Garage Settings → Install App from USB* acepta paquetes `.epk` cifrados con el certificado público OBU `IT5.YGOMI.COM CA` desde una USB FAT32 — permite ejecutar apps Android 2.3.7 (Java puro / x86) de forma 100 % reversible y leer las 42 señales CAN-bus (`Ygomi`) sin dongle OBD-II.
- **Puente inalámbrico de consola (`ESP32` + Bluetooth SLIP):** el firmware ESP-IDF ([`esp32_mip_idf/`](esp32_mip_idf/)) emula un Smartphone completo (HFP + A2DP + SDP `"MIP"` 128-bit) y levanta una interfaz IPv4 SLIP (`192.168.0.3/24` ↔ HU `192.168.0.2`) con puente TCP bidireccional (`SLIP :9009 ↔ WiFi :9010`). Combinado con [`pathfinder_inspector/`](pathfinder_inspector/) y [`hu_console.py`](hu_console.py), permite consola interactiva `/system/bin/sh` desde la PC por WiFi.
- **Red directa de alta velocidad:** el kernel (`2.6.37.6 i686`) ya trae cargados `cdc_ether` + `usbnet` + `connmand`, y `/usr/sbin/sshd` ya escucha en `0.0.0.0:22`. Especificación completa del protocolo BT/SLIP/HMSP en [`protocolo_bt_hap.md`](protocolo_bt_hap.md).
- **Emulación offline en PC (`QEMU x86`):** [`run_pathfinder_vm.py`](run_pathfinder_vm.py) levanta una imagen local del sistema en modo `-snapshot` (solo lectura) con consola serie `/dev/ttyUSB0` en `127.0.0.1:2323` y port-forward SSH `127.0.0.1:2222 -> 192.168.3.55:22`.

---

## Contenido del repositorio

| Archivo / carpeta | Descripción |
|---|---|
| `catalog.json` | Catálogo comunitario OpenIT5 (schema v1) consumido por OpenIT5 Companion y Store |
| `openit5_store/` | **OpenIT5 Store (API 10, `.epk`/`.apk`):** cliente de tienda en el head unit con descarga por Bluetooth SLIP, verificación SHA-256 e instalación silenciosa OEM |
| `openit5_companion/` | **OpenIT5 Companion (API 26–34, `.apk`):** app Android puente con pila SLIP/IPv4/TCP/HTTP en Java puro (`SlipTcpStack.java`) sobre RFCOMM `"MIP"` |
| `dashboard_r52/` | **OpenIT5 Dash (v2.2, API 10, `.epk`/`.apk`):** tablero *Timeless Japanese Futurism* (Clásica / Enhanced), tacómetro izq. + `0–260 km/h` der., relojes analógicos de temperatura, TPMS, 42 señales CAN, Factory Specs y diagnóstico About |
| `re_apks_fabrica.md` | Ingeniería inversa completa de `/system` (`p5`): 58 APKs, HAL `sensors.default.so` (42 sensores CAN), permisos `com.ygomi.permission.*`, GPS `"ivi"`, `FactoryConfigProvider` y `Term.apk` |
| `BITACORA.md` | Log cronológico completo: objetivos, decisiones, hitos, problemas y soluciones |
| `CONTRIBUTING.md` | Guía de contribución (ES/EN): añadir apps a `catalog.json`, enviar perfiles CAN por vehículo y reglas de seguridad/privacidad |
| `LICENSE` | Licencia MIT (`Copyright (c) 2026 OpenIT5 Contributors`) |
| `protocolo_bt_hap.md` | Especificación del protocolo BT/MIP (SLIP RFC 1055, framing HMSP, handshakes `0x8001`–`0x8003`, msg `0x0014` HU_INFO, mensajes binarios) |
| `menu_ingenieria.md` | Menú de ingeniería, `build.prop`, UART y checklist de sideload |
| `esp32_mip_idf/` | **Firmware principal ESP-IDF 5.3.1 (v2.3.0-idf, PlatformIO):** emulador completo de Smartphone (`CoD 0x5A020C`, A2DP Source, HFP AG, servidor RFCOMM `"MIP"` + UUID SDP 128-bit), interfaz LwIP SLIP (`192.168.0.3/24`), servidor HAP `:8080`/`:8090`, proxy SOCKS4/5 `:1080`, puente TCP `:9009<->:9010` y OTA nativo con rollback |
| `pathfinder_inspector/` | **OpenIT5 Inspector (v1.2, API 10, `.epk`/`.apk`) + `build.ps1`:** diagnóstico de arquitectura, red/USB, sensores CAN-bus `Ygomi`, envío de reportes y consola `/system/bin/sh` vía puente ESP32 (empaquetada en `.epk` para USB FAT32) |
| `hu_console.py` | Cliente PC del puente ESP32 `:9010` (guarda reportes `pathfinder_inspector_report.txt` y abre terminal interactiva `/system/bin/sh`) |
| `run_pathfinder_vm.py` | Lanzador QEMU x86 (`-snapshot` solo lectura) para emulación offline con consola `:2323` y SSH `:2222` |
| `esp32_mip_emulator/` | Firmware Arduino legacy (v1.3.0, SPP estándar `0x1101`) |
| `deploy.ps1` | Automatización de compilación, USB upload y OTA HTTP (`-Target Idf` por defecto o `-Target Arduino`) |
| `requirements.txt` | Dependencias Python (`pyserial`, `androguard`) |
| `apk_analysis.py`, `apk_deep.py` | Análisis estático de APKs NissanConnect con androguard |
| `apk_report*.txt`, `apk_deep_report.txt` | Resultados del análisis de la app NissanConnect |
| `esp32_capture.py`, `esp32_web_capture.py`, `scan_esp32.py` | Captura de logs por USB serial, HTTP incremental (`/api/log?since=`) y escaneo de subred |
| `backup_sd.ps1` | Imagen 1:1 (raw) de la SD del HU: maestra solo-lectura + copia de trabajo para ingeniería inversa + metadatos + verificación opcional (`-Verify`) |
| `com.nissan.nissanconnect_*.apk` | APKs de referencia analizados (v1.3.8 API 10, v1.5.0 API 16) |
| `apk_extracted/` | APK desempaquetada + fuentes Java decompiladas (jadx) |

---

## Firmware ESP32 principal (`esp32_mip_idf/`, v2.3.0-idf)

- **Configuración local:** copia `esp32_mip_idf/main/config.h.example` a `esp32_mip_idf/main/config.h` (ignorado por Git) y define WiFi, IP/hostname del ESP32, MAC del HU y clave OTA.
- **Emulador completo de Smartphone:** CoD `0x5A020C`, SSP DisplayYesNo auto-confirm + PIN `0000`, A2DP Source, HFP AG con respuestas AT completas, servidor RFCOMM `"MIP"` (sin ERTM) y registro SDP 128-bit (`3d92d640-ad7f-11e0-b780-0002a5d5c51b`).
- **Túnel SLIP + HAP + SOCKS4/5 + Puente Consola:** interfaz LwIP `sl0` en `192.168.0.3/24`, servidor HTTP HAP (`:8080`, `:8090`), proxy SOCKS4/5 (`:1080`), puente TCP bidireccional (`SLIP :9009 <-> WiFi :9010` para `hu_console.py`) y fallback HMSP (`0x484D5350`).
- **HTTP puerto 80 & OTA nativo:** dashboard `/`, `/api/status`, `/api/status.json`, `/api/log[?since=N]`, `POST /api/hu/probe`, `POST /api/hap/config`, y OTA streaming `POST /api/firmware` (particiones duales de 1.93 MB con protección anti-rollback).

### Compilación y despliegue rápido (ESP32)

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

---

## Contribuir y Licencia

- **Contribuciones:** consulta [`CONTRIBUTING.md`](CONTRIBUTING.md) para agregar nuevas apps a [`catalog.json`](catalog.json) o enviar perfiles de compatibilidad CAN-bus de otros modelos Nissan / Infiniti IT Gen 5.
- **Licencia:** distribuido bajo licencia **MIT** ([`LICENSE`](LICENSE)).
- **Aviso de seguridad:** este proyecto es software comunitario independiente no afiliado a Nissan Motor Co., Ltd., Infiniti ni Clarion. Todas las instalaciones son reversibles; prueba siempre con el vehículo estacionado de forma segura.
