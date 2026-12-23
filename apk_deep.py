# -*- coding: utf-8 -*-
"""
Extracción profunda de APKs de Nissan Connect:
  - Tabla limpia de strings del DEX (sin ruido binario)
  - Clases relacionadas con Bluetooth / HAP / Airbiquity
  - Assets de certificados BKS y paquetes embebidos

Uso:
  python apk_deep.py <ruta_apk_1> [ruta_apk_2 ...]
"""
import os
import re
import sys
import zipfile

try:
    from androguard.core.dex import DEX
except ImportError:
    print("Falta androguard. Instala dependencias con:  pip install -r requirements.txt")
    sys.exit(1)

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
OUTDIR = os.path.join(BASE_DIR, "apk_extracted")

KEYWORDS = re.compile(
    r"(bluetooth|rfcomm|spp|serial|uuid|socket|packet|json|xml|command|cmd|"
    r"hu_|head_?unit|denso|airbiquity|viaaq|nissan|navi|climate|hvac|ac_|"
    r"audio|door|lock|start|vin|pin|connect)",
    re.I,
)


def derive_tag(apk_path: str) -> str:
    """Genera una etiqueta corta de versión a partir del nombre del APK."""
    name = os.path.basename(apk_path)
    m = re.search(r"(\d+)\.(\d+)\.(\d+)", name)
    if m:
        return f"v{m.group(1)}{m.group(2)}{m.group(3)}"
    return re.sub(r"[^a-zA-Z0-9_-]", "_", os.path.splitext(name)[0])[:24]


def process_apk(path: str):
    os.makedirs(OUTDIR, exist_ok=True)
    tag = derive_tag(path)
    print(f"\n{'=' * 70}\n{tag}: {os.path.basename(path)}\n{'=' * 70}")

    with zipfile.ZipFile(path, "r") as z:
        dex_bytes = z.read("classes.dex")
        apk_dex = DEX(dex_bytes)

        # 1) Strings de la tabla DEX (limpias, sin basura binaria)
        strings = [s if isinstance(s, str) else s.get_string() for s in apk_dex.get_strings()]
        print(f"\n### Total strings en DEX: {len(strings)}")
        interesting = sorted(
            {
                s
                for s in strings
                if s
                and 4 <= len(s) <= 120
                and KEYWORDS.search(s)
                and not s.startswith(("http://schemas", "android."))
            }
        )
        print(f"### Strings interesantes ({len(interesting)}):")
        with open(os.path.join(OUTDIR, f"{tag}_dex_strings.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(interesting))

        show = [
            s
            for s in interesting
            if re.match(r"^[A-Z][A-Z0-9_\-\.:]{3,}$", s)
            or re.search(r"(rfcomm|uuid|socket|bluetooth|packet|json)", s, re.I)
        ]
        print(f"### Candidatas a protocolo ({len(show)}):")
        for s in show[:200]:
            print("  ", s[:110])

        # 2) Clases BT/HAP
        classes = sorted(
            {c.get_name() if hasattr(c, "get_name") else str(c) for c in apk_dex.get_classes()}
        )
        bt_classes = [c for c in classes if re.search(r"(blue|bt|hap|airbiquity|connect)", c, re.I)]
        print(f"\n### Clases BT/HAP/Airbiquity ({len(bt_classes)} de {len(classes)}):")
        with open(os.path.join(OUTDIR, f"{tag}_classes.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(classes))
        for c in bt_classes[:120]:
            print("  ", c)

        # 3) Extraer assets relevantes (certificados BKS y apps embebidas)
        extracted = 0
        for n in z.namelist():
            if n.startswith(("assets/certs/", "assets/apps/")):
                dest = os.path.join(OUTDIR, tag, n)
                os.makedirs(os.path.dirname(dest), exist_ok=True)
                with open(dest, "wb") as f:
                    f.write(z.read(n))
                extracted += 1

    print(f"\n### {extracted} assets extraídos en {os.path.join(OUTDIR, tag)}")


def main():
    if len(sys.argv) < 2:
        print("Uso: python apk_deep.py <archivo.apk> [otro.apk ...]")
        sys.exit(1)

    for path in sys.argv[1:]:
        if not os.path.isfile(path):
            print(f"[WARN] Archivo no encontrado: {path}")
            continue
        process_apk(path)


if __name__ == "__main__":
    main()
