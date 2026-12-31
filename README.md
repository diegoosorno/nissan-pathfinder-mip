# OpenIT5 — Open-Source App Store & Ecosystem for Nissan & Infiniti IT Gen 5

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Head Unit](https://img.shields.io/badge/Head%20Unit-IT%20Gen%205%20%7C%20Android%202.3.7%20(API%2010)%20x86-00b8e6.svg)](docs/IT5_PLATFORM_API.md)
[![Companion](https://img.shields.io/badge/Companion-Android%208--16%20(API%2026--34)-e87e3a.svg)](openit5_companion/)

**OpenIT5** is an open-source application store and native app ecosystem for **Clarion / `DENSO_SD` IT Gen 5** head units (Intel Atom `x86` i686, Android 2.3.7 / API 10, `800×480` WVGA, **App Garage / InTouch**) found in **Nissan** (Pathfinder R52, Murano, Altima, Maxima, Frontier, Titan, Armada, GT-R) and **Infiniti** (Q50, Q60, Q70, QX60, QX80) vehicles.

Every app is **100% reversible** at the Android application layer—OEM camera 360°, climate controls, steering wheel buttons, and factory systems remain untouched.

---

## Architecture

```text
  GitHub Releases + catalog.json (Internet)
                 │ HTTPS
                 ▼
   ┌──────────────────────────────────────────┐
   │  OpenIT5 Companion (Android 8–16)        │  No root, no extra hardware
   │  Pure-Java SLIP/IPv4/ICMP/TCP/HTTP stack │  RFCOMM "MIP" (UUID 3d92d640-...)
   │  HAP :8080/:8090 · Store/Weather :8088    │  Tunnel IP: 192.168.0.3
   └──────────────────┬───────────────────────┘
                      │ Bluetooth Classic (RFCOMM "MIP" + RFC 1055 SLIP)
                      ▼
   ┌──────────────────────────────────────────┐
   │  Nissan / Infiniti IT Gen 5 Head Unit    │  192.168.0.2 (Android 2.3.7 / x86)
   │  • OpenIT5 Store (.epk installed once)   │  Downloads APKs + SHA-256 + OEM installer
   │  • OpenIT5 Dash v2.3 (5 skins, 42 CAN)   │  Direct CAN-bus via Ygomi HAL (no OBD-II)
   │  • OpenIT5 Inspector v1.2 (diagnostics)  │  System, network, USB & sensor inspector
   └──────────────────────────────────────────┘
```

## Components

| Module | Package / Target | Description |
|---|---|---|
| [`openit5_store/`](openit5_store/) | `org.openit5.store` v1.0 (API 10, `.epk`/`.apk`) | **Community app store on the head unit** (*Timeless Japanese Futurism* UI, auto ES/EN). Install once via FAT32 USB (`.epk`), then browse, download, verify SHA-256, and silently install/update apps over Bluetooth from `192.168.0.3:8088`. |
| [`openit5_companion/`](openit5_companion/) | `org.openit5.companion` v1.3 (API 26–34, `.apk`) | **Modern Android companion bridge.** Pure-Java userspace **RFC 1055 SLIP + IPv4 + ICMP + TCP/HTTP** stack (`SlipTcpStack.java`) over Bluetooth Classic RFCOMM `"MIP"`, handling HAP (`:8080`/`:8090`), syncing GitHub Releases (`catalog.json`), caching APKs offline, proxying `/api/weather` (Open-Meteo), bridging **Now Playing** (`/api/media`, `/api/media/art`, `/api/media/cmd` via `NotificationListenerService`), self-updating in-app (`UPDATE`), and sideloading `+ LOCAL APK` files on `:8088`. |
| [`openit5_media/`](openit5_media/) | `org.openit5.media` v1.0 (API 10, `.epk`/`.apk`) | **OpenIT5 Now Playing** live media controller via Companion (`/api/media*`): dynamic album art tint, 200×200 artwork over SLIP, seek bar, `-15s`/`+15s`, volume/source controls, CAN night dimming, steering/media keys, and offline Demo mode. |
| [`openit5_offroad/`](openit5_offroad/) | `org.openit5.offroad` v1.0 (API 10, `.epk`/`.apk`) | **OpenIT5 Off-Road & Towing** 100% offline telemetry: Pitch/Roll inclinometer with zero calibration & peak hold, live turning front wheels, GPS `"ivi"` compass/altitude, towing thermal gauges, axle TPMS delta, live CAN checks, and 6-item pre-trip checklist. |
| [`openit5_launcher/`](openit5_launcher/) | `org.openit5.launcher` v1.0 (API 10, `.epk`/`.apk`) | **OpenIT5 Launcher** reversible cockpit launcher for testing App Garage replacement: Now Playing & CAN widgets, 3-tab paged deck (`OPENIT5`, `OEM / AUTO`, `ALL APPS`), opt-in `.HomeAlias` (disabled by default), and permanent 1-tap `APP GARAGE` return button. |
| [`openit5_maps/`](openit5_maps/) | `org.openit5.maps` v1.0 (API 10, `.epk`/`.apk`) | **OpenIT5 Maps** offline moving-map navigator: reads `.mbtiles`, offline POIs, and `.gpx` directly from FAT32 USB (zero `/data` map usage) with native `"ivi"` GPS, CAN HUD, favorites, GPX recorder/viewer, and PC packager tool. |
| [`openit5_weather/`](openit5_weather/) | `org.openit5.weather` v1.0 (API 10, `.epk`/`.apk`) | **OpenIT5 Weather** offline-first automotive weather via OpenIT5 Companion (`/api/weather` Open-Meteo proxy): native `"ivi"` GPS, 45 km ahead-on-route forecast, CAN night dimming, driving advisories, and ES/EN UI. |
| [`dashboard_r52/`](dashboard_r52/) | `com.pathfinder.dashboardr52` v2.3 (API 10, `.epk`/`.apk`) | **OpenIT5 Dash** multi-skin cluster: 5 selectable skins (`CLASSIC`, `ENHANCED`, `PF 2026`, `NISMO GT`, `80s VFD`) with persistent skin picker, bird's-eye **`TPMS`** with live steering wheels, **`RAW DATA`** (42 CAN signals), `FACTORY SPECS`, `ABOUT` (native `"ivi"` GPS), and automatic ES/EN localization. |
| [`pathfinder_inspector/`](pathfinder_inspector/) | `com.pathfinder.inspector` v1.2 (API 10, `.epk`/`.apk`) | **OpenIT5 Inspector**: head unit diagnostics for CPU/OS, network interfaces & ports, USB mounts, all exposed `SensorManager` CAN signals, installed apps/binaries, and optional MIP TCP host report/shell (`192.168.0.3:9009`). |
| [`catalog.json`](catalog.json) | Schema v1 | Community app catalog consumed by **OpenIT5 Companion** and **OpenIT5 Store**. |
| [`docs/IT5_PLATFORM_API.md`](docs/IT5_PLATFORM_API.md) | Developer Reference | IT Gen 5 platform specs: 42 CAN-bus `Sensor.TYPE_* 12..53` table, 6 `com.ygomi.permission.*` permissions, `ivi.*` metadata, `"ivi"` GPS, `FactoryConfigProvider`, and silent `PackageInstaller`. |

---

## Quick Start

1. **One-time USB install:** Download `openit5_store.epk` from **GitHub Releases** (or build it locally), copy it to the root of a **FAT32** USB drive, and install it on the head unit via **App Garage → App Garage Settings → Install App from USB**.
2. **Install the Companion app:** Install `openit5_companion.apk` on your Android phone (Android 8–16), tap **SYNC GITHUB** while online, pair your phone with the vehicle over Bluetooth Classic, and tap **START BRIDGE**.
3. **Go wireless:** Open **OpenIT5 Store** on the head unit, tap **REFRESH**, and install or update **OpenIT5 Dash**, **OpenIT5 Inspector**, or any local/community APK directly over Bluetooth.

---

## Building from Source (No Gradle / No Android Studio)

### Prerequisites
- **OpenJDK 17** (`javac`, `keytool`)
- **Android SDK** command-line tools (`build-tools;34.0.0`, `platforms;android-34`)
- **Python 3** + `cryptography` (for `.epk` packaging)
- External `appgarage-dash/tools/epk_tool.py` and `appgarage-dash/keys/obu_cert.pem` (`IT5.YGOMI.COM CA`) placed alongside the repo root for `.epk` output

### Build All Release Artifacts

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build_release.ps1
# Outputs all signed .apk/.epk binaries and SHA256SUMS.txt into release_dist/
```

### Build Individual Apps

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_store\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_companion\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_maps\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_weather\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_media\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_offroad\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_launcher\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\dashboard_r52\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\pathfinder_inspector\build.ps1
```

> Local `*/build/`, `*/keystore.ks`, and `release_dist/` directories are excluded by [`.gitignore`](.gitignore). Keep your `keystore.ks` files safe so future builds update existing installs in place.

---

## Repository Layout

| Path | Description |
|---|---|
| `openit5_store/` | OpenIT5 Store head unit app (API 10, pure Java) |
| `openit5_companion/` | OpenIT5 Companion Android bridge & release cache (API 26–34, pure Java) |
| `openit5_maps/` | OpenIT5 Maps v1.0 offline MBTiles/GPX/POI navigator & PC packager (API 10, pure Java) |
| `openit5_weather/` | OpenIT5 Weather v1.0 automotive weather app via Companion `/api/weather` (API 10, pure Java) |
| `openit5_media/` | OpenIT5 Now Playing v1.0 media controller & album art display via Companion `/api/media*` (API 10, pure Java) |
| `openit5_offroad/` | OpenIT5 Off-Road & Towing v1.0 offline inclinometer, steering, compass & towing telemetry (API 10, pure Java) |
| `openit5_launcher/` | OpenIT5 Launcher v1.0 reversible cockpit launcher & OEM App Garage alternative (API 10, pure Java) |
| `dashboard_r52/` | OpenIT5 Dash v2.3 multi-skin cluster & TPMS app (API 10, pure Java) |
| `pathfinder_inspector/` | OpenIT5 Inspector v1.2 system/network/CAN diagnostic app (API 10, pure Java) |
| `docs/IT5_PLATFORM_API.md` | Developer reference for IT Gen 5 CAN sensors, permissions, metadata, and OEM APIs |
| `catalog.json` | Community app catalog (schema v1) |
| `build_release.ps1` | Unified build & checksum packager for all OpenIT5 apps |
| `CONTRIBUTING.md` | Guide for adding apps to `catalog.json` and submitting vehicle CAN profiles |
| `LICENSE` | MIT License |

---

## Contributing & License

- **Contributions:** See [`CONTRIBUTING.md`](CONTRIBUTING.md) to add an app to [`catalog.json`](catalog.json) or share a verified Nissan / Infiniti CAN-bus profile.
- **License:** Distributed under the **MIT License** ([`LICENSE`](LICENSE)).
- **Disclaimer:** OpenIT5 is an independent community project not affiliated with Nissan Motor Co., Ltd., Infiniti, or Clarion. Always test while safely parked.
