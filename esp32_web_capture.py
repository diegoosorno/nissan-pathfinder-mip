# -*- coding: utf-8 -*-
"""
Captura del log del ESP32 MIP Emulator por RED (HTTP).
Poll a /api/log del dashboard y guarda lo nuevo con timestamps locales.

Uso:  python esp32_web_capture.py [URL_BASE]
Por defecto: http://mip-esp32.local   (o la IP del ESP32 si mDNS falla)
"""
import sys, time, datetime, os

try:
    import urllib.request
except ImportError:
    print("Python sin urllib (inesperado)")
    sys.exit(1)

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'esp32_capturas')
os.makedirs(OUT_DIR, exist_ok=True)

BASE = sys.argv[1] if len(sys.argv) > 1 else 'http://mip-esp32.local'
LOG_URL = BASE.rstrip('/') + '/api/log'

def fetch_log():
    req = urllib.request.Request(LOG_URL, headers={'Connection': 'close'})
    with urllib.request.urlopen(req, timeout=5) as r:
        return r.read().decode('utf-8', errors='replace')

def main():
    print(f"Capturando {LOG_URL} ... (Ctrl+C para terminar)")
    stamp = datetime.datetime.now().strftime('%Y%m%d_%H%M%S')
    logfile = os.path.join(OUT_DIR, f'web_capture_{stamp}.log')

    seen = 0          # líneas ya volcadas
    fails = 0
    with open(logfile, 'w', encoding='utf-8', errors='replace') as f:
        try:
            while True:
                try:
                    text = fetch_log()
                    lines = text.splitlines()
                    # El log es un ring buffer: volcamos solo lo nuevo.
                    # Estrategia simple: si el ESP32 aún no rotó, Difference por prefijo.
                    if seen == 0:
                        new = lines
                    else:
                        # buscar dónde continuity: última línea vista
                        # (suficiente: el buffer crece hasta LOG_LINES=400)
                        new = lines[seen:] if len(lines) > seen else lines
                    for line in new:
                        ts = datetime.datetime.now().strftime('%H:%M:%S')
                        out = f"[{ts}] {line}"
                        print(out)
                        f.write(out + '\n')
                        f.flush()
                    seen = len(lines)
                    fails = 0
                except Exception as e:
                    fails += 1
                    if fails % 6 == 1:
                        msg = f"[WARN] sin respuesta del ESP32 ({e}); reintento en 5 s"
                        print(msg)
                        f.write(msg + '\n'); f.flush()
                time.sleep(2)
        except KeyboardInterrupt:
            print("\nCaptura terminada.")

if __name__ == '__main__':
    main()
