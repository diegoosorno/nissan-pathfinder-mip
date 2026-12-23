# -*- coding: utf-8 -*-
"""
Escaneo rápido de subred local buscando el dashboard HTTP del ESP32 MIP Emulator.

Mejoras:
  - Auto-detecta la subred /24 local (o acepta prefijo/CIDR por argumento).
  - Consulta primero `/api/status.json` (v1.2.0+) y hace fallback a `/api/status`
    (v1.1.x) para confirmar que realmente es el emulador MIP.

Uso:
  python scan_esp32.py                    # auto-detecta subred local
  python scan_esp32.py 192.168.1          # prefijo explícito
  python scan_esp32.py 192.168.1.0/24     # notación CIDR
"""
import argparse
import concurrent.futures
import ipaddress
import json
import socket
import urllib.request


def detect_local_network() -> ipaddress.IPv4Network:
    """Obtiene la subred /24 de la interfaz principal sin enviar tráfico externo."""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("8.8.8.8", 80))
            local_ip = s.getsockname()[0]
        return ipaddress.IPv4Network(f"{local_ip}/24", strict=False)
    except Exception:
        return ipaddress.IPv4Network("192.168.30.0/24", strict=False)


def parse_network(spec: str) -> ipaddress.IPv4Network:
    """Acepta '192.168.30', '192.168.30.0/24' o una IP individual."""
    spec = spec.strip()
    if spec.count(".") == 2 and "/" not in spec:
        spec = f"{spec}.0/24"
    elif "/" not in spec:
        spec = f"{spec}/24"
    return ipaddress.IPv4Network(spec, strict=False)


def check_host(ip: str, timeout: float):
    """Comprueba si el host expone `/api/status.json` o `/api/status` del MIP."""
    # 1) Intentar endpoint JSON estructurado (v1.2.0+)
    try:
        with urllib.request.urlopen(f"http://{ip}/api/status.json", timeout=timeout) as r:
            data = json.loads(r.read(1024).decode("utf-8", errors="replace"))
            if isinstance(data, dict) and "fw" in data and "bt_connected" in data:
                bt = "CONECTADO" if data.get("bt_connected") else (
                    "PAUSADO" if data.get("bt_paused") else "esperando HU"
                )
                summary = (
                    f"FW v{data['fw']} | BT: {bt} | RSSI: {data.get('rssi')} dBm | "
                    f"Heap: {data.get('free_heap', 0) // 1024} KB | RX: {data.get('rx_frames', 0)}"
                )
                return ip, summary
    except Exception:
        pass

    # 2) Fallback texto plano (v1.1.x)
    try:
        with urllib.request.urlopen(f"http://{ip}/api/status", timeout=timeout) as r:
            body = r.read(256).decode("utf-8", errors="replace").strip()
            if ("BT:" in body and "WiFi:" in body) or "MIP" in body:
                return ip, body
    except Exception:
        pass

    return None


def main():
    parser = argparse.ArgumentParser(
        description="Escanea la subred local buscando el ESP32 MIP Emulator."
    )
    parser.add_argument(
        "subnet",
        nargs="?",
        help="Subred a escanear (ej. 192.168.30 o 192.168.30.0/24). Auto-detecta si se omite.",
    )
    parser.add_argument(
        "--timeout",
        type=float,
        default=1.2,
        help="Timeout por host en segundos (defecto: 1.2)",
    )
    parser.add_argument(
        "--workers",
        type=int,
        default=64,
        help="Hilos concurrentes (defecto: 64)",
    )
    args = parser.parse_args()

    net = parse_network(args.subnet) if args.subnet else detect_local_network()
    hosts = [str(ip) for ip in net.hosts()]
    print(f"Escaneando {net} ({len(hosts)} hosts)...")

    found = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as ex:
        futures = [ex.submit(check_host, ip, args.timeout) for ip in hosts]
        for fut in concurrent.futures.as_completed(futures):
            res = fut.result()
            if res:
                found.append(res)
                print(f"[+] {res[0]} -> {res[1]}")

    if not found:
        print(f"[-] Ningún ESP32 MIP respondió en {net}")
    else:
        print(f"\nTotal: {len(found)} dispositivo(s) MIP encontrado(s)")


if __name__ == "__main__":
    main()
