# Menú de Ingeniería / Acceso root — Clarion IT Gen 5 (Nissan Pathfinder 2017, R52)

Objetivo: desbloquear el head unit Android 2.3.7 (API 10) para instalar mapas
offline y apps por sideload, sin tocar el módulo piggyback de Android Auto.

> **Actualización verificada en vivo (2026-12-22):** ya NO es necesario desarmar
> la unidad ni soldar UART para obtener consola ni instalar apps:
> - **App Garage → App Garage Settings → Install App from USB** instala paquetes `.epk`
>   (Android 2.3.7 API 10, Java puro o nativo **`x86` i686**, Intel Atom E660, 2 GB RAM)
>   cifrados con el certificado público OBU `IT5.YGOMI.COM CA`.
> - **`pathfinder_inspector/` + `esp32_mip_idf v2.3.0-idf` + `hu_console.py`** ya
>   dan acceso a shell `/system/bin/sh` por WiFi ↔ ESP32 ↔ Bluetooth SLIP (`:9009<->:9010`).
> - El kernel ya tiene cargados **`cdc_ether` + `usbnet`**, **`/usr/sbin/connmand`**
>   y **`/usr/sbin/sshd` en `0.0.0.0:22`** (además de `/system/xbin/su` setuid root y
>   `busybox`). Un adaptador USB-Ethernet CDC-ECM conecta la HU directamente a la LAN.

> Nota original: las vías siguientes quedan como referencia de contingencia si se
> necesitara acceso de bajo nivel o recovery físico.

## 1. Códigos / gestos para menú de servicio o "Factory Settings"

Probar en este orden con la unidad encendida (motor en ACC/ON, unidad en
pantalla principal de navegación o audio):

| Vía | Cómo probarlo |
|-----|---------------|
| Teclas en pantalla principal | Toca 5 veces el logo "Clarion" o "NISSAN" en la esquina de la pantalla de inicio |
| Ajuste → Sistema | Ayuda/acerca de → toca 7–10 veces el nº de versión (Navi SW 106 / OS BB.3110) |
| Tecla físico + pantalla | Mantén PRESET 1+6 (o 2+6) mientras enciendes la unidad |
| Código genérico | Si pide PIN de fábrica, prueba: 0000, 1234, 8888, 2017, 283855ZA0A (parte no. sin guiones) |
| Nombre de carpeta en USB | Con USB en la laptop crea carpeta `engineering` y copia un archivo `config.txt`; inserta la unidad y reinicia la app de navegación |

Archivos candidatos que algunos head units Clarion/IT Gen leen de USB al arrancar:
- `eng_cfg.ini` / `engineer.ini` en la raíz de la USB (FAT32)
- `navi/config/eng_mode.cfg`

## 2. Archivos de configuración para forzar ADB por red

Si conseguimos acceso a `build.prop` (vía UART, recovery, o el propio menú),
agregar/modificar:

```
# --- ADB habilitado ---
ro.adb.secure=0            # sin prompt de autorización RSA (o 1 y aceptar en HU)
ro.debuggable=1            # marca depurable
persist.service.adb.enable=1
service.adb.tcp.port=5555  # ADB sobre TCP/IP
# --- Red ---
net.tcp.buffersize.default=4096,87380,256960,4096,16384,110208
```

Con `service.adb.tcp.port=5555` basta un cable Ethernet (adaptador CDC-ECM) o
Wi-Fi para conectar: `adb connect <IP_del_HU>:5555`.

Para saber la IP del HU: menú Wi-Fi/Ethernet del HU, o escanear la LAN:
`nmap -p 5555 --open 192.168.X.0/24`.

## 3. Vía UART serie (plan de contingencia si nada de lo anterior abre)

Pines típicos del conector trasero del Clarion IT Gen 5 (verificar con
multímetro al desmontar — el plan del día 1 es fotografiar la parte trasera):
- Buscar 3 pines etiquetados TX / RX / GND cerca del conector principal.
- Nivel lógico 3.3 V (NO 5 V). Adaptador USB-TTL (CP2102/CH340) a la laptop:
  - HU TX → adaptador RX, HU RX → adaptador TX, GND común.
- 115200 8N1 suele ser el default en estas unidades.
- Con shell: `getprop`, `pm list packages`, y si hay root: `setprop service.adb.tcp.port 5555 && stop adbd && start adbd`.

## 4. Sideload sin menú (con ADB/Shel funcionando)

APKs con soporte API 10 (Gingerbread) encontrados/verificables en APKMirror:
- Google Maps 7.x–8.x (última línea ~API 8–10)
- Waze 2.x–3.x (versiones viejas API 8+)
- OsmDrive / OsmAnd old (2.x soportaba Android 2.x)
- Sygic 10.x–13.x (legacy)
- Google Play Services 4.x (si se quiere ir a apps más nuevas)

Instalación: `adb install app.apk` (o copiar a `/sdcard` e instalar desde el
"File Manager" si la unidad lo trae).

## 5. Plan B de red si ADB-TCP no arranca

- Ethernet USB↔CDC-ECM (ya decide el usuario como vía principal).
- Wi-Fi: drivers difíciles en API 10 — usar dongle con driver inyectado o
  evitar.
- Bluetooth PAN vía el protocolo MIP ya reconstruido (`protocolo_bt_hap.md`)
  como último recurso: emular "teléfono" con ESP32 y exponer PAN/`adb tcpip`.
