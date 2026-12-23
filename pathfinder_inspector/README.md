# Pathfinder Inspector (`com.pathfinder.inspector`, v1.1)

Aplicación Android 2.3.7 (API 10, Java puro sin librerías nativas) diseñada para
instalarse de forma nativa y reversible en el head unit **Nissan Pathfinder 2017 (IT Gen 5)**
mediante **App Garage → App Garage Settings → Install App from USB** (paquete `.epk`).

## Funcionalidades
- **`SISTEMA`:** arquitectura de CPU (`i686`/`x86`), `/proc/cpuinfo`, `/proc/meminfo`,
  `uname -a`, resolución de pantalla, `id`, verificación de `su`/`busybox` y `getprop`.
- **`RED/USB`:** interfaces de red (`lo`, `navi0`, `audio0`, `sl0`), rutas, puertos TCP
  en escucha decodificados (`/proc/net/tcp`), módulos del kernel (`/proc/modules`),
  drivers USB (`cdc_ether`, `usbnet`, etc.), dispositivos USB, `/proc/mounts` y `/dev/tty*`.
- **`SENSORES`:** lectura en vivo de todos los sensores expuestos por `SensorManager`
  (incluyendo señales CAN-bus `Ygomi` con permiso `com.ygomi.permission.IVI_CAN_READ`).
- **`APPS/BIN`:** binarios en `/system/bin` y `/system/xbin`, procesos (`ps`) y paquetes.
- **`ENVIAR PC`:** envía el reporte completo por TCP hacia el puente del ESP32
  (`192.168.0.3:9009` ↔ WiFi `:9010`), recibido y guardado automáticamente por `hu_console.py`.
- **`CONSOLA PC`:** abre una sesión interactiva `/system/bin/sh` hacia `192.168.0.3:9009`
  accesible desde la PC con `python hu_console.py`.
- **`USB`:** intenta guardar copia local en montajes escribibles (nota: en Pathfinder
  la USB FAT32 se monta en `/data/system/tmp/sdb1` con `fmask=0022` de `root`, por lo que
  la ruta recomendada de extracción es `ENVIAR PC`).

## Compilación y empaquetado `.epk`

Requisitos:
- OpenJDK 17 (`javac`, `keytool`)
- Android SDK command-line tools (`build-tools;34.0.0`, `platforms;android-34`)
- Python 3 + `cryptography`
- `appgarage-dash/tools/epk_tool.py` y `appgarage-dash/keys/obu_cert.pem` (`IT5.YGOMI.COM CA`)

```powershell
.\pathfinder_inspector\build.ps1
# Genera: pathfinder_inspector/build/pathfinder_inspector.epk
```

> `build/` y `keystore.ks` están ignorados en `.gitignore`. Conserva tu `keystore.ks`
> local para que las actualizaciones con mayor `versionCode` se instalen encima sin
> desinstalar la app previa.
