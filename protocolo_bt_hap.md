# Protocolo Bluetooth del Nissan Connect (Airbiquity HAP / MIP)

Reconstruido por ingeniería inversa del APK `com.nissan.nissanconnect` 1.3.8
(Clarion IT Gen 5, Pathfinder 2017). Fuentes: `apk_extracted/v138_jadx/sources/`.

## 1. Topología del enlace (verificada en vivo sobre Pathfinder 2017 `DENSO_SD`)

- **En la app oficial, el teléfono es el SERVIDOR RFCOMM** (`com.airbiquity.e.a.a.a`,
  `BtConManager.AcceptThread`); el head unit actúa como cliente que abre el
  socket RFCOMM después del emparejamiento GAP (SSP Numeric Comparison) + HFP + A2DP:
  - Registro SDP: `listenUsingRfcommWithServiceRecord("MIP", uuid)`
  - **UUID propietario (128 bits):** `3d92d640-ad7f-11e0-b780-0002a5d5c51b`
  - Nombre de servicio: **"MIP"** (Airbiquity Mobile Information Platform)
  - **Verificado en vivo (Pathfinder `<HU_BT_MAC>` en `config.h` local):** el HU solo expone HFP (`0x111E`), A2DP Sink (`0x110B`), AVRCP (`0x110E`) y MAP MNS (`0x1133`); **no expone SPP `0x1101`**. Requiere que el ESP32 se anuncie como Smartphone (`CoD 0x5A020C`), complete HFP AG (`AT+CIND?`, `AT+COPS?`, `AT+CLCC`, `AT+CNUM`) + A2DP Source y publique el servicio SDP 128-bit `"MIP"` (implementado en `esp32_mip_idf/` con ESP-IDF 5.3.1).
- **Dos protocolos posibles sobre el mismo RFCOMM `"MIP"` (`DetectorLayer`, `com.airbiquity.b.b.a.a`):**
  1. **SLIP RFC 1055 (`0xC0`) — VERIFICADO EN ESTA PATHFINDER (`DENSO_SD`):**
     Encapsula paquetes IPv4 sobre RFCOMM:
     - **HU:** `192.168.0.2/24` (firewall `iptables DROP` en todos los puertos TCP entrantes probados: `22, 23, 80, 443, 5555, 6060, 8080, 8081, 8090, 9000`).
     - **Teléfono / ESP32 (`sl0`):** `192.168.0.3/24`.
     - **Puertos escuchados por el teléfono:** `:8080` (API HTTP HAP), `:8090` (long-polling `/hap/api/1.0/getEvent`), `:1080` (proxy SOCKS4/SOCKS5 `ProxyServer`).
     - **Captura en vivo (2026-12-22, `esp32_mip_idf v2.1.1-idf / v2.2.0-idf`):**
       - `POST /hap/api/1.0/headUnitInformation` (`Host: localhost:6060`) → `{"headUnitSerialNumber":"<HU_SERIAL>","headUnitType":"DENSO_SD","vehicleMake":1}` → `200 OK`
       - `GET /hap/api/1.0/handsetProfile` (`Host: localhost:6060`) → respuesta JSON con `userInfo`, `handsetInfo` (`hapPlatformVersion: "24.0.10"`, `oemAppVersion: "1.5.0"`), `appList`, `backendInfo` (`clientGatewayUrl`, `mimicTetheringUrl`).
     - **Limitación práctica:** el backend de Airbiquity (`*.viaaq.com`) usa HTTPS con *certificate pinning* (`viaaq.com.bks` / `viaaq.com.root.bks`) y los servidores legados de NissanConnect Apps están descontinuados; *Online Search* y *App Garage → Vehicle Apps Manager* no abren sesión sin el backend/certificado válido.
  2. **HMSP binario (`0x484D5350`, `"HMSP"`):** usado por head units Panasonic (`PanAppManager`, ver secciones 2–6).

## 2. Formato de trama ("MspSegment")

Verificado en `com.airbiquity.b.c.e` (`MspSegment`) y `com.airbiquity.b.c.c`
(`MspLayer`). Cada segmento RFCOMM tiene cabecera big-endian de 18 bytes +
payload + checksum de 2 bytes:

| Offset | Tamaño | Campo | Valor / notas |
|--------|--------|-------|---------------|
| 0  | 4 | Magic | `0x484D5350` = ASCII **"HMSP"** (`1212248077` dec) |
| 4  | 2 | `protoVer` | Constante `0x0101` (`257` dec) |
| 6  | 4 | `payloadLen` | `uint32` big-endian |
| 10 | 2 | `msgId` | `uint16` big-endian (ver tablas abajo) |
| 12 | 2 | `segIndex` | Índice de segmento / fragmento (1-based al enviar en `c.java:97`) |
| 14 | 2 | `segTotal` | Total de segmentos del mensaje lógico (MTU payload = **964 bytes**) |
| 16 | 2 | `tranId` | Transaction ID autoincremental (`1..32767`, `com.airbiquity.b.c.b.c()`) para correlacionar request ↔ response |
| 18 | N | `payload` | **Binario** en la mayoría de mensajes sobre RFCOMM |
| 18+N | 2 | `checksum` | CRC-16/CCITT-FALSE, big-endian |

- **Checksum:** CRC-16/CCITT-FALSE (polinomio `0x1021`, init `0xFFFF`, sin reflexión,
  sin XOR final) calculado sobre los bytes `[0, 18+N)` — cabecera completa +
  payload. Verificado en `com.airbiquity.b.d.a`.
- **Fragmentación:** `MspLayer` (`c.java:95-108`) divide payloads mayores a **964 bytes**
  en `segTotal = ceil(len / 964)` segmentos consecutivos compartiendo `msgId` y
  `tranId`. Al recibir, reensambla en una cola hasta `segIndex + 1 >= segTotal`.
- **Binario vs. JSON:** sobre el cable RFCOMM los mensajes HMSP son **binarios**.
  El JSON (`{"name": ..., "data": ...}`) se construye *dentro de la app Android*
  para comunicar Java (`PanAppManager`) con el WebView JS (`onNotification`) y
  con los servidores `viaaq.net`.

## 3. Capa de transporte (`MspLayer`, nibble superior `0x8`)

Verificado en `com.airbiquity.b.c.c` (líneas 52–61 y 115–131). Cuando
`(msgId >>> 12) & 0xF == 8`, `MspLayer` intercepta la trama antes de
`PanAppManager` y responde automáticamente usando el mismo `tranId`:

| Request HU → App | Respuesta App → HU | Payload de respuesta (hex) |
|---|---|---|
| `0x8001` (`-32767`) | `0x8101` (`-32511`) | `82 00` (`short -32256`) |
| `0x8002` (`-32766`) | `0x8102` (`-32510`) | `82 00` (`short -32256`) |
| `0x8003` (`-32765`) | `0x8103` (`-32509`) | vacío (0 bytes) |

> El firmware ESP32 v1.2.0 implementa estas auto-respuestas (activables/desactivables
> con `POST /api/bt/autoreply`).

## 4. Message IDs de aplicación (`PanAppManager`)

### 4.1 Mensajes recibidos (HU → App, `f.java:781`)

| Dec | Hex | Mensaje | Payload binario / acción |
|-----|-----|---------|--------------------------|
| 1   | `0x0001` | `SET_LANGUAGE` | `[langId(1B)]` — **responder `0x0101` payload `02 00 00 00`** (mismo `tranId`) |
| 3   | `0x0003` | `EXIT_APPLICATION_MODE` | Notifica JS `EXIT` |
| 5   | `0x0005` | `DISPLAY_CHANGE_END_INDICATION` | Notifica JS `SCREEN_UPDATE_END` |
| 6   | `0x0006` | `HARD_KEY_OPERATION_INDICATION` | `[screenId(2B), keyId(1B), listItemId(1B)]` |
| 7   | `0x0007` | `SOFT_KEY_OPERATION_INDICATION` | `[screenId(2B), keyId(1B), listItemId(1B)]` |
| 8   | `0x0008` | `HANDSFREE_INTERRUPT_INDICATION` | Notifica JS `PHONE_CALL` |
| 11  | `0x000B` | `STREAM_AUDIO_PERMITTED_INDICATION` | `[state(1B)]` (`1` = permitido) |
| 18  | `0x0012` | `RESUME_APP` | **Responder `0x0112` payload `00 00`** (mismo `tranId`) |
| 20  | `0x0014` | `HEAD_UNIT_INFORMATION_INDICATION` | 20 bytes binarios (ver sección 4.3) |
| 24  | `0x0018` | `RESUME_AUDIO_APP` | Notifica JS `RESUME` (`appType="audio"`) |
| 268 | `0x010C` | `TTS_CONTROL_RSP` | `[ttsAvail(1B==0), ttsOnBoard(1B==0)]`, correlacionado por `tranId` |
| 272 | `0x0110` | `HANDSFREE_DIAL_RSP` | `[status(1B)]` (`0` = ok) |
| 273 | `0x0111` | `OFFBOARD_VR` | `[cmd(1B)]` (`0` = iniciar captura de audio) |
| 277 | `0x0115` | `TEMPLATE_UPDATE_RSP` | `[status(1B)]` |
| 4098 | `0x1002` | `AUDIO_DATA_TX` | Audio PCM (bidireccional) |
| 8193 | `0x2001` | `DISPLAY_TEXT_DATA` (`GET_TEXT`) | **HU → App:** `[appId(2B), count(2B), textId_1(2B), ...]` |
| 8194 | `0x2002` | `DISPLAY_IMAGE_DATA` (`GET_IMAGE`) | **HU → App:** `[appId(2B), imageId(2B)]` |

### 4.2 Mensajes enviados (App → HU, `f.java:583-779`)

| Dec | Hex | Mensaje | Formato de payload binario |
|-----|-----|---------|----------------------------|
| 4   | `0x0004` | `SET_HUP_SCREEN` | Bytes crudos de pantalla (decodificados de Base64 en `setHupScreen`) |
| 16  | `0x0010` | `HANDSFREE_DIAL_REQ` | `[0x05, utf8(phoneNumber)...]` |
| 21  | `0x0015` | `TEMPLATE_UPDATE_REQ` | Archivo binario de template |
| 22  | `0x0016` | `SET_METER_SCREEN` | Bytes crudos de info de audio para el cluster |
| 23  | `0x0017` | `SET_SYSTEM_SCREEN` | `[screenId(1B), operation(1B)]` |
| 257 | `0x0101` | `SET_LANGUAGE_RSP` | `02 00 00 00` (mismo `tranId` de `0x0001`) |
| 259 | `0x0103` | `EXIT_APP_RSP` (`mipExit`) | Vacío (0 bytes) |
| 274 | `0x0112` | `RESUME_APP_RSP` | `00 00` (mismo `tranId` de `0x0012`) |
| 8449 | `0x2101` | `DISPLAY_TEXT_DATA_RSP` (`updateText`) | `[appId(2B), numEntries(2B), (textId(2B), utf8Len(2B), utf8Bytes)...]` |

### 4.3 Payload binario exacto de `0x0014` (`HEAD_UNIT_INFORMATION_INDICATION`)

Verificado en `f.java` método `k(d dVar)` (línea 1027). Son **20 bytes binarios**
de tamaño fijo:

| Offset | Tamaño | Campo | Notas |
|--------|--------|-------|-------|
| 0  | 5  | `ID_HU_TYPE` | ASCII (5 chars fijos) |
| 5  | 12 | `ID_HU_SN`   | ASCII serial del HU (12 chars fijos) |
| 17 | 2  | `templateInfo` | `uint16` BE; bitmask de 16 templates soportados |
| 19 | 1  | `meterStatus`  | `1` = cluster/metro disponible, `0` = no |

> Nota curiosa del decompilado: en `f.java:1036-1037` la propia app Airbiquity tenía
> un bug (`com.airbiquity.b.d.b.a(new byte[2])`) y leía siempre `0` en `templateInfo`,
> pero el decodificador del ESP32 sí lee los bytes `[17..18]` reales.

## 5. Clases clave del decompilado

| Clase | Rol |
|-------|-----|
| `com.airbiquity.e.a.a.a` | `BtConManager`: servidor RFCOMM `"MIP"` (`AcceptThread`, UUID 128-bit) |
| `com.airbiquity.b.c.c` | `MspLayer`: reensamblado, segmentación MTU 964 B y control `0x8001`–`0x8003` |
| `com.airbiquity.b.c.e` | `MspSegment`: serializador/parser de frames HMSP |
| `com.airbiquity.b.c.d` | Mensaje lógico reensamblado (`payload` + `msgId` + `tranId`) |
| `com.airbiquity.b.c.b` | Generador autoincremental de `tranId` (`1..32767`) |
| `com.airbiquity.b.c.f` | `PanAppManager`: dispatch de mensajes de aplicación y puente WebView |
| `com.airbiquity.b.d.a/b` | CRC-16/CCITT-FALSE y serialización big-endian |
| `com.airbiquity.e.h.h` | `TCPIPPacket`: parser IP/TCP para transporte alternativo |

## 6. Ejemplo de frame mínimo (`0x0103 EXIT_APP_RSP`, payload vacío)

```
48 4D 53 50        Magic "HMSP"
01 01              protoVer = 0x0101
00 00 00 00        payloadLen = 0
01 03              msgId = 0x0103 (259, EXIT_APP_RSP)
00 01              segIndex = 1
00 01              segTotal = 1
00 01              tranId = 1
XX XX              CRC-16/CCITT-FALSE de los 18 bytes anteriores (big-endian)
```

## 7. Emulador ESP32 (acceso remoto en el garage)

### 7.1 Firmware principal ESP-IDF (`esp32_mip_idf/`, v2.2.0-idf — verificado en vivo)
- **Bluetooth Classic (sin BLE):** CoD Smartphone `0x5A020C`, SSP DisplayYesNo auto-confirm + PIN `0000`, A2DP Source, HFP AG completo (`AT+CIND?`, `AT+COPS?`, `AT+CLCC`, `AT+CNUM`), servidor RFCOMM `"MIP"` (sin ERTM, `ESP_SPP_SEC_AUTHENTICATE`) y registro SDP 128-bit `3d92d640-ad7f-11e0-b780-0002a5d5c51b` (`+9 dBm` TX, `ESP_COEX_PREFER_BT`).
- **Túnel SLIP LwIP (`sl0`, `192.168.0.3/24`):** autodetección de `0xC0` (SLIP) vs `"HMSP"`, servidor HAP HTTP `:8080`/`:8090`, proxy SOCKS4/SOCKS5 con puente WiFi en `:1080`, sondeo de puertos HU (`POST /api/hu/probe`) y configuración HAP en caliente (`POST /api/hap/config`).
- **HTTP/OTA nativo (`esp_http_server` + `esp_ota_ops`):** particiones duales de 1.93 MB (`partitions.csv`) con protección anti-rollback, `POST /api/firmware` (magic `0xE9`), `/api/status.json`, `/api/log[?since=N]` (buffer circular de 128 líneas).

### 7.2 Firmware Arduino legacy (`esp32_mip_emulator/`, v1.3.0)
Mantenido como referencia para SPP estándar `0x1101` y pruebas HMSP.

Configuración local en `esp32_mip_idf/main/config.h` (ignorado por Git; copiar de `config.h.example`).
Captura remota sin duplicados: `python esp32_web_capture.py http://<IP_ESP32>`.
