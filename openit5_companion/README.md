# OpenIT5 Companion (Android 8–16)

Aplicación acompañante (**Companion**) para teléfonos Android modernos (Pixel / Pixel Fold / Samsung / etc., API 26+) que actúa como puente **Bluetooth Classic RFCOMM MIP + SLIP/IPv4/TCP** y caché de **GitHub Releases** para head units **Nissan / Infiniti IT Gen 5** (Android 2.3.7).

No requiere root en el teléfono, ni hardware ESP32 adicional, ni memoria USB en el vehículo: instala y actualiza apps en **OpenIT5 Store** directamente desde tu teléfono vía Bluetooth.

---

## Arquitectura del enlace

- **Transporte Bluetooth Classic:** servidor RFCOMM `"MIP"` con UUID `3d92d640-ad7f-11e0-b780-0002a5d5c51b`.
- **Pila SLIP + IPv4 + ICMP + TCP en espacio de usuario (`SlipTcpStack.java`):**
  - IP del teléfono: `192.168.0.3`
  - IP del head unit: `192.168.0.2`
  - Puertos **HAP `:8080` / `:8090`**: responden `headUnitInformation` y `handsetProfile` para mantener activa la sesión OEM MIP/SLIP.
  - Puerto **OpenIT5 Store `:8088`**:
    - `GET /api/ping` — verificación de estado del puente
    - `GET /api/catalog` — catálogo combinado (GitHub Releases + APKs locales)
    - `GET /api/download/<id>` — descarga del `.apk` con encabezado `X-APK-SHA256`

---

## Compilación sin Gradle

Requiere JDK 17 y Android SDK (Build Tools 34.0.0 + `platforms/android-34`). Desde la raíz del repositorio:

```powershell
powershell -ExecutionPolicy Bypass -File .\openit5_companion\build.ps1
```

El APK firmado (v1 + v2 + v3, compatible con Android 8–16) se genera en:

`openit5_companion\build\openit5_companion.apk`

---

## Instalación en Pixel / Android 10–16

1. **Vía ADB:**
   ```powershell
   adb install -r .\openit5_companion\build\openit5_companion.apk
   ```
2. **O copiando el `.apk` al teléfono** y abriéndolo desde Archivos (habilita *"Instalar apps desconocidas"* para tu gestor de archivos si Android lo solicita).

---

## Permisos requeridos (Android 12+ / 13+)

Al pulsar **START BRIDGE**, la app solicita automáticamente los permisos en tiempo de ejecución:

| Permiso | Versión Android | Uso |
|---|---|---|
| `BLUETOOTH_CONNECT` | Android 12+ (API 31+) | Abrir el servidor RFCOMM `"MIP"` y aceptar el enlace del head unit |
| `BLUETOOTH_SCAN` | Android 12+ (API 31+) | Compatibilidad con descubrimiento/estado Bluetooth Classic |
| `POST_NOTIFICATIONS` | Android 13+ (API 33+) | Mostrar la notificación persistente del servicio `connectedDevice` |
| `INTERNET` | Todas | Consultar `catalog.json` y descargar `.apk` desde GitHub Releases |

> **Consejo para Pixel / Android 14+:** Si deseas mantener el puente activo en segundo plano durante viajes largos, desactiva la optimización agresiva de batería para *OpenIT5 Companion* en *Configuración → Apps → OpenIT5 Companion → Uso de batería de la app → Sin restricciones*.

---

## Emparejamiento y uso con el Head Unit

1. **Sincroniza antes de subir al auto (con Wi-Fi o datos):**
   - Abre **OpenIT5 Companion** y pulsa **SYNC GITHUB** para consultar `catalog.json` y los últimos releases de cada repositorio.
   - Pulsa **CACHE APK** en las apps que quieras llevar pre-descargadas (se guarda el `.apk`, se verifica el paquete con `PackageManager` y se calcula su `SHA-256`).
2. **Emparejamiento Bluetooth:**
   - Empareja el teléfono por Bluetooth Classic con el head unit del Nissan/Infiniti desde los ajustes normales de Android.
3. **Inicia el puente:**
   - Pulsa **START BRIDGE** en **OpenIT5 Companion**. Verás la notificación persistente y el estado *Esperando head unit (MIP)...*.
   - Al conectar el vehículo, el contador **RX FRAMES / TX FRAMES** y el visor **PROTOCOL LOG** mostrarán el tráfico HAP (`:8080`) y las peticiones de **OpenIT5 Store** (`:8088`).
4. **Instala desde el auto:**
   - Abre **OpenIT5 Store** en el head unit, selecciona la app y pulsa instalar; la tienda descargará el `.apk` vía `http://192.168.0.3:8088/api/download/<id>`, validará el `SHA-256` y lanzará el instalador.

---

## Sideloading de cualquier APK local (`+ LOCAL APK`)

Puedes enviar al head unit **cualquier archivo `.apk`** almacenado en tu teléfono (por ejemplo compilaciones propias o herramientas de prueba):

1. Pulsa **`+ LOCAL APK`** en la barra de acciones.
2. Selecciona cualquier `.apk` desde el selector de archivos de Android.
3. OpenIT5 Companion valida el paquete, extrae nombre, `packageName`, `versionName`, `versionCode` y `SHA-256`, y lo agrega al catálogo con la insignia **`LOCAL`** (id `local-<nombre>`).
4. El APK aparecerá de inmediato en **OpenIT5 Store** en el head unit listo para instalarse.
5. Cuando ya no lo necesites, pulsa **`DELETE`** en su tarjeta para eliminarlo del teléfono.

---

## Catálogo personalizado (`CATALOG URL`)

Por defecto se usa:

`https://raw.githubusercontent.com/diegoosorno/nissan-pathfinder-mip/main/catalog.json`

Pulsa **`CATALOG URL`** para apuntar a tu propio fork o servidor JSON. Si no hay conexión en el primer arranque, la app incluye un catálogo integrado offline con las apps principales de OpenIT5.
