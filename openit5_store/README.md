# OpenIT5 Store (`org.openit5.store`, v1.0)

Open-source community app store for **Nissan and Infiniti IT Gen 5 (Clarion / `DENSO_SD` — App Garage)** head units. Browse, install, update, and uninstall native head unit applications **without using a USB drive again** after the initial one-time setup.

Styled after Nissan's *Timeless Japanese Futurism* aesthetic (obsidian, ice cyan, and *Akatsuki* copper) with automatic bilingual runtime localization (**English / Spanish**) matching the vehicle's system language.

---

## Architecture

`OpenIT5 Store` is written in **pure Java for Android 2.3.7 (API 10)**, compiled to Dalvik DEX `035` with zero third-party dependencies or native `.so` libraries.

```text
+-----------------------------------+        Bluetooth MIP / SLIP         +------------------------------------+
|           Android Phone           |       (IPv4 192.168.0.3:8088)       |    Nissan / Infiniti Head Unit     |
|         OpenIT5 Companion         | <---------------------------------> |           OpenIT5 Store            |
|  - Syncs GitHub Releases          |    GET /api/catalog                 |  - CompanionClient (HTTP/1.1)      |
|  - Caches APKs / local sideload   |    GET /api/download/<appId>        |  - Streaming SHA-256 verification  |
|  - Serves catalog + X-APK-SHA256  |                                     |  - Silent OEM PackageInstaller     |
+-----------------------------------+                                     +------------------------------------+
```

### Key Classes

- **[`MainActivity.java`](src/org/openit5/store/MainActivity.java):**
  - **`STORE` tab:** Lists remote catalog entries and sideloaded local APKs (`[LOCAL]`), compares `versionCode` against installed packages via `PackageManager`, and shows context-aware actions (`INSTALL`, `UPDATE`, `REINSTALL`, `OPEN`, `REMOVE`).
  - **`DEVICE` tab:** Shows Android/API version, CPU ABI, model, active locale, `com.ygomi.FactoryConfigProvider` summary (`PartNumber`, `VehicleType`, `Destination`, `Body-shape`, `Engine type`, `TPMS Information`, `HVAC`), installed user apps, and chronological event log.
  - **Silent native installation:** Stages the downloaded APK with world-readable permissions (`MODE_WORLD_READABLE` + `setExecutable`/`setReadable`), verifies its **SHA-256** digest, and fires `Intent.ACTION_VIEW` (`application/vnd.android.package-archive`) into the OEM `PackageInstallerActivity`.
  - **Install monitoring:** Listens for `com.ygomi.action.PACKAGE_INSTALLED`, `com.ygomi.action.PACKAGE_INSTALL_FAILED`, and standard Android package broadcasts (`PACKAGE_ADDED`, `PACKAGE_REPLACED`, `PACKAGE_REMOVED`).
- **[`CompanionClient.java`](src/org/openit5/store/CompanionClient.java):** Lightweight API 10 `HttpURLConnection` client targeting `http://192.168.0.3:8088` with streaming download progress and incremental SHA-256 verification against `X-APK-SHA256`.
- **[`StoreEntry.java`](src/org/openit5/store/StoreEntry.java):** App metadata model (GitHub repo, size, version, cache state, bilingual summaries).
- **[`I18n.java`](src/org/openit5/store/I18n.java):** Automatic English / Spanish UI localization following the head unit locale.

---

## One-Time Initial USB Setup (`.epk`)

App Garage only requires an encrypted `.epk` container for installing the first app from USB. Once **OpenIT5 Store** is installed, all other apps—and future updates to the store itself—install wirelessly over Bluetooth.

1. Download `openit5_store.epk` from the latest **GitHub Release** (or build it locally below).
2. Format a USB flash drive as **FAT32** and copy `openit5_store.epk` to the **root** directory.
3. Plug the USB drive into the vehicle's data port.
4. On the head unit, open **App Garage → App Garage Settings → Install App from USB**.
5. Select `openit5_store.epk` and wait for confirmation.

---

## Wireless Installs & Updates via OpenIT5 Companion

1. Install and open **OpenIT5 Companion** (`openit5_companion.apk`) on your Android phone (Android 8–16).
2. Pair the phone with the head unit over Bluetooth Classic and tap **START BRIDGE** (`192.168.0.3:8088` ↔ HU `192.168.0.2`).
3. Open **OpenIT5 Store** in the vehicle; it fetches `http://192.168.0.3:8088/api/catalog` automatically (or tap **REFRESH**).
4. Tap **INSTALL** or **UPDATE** on any catalog app (**OpenIT5 Dash**, **OpenIT5 Inspector**, **OpenIT5 Store**, **AppGarage Dash**) or any phone-staged `[LOCAL]` APK.
5. The store downloads the `.apk`, verifies **SHA-256**, and installs it silently using the head unit's native `PackageInstaller`.

---

## Platform Compatibility

[`AndroidManifest.xml`](AndroidManifest.xml) declares universal **Ygomi / App Garage** metadata so the store runs across IT Gen 5 models and regions (see [`docs/IT5_PLATFORM_API.md`](../docs/IT5_PLATFORM_API.md)):

| Metadata | Value | Purpose |
|---|---|---|
| `ivi.vehicleBrand` | `ALL` | Nissan and Infiniti support |
| `ivi.vehicleType` | `0xffff` | All vehicle codes |
| `ivi.dcuType` | `ALL` | All DCU / head unit variants |
| `ivi.destination` | `0xff` | All regions / markets |
| `ivi.engineType` | `ALL` | All powertrains |
| `ivi.supportDisplay` / `ivi.defaultDisplay` | `ALL` / `LOWER` | Single- and dual-display (InTouch) units |
| `ivi.isDistractive` / `ivi.Disclaimer` | `false` / `false` | Avoids unnecessary UI lockouts |

---

## Building Locally

### Prerequisites
- OpenJDK 17 (`javac`, `keytool`)
- Android SDK (`build-tools;34.0.0`, `platforms;android-34`)
- Python 3 + `cryptography`
- External `appgarage-dash/tools/epk_tool.py` and `appgarage-dash/keys/obu_cert.pem`

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_store\build.ps1
# Outputs:
#   openit5_store/build/openit5_store.apk
#   openit5_store/build/openit5_store.epk
```

> `openit5_store/build/` and `openit5_store/keystore.ks` are gitignored. Reuse the same `keystore.ks` between builds so updates install cleanly in place.
