# Bitácora del proyecto — Nissan Pathfinder 2017 (R52) Head Unit

> Registro cronológico de trabajo, decisiones, estado y pendientes.
> Última actualización: 2026-12-23 (ecosistema OpenIT5 + Dashboard R52 v2.1 + RE APKs de fábrica).

## 1. Objetivo general

Ampliar la funcionalidad del head unit **Clarion IT Gen 5** (Nissan Connect,
Part No. 283855ZA0A, región MEX EC, Android 2.3.7 / API 10, OS BB.3110,
Navi SW 106, SD 25920 4GT0C) explotando sobre todo la vía **Bluetooth** y
habilitando acceso al sistema (menú de ingeniería, shell root, sideload de
mapas/apps).

**Restricción**: NO tocar el módulo piggyback con Android Auto ya instalado
(el sistema OEM queda intacto para cámara 360°, clima y controles de fábrica).

## 2. Decisiones de arquitectura

| Decisión | Detalle |
|----------|---------|
| Vía principal de red | Ethernet (adaptador USB↔Ethernet CDC-ECM); WiFi como plan B (drivers difíciles en API 10) |
| Vector de entrada | Bluetooth RFCOMM (Airbiquity HAP/MIP) como canal de control separado del HTTPS con pinning |
| Rol del ESP32 | Emulador remoto en el garage (WiFi 2.4 GHz + HTTP + OTA). Actualmente cliente SPP hacia la MAC del HU; pendiente verificar por SDP si el HU requiere servidor RFCOMM con UUID propietario `3d92d640-ad7f-11e0-b780-0002a5d5c51b` |
| Ubicación del ESP32 | Garage, junto al HU (lejos de la laptop). Control/captura remotos vía WiFi, HTTP y OTA |
| Sideload | APKs antiguos compatibles con API 10: Google Maps ~7.x, Waze viejo, OsmAnd/OsmDrive old, Sygic viejas |
| Orden de ataque | 1) desmontar/fotografiar parte trasera → 2) menú de ingeniería con config en USB → 3) UART serie para shell root → `adb tcpip` por Ethernet → 4) instalar APKs old |

## 3. Trabajo completado

### 3.1 Identificación y entorno
- HU identificado: Clarion IT Gen 5, Android 2.3.7 (API 10).
- Laptop: Intel BT con RFCOMM/PAN y puertos COM7/COM8 (SPP); Python 3.12.10,
  ADB 1.0.41, OpenJDK 17.0.20.1.
- Instalados `pyserial`, `androguard` (`requirements.txt`); scripts `apk_analysis.py`,
  `apk_deep.py` ejecutados; informes `apk_report.txt`, `apk_report2.txt`, `apk_deep_report.txt`.

### 3.2 Análisis del APK
- **jadx v1.5.1** (en `jadx/`) descompiló exitosamente el APK v1.3.8.
- Código Java en `apk_extracted/v138_jadx/sources/`.
- **Protocolo Bluetooth reconstruido** (ver `protocolo_bt_hap.md`):
  - Framing HMSP: `magic "HMSP"(4) + protoVer 0x0101(2) + payloadLen(4) + msgId(2) +
    segIndex(2) + segTotal(2) + tranId(2) + payload(N) + CRC-16/CCITT-FALSE(2)`.
  - Fragmentación verificada en `MspLayer` (`c.java`): MTU = **964 bytes** por segmento.
  - Handshake de capa de transporte (`c.java:115-131`): `0x8001` → `0x8101 (82 00)`,
    `0x8002` → `0x8102 (82 00)`, `0x8003` → `0x8103 (vacío)` con mismo `tranId`.
  - Confirmado que los payloads sobre RFCOMM son **binarios** (no JSON): `0x2001`/`0x2002`
    son peticiones `HU → App` (`GET_TEXT`/`GET_IMAGE`) y la respuesta de texto `App → HU`
    es `0x2101` (`8449`).
  - Estructura binaria exacta del msg `0x0014` (`HEAD_UNIT_INFORMATION_INDICATION`)
    confirmada en `f.java:1027`: 20 bytes fijos (`huType` 5 B, `huSN` 12 B,
    `templateInfo` 2 B BE, `meterStatus` 1 B).
  - TCP/IP emulado sobre RFCOMM (MTU 536, TTL 55); certificados BKS en
    `apk_extracted/v138/assets/certs/` (gateway `viaaq.net`).

### 3.3 Firmware ESP32 (emulador MIP)
- **v1.1.1 (2026-12-22):** `FW_VERSION`, OTA HTTP streaming (`POST /api/firmware`),
  decodificador `0x0014`, reintento BT cada 30 s.
- **v1.2.0 (2026-12-22 — refactor completo y fixes críticos):**
  - Modularizado en `hmsp_protocol.h/.cpp`, `ring_log.h`, `web_ui.h`, `config.h.example`
    y `esp32_mip_emulator.ino`.
  - **Parser HMSP:** corregido overflow de `uint8_t payloadIdx` (ahora `uint32_t`),
    eliminado el array de 4 KB en stack (CRC-16 incremental sobre cabecera real + payload),
    ventana deslizante de 1 byte en `WAIT_MAGIC`, buffer estático sin `malloc`/`free`
    y `reset()` al desconectar BT.
  - **Protocolo:** segmentación automática MTU 964 B, `tranId` autoincremental,
    envío binario hex (`/api/send?id=...&hex=...`), y auto-respuestas activables para
    `0x8001`–`0x8003`, `0x0001` (`SET_LANGUAGE`) y `0x0012` (`RESUME_APP`).
  - **Concurrencia:** Bluetooth aislado en tarea FreeRTOS dedicada en **Core 0**;
    `SerialBT.connect()` ya no bloquea HTTP ni OTA en Core 1. Se añadieron controles
    `POST /api/bt/{pause,resume,reconnect,autoreply}` y pausa automática durante OTA.
  - **Log y dashboard:** buffer circular thread-safe con secuencia monotónica (`#seq`),
    streaming HTTP chunked (`GET /api/log?since=N` + header `X-Log-Last-Seq`),
    `/api/status.json` y dashboard que respeta el scroll del usuario.
  - **Seguridad y OTA:** `config.h` retirado del índice de Git (reemplazado por
    `config.h.example`), `OTA_PASSWORD` ya no se expone en errores 401/404, AP de
    respaldo protegido con WPA2, manejo de `RAW_ABORTED` y validación de magic byte
    `0xE9` para impedir flashear `.merged.bin` por error.
  - **Herramientas:** `deploy.ps1` para compilación/OTA automatizados; corregidos
    `esp32_web_capture.py` (sin duplicar logs), `esp32_capture.py` (filtro `hwid`),
    `scan_esp32.py` (subred dinámica + JSON), `apk_deep.py` y `requirements.txt`.
- **v2.0.1-idf (2026-12-22 — migración a PlatformIO + ESP-IDF 5.3.1 en `esp32_mip_idf/`):**
  - Emulador completo de Smartphone para pasar el emparejamiento de audio de la HU:
    **CoD Smartphone `0x5A020C`**, **A2DP Source (`0x110A`)**, **HFP AG (`0x111F`)**,
    emparejamiento dual **SSP (auto-confirm) + PIN `0000`**, servidor RFCOMM `"MIP"`
    y **registro SDP propietario de 128 bits (`3d92d640-ad7f-11e0-b780-0002a5d5c51b`)**
    habilitado con `CONFIG_BT_L2CAP_ENABLED=y` (`BTC_SDP_INCLUDED=TRUE`).
  - BLE deshabilitado en compilación (`CONFIG_BT_BLE_ENABLED=n`), `RING_LOG_CAPACITY=48`,
    HTTP + OTA (`esp_http_server` + `esp_ota_ops`) iniciados **antes** de `btMipInit()`
    y confirmación anti-rollback solo si HTTP arranca correctamente.
  - Compilado limpio (`1,333,312 B`, 65.6% del slot de 1.93 MB en `partitions.csv`,
    29.3% RAM estática). `deploy.ps1` usa junction `%TEMP%\mip_idf` para evitar
    el rechazo de espacios en rutas de ESP-IDF/CMake.
- **v1.2.3 (2026-12-22 — verificado en hardware real ESP32 + OTA HTTP 100% OK):**
  - **Particiones OTA (`PartitionScheme=min_spiffs`):** reemplazado `huge_app`
    (que solo tiene 1 slot de 3 MB sin `ota_1` e impedía cualquier OTA) por
    `min_spiffs` (dos slots `ota_0` + `ota_1` de 1.96 MB c/u; el sketch de 1.67 MB
    ocupa 85% del slot).
  - **Optimización de RAM (`~49 KB` heap libre al arrancar):** `SerialBT.begin("MIP", true, true)`
    (`disableBLE=true` → `BT_MODE_CLASSIC_BT`), `ENABLE_MDNS=0` y `ENABLE_ARDUINO_OTA=0`
    por defecto (activables en `config.h`), `HMSP_MAX_PAYLOAD=1024 B`, `RING_LOG_CAPACITY=80`.
  - **OTA HTTP en `WebServer` 3.x:** `server.collectHeaders({"X-Key"})`, respuesta
    en `handleFirmwareComplete()` (evita cabeceras duplicadas) y `deploy.ps1` usa
    `curl.exe -H "Expect:" --data-binary` (evita bloqueo `Expect: 100-continue` de
    PowerShell 5.1). Verificado en vivo: **1,674,176 B en 7 s → HTTP 200 → `SW_CPU_RESET`**.
  - **Streaming `/api/log`:** `Content-Length` exacto línea por línea (evita el
    cuelgue de terminación chunked en `WebServer` 3.x) y `bt_worker` en Core 1.

### 3.4 Backup de la SD de navegación + RE inicial del formato de mapas (2026-12-22)

- **SD identificada:** unidad de mapas Nissan P/N `485-1933-00` (etiqueta de volumen
  FAT32), 7 969 177 600 B de disco (disk 2, lector USB multi-slot; disk 3 = RAW, slot vacío).
- **Backup 1:1 ejecutado y VERIFICADO**: imagen maestra cruda
  `sd_backup\SD_E_20261222_164804.img` (7 758 413 824 B, lectura vía `\\.\E:`,
  probe `\\.\PHYSICALDRIVE<n>` → acceso denegado → fallback a ruta de volumen),
  copia de trabajo `..._TRABAJO.img` para ingeniería inversa, metadatos en
  `..._metadata.txt` y maestra marcada solo-lectura. Verificación: re-lectura
  completa de la SD con SHA256 idéntico a la maestra
  (`863e02a11451508482af0ef0852136f4955282b05ce0b579c858f0e85d4bd470`) → **OK**.
- **Bug corregido en el script:** las asignaciones `$n = $Stream.Read(...)` dentro de
  los bucles de lectura filtraban el tamaño del bloque al pipeline, convirtiendo el
  retorno de `Get-StreamHash` en un `Object[]` (`[sizes…, hash]`) y haciendo fallar
  siempre la comparación `-Verify`. Fix: consumir la asignación en la condición del
  `while` (`while (($n = $Stream.Read(...)) -gt 0)`) en los 3 bucles + `Select-Object
  -Last 1` como red de seguridad en la comparación.
- **Contenido de la SD (2 171 archivos, ~1.65 GB datos + libres):**
  - `MAPAL001\` — 17 tiles base de mapa (`B18R0C8R.DAT` … hasta 141.9 MB), nomenclatura
    de rejilla `B<region>R<fila>C<columna>R`.
  - `OBJCT001\00|01\` — 1 578 archivos de objetos/POI (`0000001L/M/S.DAT` = tamaños L/M/S).
  - `HOUSE001\` — 170 archivos de nomenclatura/direcciones (`B1810C17.DAT` …).
  - `REFER001\` — 259 archivos de referencia (`ADDRE*.DAT.cmp`, `POINT*.DAT.cmp`) +
    índices `.ind`; **`.cmp` = zlib simple** (magic `78 9C`), listados en `CMP.LST`.
  - `DFRMR001\` — 50 iconos de mobiliario vial en **PNG**.
  - `NICON001\NICON001.DAT` — banco de iconos de navegación (699 KB).
  - `SPEECH\` — TTS/VR (Nuance): voces MX/US/CF (paulina, samantha, julie), `.lcf/.tbl/
    .gid/.hdr` = gramáticas y datos de reconocimiento de voz (no son mapas).
  - `VER_INFO\DB_INFO.TXT` — `GMEXN-21-102-100`, edición `15-01`, P/N `485193300-001`.
- **Formato de mapa (Clarion CLA-NAVI06):** todos los `.DAT` de mapa/comparten header de
  1280 B con campos de texto **UTF-16BE** en registros de 64 B:
  `CLARION` (vendor) / `ZENRIN` (proveedor de datos) / `CLA-NAVI06-01` (formato) /
  `FORMAT VERSION X08-03-00` / `DATA VERSION 15/02/09/01` / `V06.00.00` (engine) /
  `NAVTEQ 14Q4` (fuente cartográfica, Q4-2014; iconos `12Q4`). Relleno `FF` entre campos.
  Tras el header hay campos binarios (posible bounding box del tile, floats BE).
- **Implicación para OSM:** formato propietario Zenrin/Clarion sobre datos NAVTEQ →
  ruta C (conversor propio OSM→CLA-NAVI06) es viable pero costosa; la ruta recomendada
  sigue siendo **A** (sideload de app OSM-nativa API 10: OsmAnd/Sygic/Waze legacy).

### 3.5 Adaptación del convertidor OSM→CLA-NAVI06 + dry-run exitoso (2026-12-22)

- **Anchor cache construido (`build_anchors.py`):** escaneó `POINT001.DAT.cmp` (408 streams
  zlib) y extrajo 9 categorías donantes con nombres reales de la SD México:
  - `restaurant` ← "RESTAURANTE BUFFET CALIFORNIA"
  - `fast_food` ← "CANTINA EL GALLITO"
  - `fuel` ← "PEMEX"
  - `bank` ← "BBVA BANCOMER"
  - `cafe` ← "CAFE SAN ANTONIO"
  - `supermarket` ← "ABARROTES 10 DE ENERO"
  - `convenience` ← "TIENDA DE ROPA ALADO MUEBLERIA"
  - `pharmacy` ← "FARMACIAS LINDAVISTA"
  - `hotel` ← "HOTEL POSADA DEL LAGO"
  
  Cada donante se guardó como bloque plano `[u32 total_size][u32 record_count=1][name\0][coords_placeholder]`
  y se cacheó en `%TEMP%\nc_cat_anchors.pkl`.

- **Fixture de dry-run configurado (`fake_card/`):**
  - Copiado `POINT001.DAT.cmp` (9.5 MB) a `fake_card/REFER001/`.
  - Creado `POINT001.DAT.ind` mínimo (18,432 B, headers `num_blocks=1`, `total_size=9554616`).
  - Sembrado cache OSM (`osm_ensenada_pois.json`): 460 POIs de Ensenada/Tecate
    (bbox 31.75,−116.95,32.75,−116.05) vía Overpass API.

- **`run_update.py` mejorado:** añadido argumento `--card` para especificar ruta explícita
  de tarjeta (útil para testing con `fake_card/` sin necesidad de montar imagen FAT32).

- **Dry-run ejecutado y exitoso:**
  ```bash
  python run_update.py --stages check,pois --dry-run --region ensenada \
    --card %TEMP%\opencode\fake_card
  ```
  - **check:** válida estructura `fake_card/` (1 tile MAPAL, dirs OK).
  - **pois:** cargó 460 POIs del cache, construyó 460 bloques donantes (restaurant: 160,
    fast_food: 112, pharmacy: 88, cafe: 44, fuel: 29, bank: 27), mostró que appending
    a `POINT001.DAT.cmp` funcionaría sin writes reales.

- **Análisis de formato POINT001 confirmado:** trie B+ de Zenrin con 408 streams zlib;
  nombres en single-byte ASCII (no UTF-16), ordenados alfabéticamente. Los streams 1+
  contienen las hojas del trie con POIs reales (nombres españoles: ABARROTES, FARMACIAS,
  PEMEX, OXXO, etc.).

- **Scan inicial de tiles MAPAL:** procesó muestras iniciales (B10R0C0R = Comitán
  Chiapas, B10R0C8R = Puerto Escondido Oaxaca, B18R0C0R = Yucatán península) y luego
  fue reemplazado por el enfoque más rápido `derive_grid_v2.py` usando `lib/mapal.py`.

**Adaptaciones completadas hoy:**
1. ✅ `build_anchors.py` — extrae categorías donantes de POINT001–POINT033.
2. ✅ `fake_card/` fixture — POINT001.DAT.cmp/.ind + cache OSM Ensenada.
3. ✅ `run_update.py --card` — ruta explícita para testing.
4. ✅ Dry-run verificado — 460 bloques POI listos para append.

**Pendiente para siguiente sesión:**
- Finalizar scan de 17 tiles → derivar origen geográfico + fórmula `B{hex}R0{X}{S}R`.
- Adaptar updaters restantes (OBJCT001 tiered, HOUSE001 addresses) a estructura real SD.
- Probar append real en `_TRABAJO.img` (no en master).
- Actualizar `BITACORA.md` con resultados del scan completo.

### 3.6 Verificación de integración + derivación de fórmula de rejilla (2026-12-22, tarde)

- **Tests de integración del anchor cache (`test_anchor_integration.py`):** 4/4 pasan:
  1. `load_anchors()` — 9 categorías donantes (bloques 254–279 B) desde `%TEMP%\nc_cat_anchors.pkl`.
  2. `build_poi_block()` — parcheo de nombre en offset 8 verificado; nombres largos truncados OK.
  3. `bulk_append_blocks()` dry-run — 3 bloques (797 B) sin modificar el archivo fixture (9,554,616 B intacto).
  4. `read_ind()` — índice del fixture parseado (`num_blocks=1`, `total_size=9554616`).

- **Fórmula de rejilla de tiles (en derivation):** ground truth de 3 tiles completados:
  - `B10R0C0R` = Comitán, Chiapas (~16.2°N, ~−92.2°W)
  - `B10R0C8R` = Puerto Escondido, Oaxaca (~15.8°N, ~−97.1°W)
  - `B18R0C0R` = Península de Yucatán (~19°N, ~−90°W)
  - `B28R0E0R` = Ensenada, Baja California (~32°N, ~−116.5°W) [geo por nombre de calle]

  Script v1 (`derive_grid_formula.py`) descartado: escaneo byte-por-byte de `\x58` era
  lento en tiles de 148 MB. Script v2 (`derive_grid_v2.py`) usa `lib/mapal.py`:
  `find_records()` (magic `\x58\x85`) + `_decompress()` (límite 8 KB) + parseo del header
  de 44 B + nodos FROM/TO en vtx[29]/vtx[30] → bounding box real por tile.

  Candidatas de fórmula para latitud (B campo hex): `lat_base = B×0.75 + 4` o
  `lat_base = B×0.6 + 6` — pendiente confirmar con coordenadas reales extraídas.
  Para longitud: `lon_base = 52 − 12×R − (5 si S='8')` encaja con las 4 ground truths
  (R=0xC→−92/−97°W, R=0xE→−116°W) pero requiere validación con bbox real.

- Búsqueda web (GitHub API) encontró **`dpitek/nissan-nav-updater`** (Python, activo,
  último push 2026-12-19): actualiza mapas de SD de navegación Nissan/Infiniti
  CLA-NAVI06-01 con datos OSM gratis (Overpass API). Clonado en
  `nissan-nav-updater/`.
- Coincide con nuestro formato: CLA-NAVI06-01 + NAVTEQ 14Q4; probado en Infiniti
  Q60. Hace: vías en capa de display (`MAPAL001`, registros zlib `58 85` wbits=13),
  POIs de OSM (`REFER001/POINT047.DAT.cmp` B+ trie), dealers (`REFER002`).
  NO hace: routing turn-by-turn (`RDSTM001`) ni búsqueda por dirección
  (`HOUSE001` B-tree) — esas capas no las modifica.
- **Validado en nuestro entorno:** `python tests\test_tiles.py` + `test_mapal.py`
  → 18/18 pasan (Python 3.12.10; requiere `PYTHONIOENCODING=utf-8` en consola
  cp1252 de Windows).
- **Adaptaciones pendientes para nuestra SD (México GMEXN):**
  1. `lib/card.py` es macOS (`diskutil`) → portar detección/expulsión a Windows
     (o trabajar sobre la imagen `*_TRABAJO.img`).
  2. Fórmulas de tile derivadas de tarjeta EE.UU. (Q60, tiles NC); nuestra SD
     tiene `B10/B18/B20/B28/B30` × `R C/D/E` × sufijo `0/8` (+`LEV3456R.DAT`),
     compatible con su regex pero **verificar el origen geográfico** decodificando
     el bbox del header de un tile antes de escribir.
  3. Nuestra SD no tiene `REFER002`/`RDSTM001`; tiene `OBJCT001` (POIs),
     `DRSTR001.DAT`, `MMAIN001.DAT`, `BICON001` → mapear sus updaters a nuestra
     estructura real.
  4. Repo sin licencia explícita (`license: null`) → uso personal/adaptación;
     considerar contactar al autor antes de redistribuir.

### 3.7 Estructura HOUSE001 + OBJCT001 decodificada (2026-12-22, noche)

Análisis de muestras de la SD (`sdhdr\`: `B1810C17.DAT`, `B1900C07.DAT`,
`OBJCTIDX.DAT`, `0000001L.DAT`) con `analyze_objct_house.py` + `decode_house001.py`:

- **HOUSE001 (direcciones, 170 archivos `B{lat}C{lon}.DAT`):**
  - Header UTF-16 (0x0000–0x2200): `CLARION` / `ZENRIN` / `CLA-NAVI06-01` /
    `FORMAT VERSION X08-03-00` / `DATA VERSION 15/02/09/01` / `V06.00.00` /
    `NAVTEQ 14Q4` — mismo patrón que POINT001.
  - A partir de `0x2200`: streams zlib (`58 85`) de ~100–200 B cada uno; cada stream
    descomprimido = cabecera 4 B (`8C xx 9F yy`) + campos u16 + **nombres de lugares
    en ASCII** (`SAN CARALAMPIO MONTE PALIDO`, `TENAM PUENTE`, `FRANCISCO SARABIA`…)
    + **coordenadas tile-relative** (p.ej. `40 3D FF FF` → 0x3D40 = 15680 →
    lat_rel/65536 = 0.2393°) — mismo encoding u16 BE /65536 que MAPAL/POINT.
  - Consecuencia: agregar direcciones OSM = insertar streams con nombre+coords;
    el `.ind`/índice de streams debe crecer en paralelo.

- **OBJCT001 (POIs gráficos, 1,578 archivos):**
  - `OBJCTIDX.DAT` (68,808 B): header `00 00 00 08` (formato v8) + totales
    (`00 00 6E F4` / `00 00 6E FC`) + entradas repetitivas de 8 B con marcador
    `8C xx 9F yy` (misma familia de marcadores que HOUSE001) + valor.
  - Objetos `00\|01\NNNNNNN{L|M|S}.DAT` (p.ej. `0000001L.DAT`, 90,516 B):
    sin streams zlib — datos crudos. Estructura observada: encabezado de conteos
    (u32 LE: `04`, `1E`, pares `(1, offset)`), bloques de ~0x4C B con patrón
    `00 00 04 00 01 00 00 00 01 00 00 00` + relleno + `10 27`, y al final
    **registros de 12 B `[u32 lat_rel, u32 lon_rel, u16 tipo, u16]`** con
    coordenadas tile-relative (p.ej. `9A 2E 00 00 / 42 BC 00 00` →
    0.1820° / 0.7354°) → mismos puntos que pueden generarse desde OSM.
  - Los sufijos `L/M/S` sugieren 3 tamaños/clases de objeto (Large/Medium/Small).

- **Plan de adaptación de updaters (siguiente paso):**
  1. `update_pois.py` ya cubre `REFER001/POINT001` (dry-run OK, 460 POIs Ensenada).
  2. Nuevo `update_house.py` → streams de direcciones en `HOUSE001/B{lat}C{lon}.DAT`
     (naming + record format ya documentados arriba).
  3. Nuevo `update_objct.py` → puntos en `OBJCT001` (índice + objetos); requiere
     confirmar el campo `tipo` (categoría) antes de escribir.
  4. `update_dealers.py` del repo apunta a `REFER002/POINT047` (layout EE.UU. Q60)
     → **no aplica** a nuestra SD México (no existe `REFER002`); se omite o se
     re-apunta a `OBJCT001`.

### 3.8 Integración objct/house en el convertidor + verificación de offsets (2026-12-22, noche tardía)

- **Updaters nuevos creados y cableados en `run_update.py`** (etapas por defecto:
  `check,pois,objct,house,eject`):
  - `updaters/update_objct.py`: parsea objetos `OBJCT001/NNNNNNN{L|M|S}.DAT`,
    detecta escala de coordenadas por archivo (candidatos `65536…1048576`,
    criterio: coords ≤ ±5°), inserta registros de 12 B `[i32 lat, i32 lon,
    u32 tipo]` al final del run de coordenadas (no destructivo) y corrige el
    header: campos offset `+12` y `[49]` (nº registros × 65536) `+65536`.
  - `updaters/update_house.py`: demo = una dirección ("CALLE HEROICA MEXICALI",
    31.87 / −116.60) en el primer `HOUSE001/B1810C17.DAT`; coords absolutas
    lat/lon × 65536; recompresión del stream con `zlib.compressobj(6,
    zlib.DEFLATED, 13)` (mantiene magic `58 85` y convención MAPAL).
- **Fixture `fake_card` completado** con muestras reales; ruta end-to-end
  verificada: dry-run + escritura real + `verify_fixture_write.py`
  (objct: 427/388 recs appended @0xD0, escalas 131072/262144; house:
  `B1810C17.DAT` → 8851 B, 1 stream @8704, 238 B).
- **Verificación de offsets del header OBJCT001** (`peek_objct_offsets.py`
  sobre 5 muestras L×3/M×1/S; salida en
  `%TEMP%\opencode\peek_objct_offsets_out.txt`):
  - `[8],[9],[11],[13]` → offsets genuinos a secciones de nombre/atributo
    (apuntan pasada la fin del run de coords) → fixup `+12` ✓ (implementado).
  - `[14]` → offset válido en todas las muestras (L: `0x8034`, M: `0x2034`,
    S: `0x0834`; patrón: parte alta por clase + `0x34`) → candidato a fixup.
  - `[50],[51]` → valores pequeños (372/528, 683/512, 349/355) dentro del
    run de coords → counts/sizes, **no** offsets → sin fixup.
- **Auditoría y corrección de bugs (`2026-12-22`, cierre de jornada):**
  - **`update_objct.py`:** confirmado por inspección directa de `0000001L/M/S.DAT` que
    `[14]` (`0x8034`/`0x2034`/`0x0834`) es el tamaño de payload/textura LOD (en clase S
    `0x0834` cae dentro del run de coordenadas), **no** un offset; se dejó
    `HEADER_OFFSET_FIELDS = (8, 9, 11, 13)` aplicado dentro de `append_record()`.
    Corregido además: `u.save()` faltante en `run()`, conversión/validación de
    coordenadas tile-relative (rechaza absolutas fuera de rango) y prefijo `f` en
    mensaje de error de `load_osm_pois()`.
  - **`update_house.py`:** corregido bug crítico en `_find_streams()` que usaba
    `d.unconsumed_tail` (siempre vacío sin `max_length`) en lugar de `d.unused_data`,
    lo que absorbía y truncaba los streams 1..13 al escribir; ahora detecta los 14
    streams de `B1810C17.DAT` y escribe in-place dentro del relleno `0x00` de bloques
    de 256 B manteniendo tamaño de archivo y offsets exactos de los streams hermanos.
  - **Tests (`tests/test_objct_house.py`):** 4/4 nuevos tests de round-trip (sintéticos
    y muestras reales `B1810C17.DAT`, `0000001L/S.DAT`); suite completa **22/22 OK**.
  - **Emulación offline (`run_pathfinder_vm.py`):** lanzador QEMU x86 (`-snapshot` solo
    lectura) para `OriginalNissanPathfinderDump.img` con consola `/dev/ttyUSB0` en
    `127.0.0.1:2323` y redirección SSH `127.0.0.1:2222 -> 192.168.3.55:22`.
  - **Seguridad Git:** `esp32_mip_emulator/config.h` purgado del historial completo de
    la rama `main` y sincronizado a `origin/main` (`forced update`).

### 3.9 Rejilla México exacta, fix `.cmp/.ind` real y escritura verificada en `*_TRABAJO.img` (2026-12-22)

- **Hallazgo crítico en `OBJCT001`:** inspección de vértices (`0000001L/M/S.DAT`) confirmó
  que `OBJCT001` almacena **modelos 3D de monumentos/edificios** (`[i32 x, i32 y, u32 z]`
  en polígonos rotados por altura + texturas LOD de 32 KB / 8 KB / 2 KB en `hdr[14]`),
  **no POIs**. Se retiró `objct` de `DEFAULT_STAGES` en `run_update.py` para evitar
  corromper los 526 modelos 3D.
- **Fórmula exacta de rejilla México (`GMEXN`, super-malla Zenrin 8×8) en `lib/tiles.py`:**
  - $\text{lat\_sur} = B \times \frac{2}{3}^\circ$ ($\Delta\text{lat} = \frac{16}{3}^\circ \approx 5.3333^\circ$, `B10`..`B30`).
  - $\text{lon\_oeste} = 100 - \text{RS}$ ($\Delta\text{lon} = 8.0^\circ$, `C0`..`E0`).
  - Implementadas `gmexn_tile_name`, `gmexn_tile_base`, `gmexn_tile_bbox`,
    `gmexn_mapal_tiles`, `gmexn_all_tile_paths` y `gmexn_find_tile_for_coord`,
    validadas en `tests/test_tiles_mexico.py` contra 21 ciudades mexicanas y los 16
    tiles reales de la SD (`26/26` tests totales pasando).
- **Fix crítico de `.DAT.cmp/.ind` real (`lib/refer.py`):** al inspeccionar el
  `REFER001/POINT001.DAT.ind` real (1,648 B) dentro de `*_TRABAJO.img` se confirmó que
  es un contenedor Clarion de bloques zlib de 64 KB (`[uncomp_sz, comp_sz, nblocks,
  block_size]` + tabla de offsets `u32 LE` desde `0x10`). Se corrigieron `read_ind`,
  `write_ind`, `bulk_append_blocks` (re-trocea solo el último bloque parcial en streams
  zlib de 64 KB dejando los bloques previos idénticos byte a byte) y `verify_cmp_ind`.
- **Escritura verificada end-to-end sobre `SD_E_20261222_164804_TRABAJO.img`:**
  - Nuevo `lib/fat32_img.py` + `run_update.py --img` (con salvaguarda que rechaza
    escribir en imágenes de solo lectura o sin `TRABAJO`/`WORKING`/`TEST`).
  - Ejecutado `--stages check,pois,house --region ensenada`:
    - `REFER001/POINT001.DAT.cmp`: `9,554,616 B → 9,560,012 B` (+460 POIs / +124,156 B
      descomprimidos en 2 nuevos bloques zlib: 408 → **410 bloques**, todos verificados).
    - `REFER001/POINT001.DAT.ind`: `1,648 B → 1,656 B` (410 offsets exactos).
    - `HOUSE001/B1810C17.DAT`: `11,008 B → 11,008 B` (**14/14 streams zlib intactos**).
    - Verificación post-escritura: **`FAT1 == FAT2` OK** (`6.02 GB` libres); imagen
      maestra `SD_E_20261222_164804.img` intacta (`IsReadOnly = True`).

### 3.10 Ingeniería inversa de APKs de fábrica (`p5`), Dashboard R52 v2.1 y ecosistema OpenIT5 (2026-12-23)

- **Extracción solo lectura y RE completa de `/system` (`p5`) — documentado en [`re_apks_fabrica.md`](re_apks_fabrica.md):**
  - Extraídos **58 APKs** de `/system/app/` y **20 JARs/APKs** de `/system/framework/`
    en modo solo lectura desde la partición `p5` (`ext4`, LBA `4456449`) de
    `OriginalNissanPathfinderDump.img` hacia `dump_extracted/p5/` (ignorado en Git) y
    descompilados con JADX 1.5.1 (todos sin `.odex`, `classes.dex` completo).
  - **Mapa exacto de los 42 sensores CAN-bus (`Sensor.TYPE_*` `12..53`)** extraído del
    HAL nativo `/system/lib/hw/sensors.default.so` (`sSensorList` + `_ZL10sensorList`)
    y `framework.jar`: rangos físicos, resolución e intervalos en ms (`10..500 ms`),
    incluyendo RPM, par efectivo, temperatura/presión de aceite, velocidad, DTE,
    fuerza G lateral/longitudinal, marcha (`22`), pedales (`23`/`24`), ángulo de volante
    (`25`), las 4 presiones TPMS (`36..39`), odómetro (`43`), freno de mano (`45`),
    puertas (`50`), direccionales (`51`) e iluminación (`27`/`53`).
  - **Permisos y APIs OEM verificados en `framework-res.apk` / `services.jar`:**
    - Los 6 permisos `com.ygomi.permission.*` (`IVI_CAN_READ`, `IVI_USE_NAVIGATION`,
      `IVI_USE_NATIVE`, `IVI_MODIFY_STATE_AUDIO`, `IVI_MODIFY_STATE_DISPLAY`,
      `IVI_TITLEBAR`) tienen `protectionLevel="dangerous"` → utilizables por apps `.epk`
      sin firma del sistema.
    - Metadatos `ivi.*` completos en `AndroidManifest.xml` para visibilidad en
      `U_AppManager` / `U_HomeScreen`.
    - Proveedor GPS nativo Clarion **`"ivi"`** (`IVILocationProvider`, soporta rumbo).
    - `content://com.ygomi.FactoryConfigProvider` (tablas `18`, `19`, `30`, `31`) sin
      `readPermission`: expone equipamiento exacto de fábrica y P/N de la HU.
    - **`Term.apk` (`com.android.term/.Term`) preinstalado de fábrica:** oculto en el
      launcher solo por declarar `category.TEST` en vez de `category.LAUNCHER`; lanzable
      mediante `Intent` explícito desde cualquier app.
    - Pantallas nativas Clarion (`NativeApps_19.apk`) vía
      `VirtualHDTManager.hdtNotifyPressingNativeSwitch(id)`.
- **`Dashboard R52` (`com.pathfinder.dashboardr52`, v2.0 → v2.1 — *Timeless Japanese Futurism*):**
  - App nativa Java puro para Android 2.3.7 (API 10, `800×480`) empaquetada en `.apk`/`.epk`
    con `dashboard_r52/build.ps1`:
    - **`TABLERO` dual (`CLÁSICA` ↔ `ENHANCED`):** relojes analógicos minimalistas con
      aros luminosos y vista *Enhanced* estilo Nissan 2025 (arcos laterales + silueta R52
      con ruedas giratorias y micro-etiquetas TPMS).
    - **`ÁGUILA / TPMS`:** vista superior SUV con giro real de ruedas delanteras
      (`TYPE_STEERING_ANGLE = 25`), apertura de puertas (`DOOR_SW 50`), direccionales
      (`FLASH_INDICATOR 51`), 4 módulos HUD TPMS (PSI/kPa/bar), Fuerza G y diagnóstico
      de freno de mano / restricción Clarion.
    - **`TÉCNICA`:** matriz en vivo de las 42 señales CAN con filtro `SOLO ACTIVAS`,
      modo `DEMO`, tema `AUTO / NOCHE / DÍA` (`TYPE_ILLUMI`), tablas de
      `FactoryConfigProvider`, estado del GPS `"ivi"` y acceso 1-toque a `Term.apk`.
  - Mapeo de marcha verificado en vivo en Pathfinder R52 2017 (`0=N, 1=P, 2=R, 3=D`) y
    localización bilingüe automática **ES/EN** (`I18n.java`) sincronizada con el idioma del HU.
- **Arquitectura abierta **OpenIT5** (tienda comunitaria sin USB ni ESP32):**
  - **`catalog.json` (schema v1):** índice comunitario de apps compatibles con IT Gen 5
    (`openit5-dash`, `openit5-store`, `pathfinder-inspector`, `appgarage-dash`) apuntando
    a GitHub Releases.
  - **`openit5_store/` (`org.openit5.store`, API 10):** tienda nativa en el head unit
    (se instala **una sola vez** como `.epk` por USB). Consulta `http://192.168.0.3:8088`
    sobre el enlace Bluetooth MIP/SLIP, descarga APKs con progreso y verificación **SHA-256**,
    y dispara el `PackageInstaller` silencioso OEM (`ACTION_VIEW` `application/vnd.android.package-archive`)
    escuchando `com.ygomi.action.PACKAGE_INSTALLED`.
  - **`openit5_companion/` (`org.openit5.companion`, Android 8–16 / API 26–34):** app puente
    en el teléfono Android sin root ni ESP32. Incluye `SlipTcpStack.java` — una pila completa
    **RFC 1055 SLIP + IPv4 + ICMP + TCP/HTTP en espacio de usuario (Java puro)** sobre
    Bluetooth Classic RFCOMM `"MIP"` (`3d92d640-ad7f-11e0-b780-0002a5d5c51b`) que responde
    al handshake HAP OEM (`:8080`/`:8090`) y sirve el catálogo de GitHub Releases + APKs
    locales en `192.168.0.3:8088`.
- **Preparación open-source y auditoría de seguridad:**
  - Creados `LICENSE` (MIT), `CONTRIBUTING.md` (ES + guía EN para catálogo y perfiles CAN
    por vehículo) y actualizado `README.md` como portada unificada del ecosistema OpenIT5.
  - `.gitignore` ampliado para proteger `keystore.ks`, `build/`, `dump_extracted/` y
    artefactos locales de los nuevos módulos.

## 4. Estado ACTUAL (2026-12-22 — HITO MAYOR ALCANZADO)

- **Ejecución nativa de apps Android 2.3.7 vía USB (`App Garage` → `.epk`) VERIFICADA EN VIVO:**
  - En *App Garage Settings* se descubrió **`Install App from USB`**; se validó que la
    Pathfinder 2017 (`DENSO_SD`, IT Gen 5) usa el mismo certificado OBU público
    **`IT5.YGOMI.COM CA`** (`bugjosh/appgarage-dash`, `tools/epk_tool.py`).
  - **`AppGarage Dash v1.1` (`.epk`)** instalado y probado en vivo desde USB FAT32: muestra
    temperaturas y presión de aceite reales desde el CAN-bus (`Ygomi`) sin dongle OBD-II.
  - **`Pathfinder Inspector v1.1`** (`pathfinder_inspector/`, compilado desde cero en Java
    puro API 10) instalado y ejecutado en vivo en la pantalla OEM.
- **Puente bidireccional ESP32 (`v2.3.0-idf`) + Consola remota Linux EN VIVO VERIFICADA:**
  - `esp32_mip_idf v2.3.0-idf` añade un puente TCP *rendezvous* (`SLIP 192.168.0.3:9009`
    ↔ `WiFi :9010`, 100% saliente desde la PC con `hu_console.py`, sin abrir firewall).
  - Desde `Pathfinder Inspector v1.1` → `CONSOLA PC` se obtuvo **shell interactivo
    `/system/bin/sh` en vivo** y volcado completo de 30.9 KB del sistema.
- **Arquitectura real del Head Unit (verificada en vivo desde el shell):**
  - **CPU:** Intel Atom E660 (`GenuineIntel`, `i686 / x86`, 1.30 GHz, 1 core / 2 threads HT).
  - **RAM:** **2 GB** (`2,037 MB` totales, **`1.15 GB` libres**).
  - **Kernel:** `Linux 2.6.37.6-35.1_DLK0040-android-intel-crossville_lapis-fastboot` (SMP, `i686`).
  - **Diseño dual:** Host Linux `systemd` (PID 1: `navi_ps`, `audio_ps`, `camera_ps`,
    `display_ps`, `hmictrl_proc`, `slattach`, **`/usr/sbin/sshd`** en `0.0.0.0:22`,
    **`/usr/sbin/connmand`**, `wpa_supplicant`) + contenedor `chroot` Android **2.3.7.0206**
    (`generic_x86-eng`, `ro.secure=0`, `test-keys`, PID 2147 `/init` → `zygote` → `ivi_server`).
  - **Acceso y utilidades de fábrica:** `/system/xbin/su` (`-rwsr-sr-x root root`),
    `/system/xbin/busybox`, `ssh`, `scp`, `telnet`, `nc`, `tcpdump`, `sqlite3`, `iptables`,
    `dhcpcd`, `curl`, `gdbserver`, `pm`, `am`, `logcat`. (`adbd` no viene arrancado.)
  - **Red interna y drivers USB:**
    - Interfaces activas: `lo` (`127.0.0.1`), `navi0` (`169.254.10.1`), `audio0`
      (`169.254.11.1`), `sl0` (`192.168.0.2` ↔ ESP32 `192.168.0.3`).
    - Drivers USB ya cargados en kernel: **`cdc_ether` + `usbnet`** (listos para adaptador
      USB-Ethernet CDC-ECM plug-and-play con DHCP vía `connmand`), `cdc_acm`, `usbserial`,
      `usb-storage`.
    - Montaje USB FAT32: `/dev/sdb1` en `/data/system/tmp/sdb1` (`fmask=0022`, `root:root`).
- **Protocolo BT/MIP (`DENSO_SD`) también verificado end-to-end:**
  - `POST /hap/api/1.0/headUnitInformation` (`headUnitType: "DENSO_SD"`, `vehicleMake: 1`)
    y `GET /hap/api/1.0/handsetProfile` vía proxy interno `Host: localhost:6060` sobre
    SLIP (`slattach`). `sl0` tiene `iptables DROP` en conexiones entrantes, pero permite
    conexiones TCP salientes desde apps Android hacia `192.168.0.3` (base del puente `:9009`).

## 5. Problemas encontrados y soluciones

| Problema | Causa | Solución |
|----------|-------|----------|
| ESP32 inalcanzable tras desconectar USB | Alimentación insuficiente / boot loop | Reinicio de alimentación (desconectar/reconectar USB del auto) |
| `/api/log` y `/api/status` timeout intermitente | `connectToHU()` bloqueaba `loop()` 10–20 s por intento | v1.2.0: BT movido a tarea FreeRTOS en Core 0 + `/api/bt/pause` |
| ArduinoOTA UDP falló en 5/5 intentos | Loop bloqueado en BT + se pasaba `.merged.bin` (4 MB) en lugar de `.ino.bin` (~1.7 MB) | Usar `.ino.bin` (validado por `deploy.ps1` y magic `0xE9` en el ESP32) y respaldo OTA HTTP |
| `esp32_web_capture.py` duplicaba el log | `len(lines) > seen` era falso cuando no había nuevas líneas o al llegar a 400 | `/api/log?since=<seq>` + header `X-Log-Last-Seq` + diff por solapamiento retrocompatible |
| Parser HMSP fallaría con payloads > 255 B | `payloadIdx` era `uint8_t` y `full[4114]` saturaba stack | v1.2.0: `uint32_t payloadIdx` + CRC incremental sin buffer en stack |
| `espota.exe -P` inválido | En esp32 core 3.3.12 `-P` es host_port; la clave va con `-a` | `deploy.ps1 -Action OtaUdp` (usa `-a <OTA_PASSWORD>` y `.ino.bin`) |
| `BluetoothSerial.setPin` / `connect` no compilaban | `setPin` exige 2 args; `connect(uint8_t[])` no acepta `const` | `setPin(HU_BT_PIN, strlen(HU_BT_PIN))`; `huMacAddr[6]` parseado desde `HU_BT_MAC` |
| HU no exponía SPP `0x1101` ni se emparejaba con Arduino | La HU requiere perfil Smartphone (`CoD 0x5A020C`) + HFP AG + A2DP + SDP 128-bit `"MIP"` | Migrado a `esp32_mip_idf/` (ESP-IDF 5.3.1): HFP AT responses, A2DP, SDP `3d92d640-...`, `+9 dBm`, sin ERTM |
| Tráfico RFCOMM empezaba en `0xC0` en vez de `"HMSP"` | `DENSO_SD` (IT Gen 5) usa SLIP RFC 1055 + TCP/IP (`192.168.0.2 <-> 192.168.0.3`) | Añadido `slip_netif.h/.cpp` en LwIP (`sl0`) + servidor HAP `:8080`/`:8090` + proxy SOCKS4/5 `:1080` |
| `ESP-IDF` rechazaba espacio en ruta `nissan pathfinder` | CMake de ESP-IDF no soporta espacios en el path del proyecto | `deploy.ps1` crea junction NTFS `%TEMP%\mip_idf` automáticamente |
| `Pathfinder Inspector` no escribía reporte en USB1 | `/dev/sdb1` monta en `/data/system/tmp/sdb1` con `fmask=0022` (`root:root`) | Puente TCP en ESP32 v2.3.0-idf (`SLIP :9009 <-> WiFi :9010`) + `hu_console.py` (envío directo a PC y shell interactivo) |
| `hu_console.py` quedaba colgado si el ESP32 reiniciaba al encender ACC | El puerto USB del vehículo corta alimentación al ESP32 al ciclar ACC | Reconectar `hu_console.py` tras encender la camioneta (próximo paso: auto-reconexión) |

## 6. Pendientes / próximos pasos

1. ~~**Emparejamiento Smartphone + captura MIP/SLIP en vivo**~~ **HECHO (`v2.3.0-idf`)**.
2. ~~**Validar `Install App from USB` (`.epk`) + shell remoto**~~ **HECHO**: `AppGarage Dash v1.1`,
   `Pathfinder Inspector v1.1` y consola `/system/bin/sh` verificados en vivo (`i686 x86`,
   2 GB RAM, `sshd`, `su`, `busybox`, `cdc_ether`).
3. **Siguiente sesión — Red y acceso permanente (solo lectura primero, sin alterar OEM):**
   - Añadir auto-reconexión a `hu_console.py`.
   - Inspeccionar (solo lectura) `iptables -L`, `/etc/ssh/sshd_config` y el listado completo
     de sensores CAN-bus `Ygomi` con `ENVIAR PC`.
   - Probar un adaptador **USB-Ethernet CDC-ECM** (`cdc_ether`) en el puerto USB de la consola
     para obtener IP DHCP en la LAN doméstica y acceso directo por SSH (`:22`).
4. **Dashboard personalizado Pathfinder 2017 (`.epk`):** calibrar sensores propios de R52
   (VQ35DD / CVT / AWD, unidades métricas °C, km/h, psi).
5. **Mapas OSM en la copia de trabajo de la SD (`CLA-NAVI06-01`):** updaters
   `pois/objct/house` creados y verificados en `fake_card`; falta aplicar el
   fixup completo y probar en `*_TRABAJO.img` (nunca en la maestra).

### Plan detallado — Ruta C (`nissan-nav-updater`), orden de ejecución

1. ~~**Completar fixup del header OBJCT001 + corregir `update_house.py`**~~ **HECHO:**
   `HEADER_OFFSET_FIELDS = (8, 9, 11, 13)` aplicado (confirmado que `[14]` es tamaño
   LOD, no offset), `u.save()` y validación tile-relative añadidos en `update_objct.py`,
   y `d.unused_data` + escritura in-place en slack corregidos en `update_house.py`.
2. ~~**Tests de integración objct/house**~~ **HECHO (`tests/test_objct_house.py`):**
   round-trip verificado sobre sintéticos y muestras reales (`0000001L/S.DAT`,
   `B1810C17.DAT`); suite completa **22/22 pasando**.
3. ~~**Decodificar esquema `tipo` de OBJCT001**~~ **RESUELTO:** confirmado que
   `OBJCT001` guarda modelos 3D (`[x, y, z]` + texturas LOD L/M/S), no POIs;
   excluido de `DEFAULT_STAGES` en `run_update.py`.
4. ~~**Fórmula de rejilla México en `lib/tiles.py`**~~ **HECHO:** super-malla
   Zenrin 8×8 (`gmexn_*`) implementada y validada contra 21 ciudades + los 16
   tiles reales (`tests/test_tiles_mexico.py`, **26/26 tests pasando**).
5. ~~**Prueba en la imagen de trabajo de la SD (`*_TRABAJO.img`)**~~ **HECHO:**
   `run_update.py --img sd_backup\SD_E_20261222_164804_TRABAJO.img --stages check,pois,house --region ensenada`
   ejecutado y verificado (410/410 bloques zlib de `POINT001`, 14/14 streams de
   `B1810C17.DAT`, `FAT1 == FAT2` OK; maestra solo-lectura intacta).
6. **Validación física (siguiente paso Ruta C):** grabar `*_TRABAJO.img` en una
   **microSD/SD secundaria de prueba** (nunca sobreescribir la SD OEM original;
   verificar si la HU comprueba CID de la SD) y probar búsqueda *Nearby Places*
   en la Pathfinder. Si la HU valida CID de la SD, evaluar parcheo de la comprobación
   vía acceso root/SSH en el HU o priorizar Ruta A (app OSM nativa `.epk`).
7. **En el HU (ruta A en paralelo, no bloqueante):** sideload OsmAnd 1.x/2.x /
   Sygic 10–13 / Waze 2–3 vía `App Garage` `.epk` o SSH/USB-Ethernet (`cdc_ether`).

## 7. Archivos clave del proyecto

| Archivo | Propósito |
|---------|-----------|
| `catalog.json` | Catálogo comunitario OpenIT5 (schema v1) de apps IT Gen 5 vía GitHub Releases |
| `openit5_store/` | **OpenIT5 Store (API 10, `.epk`/`.apk`):** tienda en el head unit sobre Bluetooth MIP/SLIP (`192.168.0.3:8088`) con verificación SHA-256 e instalación silenciosa OEM |
| `openit5_companion/` | **OpenIT5 Companion (API 26–34, `.apk`):** puente Android sin root con pila SLIP/IPv4/TCP/HTTP en Java puro (`SlipTcpStack.java`) sobre RFCOMM `"MIP"` |
| `dashboard_r52/` | **Dashboard R52 / OpenIT5 Dash (v2.1, API 10):** tablero *Timeless Japanese Futurism* (Clásica / Enhanced), Vista de Águila TPMS, 42 señales CAN y acceso a `Term.apk` |
| `re_apks_fabrica.md` | Ingeniería inversa de `/system` (`p5`): 58 APKs, 42 sensores CAN en `sensors.default.so`, permisos `com.ygomi.permission.*`, GPS `"ivi"`, `FactoryConfigProvider` y `Term.apk` |
| `CONTRIBUTING.md` / `LICENSE` | Guía de contribución (ES/EN) para catálogo/perfiles CAN y licencia MIT |
| `esp32_mip_idf/` | **Firmware principal ESP-IDF 5.3.1 (v2.3.0-idf):** Smartphone BT + SDP MIP 128-bit + SLIP LwIP + HAP + SOCKS4/5 + puente TCP `:9009<->:9010` + OTA |
| `esp32_mip_idf/main/config.h.example` | Plantilla de credenciales locales (copiar a `main/config.h`, ignorado por Git) |
| `pathfinder_inspector/` | **App Android 2.3.7 (API 10, Java puro) + `build.ps1`:** diagnóstico de arquitectura, red/USB, sensores CAN `Ygomi`, envío de reporte y consola remota `/system/bin/sh` vía ESP32 |
| `hu_console.py` | Cliente PC del puente ESP32 `:9010` (receptor automático de reportes + terminal interactiva `/system/bin/sh`) |
| `run_pathfinder_vm.py` | Lanzador QEMU x86 (`-snapshot` solo lectura) para `OriginalNissanPathfinderDump.img` (`/dev/ttyUSB0` `:2323`, SSH `:2222`) |
| `esp32_mip_emulator/` | Firmware Arduino legacy (v1.3.0) y parser HMSP modular |
| `deploy.ps1` | Script unificado de compilación, USB upload y OTA HTTP/UDP (`-Target Idf\|Arduino`) |
| `backup_sd.ps1` | Backup 1:1 raw de la SD de mapas con verificación SHA-256 |
| `protocolo_bt_hap.md` | Especificación verificada del protocolo BT/MIP (SLIP + HMSP) |
| `menu_ingenieria.md` | Checklist menú de ingeniería + notas de acceso x86/SSH/USB-Ethernet |
| `scan_esp32.py` | Escaneo paralelo de subred (JSON + fallback texto) |
| `esp32_web_capture.py` | Captura remota incremental del log por HTTP |
| `esp32_capture.py` | Captura por USB serie (detección automática por `hwid`) |
| `requirements.txt` | Dependencias Python |
| `BITACORA.md` | Este registro |

## 8. Comandos útiles

```powershell
# Compilar firmware ESP-IDF (por defecto)
.\deploy.ps1 -Action Compile

# OTA HTTP recomendado (lee ESP32_HOST y OTA_PASSWORD desde config.h local)
.\deploy.ps1 -Action OtaHttp

# OTA HTTP especificando IP explícita
.\deploy.ps1 -Action OtaHttp -HostAddr <ESP32_IP>

# Flasheo por USB
.\deploy.ps1 -Action UploadUsb -Port COM4

# Consultar estado remoto
.\deploy.ps1 -Action Status
Invoke-RestMethod http://<ESP32_IP>/api/status.json
Invoke-RestMethod http://<ESP32_IP>/api/log

# Escaneo de subred y captura remota
python scan_esp32.py
python esp32_web_capture.py http://<ESP32_IP>
```
