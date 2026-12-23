# -*- coding: utf-8 -*-
"""
Captura del log del ESP32 MIP Emulator por USB serial.
Abre el puerto, vuelca todo a un archivo con timestamps y muestra en vivo.

Mejoras:
  - Detección de puerto inspeccionando `hwid` y `description` (corrige el filtro
    `BTHENUM` que antes solo revisaba `p.device` tipo 'COM4').
  - Prioriza puentes USB-UART típicos de ESP32 (CH340, CP210x, FTDI, USB-SERIAL).
  - Permite indicar puerto y baudios por argumentos CLI.

Uso:
  python esp32_capture.py [COM_PORT] [--baud 115200]
"""
import argparse
import datetime
import os
import sys
import time

try:
    import serial
    from serial.tools import list_ports
except ImportError:
    print("Falta pyserial. Instala dependencias con:  pip install -r requirements.txt")
    sys.exit(1)

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "esp32_capturas")

# Chips USB-UART habituales en placas de desarrollo ESP32
USB_UART_HINTS = ("CH340", "CH341", "CP210", "FTDI", "SILICON LABS", "USB-SERIAL", "USB SERIAL")


def is_bluetooth_port(port_info) -> bool:
    """Detecta puertos COM virtuales Bluetooth revisando hwid y descripción."""
    hwid = (port_info.hwid or "").upper()
    desc = (port_info.description or "").upper()
    return ("BTHENUM" in hwid) or ("BLUETOOTH" in desc)


def find_port():
    """Selecciona automáticamente el puerto USB-UART más probable del ESP32."""
    ports = list(list_ports.comports())
    if not ports:
        return None

    # 1) Prioridad alta: puertos no-BT cuya descripción/hwid coincide con USB-UART conocido
    for p in ports:
        if is_bluetooth_port(p):
            continue
        meta = f"{p.description or ''} {p.hwid or ''}".upper()
        if any(hint in meta for hint in USB_UART_HINTS):
            return p.device

    # 2) Fallback: primer puerto que no sea Bluetooth
    for p in ports:
        if not is_bluetooth_port(p):
            return p.device

    return ports[0].device


def print_available_ports():
    ports = list(list_ports.comports())
    if not ports:
        print("No se detectaron puertos seriales.")
        return
    print("Puertos seriales detectados:")
    for p in ports:
        tag = " [BT]" if is_bluetooth_port(p) else ""
        print(f"  - {p.device}{tag}: {p.description} ({p.hwid})")


def main():
    parser = argparse.ArgumentParser(
        description="Captura del log USB serial del ESP32 MIP Emulator."
    )
    parser.add_argument("port", nargs="?", help="Puerto serial (ej. COM4). Auto-detecta si se omite.")
    parser.add_argument("--baud", type=int, default=115200, help="Velocidad en baudios (defecto: 115200)")
    parser.add_argument("--list", action="store_true", help="Solo listar puertos disponibles y salir")
    args = parser.parse_args()

    if args.list:
        print_available_ports()
        return

    port = args.port or find_port()
    if not port:
        print_available_ports()
        sys.exit(1)

    os.makedirs(OUT_DIR, exist_ok=True)
    stamp = datetime.datetime.now().strftime("%Y%m%d_%H%M%S")
    logfile = os.path.join(OUT_DIR, f"capture_{stamp}.log")

    print(f"Abriendo {port} a {args.baud} baud... (Ctrl+C para terminar)")
    ser = serial.Serial(port, args.baud, timeout=1)
    time.sleep(2)  # esperar reset inicial del ESP32 al abrir DTR/RTS
    ser.reset_input_buffer()

    print(f"Grabando en: {logfile}")
    print("-" * 70)
    try:
        with open(logfile, "w", encoding="utf-8", errors="replace") as f:
            while True:
                line = ser.readline().decode("utf-8", errors="replace").rstrip("\r\n")
                if line:
                    ts = datetime.datetime.now().strftime("%H:%M:%S.%f")[:-3]
                    out = f"[{ts}] {line}"
                    print(out)
                    f.write(out + "\n")
                    f.flush()
    except KeyboardInterrupt:
        print("\nCaptura terminada.")
    finally:
        ser.close()


if __name__ == "__main__":
    main()
