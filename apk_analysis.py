# -*- coding: utf-8 -*-
"""
Analiza los APKs de Nissan Connect: manifiesto, permisos, Bluetooth UUIDs, URLs
y strings candidatas de protocolo.

Uso:
  python apk_analysis.py <archivo.apk> [otro.apk ...]
"""
import os
import re
import sys
import zipfile

try:
    from androguard.core.apk import APK
except ImportError:
    print("Falta androguard. Instala dependencias con:  pip install -r requirements.txt")
    sys.exit(1)

UUID_RE = re.compile(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
URL_RE = re.compile(r'https?://[^\s"\'<>]+')
PROTOCOL_HINT = re.compile(
    r"(SET_|GET_|CMD|REQ|ACK|NACK|HEAD_UNIT|HU_|NAVI|HVAC|A/C|AC_|AUDIO|RADIO|DOOR|VIN|PIN)"
)


def analyze(path: str) -> dict:
    out = {}
    apk = APK(path)
    out["package"] = apk.get_package()
    out["version"] = f"{apk.get_androidversion_name()} (code {apk.get_androidversion_code()})"
    out["min_sdk"] = apk.get_min_sdk_version()
    out["target_sdk"] = apk.get_target_sdk_version()

    perms = sorted(set(apk.get_permissions()))
    out["permissions"] = perms
    out["bluetooth_permissions"] = [p for p in perms if "BLUETOOTH" in p or "NFC" in p]
    out["uses_features"] = apk.get_features() if hasattr(apk, "get_features") else []

    activities = apk.get_activities()
    services = apk.get_services()
    out["n_activities"] = len(activities)
    out["n_services"] = len(services)
    out["services"] = services
    out["launcher"] = apk.get_main_activity()

    urls = set()
    raw_chunks = []
    with zipfile.ZipFile(path, "r") as z:
        names = z.namelist()
        out["n_files"] = len(names)
        out["assets"] = [n for n in names if n.startswith("assets/")][:40]
        out["dex_files"] = [n for n in names if re.match(r"classes\d*\.dex$", n)]

        for n in names:
            if n.endswith(".dex") or n in ("resources.arsc", "AndroidManifest.xml"):
                try:
                    data = z.read(n)
                except Exception:
                    continue
                raw_chunks.append(data)
                txt = data.decode("utf-8", errors="ignore")
                for m in URL_RE.findall(txt):
                    urls.add(m[:200])

    raw_txt = b"".join(raw_chunks).decode("utf-8", errors="ignore")
    uuids = set(UUID_RE.findall(raw_txt))
    short = {
        m.group(0)
        for m in re.finditer(r"(?<![0-9a-fA-F-])[0-9a-fA-F]{4}(?![0-9a-fA-F-])", raw_txt)
    }

    common = {
        "00001101": "SerialPort (SPP)",
        "0000110E": "Handsfree",
        "0000110B": "AudioSink (A2DP)",
        "0000110C": "AudioSource",
        "00001112": "Headset-HS",
        "00001116": "PBAP PSE",
        "0000111E": "Handsfree-AG",
        "00001108": "Headset",
        "0000110F": "Headset-Audio",
        "00001200": "PAN Network Access",
        "0000110D": "Headset AG",
        "0000feec": "OEM/private test UUID",
    }
    raw_upper = raw_txt.upper()
    out["bt_uuid_candidates"] = {
        k: v for k, v in common.items() if k in short or k.upper() in raw_upper
    }
    out["all_uuids"] = sorted(uuids)[:50]
    out["urls"] = sorted(urls)[:80]

    cmds = {
        m.group(0)
        for m in re.finditer(r"[A-Z][A-Z0-9_]{4,40}", raw_txt)
        if PROTOCOL_HINT.search(m.group(0))
    }
    out["protocol_strings"] = sorted(cmds)[:120]

    for kw in ("RFCOMM", "SPP", "BluetoothSocket", "createRfcomm", "subscribe", "connect("):
        out[f"kw_{kw}"] = raw_txt.count(kw)

    return out


def main():
    if len(sys.argv) < 2:
        print("Uso: python apk_analysis.py <archivo.apk> [otro.apk ...]")
        sys.exit(1)

    for p in sys.argv[1:]:
        print("=" * 70)
        print("APK:", p)
        print("=" * 70)
        if not os.path.isfile(p):
            print("ERROR: archivo no encontrado")
            continue
        try:
            r = analyze(p)
            for k, v in r.items():
                if isinstance(v, list) and v:
                    print(f"\n## {k} ({len(v)}):")
                    for item in v:
                        print("  -", item)
                elif isinstance(v, dict) and v:
                    print(f"\n## {k}:")
                    for kk, vv in v.items():
                        print(f"  {kk}: {vv}")
                elif v:
                    print(f"{k}: {v}")
        except Exception as exc:
            print("ERROR:", exc)
        print()


if __name__ == "__main__":
    main()
