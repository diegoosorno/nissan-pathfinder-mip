# -*- coding: utf-8 -*-
"""
Captura remota del log del ESP32 MIP Emulator por red (HTTP).

Mejoras:
  - Compatible con v1.2.0+: usa `/api/log?since=<seq>` + header `X-Log-Last-Seq`
    para descargar solo líneas nuevas sin duplicar el buffer circular.
  - Detecta reinicios del ESP32 (cuando `X-Log-Last-Seq < last_seq`) y retoma
    automáticamente desde el principio.
  - Retrocompatible con firmware v1.1.x (sin `X-Log-Last-Seq`): calcula el
    solapamiento entre lecturas consecutivas para no duplicar las 400 líneas.

Uso:
  python esp32_web_capture.py [URL_BASE] [--interval 2.0]
  Ejemplo: python esp32_web_capture.py http://<ESP32_IP>
"""
import argparse
import datetime
import os
import sys
import time
import urllib.request

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "esp32_capturas")


def fetch_log(base_url: str, since_seq: int, timeout: float = 5.0):
    """Consulta `/api/log?since=<since_seq>` y devuelve `(lineas, header_last_seq)`."""
    url = f"{base_url.rstrip('/')}/api/log"
    if since_seq > 0:
        url = f"{url}?since={since_seq}"

    req = urllib.request.Request(url, headers={"Connection": "close"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        raw_hdr = resp.headers.get("X-Log-Last-Seq")
        last_seq = int(raw_hdr) if (raw_hdr and raw_hdr.isdigit()) else None
        text = resp.read().decode("utf-8", errors="replace")
        lines = text.splitlines()
        return lines, last_seq


def compute_overlap_diff(prev_lines: list, curr_lines: list) -> list:
    """
    Fallback para firmware v1.1.x (sin secuencia monotónica):
    encuentra el sufijo más largo de `prev_lines` que coincide con el prefijo
    de `curr_lines` y devuelve únicamente las líneas realmente nuevas.
    """
    if not prev_lines:
        return curr_lines
    if not curr_lines:
        return []

    max_k = min(len(prev_lines), len(curr_lines))
    for k in range(max_k, 0, -1):
        if prev_lines[-k:] == curr_lines[:k]:
            return curr_lines[k:]

    # Si no hubo coincidencia (rotación completa o reinicio), devolvemos todo
    return curr_lines


def main():
    parser = argparse.ArgumentParser(
        description="Captura remota del log HTTP del ESP32 MIP Emulator."
    )
    parser.add_argument(
        "url",
        nargs="?",
        default="http://mip-esp32.local",
        help="URL base del ESP32 (por defecto: http://mip-esp32.local)",
    )
    parser.add_argument(
        "--interval",
        type=float,
        default=2.0,
        help="Intervalo de polling en segundos (por defecto: 2.0)",
    )
    parser.add_argument(
        "--timeout",
        type=float,
        default=5.0,
        help="Timeout HTTP en segundos (por defecto: 5.0)",
    )
    args = parser.parse_args()

    os.makedirs(OUT_DIR, exist_ok=True)
    stamp = datetime.datetime.now().strftime("%Y%m%d_%H%M%S")
    logfile = os.path.join(OUT_DIR, f"web_capture_{stamp}.log")

    print(f"Capturando {args.url.rstrip('/')}/api/log ... (Ctrl+C para terminar)")
    print(f"Archivo de salida: {logfile}")
    print("-" * 70)

    last_seq = 0
    prev_lines = []  # solo se usa en modo retrocompatible (v1.1.x)
    fails = 0

    with open(logfile, "w", encoding="utf-8", errors="replace") as f:
        try:
            while True:
                try:
                    lines, hdr_seq = fetch_log(args.url, last_seq, timeout=args.timeout)

                    if hdr_seq is not None:
                        # Modo incremental v1.2.0+ con secuencia monotónica
                        if hdr_seq < last_seq:
                            notice = (
                                f"[{datetime.datetime.now().strftime('%H:%M:%S')}] "
                                f"[INFO] Reinicio del ESP32 detectado (seq {last_seq} -> {hdr_seq})"
                            )
                            print(notice)
                            f.write(notice + "\n")
                            f.flush()
                            # Re-pedir todo el buffer tras el reinicio
                            lines, hdr_seq = fetch_log(args.url, 0, timeout=args.timeout)

                        new_lines = lines
                        if hdr_seq is not None and hdr_seq > last_seq:
                            last_seq = hdr_seq
                    else:
                        # Modo retrocompatible v1.1.x (sin header X-Log-Last-Seq)
                        new_lines = compute_overlap_diff(prev_lines, lines)
                        prev_lines = lines

                    for line in new_lines:
                        ts = datetime.datetime.now().strftime("%H:%M:%S")
                        out = f"[{ts}] {line}"
                        print(out)
                        f.write(out + "\n")
                        f.flush()

                    fails = 0
                except Exception as exc:
                    fails += 1
                    if fails % 6 == 1:
                        ts = datetime.datetime.now().strftime("%H:%M:%S")
                        msg = f"[{ts}] [WARN] Sin respuesta del ESP32 ({exc}); reintentando..."
                        print(msg)
                        f.write(msg + "\n")
                        f.flush()

                time.sleep(max(0.2, args.interval))
        except KeyboardInterrupt:
            print("\nCaptura terminada.")


if __name__ == "__main__":
    main()
