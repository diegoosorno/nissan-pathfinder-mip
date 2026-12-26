# OpenIT5 Inspector (`com.pathfinder.inspector`, v1.2)

Pure-Java Android 2.3.7 (API 10) diagnostic utility for **Nissan and Infiniti IT Gen 5** head units. Inspects system architecture, network interfaces, USB mounts, and live CAN-bus sensors—reversible and requiring no system modifications.

---

## Features

- **`SYSTEM`:** CPU architecture (`i686`/`x86`), `/proc/cpuinfo`, `/proc/meminfo`, `uname -a`, screen resolution, `id`, `su`/`busybox` availability, and `getprop`.
- **`NET/USB`:** Network interfaces (`lo`, `navi0`, `audio0`, `sl0`), routing table, decoded listening TCP sockets (`/proc/net/tcp`), loaded kernel modules (`/proc/modules`), USB devices, `/proc/mounts`, and `/dev/tty*`.
- **`SENSORS`:** Live readout of all sensors exposed by `SensorManager`, including Ygomi CAN-bus signals (`com.ygomi.permission.IVI_CAN_READ`).
- **`APPS/BIN`:** Binaries in `/system/bin` and `/system/xbin`, running processes (`ps`), and installed packages.
- **`TCP PROBE`:** Checks TCP connectivity to localhost, `192.168.0.2`, and the MIP/SLIP host (`192.168.0.3` HAP `:8080` and **OpenIT5 Store API `:8088`**).
- **`ENVIAR PC` / `CONSOLA PC`:** Optional report upload and interactive `/system/bin/sh` session over a MIP TCP host listener on `192.168.0.3:9009`.
- **`USB`:** Attempts to write a diagnostic report to writable mounted storage.

---

## Installation

- **Recommended (wireless):** Install directly from **OpenIT5 Store** via **OpenIT5 Companion**.
- **USB (`.epk`):** Copy `pathfinder_inspector/build/pathfinder_inspector.epk` to the root of a **FAT32** USB drive and install from **App Garage → App Garage Settings → Install App from USB**.

---

## Building Locally

### Prerequisites
- OpenJDK 17 (`javac`, `keytool`)
- Android SDK (`build-tools;34.0.0`, `platforms;android-34`)
- Python 3 + `cryptography`
- External `appgarage-dash/tools/epk_tool.py` and `appgarage-dash/keys/obu_cert.pem`

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\pathfinder_inspector\build.ps1
# Outputs:
#   pathfinder_inspector/build/pathfinder_inspector.apk
#   pathfinder_inspector/build/pathfinder_inspector.epk
```

> `build/` and `keystore.ks` are gitignored. Preserve your local `keystore.ks` so newer builds with a higher `versionCode` update in place.
