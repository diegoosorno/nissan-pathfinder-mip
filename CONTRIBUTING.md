# Contributing to OpenIT5

Thank you for contributing to **OpenIT5**, the open-source app store and ecosystem for **Nissan & Infiniti IT Gen 5** (Clarion / `DENSO_SD`, Android 2.3.7 / API 10, Intel Atom `x86`, App Garage / InTouch) head units.

---

## 1. Adding an App to `catalog.json`

[`catalog.json`](catalog.json) is the community index that **OpenIT5 Companion** syncs from GitHub so users can install and update apps wirelessly inside **OpenIT5 Store** over Bluetooth.

### 1.1 Technical Requirements for Head Unit Apps

1. **Android 2.3.7 (API 10) compatibility:**
   - Set `android:minSdkVersion="10"` in `AndroidManifest.xml`.
   - Compile with `javac --release 8` and `d8 --min-api 10` (avoid post-API-10 calls, or guard them behind reflection / `Build.VERSION.SDK_INT`).
   - Prefer pure Java. Any native `.so` library must target the **`x86` (`i686`)** ABI.
   - Target **`800×480` WVGA landscape** (`android:screenOrientation="landscape"`).
2. **Mandatory APK v1 (JAR) signing:**
   - Android 2.3.7 only validates **v1 JAR signatures** (v2/v3 alone will fail to install).
   - Sign with `apksigner`:
     ```powershell
     apksigner sign --ks your_keystore.ks --min-sdk-version 10 --v1-signing-enabled true --v2-signing-enabled true --out your_app.apk your_app.aligned.apk
     ```
   - Reuse the same keystore across versions and increment `android:versionCode` to enable in-place updates via OpenIT5 Store.
3. **`ivi.*` metadata in `AndroidManifest.xml`:**
   - Declare the OEM App Garage metadata documented in [`docs/IT5_PLATFORM_API.md`](docs/IT5_PLATFORM_API.md):
     ```xml
     <meta-data android:name="ivi.vehicleBrand"   android:value="ALL" />
     <meta-data android:name="ivi.vehicleType"    android:value="0xffff" />
     <meta-data android:name="ivi.dcuType"        android:value="ALL" />
     <meta-data android:name="ivi.destination"    android:value="0xff" />
     <meta-data android:name="ivi.engineType"     android:value="ALL" />
     <meta-data android:name="ivi.isDistractive"  android:value="false" />
     <meta-data android:name="ivi.shortcut"       android:value="true" />
     <meta-data android:name="ivi.supportDisplay" android:value="ALL" />
     <meta-data android:name="ivi.defaultDisplay" android:value="LOWER" />
     <meta-data android:name="ivi.displaycount"   android:value="0x1" />
     ```
4. **GitHub Releases packaging:**
   - Publish a non-draft **GitHub Release** with the signed `.apk` attached.
   - Use a stable filename without spaces (e.g., `my_app.apk` or `my_app_v1.0.apk`) matching `assetPattern` in `catalog.json`.
   - Optionally attach a corresponding `.epk` container for one-time USB installation.

### 1.2 `catalog.json` Schema (`schemaVersion: 1`)

Add an object to the `"apps"` array in [`catalog.json`](catalog.json):

```json
{
  "id": "my-it5-app",
  "name": "My IT5 App",
  "packageName": "org.example.myit5app",
  "author": "your-github-handle",
  "category": "dashboard",
  "githubRepo": "your-github-handle/my-it5-app",
  "assetPattern": "my_app*.apk",
  "minSdk": 10,
  "supportedVehicles": ["Nissan Pathfinder R52", "Nissan/Infiniti IT Gen 5"],
  "summaryEs": "Descripción breve en español (máx. ~140 caracteres).",
  "summaryEn": "Short English description (max ~140 characters)."
}
```

| Field | Type | Required | Description |
|---|---|:-:|---|
| `id` | `string` | Yes | Unique lowercase identifier (`a-z`, `0-9`, `-`). |
| `name` | `string` | Yes | Display name shown in OpenIT5 Store and Companion. |
| `packageName` | `string` | Yes | Exact Android `package` name from `AndroidManifest.xml` (used to detect installs/updates). |
| `author` | `string` | Yes | GitHub handle or maintainer name. |
| `category` | `string` | Yes | One of: `dashboard`, `store`, `tools`, `navigation`, `media`, `utility`. |
| `githubRepo` | `string` | Yes | `owner/repo` hosting the GitHub Releases. |
| `assetPattern` | `string` | Yes | Glob matching the `.apk` asset in the latest release (e.g., `dashboard_r52*.apk`). |
| `minSdk` | `integer` | Yes | Must be `10` for IT Gen 5 head unit apps. |
| `supportedVehicles` | `string[]` | Yes | Tested models or `["ALL"]` if vehicle-agnostic. |
| `summaryEs` | `string` | Yes | Short Spanish summary rendered when the head unit locale is Spanish. |
| `summaryEn` | `string` | Yes | Short English summary rendered when the head unit locale is English. |

---

## 2. Submitting a Vehicle CAN-Bus Profile

The IT Gen 5 HAL exposes up to **42 CAN-bus signals** (`Sensor.TYPE_*` `12..53`), but different **Nissan** (Pathfinder R52, Murano Z52, Altima L33, Maxima A36, Frontier, Titan, Armada) and **Infiniti** (Q50, Q60, Q70, QX60, QX80) models broadcast different subsets and may use different gear codes or steering sign conventions.

To contribute a verified profile via Issue or Pull Request, park safely (`P` + parking brake) and record from **OpenIT5 Dash** (`RAW DATA` tab) or **OpenIT5 Inspector**:

1. **Vehicle:** Make, model, chassis/generation, year, engine, and region.
2. **Head Unit:** `PartNumber` from `factoryConfig31` (model part number only—**never** a serial number or VIN) plus `VehicleType` and `Destination` from `factoryConfig18`.
3. **Gear mapping (`TYPE_GEAR_POSITION = 22`):** Raw integer observed in `P`, `R`, `N`, `D` (and `L`/`M`/`Ds` if present).
4. **Steering sign (`TYPE_STEERING_ANGLE = 25`):** Whether turning **left** produces positive (`+`) or negative (`-`) degrees, plus approximate lock-to-lock range.
5. **Active sensors (out of 42):** List of sensor IDs `12..53` emitting live events (use `ACTIVE ONLY` in OpenIT5 Dash `RAW DATA`), noting TPMS (`36..39`), oil temp/pressure (`15`, `16`), `DOOR_SW` (`50`), `FLASH_INDICATOR` (`51`), and `HAND_BRAKE` (`45`).

---

## 3. Privacy & Automotive Safety Rules

### Never Commit Sensitive or Copyrighted Data
- **No keystores or secrets:** Never commit `*.ks`, `*.jks`, tokens, passwords, or `.env*` files.
- **No vehicle images or OEM dumps:** Never commit `*.img`, extracted system partitions, or proprietary OEM firmware.
- **No personal identifiers:** Never commit **VINs** (17 chars), unique head unit serial numbers, real Bluetooth **MAC addresses**, private home LAN IPs (e.g., `192.168.X.Y` / `10.X.Y.Z`), or local OS username paths.
  - *Note:* `192.168.0.2` and `192.168.0.3` are fixed MIP/SLIP protocol addresses shared by all IT Gen 5 units and are safe to document.

### Safety Guidelines
- **Test only while parked** (`P` + parking brake engaged). Never debug or operate diagnostic UIs while driving.
- **Keep changes 100% reversible** at the Android app layer without modifying OEM camera, HVAC, steering controls, or safety systems.
- **Design for glanceability:** High contrast, large touch targets for `800×480`, and honest `ivi.isDistractive` declarations.

---

## 4. Pull Request Workflow

1. Fork this repository and create a descriptive branch (e.g., `feat/catalog-my-app`, `profile/infiniti-q50-2016`).
2. Run [`build_release.ps1`](build_release.ps1) if modifying any app and verify zero build artifacts, keystores, or personal data are staged.
3. Open a Pull Request describing the tested vehicle/emulator and include screenshots for UI changes.
