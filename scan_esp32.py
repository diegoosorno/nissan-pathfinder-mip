"""Escaneo rapido de la subred 192.168.30.0/24 buscando el dashboard HTTP del ESP32.

Busca el endpoint /api/status en el puerto 80; si responde, confirma que es el MIP.
Uso: python scan_esp32.py
"""
import concurrent.futures
import urllib.request

HOSTS = [f"192.168.30.{i}" for i in range(1, 255)]
URL_TMPL = "http://{}/api/status"
TIMEOUT = 1.5


def check(ip):
    try:
        with urllib.request.urlopen(URL_TMPL.format(ip), timeout=TIMEOUT) as r:
            body = r.read(200).decode("utf-8", errors="replace")
            if "MIP" in body or "BT" in body or "WiFi" in body:
                return ip, body
    except Exception:
        pass
    return None


def main():
    found = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=64) as ex:
        for res in ex.map(check, HOSTS):
            if res:
                found.append(res)
                print(f"[+] {res[0]} -> {res[1]}")
    if not found:
        print("[-] Ningun host responde /api/status en 192.168.30.0/24")
    else:
        print(f"\nTotal: {len(found)} dispositivo(s) MIP encontrados")


if __name__ == "__main__":
    main()
