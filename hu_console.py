# -*- coding: utf-8 -*-
"""
Cliente de consola remota y receptor de reportes para Nissan Pathfinder 2017
a través del puente TCP del ESP32 (`esp32_mip_idf v2.3.0-idf`, WiFi puerto 9010).

Arquitectura (100% saliente desde la PC, sin abrir puertos en el Firewall de Windows):
  Pathfinder (192.168.0.2, Pathfinder Inspector v1.1 .epk)
      --[Bluetooth RFCOMM "MIP" + SLIP]--> ESP32 (192.168.0.3:9009 <-> WiFi :9010)
      <--[WiFi LAN]-- PC (python hu_console.py)

Modos automáticos:
  1. Si en la Pathfinder pulsas "ENVIAR PC": guarda automáticamente el reporte completo
     en `pathfinder_inspector_report.txt` (en la carpeta del proyecto).
  2. Si en la Pathfinder pulsas "CONSOLA PC": abre sesión interactiva `/system/bin/sh`
     directamente en esta terminal (escribe comandos como `id`, `uname -a`, `getprop`, etc.).

Uso:
  python hu_console.py                 # lee ESP32_HOST desde esp32_mip_idf/main/config.h
  python hu_console.py <ESP32_IP>      # IP explícita del ESP32
"""
import argparse
import os
import re
import socket
import sys
import threading

REPORT_START = "<<<PF_REPORT_BEGIN>>>"
REPORT_END   = "<<<PF_REPORT_END>>>"


def read_default_host() -> str:
    """Lee ESP32_HOST desde el config.h local (ignorado por Git) si existe."""
    base = os.path.dirname(os.path.abspath(__file__))
    for rel in (os.path.join("esp32_mip_idf", "main", "config.h"),
                os.path.join("esp32_mip_emulator", "config.h")):
        path = os.path.join(base, rel)
        if os.path.exists(path):
            txt = open(path, encoding="utf-8", errors="ignore").read()
            m = re.search(r'^\s*#define\s+ESP32_HOST\s+"([^"]+)"', txt, re.M)
            if m:
                return m.group(1)
    return "mip-esp32.local"


def main():
    ap = argparse.ArgumentParser(description="Consola remota y receptor de reportes Pathfinder via ESP32.")
    ap.add_argument("host", nargs="?", default=read_default_host(), help="IP/hostname del ESP32 (por defecto de config.h)")
    ap.add_argument("--port", type=int, default=9010, help="Puerto WiFi del puente ESP32 (defecto: 9010)")
    ap.add_argument("--out", default="pathfinder_inspector_report.txt", help="Archivo donde guardar el reporte recibido")
    args = ap.parse_args()

    print(f"[PC] Conectando al puente ESP32 {args.host}:{args.port}...")
    sock = socket.create_connection((args.host, args.port), timeout=10)
    sock.settimeout(None)
    print("[PC] Conectado al ESP32. En la Pathfinder pulsa 'ENVIAR PC' o 'CONSOLA PC'.")
    print("[PC] (En modo consola, escribe comandos y Enter; Ctrl+C para salir)\n")

    in_report = False
    report_buf = []
    stop_event = threading.Event()

    def reader():
        nonlocal in_report, report_buf
        partial = ""
        try:
            while not stop_event.is_set():
                chunk = sock.recv(4096)
                if not chunk:
                    print("\n[PC] Conexión cerrada por el ESP32.")
                    stop_event.set()
                    break
                text = chunk.decode("utf-8", errors="replace")
                if not in_report and REPORT_START in (partial + text):
                    combined = partial + text
                    idx = combined.index(REPORT_START)
                    before = combined[:idx]
                    if before:
                        sys.stdout.write(before)
                        sys.stdout.flush()
                    after = combined[idx + len(REPORT_START):]
                    in_report = True
                    report_buf = [after]
                    partial = ""
                    print("\n[PC] Recibiendo reporte completo desde la Pathfinder...")
                    if REPORT_END in after:
                        save_report("".join(report_buf), args.out)
                        in_report = False
                        report_buf = []
                elif in_report:
                    report_buf.append(text)
                    joined = "".join(report_buf)
                    if REPORT_END in joined:
                        save_report(joined, args.out)
                        in_report = False
                        report_buf = []
                else:
                    sys.stdout.write(text)
                    sys.stdout.flush()
                    partial = (partial + text)[-64:]
        except OSError:
            stop_event.set()

    def save_report(raw: str, out_path: str):
        body = raw.split(REPORT_END, 1)[0].lstrip("\r\n")
        with open(out_path, "w", encoding="utf-8") as f:
            f.write(body)
        print(f"[PC] *** REPORTE GUARDADO EXITOSAMENTE: {os.path.abspath(out_path)} ({len(body)} bytes) ***\n")

    t = threading.Thread(target=reader, daemon=True)
    t.start()

    try:
        if sys.stdin and sys.stdin.isatty():
            while not stop_event.is_set():
                line = sys.stdin.readline()
                if not line:
                    break
                sock.sendall(line.encode("utf-8"))
        else:
            # Modo escucha no interactivo (sin TTY): mantener conexión abierta para recibir reportes
            while not stop_event.is_set():
                stop_event.wait(1.0)
    except KeyboardInterrupt:
        print("\n[PC] Cerrando sesión.")
    finally:
        stop_event.set()
        try:
            sock.close()
        except OSError:
            pass


if __name__ == "__main__":
    main()
