# -*- coding: utf-8 -*-
"""
Lanzador QEMU x86 para ejecutar `OriginalNissanPathfinderDump.img` en Windows
en modo 100% solo-lectura (`snapshot=on`, nunca modifica el dump original).

Hardware virtualizado coincidente con la Nissan Pathfinder 2017 (IT Gen 5):
  - CPU Intel x86 (`i686`, `-cpu max -smp 2 -m 1024`)
  - Controlador SDHCI PCI (`-device sdhci-pci -device sd-card`) -> `/dev/mmcblk0` (p1..p9)
  - Adaptador USB FTDI virtual (`-device pci-ohci -device usb-serial`) -> `/dev/ttyUSB0`
    conectado a consola interactiva TCP en `127.0.0.1:2323` (MeeGo 1.2.0 `login:`)
  - NIC Intel e1000 en subred `192.168.3.0/24` (coincide con `/etc/udev/rules.d/ifup_debug.sh`
    `debug0 = 192.168.3.55/24`) con port-forward SSH `127.0.0.1:2222 -> 192.168.3.55:22`

Requisitos:
  - QEMU para Windows (`winget install SoftwareFreedomConservancy.QEMU`)
  - `OriginalNissanPathfinderDump.img` en la raíz del proyecto (ignorado por Git)

Uso:
  python run_pathfinder_vm.py                                  # consola interactiva ttyUSB0
  python run_pathfinder_vm.py --target debug.target            # arranca servicios debug
  python run_pathfinder_vm.py --no-attach                      # deja escuchando en 127.0.0.1:2323
"""
import argparse
import os
import shutil
import socket
import struct
import subprocess
import sys
import threading
import time

DEFAULT_IMG    = "OriginalNissanPathfinderDump.img"
DEFAULT_QEMU   = r"C:\Program Files\qemu\qemu-system-i386.exe"
KERNEL_NAME    = "vmlinuz-2.6.37.6-35.1_DLK0040-android-intel-crossville_lapis-fastboot"


def find_qemu() -> str:
    """Localiza `qemu-system-i386.exe` en PATH o en `C:\\Program Files\\qemu`."""
    found = shutil.which("qemu-system-i386")
    if found:
        return found
    if os.path.exists(DEFAULT_QEMU):
        return DEFAULT_QEMU
    raise FileNotFoundError(
        "No se encontró qemu-system-i386.exe. Instálalo con:\n"
        "  winget install --id SoftwareFreedomConservancy.QEMU"
    )


def extract_kernel_from_p1(img_path: str, out_dir: str) -> str:
    """Extrae el kernel `vmlinuz` (solo lectura) desde la partición 1 FAT16 del dump."""
    os.makedirs(out_dir, exist_ok=True)
    dst = os.path.join(out_dir, KERNEL_NAME)
    if os.path.exists(dst) and os.path.getsize(dst) > 1_000_000:
        return dst

    print(f"[VM] Extrayendo kernel desde partición 1 (FAT16) de {img_path}...")
    with open(img_path, "rb") as f:
        f.seek(512)  # LBA 1 = partición 1
        bs = f.read(512)
        bps, spc, rsv, nfats, root_ents, _, _, spf16 = struct.unpack("<HBHBHHBH", bs[11:24])
        fat_off = 512 + rsv * bps
        root_off = fat_off + nfats * spf16 * bps
        root_sz = root_ents * 32
        data_off = root_off + root_sz

        def read_chain(clus: int, sz: int) -> bytes:
            out = bytearray()
            while 2 <= clus < 0xFFF8 and len(out) < sz + spc * bps:
                f.seek(data_off + (clus - 2) * spc * bps)
                out.extend(f.read(spc * bps))
                f.seek(fat_off + clus * 2)
                nxt = struct.unpack("<H", f.read(2))[0]
                if nxt == clus:
                    break
                clus = nxt
            return bytes(out[:sz])

        f.seek(root_off)
        raw = f.read(root_sz)
        lfn_parts = []
        for off in range(0, len(raw), 32):
            ent = raw[off:off + 32]
            if ent[0] == 0x00:
                break
            if ent[0] == 0xE5:
                lfn_parts = []
                continue
            if ent[11] == 0x0F:
                chars = ent[1:11] + ent[14:26] + ent[28:32]
                lfn_parts.insert(0, chars.decode("utf-16le", errors="ignore").split("\x00", 1)[0])
                continue
            if ent[11] & (0x08 | 0x10):
                lfn_parts = []
                continue
            short_n = ent[0:8].decode("ascii", "ignore").strip()
            short_e = ent[8:11].decode("ascii", "ignore").strip()
            fname = "".join(lfn_parts) if lfn_parts else (f"{short_n}.{short_e}" if short_e else short_n)
            lfn_parts = []
            if fname == KERNEL_NAME:
                c0, sz = struct.unpack("<HI", ent[26:32])
                data = read_chain(c0, sz)
                with open(dst, "wb") as out_f:
                    out_f.write(data)
                print(f"[VM] Kernel extraído: {dst} ({len(data):,} bytes)")
                return dst

    raise RuntimeError(f"No se encontró {KERNEL_NAME} en la partición 1 de {img_path}")


def attach_console(port: int, proc: subprocess.Popen):
    """Conecta el terminal local al socket TCP del puerto virtual `/dev/ttyUSB0`."""
    print(f"[VM] Esperando consola virtual /dev/ttyUSB0 en 127.0.0.1:{port} (~12-15 s)...")
    sock = None
    for _ in range(30):
        if proc.poll() is not None:
            print("[VM] QEMU terminó inesperadamente.")
            return
        try:
            sock = socket.create_connection(("127.0.0.1", port), timeout=2)
            break
        except OSError:
            time.sleep(0.5)

    if sock is None:
        print(f"[VM] No se pudo conectar a 127.0.0.1:{port}")
        return

    stop = threading.Event()

    def reader():
        try:
            while not stop.is_set():
                data = sock.recv(4096)
                if not data:
                    break
                sys.stdout.write(data.decode("utf-8", errors="replace"))
                sys.stdout.flush()
        except OSError:
            pass
        finally:
            stop.set()

    threading.Thread(target=reader, daemon=True).start()
    print("[VM] Conectado a /dev/ttyUSB0 (pulsa Ctrl+C para apagar la VM).\n")

    try:
        while not stop.is_set() and proc.poll() is None:
            line = sys.stdin.readline()
            if not line:
                break
            sock.sendall(line.replace("\n", "\r\n").encode("utf-8"))
    except KeyboardInterrupt:
        print("\n[VM] Cerrando consola y apagando QEMU...")
    finally:
        stop.set()
        try:
            sock.close()
        except OSError:
            pass


def main():
    base = os.path.dirname(os.path.abspath(__file__))
    ap = argparse.ArgumentParser(description="Arranca el dump de la Pathfinder 2017 en QEMU x86 (-snapshot).")
    ap.add_argument("--img", default=os.path.join(base, DEFAULT_IMG), help="Ruta al dump raw (.img)")
    ap.add_argument("--target", default="serial-getty@ttyUSB0.service",
                    help="Unidad systemd a arrancar (defecto: serial-getty@ttyUSB0.service)")
    ap.add_argument("--console-port", type=int, default=2323, help="Puerto TCP local para /dev/ttyUSB0 (defecto: 2323)")
    ap.add_argument("--ssh-port", type=int, default=2222, help="Puerto TCP local reenviado a 192.168.3.55:22 (defecto: 2222)")
    ap.add_argument("--no-attach", action="store_true", help="No adjuntar consola interactiva en esta terminal")
    args = ap.parse_args()

    if not os.path.exists(args.img):
        sys.exit(f"ERROR: No existe el dump: {args.img}")

    qemu = find_qemu()
    cache_dir = os.path.join(base, "vm_cache")
    kernel = extract_kernel_from_p1(args.img, cache_dir)
    boot_log = os.path.join(cache_dir, "earlyprintk.log")

    append_args = (
        f"root=/dev/mmcblk0p2 ro rootwait earlyprintk=serial,ttyS0,115200,keep "
        f"console=ttyUSB0,115200 mem=1G systemd.unit={args.target}"
    )

    cmd = [
        qemu,
        "-m", "1024",
        "-cpu", "max",
        "-smp", "2",
        "-kernel", kernel,
        "-append", append_args,
        "-device", "sdhci-pci",
        "-device", "sd-card,drive=mmc0",
        "-drive", f"id=mmc0,if=none,format=raw,file={os.path.abspath(args.img)},snapshot=on",
        "-netdev", f"user,id=net0,net=192.168.3.0/24,host=192.168.3.254,dhcpstart=192.168.3.100,"
                   f"hostfwd=tcp:127.0.0.1:{args.ssh_port}-192.168.3.55:22",
        "-device", "e1000,netdev=net0",
        "-device", "pci-ohci",
        "-chardev", f"socket,id=u0,host=127.0.0.1,port={args.console_port},server=on,wait=off",
        "-device", "usb-serial,chardev=u0",
        "-display", "none",
        "-serial", f"file:{boot_log}",
    ]

    print(f"[VM] Arrancando QEMU x86 (modo -snapshot solo-lectura) | target={args.target}")
    print(f"[VM] Log earlyprintk: {boot_log}")
    print(f"[VM] Red debug0: 192.168.3.55/24 (SSH forward -> 127.0.0.1:{args.ssh_port})")

    proc = subprocess.Popen(cmd)
    try:
        if args.no_attach:
            print(f"[VM] Corriendo en primer plano (PID={proc.pid}). Conecta a 127.0.0.1:{args.console_port}. Ctrl+C para salir.")
            proc.wait()
        else:
            attach_console(args.console_port, proc)
    finally:
        if proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=4)
            except subprocess.TimeoutExpired:
                proc.kill()
        print("[VM] QEMU detenido. El archivo .img original permanece intacto.")


if __name__ == "__main__":
    main()
