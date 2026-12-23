# Ingeniería Inversa de APKs de Fábrica y HAL — Nissan Pathfinder 2017 (IT Gen 5 / DENSO_SD)

> **Origen de datos:** Extracción 100 % solo lectura desde la partición `p5` (`/system`, `ext4`, LBA `4456449`) de la imagen original del sistema (`OriginalNissanPathfinderDump.img`, nunca modificada).
> **Descompilación:** JADX 1.5.1 sobre APKs sin odex (`classes.dex` completo), `framework.jar`, `services.jar`, `framework-res.apk` y análisis de descriptores `struct sensor_t` en `/system/lib/hw/sensors.default.so`.

---

## 1. Nota sobre WSL2 vs. extracción directa en Windows

- Al verificar el estado en Windows (`wsl --status`), **WSL2 no está instalado** en este equipo (requiere ejecutar `wsl --install` en PowerShell como Administrador y reiniciar).
- Para no frenar el análisis por un reinicio, se extrajo `p5` (`ext4`) directamente desde Python en modo solo lectura hacia `dump_extracted/p5/` (ignorado en `.gitignore`) y se descompilaron los binarios Java con JADX 1.5.1 local.
- Si más adelante deseas montar particiones `ext4` de Linux o compilar herramientas nativas `i686` Linux para MeeGo/QEMU, basta con ejecutar en PowerShell (Administrador):
  ```powershell
  wsl --install -d Ubuntu
  ```
  y reiniciar el equipo.

---

## 2. Inventario de APKs y Frameworks clave en `/system` (`p5`)

Se extrajeron **58 APKs** de `/system/app/` y **20 JARs/APKs** de `/system/framework/`. Todos los APKs contienen `classes.dex` completo (sin `.odex`).

| Archivo | Paquete | Rol / Hallazgos clave |
|---|---|---|
| `U_DrivingPerformance_2038.apk` | `com.connexis.drivingperformance` | Medidores analógicos/digitales, G-ball, oscilogramas y Eco Score. Consume 24 sensores CAN vía `SensorManager`. |
| `U_MaintenanceNote_2061.apk` | `com.connexis.vehiclehealth` | Mantenimiento, odómetro (`TYPE_DISTANCETOTALIZER = 43`) y pantalla de presión de llantas (`TyrePressure`). |
| `U_AppManager_2039.apk` | `com.connexis.appsmanager` | App Garage y servicio `USBService` / `LocalApkUtil` que escanea y valida paquetes `.epk` desde USB. |
| `U_HomeScreen_2093.apk` | `com.connexis.launcher` | Pantalla de Apps y gestión de accesos directos vía `content://com.ygomi.packageprovider`. |
| `NativeApps_19.apk` | `com.connexis.nativeapps` | Atajos a pantallas nativas Clarion (`Phone`, `Info`, `DriveMode`, `DrivingAids`, `Settings`, `Carwings`, `SXM`) vía `VirtualHDTManager.hdtNotifyPressingNativeSwitch(id)`. |
| `factoryconfig.apk` | `com.ygomi.factoryconfig` | Lee tablas de configuración de fábrica (18, 19, 30, 31) desde el MCU nativo y las expone en `content://com.ygomi.FactoryConfigProvider`. |
| `Term.apk` | `com.android.term` | **Terminal Emulator preinstalado de fábrica.** No aparece en el menú de Apps únicamente porque su `<intent-filter>` declara `category.TEST` en lugar de `category.LAUNCHER`. Puede lanzarse directamente con un `Intent` explícito a `com.android.term/.Term`. |
| `framework.jar` | `android.hardware.Sensor`, `com.ygomi.ivi.*`, `com.connexis.ivi.*` | Constantes oficiales de los 42 sensores CAN (`TYPE_*` 12–53), utilidades `AppMeta`, `FactoryConfig` y clientes AIDL hacia los servicios nativos Clarion. |
| `services.jar` | `com.android.server.*`, `com.ygomi.ivi.*` | Servicios del sistema (`IVIServer`, `VirtualHDTService`, `IVILocationProvider` proveedor GPS `"ivi"`). |
| `sensors.default.so` | HAL nativo x86 (`Ygomi Sensors Module`) | Tabla `sSensorList` (42 entradas `sensor_t`) y tabla de calibración `_ZL10sensorList` (rango mínimo, máximo, resolución e intervalo en ms). |

---

## 3. Mapa Completo de los 42 Sensores CAN-Bus (`Sensor.TYPE_*` 12–53)

Los valores entregados por `SensorEvent.values[0]` a través de `SensorManager.getDefaultSensor(type)` **ya salen escalados en unidades físicas** desde el HAL `sensors.default.so` (no hace falta decodificar tramas CAN crudas en Java).

Requiere únicamente declarar en `AndroidManifest.xml`:
```xml
<uses-permission android:name="com.ygomi.permission.IVI_CAN_READ" />
```

| Type ID | Constante `android.hardware.Sensor` / HAL | Mín | Máx | Resolución | Intervalo (ms) | Unidades / Notas verificadas en APKs |
|---:|---|---:|---:|---:|---:|---|
| `12` | `TYPE_EFFECTIVE_TORQUE` | `-5120.0` | `5115.0` | `0.125` | `10` | Par efectivo del motor (N·m). |
| `13` | `TYPE_ENGINE_RPM` | `0.0` | `8191.75` | `0.125` | `10` | Revoluciones por minuto (rpm). |
| `14` | `TYPE_ENGINE_COOLANT_TEMPERATURE` | `-40.0` | `214.0` | `1.0` | `100` | Temperatura refrigerante (°C). |
| `15` | `TYPE_ENGINE_OIL_TEMPERATURE` | `-50.0` | `205.0` | `1.0` | `100` | Temperatura aceite de motor (°C). |
| `16` | `TYPE_ENGINE_OIL_PRESSURE` | `-0.098` | `0.879` | `0.00385` | `100` | Presión aceite de motor (**MPa**). `1 MPa = 10 bar = 145.04 PSI = 1000 kPa`. |
| `17` | `TYPE_VEHICLE_SPEED` | `0.0` | `655.34` | `0.01` | `100` | Velocidad del vehículo (**km/h**). Factor mph: `× 0.62137119`. |
| `18` | `TYPE_DISTANCE_TO_EMPTY` | `0.0` | `6553.4` | `0.1` | `500` | Autonomía restante (**km**). Valor `6553.5` o `FUEL_LOW == 1` indica inválido/`---`. |
| `19` | `TYPE_FUEL_CONSUMPTION_FINE` | `0.0` | `20479.688` | `0.3125` | `100` | Consumo fino de combustible (pulso acumulado / flujo). |
| `20` | `TYPE_TRANSVERSAL_ACCELERATION` | `-2.0` | `2.0` | `0.001` | `100` | Aceleración lateral (**G**). Usado en G-Ball. |
| `21` | `TYPE_LONGITUDINAL_ACCELERATION` | `-2.0` | `2.0` | `0.001` | `100` | Aceleración longitudinal (**G**). Usado en G-Ball. |
| `22` | `TYPE_GEAR_POSITION` | `0.0` | `3.0` | `1.0` | `100` | Posición de selector/marcha (codificado `0..3`). |
| `23` | `TYPE_ACCELERATOR_PEDAL_POSITION` | `0.0` | `125.0` | `0.125` | `100` | Posición pedal acelerador (**%**, acotado `0..100` en UI). |
| `24` | `TYPE_BRAKE_PEDAL_POSITION` | `0.0` | `254.0` | `1.0` | `100` | Presión/posición pedal de freno (`0..254`). |
| `25` | `TYPE_STEERING_ANGLE` | `-899.9` | `900.0` | `0.1` | `20` | Ángulo de dirección (**grados**, `°`). |
| `26` | `TYPE_REGENERATION` | `0.0` | `63.5` | `0.25` | `100` | Potencia de regeneración (HEV/EV). |
| `27` | `TYPE_ILLUMI` | `0.0` | `1.0` | `1.0` | `100` | Estado de luces / modo noche (`0` = día, `1` = noche). |
| `28` | `TYPE_ECO_MODE` | `0.0` | `100.0` | `0.01` | `20` | Puntuación Eco Score (`0..100`). |
| `29` | `TYPE_FUEL_CONSUMPTION_HISTORY` | `0.0` | `200000.0` | `0.01` | `100` | Historial de consumo de combustible. |
| `30` | `TYPE_AVERAGE_OF_FUEL_CONSUMPTION` | `0.0` | `99.9` | `0.1` | `500` | Consumo promedio (**km/L**). `409.5` o `0.0` = inválido. L/100km = `100 / val`, MPG US = `val × 2.3521458`. |
| `31` | `TYPE_MOMENT_FUEL_CONSUMPTION` | `0.0` | `200000.0` | `0.01` | `100` | Consumo instantáneo (**km/L**). |
| `32` | `TYPE_ENGINE_POWER` | `0.0` | `41900800.0` | `0.5` | `10` | Potencia calculada del motor. |
| `33` | `TYPE_DISPLAY_STYLE` | `0.0` | `3.0` | `1.0` | `100` | Estilo visual / tema del vehículo. |
| `34` | `TYPE_FLAT_TIRE` | `0.0` | `15.0` | `1.0` | `100` | Máscara de bits (4 bits) alerta de llanta ponchada. |
| `35` | `TYPE_LOW_TIRE_PRESSURE` | `0.0` | `15.0` | `1.0` | `100` | Máscara de bits (4 bits) alerta de presión baja TPMS. |
| `36` | `TYPE_TIRE_PRESSURE_DATA_FR` | `0.0` | `63.75` | `0.25` | `100` | Presión TPMS delantera derecha (**PSI**, resolución 0.25 PSI; `1 PSI = 6.89476 kPa`). |
| `37` | `TYPE_TIRE_PRESSURE_DATA_FL` | `0.0` | `63.75` | `0.25` | `100` | Presión TPMS delantera izquierda (**PSI**). |
| `38` | `TYPE_TIRE_PRESSURE_DATA_RR` | `0.0` | `63.75` | `0.25` | `100` | Presión TPMS trasera derecha (**PSI**). |
| `39` | `TYPE_TIRE_PRESSURE_DATA_RL` | `0.0` | `63.75` | `0.25` | `100` | Presión TPMS trasera izquierda (**PSI**). |
| `40` | `TYPE_TRANSMITTER_STATUS` | `0.0` | `15.0` | `1.0` | `100` | Máscara de bits (4 bits) estado de transmisores TPMS. |
| `41` | `TYPE_SETTING_PRESSURE_FRONT` | `0.0` | `15.0` | `1.0` | `100` | Presión objetivo configurada eje delantero. |
| `42` | `TYPE_SETTING_PRESSURE_REAR` | `0.0` | `15.0` | `1.0` | `100` | Presión objetivo configurada eje trasero. |
| `43` | `TYPE_DISTANCETOTALIZER` | `0.0` | `999999.0` | `1.0` | `100` | Odómetro total del vehículo (**km**). |
| `44` | `TYPE_FUEL_LOW` | `0.0` | `1.0` | `1.0` | `100` | Testigo de reserva de combustible (`0`/`1`). |
| `45` | `TYPE_HAND_BRAKE` | `0.0` | `1.0` | `1.0` | `100` | Freno de estacionamiento (`0`/`1`). |
| `46` | `TYPE_SELECT_PRESSURE_SUPPORT` | `0.0` | `1.0` | `1.0` | `500` | Soporte de selección de presión TPMS. |
| `47` | `TYPE_RESET_TPMS` | `0.0` | `3.0` | `1.0` | `500` | Estado de reinicio TPMS. |
| `48` | `TYPE_ICCExistance` | `0.0` | `1.0` | `1.0` | `100` | Presencia de Intelligent Cruise Control (`0`/`1`). |
| `49` | `TYPE_MARKET` | `0.0` | `0.0` | `0.0` | `100` | Código de mercado/región. |
| `50` | `TYPE_DOOR_SW` | `0.0` | `31.0` | `1.0` | `100` | Máscara de 5 bits de puertas abiertas / cajuela (`0..31`). |
| `51` | `TYPE_FLASH_INDICATOR` | `0.0` | `7.0` | `1.0` | `100` | Direccionales / intermitentes (3 bits: `0..7`). |
| `52` | `TYPE_DGA_GENERATION` | `0.0` | `3.0` | `1.0` | `500` | Generación DGA. |
| `53` | `TYPE_IOP_ILL` | `0.0` | `1.0` | `1.0` | `100` | Iluminación de panel de instrumentos (`0`/`1`). |

> **Nota práctica:** No todos los modelos Nissan publican las 42 señales simultáneamente en el bus CAN (por ejemplo, `TYPE_REGENERATION` es para HEV/EV y algunos modelos publican TPMS o presión de aceite según el ECM/BCM). Una app de diagnóstico puede suscribirse a los 42 sensores y marcar en vivo cuáles emiten eventos en la Pathfinder R52.

---

## 4. Permisos OEM (`com.ygomi.permission.*`)

Verificados en `framework-res.apk` (`AndroidManifest.xml`). **Los 6 permisos tienen `protectionLevel="dangerous"`** (no son `signature` ni `signatureOrSystem`), por lo que cualquier app `.epk` instalada desde USB puede declararlos y utilizarlos legítimamente:

| Permiso | Nivel | Capacidad que habilita |
|---|---|---|
| `com.ygomi.permission.IVI_CAN_READ` | `dangerous` | Lectura de los 42 sensores CAN (`SensorManager`, tipos 12–53). |
| `com.ygomi.permission.IVI_USE_NAVIGATION` | `dangerous` | Interacción con navegación nativa Clarion (`VirtualNaviManager`). |
| `com.ygomi.permission.IVI_USE_NATIVE` | `dangerous` | Cambio a pantallas nativas Clarion (`VirtualHDTManager.hdtNotifyPressingNativeSwitch`). |
| `com.ygomi.permission.IVI_MODIFY_STATE_AUDIO` | `dangerous` | Control/solicitud de foco de audio nativo (`VirtualAudioManager`). |
| `com.ygomi.permission.IVI_MODIFY_STATE_DISPLAY` | `dangerous` | Control de estado de pantalla (`VirtualDisplayManager`). |
| `com.ygomi.permission.IVI_TITLEBAR` | `dangerous` | Control de la barra superior OEM (`IVITitleBarManager`). |

---

## 5. Metadatos `ivi.*` en `AndroidManifest.xml` para Apps `.epk`

Extraídos de `com.connexis.ivi.AppMeta`, `LocalApkUtil` (`U_AppManager_2039.apk`), `U_DrivingPerformance_2038.apk` y `U_HomeScreen_2093.apk`:

```xml
<meta-data android:name="ivi.vehicleBrand"  android:value="ALL" />     <!-- ALL | NISSAN | INFINITI | EV -->
<meta-data android:name="ivi.vehicleType"   android:value="0xffff" />  <!-- 0xffff = todos los modelos -->
<meta-data android:name="ivi.dcuType"       android:value="ALL" />     <!-- ALL | NAVI | NON_NAVI -->
<meta-data android:name="ivi.destination"   android:value="0xff" />    <!-- 0xff = todas las regiones -->
<meta-data android:name="ivi.engineType"    android:value="ALL" />     <!-- ALL | GAS | HEV | EV | DIESEL -->
<meta-data android:name="ivi.audio"         android:value="false" />   <!-- true si la app reproduce audio -->
<meta-data android:name="ivi.shortcut"      android:value="true" />    <!-- permite acceso directo en Home -->
<meta-data android:name="ivi.supportDisplay" android:value="ALL" />    <!-- ALL | LOWER | UPPER -->
<meta-data android:name="ivi.defaultDisplay" android:value="LOWER" />
<meta-data android:name="ivi.displaycount"  android:value="0x1" />
<meta-data android:name="ivi.Disclaimer"    android:value="false" />
<meta-data android:name="ivi.isDistractive" android:value="false" />
```

---

## 6. APIs Nativas Adicionales Descubiertas

### 6.1 GPS Nativo Clarion (`"ivi"` LocationProvider)
En `services.jar` (`com.android.server.location.IVILocationProvider`), el proveedor de ubicación que alimenta Android desde el receptor GPS nativo de la HU se llama **`"ivi"`** (`LocationManager.requestLocationUpdates("ivi", ...)`), soporta rumbo (`supportsBearing() == true`) y opera sin necesidad de red ni permisos de sistema adicionales más allá de `ACCESS_FINE_LOCATION`.

### 6.2 `FactoryConfigProvider` (`content://com.ygomi.FactoryConfigProvider`)
`factoryconfig.apk` no define `readPermission` en su `ContentProvider`, por lo que cualquier app puede consultar en solo lectura las tablas que describen el equipamiento exacto de la camioneta:
- `content://com.ygomi.FactoryConfigProvider/factoryConfig18` — 50 parámetros de fábrica (`Body-shape`, `VehicleType`, `Destination`, `HVAC`, `TPMS Information`, `Offroad Information`, `Curb weight`, `Displacement`, `Engine Oil`, `Tire`, unidades por defecto, etc.).
- `content://com.ygomi.FactoryConfigProvider/factoryConfig19` — 6 parámetros (`Camera System`, `Anticipatory line`, `AT, MT`, `Soner type`, etc.).
- `content://com.ygomi.FactoryConfigProvider/factoryConfig30` — Lista de apps preinstaladas (IDs 1–60) y sus banderas de autorun/activación.
- `content://com.ygomi.FactoryConfigProvider/factoryConfig31` — Número de parte de la HU.

### 6.3 Pantallas Nativas Clarion (`NativeApps_19.apk` / `native_config.xml`)
`VirtualHDTManager.getService().hdtNotifyPressingNativeSwitch(id)` permite abrir pantallas nativas del sistema Clarion usando el permiso `IVI_USE_NATIVE`:

| ID | Constante (`native_config.xml`) | Pantalla nativa |
|---:|---|---|
| `9` | `HDT_NATIVE_CARWINGS` | Carwings / NissanConnect |
| `10` | `HDT_NATIVE_INFO` | Menú Info |
| `11` | `HDT_NATIVE_PHONE` | Teléfono |
| `12` | `HDT_NATIVE_SETTINGS` | Configuración nativa |
| `13` | `HDT_NATIVE_SXMINFO` | SiriusXM Info |
| `14` | `HDT_NATIVE_DRIVEMODE` | Drive Mode |
| `17` | `HDT_NATIVE_EDITUSER` | Editar usuario |
| `18` | `HDT_NATIVE_DRIVING_AIDS` | Asistencias de conducción |
| `19` | `HDT_NATIVE_INFINITI` | Pantalla Infiniti |

### 6.4 Reloj del Vehículo (`VirtualVehicleClockManager`)
Usado por `U_MaintenanceNote_2061.apk` (`new VirtualVehicleClockManager().getLocTime()`) para obtener la hora local sincronizada con el vehículo / GPS.
