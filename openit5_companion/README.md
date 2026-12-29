# OpenIT5 Companion (Android 8–16)

Modern Android companion app (API 26–34) that acts as a **Bluetooth Classic RFCOMM MIP + SLIP/IPv4/TCP** bridge and **GitHub Releases** cache for **Nissan / Infiniti IT Gen 5** (Android 2.3.7) head units.

No root, no extra hardware, and no USB drives required: install and update apps in **OpenIT5 Store** directly from your phone over Bluetooth.

---

## Link Architecture

- **Bluetooth Classic transport:** RFCOMM server `"MIP"` using UUID `3d92d640-ad7f-11e0-b780-0002a5d5c51b`.
- **Userspace SLIP + IPv4 + ICMP + TCP/HTTP stack ([`SlipTcpStack.java`](src/org/openit5/companion/SlipTcpStack.java)):**
  - Phone tunnel IP: `192.168.0.3`
  - Head unit tunnel IP: `192.168.0.2`
  - **HAP ports `:8080` / `:8090`:** respond to `headUnitInformation` and `handsetProfile` requests to keep the OEM MIP/SLIP session alive.
  - **OpenIT5 Store API port `:8088`:**
    - `GET /api/ping` — bridge health check (`"weather":true`)
    - `GET /api/catalog` — combined catalog (GitHub Releases + local APKs)
    - `GET /api/download/<id>` — streams the `.apk` with `X-APK-SHA256` header
    - `GET /api/weather?lat=..&lon=..&units=metric|imperial[&ahead_lat=..&ahead_lon=..]` — proxies Open-Meteo (no API key) with 10-minute in-memory cache and returns compact JSON for **OpenIT5 Weather**

---

## Building from Source (No Gradle)

Requires OpenJDK 17 and Android SDK (`build-tools;34.0.0`, `platforms;android-34`). From the repository root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_companion\build.ps1
```

Signed APK output (v1 + v2 + v3, Android 8–16):

`openit5_companion/build/openit5_companion.apk`

---

## Installing on Android 8–16

1. **Via ADB:**
   ```powershell
   adb install -r .\openit5_companion\build\openit5_companion.apk
   ```
2. **Or copy the `.apk` to the phone** and open it from your file manager (allow *"Install unknown apps"* when prompted).

---

## Runtime Permissions

When tapping **START BRIDGE**, the app requests required permissions automatically:

| Permission | Android Version | Purpose |
|---|---|---|
| `BLUETOOTH_CONNECT` | Android 12+ (API 31+) | Open the RFCOMM `"MIP"` server and accept the head unit connection |
| `BLUETOOTH_SCAN` | Android 12+ (API 31+) | Bluetooth Classic discovery/state compatibility |
| `POST_NOTIFICATIONS` | Android 13+ (API 33+) | Display the persistent `connectedDevice` foreground service notification |
| `INTERNET` | All | Fetch `catalog.json` and download `.apk` assets from GitHub Releases |
| `REQUEST_INSTALL_PACKAGES` | Android 8+ (API 26+) | Install self-updates of **OpenIT5 Companion** via Android `PackageInstaller` |

> **Battery tip (Android 14+):** For uninterrupted background bridging on longer drives, set *Settings → Apps → OpenIT5 Companion → App battery usage → Unrestricted*.

---

## Pairing & Usage

1. **Sync while online (Wi-Fi or mobile data):**
   - Open **OpenIT5 Companion** and tap **SYNC GITHUB** to pull `catalog.json` and latest release metadata.
   - Tap **CACHE APK** on each app you want cached locally (validates package metadata via `PackageManager` and computes `SHA-256`).
2. **Pair over Bluetooth Classic:**
   - Pair your phone with the Nissan/Infiniti head unit in standard Android Bluetooth settings.
3. **Start the bridge:**
   - Tap **START BRIDGE**. When the head unit connects, **RX FRAMES / TX FRAMES** and **PROTOCOL LOG** show HAP (`:8080`) and **OpenIT5 Store** (`:8088`) traffic.
4. **Install from the vehicle screen:**
   - Open **OpenIT5 Store**, select an app, and tap **INSTALL**. The store downloads over `http://192.168.0.3:8088/api/download/<id>`, verifies `SHA-256`, and launches the silent OEM installer.

---

## In-App Updates (`UPDATE`)

Starting with **v1.1**, **OpenIT5 Companion** can update itself from GitHub Releases without ADB or manual file downloads:

1. Tap **`UPDATE`** while online.
2. Companion checks the latest release of `diegoosorno/nissan-pathfinder-mip` for `openit5_companion*.apk` and `SHA256SUMS.txt`.
3. It downloads the APK to app cache, verifies **SHA-256** (when `SHA256SUMS.txt` is present), and checks `packageName` and `versionCode` (higher than installed).
4. On first use, Android may prompt you to allow *"Install unknown apps"* for **OpenIT5 Companion**; enable it and tap **`UPDATE`** again.
5. Android's system `PackageInstaller` dialog asks you to confirm the upgrade.

> **Requirement:** Published releases must be signed with the same `openit5_companion/keystore.ks` so Android accepts the in-place upgrade.

---

## Local APK Sideloading (`+ LOCAL APK`)

Push any `.apk` stored on your phone directly to the head unit:

1. Tap **`+ LOCAL APK`**.
2. Pick an `.apk` via the Android file picker.
3. Companion validates the archive, extracts name, `packageName`, `versionName`, `versionCode`, and `SHA-256`, and lists it with a **`LOCAL`** badge (`local-<name>`).
4. It immediately appears in **OpenIT5 Store** on the head unit ready to install.
5. Tap **`DELETE`** on the card to remove it when no longer needed.

---

## Custom Catalog URL (`CATALOG URL`)

Default catalog:

`https://raw.githubusercontent.com/diegoosorno/nissan-pathfinder-mip/main/catalog.json`

Tap **`CATALOG URL`** to point to a fork or custom JSON endpoint. An embedded fallback catalog of core OpenIT5 apps is included for offline first launch.
