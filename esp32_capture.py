# -*- coding: utf-8 -*-
"""
Captura del log del ESP32 MIP Emulator por USB serial.
Abre el puerto, vuelca todo a un archivo con timestamps y muestra en vivo.

Uso:  python esp32_capture.py [COM_PORT]
Si no se indica puerto, prueba COM1..COM10 y usa el primero que responda.
"""
import sys, time, datetime, os

try:
    import serial
    from serial.tools import list_ports
except ImportError:
    print("Falta pyserial:  pip install pyserial")
    sys.exit(1)

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'esp32_capturas')
os.makedirs(OUT_DIR, exist_ok=True)

def find_port():
    ports = [p.device for p in list_ports.comports()]
    # Preferir puertos que no sean Bluetooth
    for p in ports:
        if 'BTHENUM' not in p.upper() and p.upper() not in ('COM7', 'COM8'):
            return p
    return ports[0] if ports else None

def main():
    port = sys.argv[1] if len(sys.argv) > 1 else find_port()
    if not port:
        print("No hay puertos seriales disponibles.")
        sys.exit(1)
    print(f"Abriendo {port} a 115200... (Ctrl+C para terminar)")

    stamp = datetime.datetime.now().strftime('%Y%m%d_%H%M%S')
    logfile = os.path.join(OUT_DIR, f'capture_{stamp}.log')

    ser = serial.Serial(port, 115200, timeout=1)
    time.sleep(2)  # esperar reset del ESP32
    ser.reset_input_buffer()

    print(f"Grabando en: {logfile}")
    print("-" * 70)
    try:
        with open(logfile, 'w', encoding='utf-8', errors='replace') as f:
            while True:
                line = ser.readline().decode('utf-8', errors='replace').rstrip('\r\n')
                if line:
                    ts = datetime.datetime.now().strftime('%H:%M:%S.%f')[:-3]
                    out = f"[{ts}] {line}"
                    print(out)
                    f.write(out + '\n')
                    f.flush()
    except KeyboardInterrupt:
        print("\nCaptura terminada.")
    finally:
        ser.close()

if __name__ == '__main__':
    main()