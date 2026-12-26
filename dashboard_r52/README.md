# OpenIT5 Dash (`com.pathfinder.dashboardr52`, v2.2 — *Timeless Japanese Futurism*)

Native automotive gauge cluster and telemetry app for **Nissan Pathfinder 2017 (R52, IT Gen 5 / `DENSO_SD`)** and compatible Nissan / Infiniti IT Gen 5 head units. Designed around Nissan's modern *Timeless Japanese Futurism* aesthetic (obsidian canvas, subtle *Andon* glow, *Kumiko* geometric pattern, ice cyan and *Akatsuki* copper accents) in **pure Java** for **Android 2.3.7 (API 10)** at `800×480` WVGA landscape.

Includes automatic bilingual UI localization (**English / Spanish**) matching the vehicle's system language.

---

## Views

1. **`CLUSTER` / `TABLERO` (instant `CLASSIC` ↔ `ENHANCED` toggle):**
   - **Classic view:** Left tachometer (`0–8 ×1000 RPM`, `6500 RPM` redline, automatic subscription watchdog, `POWER/TORQUE` fallback) and right speedometer (`0–260 km/h`), live calibrated gear indicator (`1=P, 2=R, 3=N, 4=D, 6=L` plus raw `CAN:` value), odometer, DTE, and bottom *Horizon* bar with **2 analog temperature dials** (coolant `C–H` and oil `C–H`) plus a 2×2 telemetry grid.
   - **Enhanced view:** Futuristic lateral parenthesis arcs (RPM/torque left, `0–260 km/h` right) framing a top-down vehicle silhouette with live turning front wheels, 4-wheel TPMS micro-labels, horizon divider, and 2 lower analog temperature dials.
2. **`TPMS` (bird's-eye SUV view):**
   - Top-down silhouette with cyan rim glow, **front wheels rotating with real steering direction** (`TYPE_STEERING_ANGLE = 25`), headlights (`ILLUMI 27` / `IOP_ILL 53` / `uiMode`), open doors (`DOOR_SW 50`), and turn signals (`FLASH_INDICATOR 51`).
   - **4 individual TPMS HUD cards** (`FL`, `FR`, `RL`, `RR`) displaying PSI, kPa, and bar, a G-Force meter, and diagnostic footer (`HB(45)` + native status).
3. **`RAW DATA` (diagnostics & settings):**
   - **`DEMO: ON/OFF`**, **`THEME: AUTO / NIGHT / DAY`**, and **`FACTORY SPECS`** reload controls.
   - Compact 1-line-per-sensor matrix for all **42 CAN-bus signals (`TYPE 12..53`)** with **`ACTIVE ONLY`** filter, **`FACTORY SPECS`** (`FactoryConfigProvider`), and **`ABOUT`** (native `"ivi"` GPS, sensor diagnostics, and head unit hardware info).

---

## Installation

- **Recommended (wireless):** Install directly from **OpenIT5 Store** via **OpenIT5 Companion**.
- **USB (`.epk`):** Copy `dashboard_r52/build/dashboard_r52.epk` to the root of a **FAT32** USB drive and install from **App Garage → App Garage Settings → Install App from USB**.

---

## Building Locally

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\dashboard_r52\build.ps1
# Outputs:
#   dashboard_r52/build/dashboard_r52.apk
#   dashboard_r52/build/dashboard_r52.epk
```
