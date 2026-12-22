# Protocolo Bluetooth del Nissan Connect (Airbiquity HAP / MIP)

Reconstruido por ingeniería inversa del APK `com.nissan.nissanconnect` 1.3.8
(Clarion IT Gen 5, Pathfinder 2017). Fuentes: `apk_extracted\v138_jadx\sources\`.

## 1. Topología del enlace

- **El teléfono (app) es el SERVIDOR RFCOMM**; el head unit es el cliente que se conecta.
- Registro SDP: `listenUsingRfcommWithServiceRecord("MIP", uuid)`
- **UUID: `3d92d640-ad7f-11e0-b780-0002a5d5c51b`**
- Nombre de servicio: **"MIP"** (Airbiquity Mobile Information Platform)
- Alternativa de transporte: TCP/IP puro (`ConnectionPointTCPIP`), mismos frames.

## 2. Formato de trama ("MspSegment")

Cada mensaje RFCOMM es un frame con cabecera de 18 bytes + payload + checksum de 2 bytes:

| Offset | Tamaño | Campo | Valor / notas |
|--------|--------|-------|---------------|
| 0  | 4 | Magic | `0x484D5350` = ASCII **"HMSP"** (1212248077 dec) |
| 4  | 2 | Constante | `0x0101` (257) |
| 6  | 4 | Payload length | int32 big-endian |
| 10 | 2 | Message ID | short big-endian (ver tabla) |
| 12 | 2 | Campo 3 | p.ej. `0x0001` |
| 14 | 2 | Campo 4 | p.ej. `0x0001` (nº de fragmento?) |
| 16 | 2 | Flags/prioridad | usado por la cola de reensamblado |
| 18 | N | Payload | JSON UTF-8 (o binario p.ej. audio/imagen) |
| 18+N | 2 | Checksum | CRC-16, big-endian |

- **Checksum**: CRC-16/CCITT-FALSE (polinomio 0x1021, init 0xFFFF, sin reflexión,
  sin XOR final) calculado sobre los bytes `[0, 18+N)` — o sea, TODO el frame
  excepto los 2 bytes del checksum. Verificado en `com.airbiquity.b.d.a`.
- Los mensajes largos se fragmentan: el campo de offset 14/16 permite reensamblar
  varios segmentos en un mensaje lógico (clase `com.airbiquity.b.c.d`).
- El payload suele ser JSON: `{"data": {...}}`, a veces con `checksum` MD5
  (Base64) interno para validar integridad de la app list.

## 3. Message IDs (short, decimal → hex)

| Dec | Hex | Mensaje | Dirección típica |
|-----|-----|---------|------------------|
| 1   | 0x0001 | SET_LANGUAGE | HU → app |
| 3   | 0x0003 | EXIT_APPLICATION_MODE | HU → app |
| 5   | 0x0005 | DISPLAY_CHANGE_END_INDICATION | HU → app |
| 6   | 0x0006 | HARD_KEY_OPERATION_INDICATION | HU → app |
| 7   | 0x0007 | SOFT_KEY_OPERATION_INDICATION | HU → app |
| 8   | 0x0008 | HANDSFREE_INTERRUPT_INDICATION | HU → app |
| 11  | 0x000B | STREAM_AUDIO_PERMITTED_INDICATION | HU → app |
| 18  | 0x0012 | RESUME_APP | HU → app |
| 20  | 0x0014 | HEAD_UNIT_INFORMATION_INDICATION | HU → app |
| 24  | 0x0018 | RESUME_AUDIO_APP | HU → app |
| 268 | 0x010C | TTS_CONTROL_RSP | HU → app |
| 272 | 0x0110 | HANDSFREE_DIAL_RSP | HU → app |
| 273 | 0x0111 | OFFBOARD_VR | HU → app |
| 277 | 0x0115 | TEMPLATE_UPDATE_RSP | HU → app |
| 4098| 0x1002 | AUDIO_DATA_TX (audio Base64/PCM) | bidireccional |
| 8193| 0x2001 | DISPLAY_TEXT_DATA | app → HU |
| 8194| 0x2002 | DISPLAY_IMAGE_DATA | app → HU |
| 259 | 0x0103 | (EXIT — usado en `mipExit()`) | app → HU |

Nota: `HEAD_UNIT_TYPE_DENSO_DS/SD/SS` y `HEAD_UNIT_TYPE_NCG2K2` indican que la app
soporta varios head units; la unidad Clarion reportará su tipo vía msg 0x0014
(HU_INFO con `ID_HU_SN`, `ID_HU_TYPE`, `ID_VIN`, `ID_IS_NEED_VIN`).

### 3.1 Payload binario exacto de 0x0014 (HEAD_UNIT_INFORMATION_INDICATION)

**Verificado** en `f.java` método `k(d dVar)` (línea 1027). El payload NO es JSON
sino **20 bytes binarios** de tamaño fijo:

| Offset | Tamaño | Campo | Notas |
|--------|--------|-------|-------|
| 0  | 5  | `ID_HU_TYPE` | ASCII (p.ej. "DENSO DS" — 5 chars fijos) |
| 5  | 12 | `ID_HU_SN`   | ASCII serial del HU (12 chars fijos) |
| 17 | 2  | `templateInfo` | short BE; bitmask de 16 templates soportados (bit 0 = template 0…) |
| 19 | 1  | `meterStatus`  | 1 =-cluster/metro disponible, 0 = no |

El app lo convierte a JSON interno `{"name":"HU_INFO","data":{ID_HU_TYPE, ID_HU_SN,
templateInfo[], isMeterAvailable}}` y lo notifica al WebView vía
`javascript:onNotification(...)`. Además guarda `KEY_DA_HU_INFO` con
`huId` (=serial), `huType`, `hupPlatformVersion:"2.0.0"`,
`hupPlatformName:"PANASONIC"`.

**Implicación para el emulador ESP32**: al recibir 0x0014 del HU, el parser debe
leer 20 bytes crudos (no asumir JSON) y registrar tipo/serial para confirmar
que es la unidad correcta antes de enviar comandos.

### 3.2 Mapeo handler ↔ respuesta (verificado en `handleMessage`, f.java:781)

| Msg ID | Handler | Notificación JS / acción |
|--------|---------|-------------------------|
| 1  | `c` | SET_LANGUAGE → aplica idioma |
| 3  | `j` | JS `{"name":"EXIT"}` |
| 5  | `l` | JS `{"name":"SCREEN_UPDATE_END"}` |
| 6  | `d` | HARD_KEY_OPERATION_INDICATION |
| 7  | `e` | SOFT_KEY_OPERATION_INDICATION |
| 8  | `o` | JS `{"name":"PHONE_CALL","data":{}}` |
| 11 | `f` | STREAM_AUDIO_PERMITTED_INDICATION |
| 18 | `p` | JS `{"name":"RESUME","data":{"appType":"normal"}}` **+ responde msg 274 (0x0112)** payload `[0x00,0x00]` |
| 20 | `k` | HU_INFO (binario 20 B, ver 3.1) |
| 24 | `q` | JS `{"name":"RESUME"}` (audio) |
| 268| `g` | TTS_CONTROL_RSP |
| 272| `n` | JS `{"name":"PHONE_DIAL_END","data":{"status":"true"/"false"}}` |
| 273| `b` | OFFBOARD_VR (si `payload[0]==0` …) |
| 277| `m` | JS `{"name":"templateUpdated","data":{"status":<int>}}` |
| 4098| `a` | AUDIO_DATA_TX → reenvía a sink de audio |
| 8193| `i` | DISPLAY_TEXT_DATA → muestra texto en HU |
| 8194| `h` | DISPLAY_IMAGE_DATA → muestra imagen en HU |

Desconocidos → `Log.e("Unsupported message: %04X")` (no crashean: el switch
tiene `default`).

## 4. Flujo de sesión

1. HU empareja con el teléfono y busca el servicio SDP "MIP".
2. HU abre el socket RFCOMM al UUID anterior y conecta.
3. HU envía `HEAD_UNIT_INFORMATION_INDICATION` (0x0014) con payload
   **binario de 20 bytes** (tipo 5 B + serial 12 B + bitmask 2 B + meter 1 B;
   ver sección 3.1) — el app lo reporta al WebView como `HU_INFO`.
4. App responde con políticas, lista de apps (`appList` con checksum MD5),
   configuración de idioma, etc.
5. Canal queda abierto para audio (0x1002), display (0x2001/0x2002),
   TTS/VR (0x010C/0x0110/0x0111/0x0115) y control de apps.

## 5. Clases clave del decompilado

| Clase | Rol |
|-------|-----|
| `com.airbiquity.e.a.a.a` | `BtConManager`: servidor RFCOMM "MIP" (AcceptThread) |
| `com.airbiquity.b.c.f` | `PanAppManager`: lógica de mensajes, dispatch por Message ID |
| `com.airbiquity.b.c.e` | `MspSegment`: armador/parser de frames HMSP |
| `com.airbiquity.b.c.d` | Mensaje reensamblado (payload + msgId + flags) |
| `com.airbiquity.b.d.a/b` | utilidades CRC-16 y serialización big-endian |
| `com.airbiquity.e.h.h` | `TCPIPPacket`: parser IP/TCP para transporte por red |
| `com.airbiquity.h.e` | `JsonMaker`: construcción de payloads JSON (login, registro de auto, etc.) |

## 6. Ejemplo de frame mínimo (mensaje vacío, ID 0x0103)

```
48 4D 53 50        "HMSP"
01 01              constante
00 00 00 00        payload length = 0
01 03              message ID = 259 (EXIT)
00 01              campo 3
00 01              campo 4
00 01              flags
XX XX              CRC-16/CCITT-FALSE de los 18 bytes anteriores (big-endian)
```

Para JSON: payload length = longitud del JSON UTF-8; message ID según tabla;
checksum sobre frame completo sin los últimos 2 bytes.

## 7. Emulador ESP32 (acceso remoto en el garage)

El sketch `esp32_mip_emulator/` corre en un ESP32 (CH340, COM4 al flashear)
con estas interfaces:

| Servicio | Puerto | Uso |
|----------|--------|-----|
| Dashboard web | 80 (`http://mip-esp32.local` o IP) | Estado, log en vivo, formularios SEND/RAW |
| API REST | 80 | `GET /api/status`, `GET /api/log`, `GET /api/send?id=<hex>&payload=<texto>`, `GET /api/raw?hex=<hex>` |
| OTA | 8266 (ArduinoOTA) | Reflashear sin cable: clave `mip2017`, hostname `mip-esp32` |
| Consola USB | 115200 | Respaldo: `SEND <msgID_hex> <payload>`, `RAW <hex>`, `STATUS` |

Configuración de red en `esp32_mip_emulator/config.h` (SSID, password).
Si el STA falla, arranca un AP abierto `MIP-ESP32` en 192.168.4.1 como respaldo.

Captura remota del log: `python esp32_web_capture.py http://mip-esp32.local`
(vuelca `/api/log` a un archivo con timestamps de la laptop).

## 8. Siguientes pasos propuestos

1. **Emparejar laptop ↔ head unit** y listar servicios SDP del HU
   (confirmar si el HU también escucha, o sólo es cliente hacia la app).
2. Con `pyserial` sobre COM7/COM8 o PyBluez, actuar como "teléfono"
   (servidor RFCOMM "MIP") y capturar lo que el HU envía tras emparejar.
3. Alternativa: sniffing con ESP32 (BLE Classic + SPP) para ver tráfico real.
4. Con el canal validado, intentar mensajes de control (0x2001 DISPLAY_TEXT_DATA)
   para forzar UI en el HU (p.ej. mostrar la URL de un servidor local con APKs).