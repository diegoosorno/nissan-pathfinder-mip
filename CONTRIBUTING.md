# Contribuir a OpenIT5

¡Gracias por tu interés en contribuir a **OpenIT5**, el ecosistema open-source para unidades principales **Nissan e Infiniti IT Gen 5** (Clarion / `DENSO_SD`, Android 2.3.7 / API 10, Intel Atom `x86`, App Garage / InTouch)!

> *[English summary below / Resumen en inglés al final](#english-contributor-guide)*

---

## 1. Cómo agregar una aplicación a `catalog.json`

`catalog.json` (en la raíz del repositorio) es el índice comunitario que **OpenIT5 Companion** sincroniza desde GitHub para mostrar e instalar aplicaciones en **OpenIT5 Store** por Bluetooth (sin necesidad de memoria USB).

### 1.1 Requisitos técnicos obligatorios para apps del Head Unit

1. **Compatibilidad Android 2.3.7 (API 10):**
   - `android:minSdkVersion="10"` en `AndroidManifest.xml`.
   - Compilar bytecode con `--release 8` y `d8 --min-api 10` (sin APIs posteriores a API 10 o protegidas por reflexión/chequeo `Build.VERSION.SDK_INT`).
   - Si incluye librerías nativas (`.so`), deben compilarse para ABI **`x86` (`i686`)** (Intel Atom E660). Preferir Java puro siempre que sea posible.
   - Pantalla objetivo: **`800×480` (WVGA apaisada)**, `android:screenOrientation="landscape"`.
2. **Firma APK v1 (JAR Signing) obligatoria:**
   - Android 2.3.7 **solo valida firmas v1** (v2/v3 solas fallan al instalar).
   - Firmar con `apksigner`:
     ```powershell
     apksigner sign --ks tu_keystore.ks --min-sdk-version 10 --v1-signing-enabled true --v2-signing-enabled true --out tu_app.apk tu_app.aligned.apk
     ```
   - Mantén el mismo keystore entre versiones e incrementa `android:versionCode` para permitir actualizaciones in-place en OpenIT5 Store.
3. **Metadatos `ivi.*` en `AndroidManifest.xml`:**
   - Para que el launcher OEM (`U_HomeScreen`) y App Garage reconozcan correctamente la app en todos los vehículos IT Gen 5, declara los metadatos verificados en [`re_apks_fabrica.md`](re_apks_fabrica.md):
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
4. **Publicación en GitHub Releases (nomenclatura de `.apk`):**
   - Publica un **GitHub Release** (no draft) en tu repositorio con el `.apk` firmado adjunto como asset.
   - Usa un nombre estable y sin espacios (por ejemplo: `mi_app_v1.0.apk` o `mi_app.apk`) que coincida exactamente con el patrón `assetPattern` de tu entrada en `catalog.json`.
   - Opcionalmente puedes adjuntar también el paquete `.epk` (cifrado con el certificado OBU público `IT5.YGOMI.COM CA`) para usuarios que instalen por USB.

### 1.2 Esquema `catalog.json` (schemaVersion `1`)

Agrega un objeto al arreglo `"apps"` en [`catalog.json`](catalog.json):

```json
{
  "id": "mi-app-it5",
  "name": "Mi App IT5",
  "packageName": "org.ejemplo.miapp",
  "author": "tu-usuario-github",
  "category": "dashboard",
  "githubRepo": "tu-usuario-github/mi-app-it5",
  "assetPattern": "mi_app*.apk",
  "minSdk": 10,
  "supportedVehicles": ["Nissan Pathfinder R52", "Nissan/Infiniti IT Gen 5"],
  "summaryEs": "Descripción breve en español (máx. ~140 caracteres).",
  "summaryEn": "Short English description (max ~140 characters)."
}
```

| Campo | Tipo | Obligatorio | Descripción |
|---|---|:-:|---|
| `id` | `string` | Sí | Identificador único en minúsculas con guiones (`a-z`, `0-9`, `-`). |
| `name` | `string` | Sí | Nombre visible en OpenIT5 Store y Companion. |
| `packageName` | `string` | Sí | `package` exacto declarado en `AndroidManifest.xml` (usado para detectar instalaciones y actualizaciones). |
| `author` | `string` | Sí | Usuario de GitHub o nombre del mantenedor. |
| `category` | `string` | Sí | Una de: `dashboard`, `store`, `tools`, `navigation`, `media`, `utility`. |
| `githubRepo` | `string` | Sí | Repositorio `owner/repo` donde se publican los GitHub Releases. |
| `assetPattern` | `string` | Sí | Patrón glob del `.apk` en el último Release (ej. `dashboard_r52*.apk` o `*.apk`). |
| `minSdk` | `integer` | Sí | Debe ser `10` para apps del head unit IT Gen 5. |
| `supportedVehicles` | `string[]` | Sí | Lista de modelos probados o `["ALL"]` si es agnóstica al vehículo. |
| `summaryEs` | `string` | Sí | Resumen corto en español para la tarjeta de la tienda. |
| `summaryEn` | `string` | Sí | Resumen corto en inglés para la tarjeta de la tienda. |

---

## 2. Cómo enviar un perfil de compatibilidad CAN-bus de otro vehículo

El HAL `sensors.default.so` de IT Gen 5 expone hasta **42 señales CAN** (`Sensor.TYPE_*` `12..53`), pero cada plataforma **Nissan** (Pathfinder R52, Murano Z52, Altima L33, Maxima A36, Frontier, Titan, Rogue/X-Trail, Armada) e **Infiniti** (Q50, Q60, QX60, QX80) publica un subconjunto propio y puede variar en la codificación de marcha o signo del volante.

Para contribuir un perfil verificado (vía Issue o Pull Request):

1. Instala **Dashboard R52 / OpenIT5 Dash** (pestaña `TÉCNICA`) o **IT5 System Inspector** en tu vehículo.
2. Con el motor en marcha (estacionado de forma segura en `P` / freno de mano puesto), recopila:
   - **Vehículo:** Marca, modelo, generación/chasis, año, motorización (ej. VQ35DD / VQ37VHR / VR30DDTT / VK56VD / HEV) y región (US / MEX / CAN / EU).
   - **Head Unit:** `PartNumber` de `factoryConfig31` (nº de parte del modelo, **NO** el número de serie único ni el VIN) y `VehicleType` / `Destination` de `factoryConfig18`.
   - **Mapeo de marcha (`TYPE_GEAR_POSITION = 22`):** valor entero crudo observado en `P`, `R`, `N`, `D` (y `M`/`L`/`Ds` si aplica). Ejemplo verificado en Pathfinder R52 2017: `0=N, 1=P, 2=R, 3=D`.
   - **Signo del volante (`TYPE_STEERING_ANGLE = 25`):** indica si girar a la **izquierda** entrega grados positivos (`+`) o negativos (`-`), y el rango aproximado de tope a tope.
   - **Sensores activos (de 42):** lista de los IDs `12..53` que emitieron eventos reales (usando el filtro `SOLO ACTIVAS` en la pestaña `TÉCNICA`), señalando si TPMS (`36..39`), presión de aceite (`16`), temp. de aceite (`15`), `DOOR_SW` (`50`) y `FLASH_INDICATOR` (`51`) reportan valores válidos.
   - **Comportamiento de freno de mano / restricción:** si `TYPE_HAND_BRAKE (45)` y `ActivityManager.getVehicleRunningRestrictionState` cambian al accionar el freno de estacionamiento.

---

## 3. Reglas estrictas de seguridad y privacidad

### Privacidad y limpieza del repositorio (NO subir nunca)
- **Prohibido subir dumps o copias del vehículo:** imágenes `*.img` de la SD de navegación o eMMC, volcados completos `dump_extracted/`, ni firmware OEM con derechos de autor.
- **Prohibido subir secretos ni llaves:** archivos `config.h` reales (usar `config.h.example`), `keystore.ks` / `*.jks`, contraseñas WiFi/OTA, tokens de GitHub o archivos `.env*`.
- **Prohibido subir identificadores personales:** **VIN** (17 caracteres), números de serie únicos del head unit (`headUnitSerialNumber` / `huSN`), direcciones **MAC Bluetooth** reales, IPs de redes domésticas privadas (ej. `192.168.X.Y` / `10.X.Y.Z`) ni rutas locales con tu usuario del sistema operativo (`C:\Users\<usuario>`).
  - *Nota:* `192.168.0.2` y `192.168.0.3` son las IPs públicas fijas del protocolo MIP/SLIP de Nissan/Infiniti y sí pueden documentarse.

### Seguridad automotriz
- **Prueba siempre con el vehículo estacionado (`P` + freno de mano).** Nunca depures ni operes herramientas de consola mientras conduces.
- **No alteres módulos de seguridad OEM:** las contribuciones deben ser 100 % reversibles a nivel de aplicación Android (`App Garage` / `.epk` / `OpenIT5 Store`), preservando cámara 360°/reversa, climatización, controles al volante y sistemas ADAS de fábrica.
- **Respeta la ergonomía en marcha:** UI de alto contraste, botones grandes para pantalla resistiva/capacitiva de `800×480` y sin elementos que distraigan al conductor (`ivi.isDistractive` honesto).

---

## 4. Flujo de Pull Request

1. Haz fork del repositorio y crea una rama descriptiva (`feat/catalog-mi-app`, `profile/infiniti-q50-2016`, `fix/...`).
2. Verifica que tu código compila limpio (`.ps1` o PlatformIO) y que no incluye datos sensibles ni artefactos de `build/`.
3. Abre un Pull Request describiendo en qué vehículo/emulador probaste los cambios y adjuntando capturas si modificas UI.

---

## English Contributor Guide

Welcome to **OpenIT5** — the open-source ecosystem for **Nissan & Infiniti IT Gen 5** (Clarion / `DENSO_SD`, Android 2.3.7 / API 10, Intel Atom `x86`) head units.

### Adding an App to `catalog.json`
- Target **`minSdkVersion="10"`** (`javac --release 8`, `d8 --min-api 10`), landscape **`800×480`**, pure Java (or `x86` `.so` if native).
- Sign your release APK with **v1 (JAR) signing enabled** (`apksigner --min-sdk-version 10 --v1-signing-enabled true --v2-signing-enabled true`) — Android 2.3.7 requires v1 signatures.
- Include the `ivi.*` `<meta-data>` entries in `AndroidManifest.xml` (see [`re_apks_fabrica.md`](re_apks_fabrica.md)) so App Garage / HomeScreen displays your app.
- Publish the signed `.apk` on **GitHub Releases** matching your `assetPattern` (e.g., `my_app*.apk`) and add a `schemaVersion: 1` entry to [`catalog.json`](catalog.json) with `id`, `name`, `packageName`, `author`, `category`, `githubRepo`, `assetPattern`, `minSdk: 10`, `supportedVehicles`, `summaryEs`, and `summaryEn`.

### Submitting a Vehicle CAN-Bus Profile
- Tested on Nissan (Pathfinder, Murano, Altima, Maxima, Frontier, Titan, etc.) or Infiniti (Q50, Q60, QX60, QX80) IT Gen 5 units? Open an Issue or PR with:
  1. Model, year, engine/trim, region, and HU part number (`factoryConfig31` — **not** serial number or VIN).
  2. `TYPE_GEAR_POSITION (22)` raw enum mapping (`P`, `R`, `N`, `D`).
  3. `TYPE_STEERING_ANGLE (25)` sign convention (left turn `+` vs `-`).
  4. Active sensor IDs out of the **42 HAL signals** (`Sensor.TYPE_*` `12..53`) captured via Dashboard R52's **Technical** tab (`ACTIVE ONLY`) or **IT5 System Inspector**.

### Safety & Privacy Rules
- **Never commit** SD/eMMC dumps (`*.img`), keystores (`*.ks`/`*.jks`), WiFi/OTA credentials (`config.h`), Bluetooth MAC addresses, personal LAN IPs, head-unit serial numbers, VINs, or local username paths.
- Keep all modifications 100% reversible at the app layer and never test diagnostic tools while driving.
