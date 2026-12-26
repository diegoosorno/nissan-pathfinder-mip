# IT Gen 5 Platform API Reference

Developer reference for building native applications targeting **Nissan and Infiniti IT Gen 5** (Clarion / `DENSO_SD`) head units powered by **App Garage / InTouch**.

## 1. Hardware & Runtime Overview

| Property | Value |
|---|---|
| Architecture | Intel Atom (`x86` / `i686`) |
| Android Runtime | Android 2.3.7 (Gingerbread, API Level 10, Dalvik DEX `035`) |
| Display | `800×480` WVGA landscape |
| Memory | 2 GB RAM (shared host/Android environment) |
| Preferred App Stack | Pure Java (compiled with `javac --release 8`, `d8 --min-api 10`), no third-party `.so` dependencies |
| Native Libraries (optional) | Must target `x86` (`i686`) ABI |
| APK Signing | **JAR Signature Scheme v1** is mandatory (Android 2.3.7 does not validate v2/v3 alone) |
| USB Packaging | `.epk` container (signed APK wrapped with the public OBU CA certificate `IT5.YGOMI.COM CA`) |

> **Compatibility note:** Always keep the same signing keystore and increment `android:versionCode` across releases so **OpenIT5 Store** can perform in-place upgrades without uninstalling existing user apps.

---

## 2. CAN-Bus Sensors (`Sensor.TYPE_*` 12–53)

Values returned by `SensorEvent.values[0]` through `SensorManager.getDefaultSensor(type)` are already scaled to physical units by the platform sensor HAL (`sensors.default.so`). No raw CAN frame decoding is needed in Java.

Declare the read permission in `AndroidManifest.xml`:

```xml
<uses-permission android:name="com.ygomi.permission.IVI_CAN_READ" />
```

| Type ID | Constant (`android.hardware.Sensor` / HAL) | Min | Max | Resolution | Interval (ms) | Units / Notes |
|---:|---|---:|---:|---:|---:|---|
| `12` | `TYPE_EFFECTIVE_TORQUE` | `-5120.0` | `5115.0` | `0.125` | `10` | Effective engine torque (N·m). |
| `13` | `TYPE_ENGINE_RPM` | `0.0` | `8191.75` | `0.125` | `10` | Engine speed (rpm). |
| `14` | `TYPE_ENGINE_COOLANT_TEMPERATURE` | `-40.0` | `214.0` | `1.0` | `100` | Coolant temperature (°C). |
| `15` | `TYPE_ENGINE_OIL_TEMPERATURE` | `-50.0` | `205.0` | `1.0` | `100` | Engine oil temperature (°C). |
| `16` | `TYPE_ENGINE_OIL_PRESSURE` | `-0.098` | `0.879` | `0.00385` | `100` | Engine oil pressure (**MPa**). `1 MPa = 10 bar = 145.04 PSI = 1000 kPa`. |
| `17` | `TYPE_VEHICLE_SPEED` | `0.0` | `655.34` | `0.01` | `100` | Vehicle speed (**km/h**). Multiply by `0.62137119` for mph. |
| `18` | `TYPE_DISTANCE_TO_EMPTY` | `0.0` | `6553.4` | `0.1` | `500` | Distance to empty (**km**). `6553.5` or `FUEL_LOW == 1` indicates invalid/`---`. |
| `19` | `TYPE_FUEL_CONSUMPTION_FINE` | `0.0` | `20479.688` | `0.3125` | `100` | Fine fuel consumption (cumulative pulse / flow). |
| `20` | `TYPE_TRANSVERSAL_ACCELERATION` | `-2.0` | `2.0` | `0.001` | `100` | Lateral acceleration (**G**). |
| `21` | `TYPE_LONGITUDINAL_ACCELERATION` | `-2.0` | `2.0` | `0.001` | `100` | Longitudinal acceleration (**G**). |
| `22` | `TYPE_GEAR_POSITION` | `0.0` | `3.0` | `1.0` | `100` | Gear/selector enum. Conventions vary by model; Pathfinder R52 (2017): `1=P, 2=R, 3=N, 4=D, 6=L`. |
| `23` | `TYPE_ACCELERATOR_PEDAL_POSITION` | `0.0` | `125.0` | `0.125` | `100` | Accelerator pedal position (**%**, typically clamped `0..100`). |
| `24` | `TYPE_BRAKE_PEDAL_POSITION` | `0.0` | `254.0` | `1.0` | `100` | Brake pedal pressure/position (`0..254`). |
| `25` | `TYPE_STEERING_ANGLE` | `-899.9` | `900.0` | `0.1` | `20` | Steering wheel angle (**degrees**). Sign convention may vary by vehicle. |
| `26` | `TYPE_REGENERATION` | `0.0` | `63.5` | `0.25` | `100` | Regenerative power (HEV/EV). |
| `27` | `TYPE_ILLUMI` | `0.0` | `1.0` | `1.0` | `100` | Headlights / night-mode illumination (`0` = day, `1` = night). |
| `28` | `TYPE_ECO_MODE` | `0.0` | `100.0` | `0.01` | `20` | Eco Score (`0..100`). |
| `29` | `TYPE_FUEL_CONSUMPTION_HISTORY` | `0.0` | `200000.0` | `0.01` | `100` | Fuel consumption history. |
| `30` | `TYPE_AVERAGE_OF_FUEL_CONSUMPTION` | `0.0` | `99.9` | `0.1` | `500` | Average fuel economy (**km/L**). `409.5` or `0.0` = invalid. |
| `31` | `TYPE_MOMENT_FUEL_CONSUMPTION` | `0.0` | `200000.0` | `0.01` | `100` | Instantaneous fuel economy (**km/L**). |
| `32` | `TYPE_ENGINE_POWER` | `0.0` | `41900800.0` | `0.5` | `10` | Calculated engine power. |
| `33` | `TYPE_DISPLAY_STYLE` | `0.0` | `3.0` | `1.0` | `100` | Vehicle visual display style / theme. |
| `34` | `TYPE_FLAT_TIRE` | `0.0` | `15.0` | `1.0` | `100` | 4-bit bitmask for flat tire alerts. |
| `35` | `TYPE_LOW_TIRE_PRESSURE` | `0.0` | `15.0` | `1.0` | `100` | 4-bit bitmask for low TPMS pressure alerts. |
| `36` | `TYPE_TIRE_PRESSURE_DATA_FR` | `0.0` | `63.75` | `0.25` | `100` | Front-right TPMS pressure (**PSI**; `1 PSI = 6.89476 kPa`). |
| `37` | `TYPE_TIRE_PRESSURE_DATA_FL` | `0.0` | `63.75` | `0.25` | `100` | Front-left TPMS pressure (**PSI**). |
| `38` | `TYPE_TIRE_PRESSURE_DATA_RR` | `0.0` | `63.75` | `0.25` | `100` | Rear-right TPMS pressure (**PSI**). |
| `39` | `TYPE_TIRE_PRESSURE_DATA_RL` | `0.0` | `63.75` | `0.25` | `100` | Rear-left TPMS pressure (**PSI**). |
| `40` | `TYPE_TRANSMITTER_STATUS` | `0.0` | `15.0` | `1.0` | `100` | 4-bit bitmask for TPMS transmitter status. |
| `41` | `TYPE_SETTING_PRESSURE_FRONT` | `0.0` | `15.0` | `1.0` | `100` | Configured front axle target pressure index. |
| `42` | `TYPE_SETTING_PRESSURE_REAR` | `0.0` | `15.0` | `1.0` | `100` | Configured rear axle target pressure index. |
| `43` | `TYPE_DISTANCETOTALIZER` | `0.0` | `999999.0` | `1.0` | `100` | Total vehicle odometer (**km**). |
| `44` | `TYPE_FUEL_LOW` | `0.0` | `1.0` | `1.0` | `100` | Low fuel reserve indicator (`0`/`1`). |
| `45` | `TYPE_HAND_BRAKE` | `0.0` | `1.0` | `1.0` | `100` | Parking brake indicator (`0`/`1`). |
| `46` | `TYPE_SELECT_PRESSURE_SUPPORT` | `0.0` | `1.0` | `1.0` | `500` | TPMS target pressure selection support flag. |
| `47` | `TYPE_RESET_TPMS` | `0.0` | `3.0` | `1.0` | `500` | TPMS reset state. |
| `48` | `TYPE_ICCExistance` | `0.0` | `1.0` | `1.0` | `100` | Intelligent Cruise Control presence (`0`/`1`). |
| `49` | `TYPE_MARKET` | `0.0` | `0.0` | `0.0` | `100` | Market/region code. |
| `50` | `TYPE_DOOR_SW` | `0.0` | `31.0` | `1.0` | `100` | 5-bit bitmask for open doors / liftgate (`0..31`). |
| `51` | `TYPE_FLASH_INDICATOR` | `0.0` | `7.0` | `1.0` | `100` | 3-bit bitmask for turn signals / hazards (`0..7`). |
| `52` | `TYPE_DGA_GENERATION` | `0.0` | `3.0` | `1.0` | `500` | DGA generation identifier. |
| `53` | `TYPE_IOP_ILL` | `0.0` | `1.0` | `1.0` | `100` | Instrument panel illumination flag (`0`/`1`). |

> **Vehicle variance:** Not every Nissan or Infiniti model broadcasts all 42 signals on its CAN bus (for example, `TYPE_REGENERATION` applies to HEV/EV powertrains). Subscribe to the sensors you need and handle missing/unreported signals gracefully.

---

## 3. OEM Permissions (`com.ygomi.permission.*`)

All six platform permissions are defined with `protectionLevel="dangerous"`, so third-party App Garage packages can declare and use them legitimately:

| Permission | Protection Level | Capability |
|---|---|---|
| `com.ygomi.permission.IVI_CAN_READ` | `dangerous` | Read the 42 CAN-bus sensors (`SensorManager`, types `12..53`). |
| `com.ygomi.permission.IVI_USE_NAVIGATION` | `dangerous` | Interact with native Clarion navigation (`VirtualNaviManager`). |
| `com.ygomi.permission.IVI_USE_NATIVE` | `dangerous` | Switch to native Clarion screens (`VirtualHDTManager.hdtNotifyPressingNativeSwitch`). |
| `com.ygomi.permission.IVI_MODIFY_STATE_AUDIO` | `dangerous` | Manage/request native audio focus (`VirtualAudioManager`). |
| `com.ygomi.permission.IVI_MODIFY_STATE_DISPLAY` | `dangerous` | Control display state (`VirtualDisplayManager`). |
| `com.ygomi.permission.IVI_TITLEBAR` | `dangerous` | Control the OEM title bar (`IVITitleBarManager`). |

---

## 4. Required `ivi.*` Manifest Metadata

To ensure the OEM launcher (`U_HomeScreen`) and **App Garage** display and launch your app across all IT Gen 5 vehicles, include these `<meta-data>` entries inside `<application>` in `AndroidManifest.xml`:

```xml
<meta-data android:name="ivi.vehicleBrand"   android:value="ALL" />     <!-- ALL | NISSAN | INFINITI | EV -->
<meta-data android:name="ivi.vehicleType"    android:value="0xffff" />  <!-- 0xffff = all vehicle types -->
<meta-data android:name="ivi.dcuType"        android:value="ALL" />     <!-- ALL | NAVI | NON_NAVI -->
<meta-data android:name="ivi.destination"    android:value="0xff" />    <!-- 0xff = all regions -->
<meta-data android:name="ivi.engineType"     android:value="ALL" />     <!-- ALL | GAS | HEV | EV | DIESEL -->
<meta-data android:name="ivi.audio"          android:value="false" />   <!-- true if app outputs audio -->
<meta-data android:name="ivi.shortcut"       android:value="true" />    <!-- allow home screen shortcut -->
<meta-data android:name="ivi.supportDisplay" android:value="ALL" />     <!-- ALL | LOWER | UPPER -->
<meta-data android:name="ivi.defaultDisplay" android:value="LOWER" />
<meta-data android:name="ivi.displaycount"   android:value="0x1" />
<meta-data android:name="ivi.Disclaimer"     android:value="false" />
<meta-data android:name="ivi.isDistractive"  android:value="false" />
```

---

## 5. Additional Native APIs

### 5.1 Native GPS Provider (`"ivi"`)
The head unit exposes its built-in GPS receiver through the Android location provider named **`"ivi"`** (`LocationManager.requestLocationUpdates("ivi", ...)`). It supports bearing (`supportsBearing() == true`) and works offline with `ACCESS_FINE_LOCATION`.

### 5.2 `FactoryConfigProvider`
`content://com.ygomi.FactoryConfigProvider` exposes read-only vehicle equipment tables without a custom `readPermission`:

- `factoryConfig18` — 50 vehicle parameters (`Body-shape`, `VehicleType`, `Destination`, `HVAC`, `TPMS Information`, `Offroad Information`, `Curb weight`, `Displacement`, `Engine Oil`, `Tire`, default units, etc.).
- `factoryConfig19` — 6 configuration parameters (`Camera System`, `Anticipatory line`, `AT/MT`, `Sonar type`, etc.).
- `factoryConfig30` — Preinstalled app IDs (`1..60`) and autorun flags.
- `factoryConfig31` — Head unit part number.

### 5.3 Native Screen Switches (`VirtualHDTManager`)
With `com.ygomi.permission.IVI_USE_NATIVE`, `VirtualHDTManager.getService().hdtNotifyPressingNativeSwitch(id)` switches to OEM screens:

| ID | Constant | Screen |
|---:|---|---|
| `9` | `HDT_NATIVE_CARWINGS` | Carwings / Connected Services |
| `10` | `HDT_NATIVE_INFO` | Info menu |
| `11` | `HDT_NATIVE_PHONE` | Phone |
| `12` | `HDT_NATIVE_SETTINGS` | Native Settings |
| `13` | `HDT_NATIVE_SXMINFO` | SiriusXM Info |
| `14` | `HDT_NATIVE_DRIVEMODE` | Drive Mode |
| `17` | `HDT_NATIVE_EDITUSER` | Edit User |
| `18` | `HDT_NATIVE_DRIVING_AIDS` | Driving Aids |
| `19` | `HDT_NATIVE_INFINITI` | Infiniti Screen |

### 5.4 Vehicle Clock (`VirtualVehicleClockManager`)
`new VirtualVehicleClockManager().getLocTime()` returns the local time synchronized with the vehicle / GPS clock.

### 5.5 Silent OEM `PackageInstaller`
**OpenIT5 Store** triggers silent in-place installation of downloaded, SHA-256-verified `.apk` files by setting world-readable permissions on the staged APK and sending `Intent.ACTION_VIEW` with MIME type `application/vnd.android.package-archive` to the head unit's OEM `PackageInstallerActivity`. Installation results are delivered via:

- `com.ygomi.action.PACKAGE_INSTALLED`
- `com.ygomi.action.PACKAGE_INSTALL_FAILED`
- Standard Android package broadcasts (`PACKAGE_ADDED`, `PACKAGE_REPLACED`, `PACKAGE_REMOVED`)
