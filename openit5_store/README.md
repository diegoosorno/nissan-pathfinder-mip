# OpenIT5 Store (`org.openit5.store`, v1.0)

Tienda comunitaria *open-source* para sistemas de infoentretenimiento **Nissan e Infiniti
IT Gen 5 (Clarion / DENSO_SD — App Garage)**. Permite explorar, instalar, actualizar y
desinstalar aplicaciones nativas en el *head unit* **sin volver a usar una memoria USB**
después de la instalación inicial.

Diseñada bajo la estética *Timeless Japanese Futurism* (obsidiana, cian hielo y cobre
*Akatsuki*), con interfaz bilingüe automática (**Español / Inglés**) sincronizada con el
idioma configurado en el vehículo.

---

## Arquitectura

`OpenIT5 Store` está escrita en **Java puro para Android 2.3.7 (API 10)**, compilada en
formato Dalvik DEX `035` y sin dependencias de terceros ni librerías nativas (`.so`), lo
que garantiza compatibilidad independiente de ABI y cero llamadas a APIs modernas no
presentes en el *head unit*.

```text
+-----------------------------------+        Bluetooth MIP / SLIP         +------------------------------------+
|        Teléfono Android           |       (IPv4 192.168.0.3:8088)       |     Head Unit Nissan / Infiniti    |
|        OpenIT5 Companion          | <---------------------------------> |           OpenIT5 Store            |
|  - Sincroniza GitHub Releases     |    GET /api/catalog                 |  - CompanionClient (HTTP/1.1)      |
|  - Cachea APKs / sideload local   |    GET /api/download/<appId>        |  - Verificación SHA-256 al vuelo   |
|  - Sirve catálogo + X-APK-SHA256  |                                     |  - PackageInstaller OEM silencioso |
+-----------------------------------+                                     +------------------------------------+
```

### Componentes principales

- **[`MainActivity.java`](src/org/openit5/store/MainActivity.java):**
  - Pestaña **`TIENDA` (`STORE`)**: lista el catálogo remoto y APKs locales (`[LOCAL]`),
    compara `versionCode` contra los paquetes instalados mediante `PackageManager` y muestra
    acciones contextuales (`INSTALAR`, `ACTUALIZAR`, `REINSTALAR`, `ABRIR`, `QUITAR`).
  - Pestaña **`VEHÍCULO` (`DEVICE`)**: muestra versión de Android/API, ABI de CPU, modelo,
    idioma activo, resumen de `com.ygomi.FactoryConfigProvider` (`PartNumber`, `VehicleType`,
    `Destination`, `Body-shape`, `Engine type`, `TPMS Information`, `HVAC`), apps de usuario
    instaladas y registro cronológico de eventos.
  - **Instalación nativa silenciosa**: guarda el APK descargado con permisos de lectura para
    `system_server` (`MODE_WORLD_READABLE` + `setExecutable`/`setReadable`), valida su
    resumen **SHA-256** y dispara `Intent.ACTION_VIEW` (`application/vnd.android.package-archive`)
    hacia el `PackageInstallerActivity` OEM del *head unit*.
  - **Monitoreo de estado**: escucha `com.ygomi.action.PACKAGE_INSTALLED`,
    `com.ygomi.action.PACKAGE_INSTALL_FAILED` y los *broadcasts* estándar de paquetes de
    Android (`PACKAGE_ADDED`, `PACKAGE_REPLACED`, `PACKAGE_REMOVED`).
- **[`CompanionClient.java`](src/org/openit5/store/CompanionClient.java):** cliente HTTP
  ligero (`HttpURLConnection`, API 10) dirigido por defecto a `http://192.168.0.3:8088`,
  con descarga por flujo (*streaming*), reporte de progreso y cálculo SHA-256 incremental
  validado contra la cabecera `X-APK-SHA256`.
- **[`StoreEntry.java`](src/org/openit5/store/StoreEntry.java):** modelo de datos de cada
  aplicación (metadatos, repositorio GitHub, tamaño, versión, estado en caché y resumen
  bilingüe).
- **[`I18n.java`](src/org/openit5/store/I18n.java):** detección y sincronización automática
  Español / Inglés según la configuración regional del vehículo.

---

## Instalación inicial (una sola vez por USB `.epk`)

App Garage únicamente requiere el contenedor cifrado `.epk` para instalar la primera
aplicación desde memoria USB. Una vez instalada `OpenIT5 Store`, todas las demás apps
(y las futuras actualizaciones de la propia tienda) se instalan de forma inalámbrica.

1. Obtén `openit5_store.epk` desde la última versión en **GitHub Releases** o compílalo
   localmente (ver sección de compilación).
2. Formatea una memoria USB en **FAT32** y copia `openit5_store.epk` en la **raíz** de la
   unidad.
3. Conecta la USB al puerto de datos del vehículo.
4. En el *head unit*, abre **App Garage → App Garage Settings → Install App from USB**.
5. Selecciona `openit5_store.epk` y espera la confirmación de instalación.

> El archivo `.epk` envuelve `openit5_store.apk` (firmado con esquema JAR v1 compatible con
> Android 2.3.7) cifrado con el certificado público OBU `IT5.YGOMI.COM CA`. La instalación es
> 100 % reversible desde el mismo menú de App Garage.

---

## Instalación inalámbrica y auto-actualizaciones vía OpenIT5 Companion

Después de instalar `OpenIT5 Store` por USB:

1. Instala y abre **OpenIT5 Companion** (`openit5_companion.apk`) en tu teléfono Android.
2. Conecta el teléfono al vehículo por **Bluetooth** (el enlace MIP/SLIP establece la red
   interna `192.168.0.2` ↔ `192.168.0.3` y Companion escucha en el puerto `8088`).
3. Abre **OpenIT5 Store** en el vehículo; la tienda consulta automáticamente
   `http://192.168.0.3:8088/api/catalog` (o toca **`ACTUALIZAR`** en la barra superior).
4. Toca **`INSTALAR`** o **`ACTUALIZAR`** en cualquier app del catálogo (como `Dashboard R52`,
   `Pathfinder Inspector` o nuevas versiones de la propia `OpenIT5 Store`) o en cualquier APK
   cargado localmente en el teléfono (`[LOCAL]`).
5. `OpenIT5 Store` descarga el `.apk`, verifica su integridad **SHA-256** y lo instala en
   segundo plano mediante el `PackageInstaller` nativo de IT Gen 5.

---

## Compatibilidad (Nissan e Infiniti IT Gen 5)

El manifiesto ([`AndroidManifest.xml`](AndroidManifest.xml)) declara los metadatos universales
de **Ygomi / App Garage** para permitir ejecución en toda la plataforma IT Gen 5 sin bloqueos
por modelo o región:

| Metadato Ygomi | Valor | Propósito |
|---|---|---|
| `ivi.vehicleBrand` | `ALL` | Compatible con Nissan e Infiniti |
| `ivi.vehicleType` | `0xffff` | Todos los códigos de vehículo |
| `ivi.dcuType` | `ALL` | Todas las variantes DCU / head unit |
| `ivi.destination` | `0xff` | Todas las regiones / mercados |
| `ivi.engineType` | `ALL` | Todas las motorizaciones |
| `ivi.supportDisplay` / `ivi.defaultDisplay` | `ALL` / `LOWER` | Pantallas simples y dobles (InTouch) |
| `ivi.isDistractive` / `ivi.Disclaimer` | `false` / `false` | Sin bloqueo innecesario de interfaz |

- **Plataforma objetivo:** Android 2.3.7 (API 10, Dalvik DEX `035`), arquitectura agnóstica
  (Java puro, probado en Intel Atom `x86`/`i686` Clarion / DENSO_SD).
- **Verificación de API 10:** todas las referencias DEX externas de clases, métodos y campos
  se validan contra `framework.jar` y `core.jar` extraídos de un *head unit* IT Gen 5 real
  (0 métodos faltantes post-API 10).
- **Vehículos compatibles (IT Gen 5 con App Garage):** Nissan Pathfinder (R52), Altima,
  Maxima, Murano, Rogue, Armada, Titan, GT-R; e Infiniti Q50, Q60, Q70, QX60, QX80 equipados
  con sistema InTouch / IT Gen 5.

---

## Compilación local

### Requisitos
- OpenJDK 17 (`javac`, `keytool`)
- Android SDK (`build-tools;34.0.0`, `platforms;android-34`)
- Python 3 + `cryptography`
- `appgarage-dash/tools/epk_tool.py` y `appgarage-dash/keys/obu_cert.pem`

### Compilar solo OpenIT5 Store

```powershell
powershell -ExecutionPolicy Bypass -File .\openit5_store\build.ps1
# Genera:
#   openit5_store/build/openit5_store.apk
#   openit5_store/build/openit5_store.epk
```

### Compilar todo el paquete de lanzamiento (Release)

```powershell
powershell -ExecutionPolicy Bypass -File .\build_release.ps1
# Genera todos los .apk, .epk y SHA256SUMS.txt en release_dist/
```

> **Nota sobre `keystore.ks`:** `openit5_store/build/` y `openit5_store/keystore.ks` están
> excluidos del repositorio. Conserva el mismo `keystore.ks` entre compilaciones para que
> Android permita actualizar `OpenIT5 Store` encima de una instalación previa (incrementando
> `versionCode`) sin necesidad de desinstalarla.
