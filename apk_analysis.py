# -*- coding: utf-8 -*-
"""Analiza los APKs de Nissan Connect: manifiesto, Bluetooth UUIDs, URLs, strings de protocolo."""
import re, sys, zipfile, json
from collections import Counter
from androguard.core.apk import APK

UUID_RE = re.compile(r'[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}')
UUID_SHORT = re.compile(r'[0-9a-fA-F]{4}-[0-9a-fA-F]{4}')
URL_RE = re.compile(r'https?://[^\s"\'<>]+')
# comandos tipo MAYUSCULAS_CON_GUION_BAJOS o formato KEY:VALUE / KEY=VALUE
CMD_RE = re.compile(r'^[A-Z][A-Z0-9_]{3,40}$')
PROTOCOL_HINT = re.compile(r'(SET_|GET_|CMD|REQ|ACK|NACK|HEAD_UNIT|HU_|NAVI|HVAC|A/C|AC_|AUDIO|RADIO|DOOR|VIN|PIN)')

def analyze(path):
    out = {}
    apk = APK(path)
    out['package'] = apk.get_package()
    out['version'] = f"{apk.get_androidversion_name()} (code {apk.get_androidversion_code()})"
    out['min_sdk'] = apk.get_min_sdk_version()
    out['target_sdk'] = apk.get_target_sdk_version()
    perms = sorted(set(apk.get_permissions()))
    out['permissions'] = perms
    bt_perms = [p for p in perms if 'BLUETOOTH' in p or 'NFC' in p]
    out['bluetooth_permissions'] = bt_perms
    features = apk.get_features() if hasattr(apk, 'get_features') else []
    out['uses_features'] = features
    activities = apk.get_activities()
    services = apk.get_services()
    out['n_activities'] = len(activities)
    out['n_services'] = len(services)
    out['services'] = services
    out['launcher'] = apk.get_main_activity()

    # Strings de todos los recursos dex + resources.arsc + assets
    all_strings = set()
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        out['n_files'] = len(names)
        out['assets'] = [n for n in names if n.startswith('assets/')][:40]
        dex_files = [n for n in names if re.match(r'classes\d*\.dex$', n)]
        out['dex_files'] = dex_files
        for n in names:
            if n.endswith('.dex') or n in ('resources.arsc', 'AndroidManifest.xml'):
                try:
                    data = z.read(n)
                except Exception:
                    continue
                # extraer strings UTF-8 imprimibles (heuristica rapida)
                txt = data.decode('utf-8', errors='ignore')
                for m in URL_RE.findall(txt):
                    all_strings.add(('URL', m[:200]))
        # uuids en texto crudo
        raw = b''
        for n in names:
            if n.endswith('.dex') or n in ('resources.arsc', 'AndroidManifest.xml'):
                raw += z.read(n)
        raw_txt = raw.decode('utf-8', errors='ignore')
        uuids = set(UUID_RE.findall(raw_txt))
        # uuids cortos tipo 0x1101 / "1101"
        short = set(m.group(0) for m in re.finditer(r'(?<![0-9a-fA-F-])[0-9a-fA-F]{4}(?![0-9a-fA-F-])', raw_txt))
        # filtrar ruidosos: solo los que parecen UUID SPP/HFP/A2DP/PAN
        common = {
            '00001101': 'SerialPort (SPP)', '0000110E': 'Handsfree', '0000110B': 'AudioSink (A2DP)',
            '0000110C': 'AudioSource', '00001112': 'Headset-HS', '00001116': 'PBAP PSE',
            '0000111E': 'Handsfree-AG', '00001108': 'Headset', '0000110F': 'Headset-Audio',
            '00001200': 'PAN Network Access', '0000110D': 'Headset AG',
            '0000feec': 'OEM/private test UUID',
        }
        interesting = {k: v for k, v in common.items() if k in short or k.upper() in raw_txt.upper()}
        out['bt_uuid_candidates'] = interesting
        out['all_uuids'] = sorted(uuids)[:50]

        urls = set(u for t, u in all_strings if t == 'URL')
        out['urls'] = sorted(urls)[:80]

        # protocolo: buscar strings tipo SET_XXX o "COMMAND:" en dex
        cmds = set()
        for m in re.finditer(r'[A-Z][A-Z0-9_]{4,40}', raw_txt):
            s = m.group(0)
            if PROTOCOL_HINT.search(s):
                cmds.add(s)
        out['protocol_strings'] = sorted(cmds)[:120]

        # buscar palabras clave de comunicacion
        for kw in ['RFCOMM', 'SPP', 'BluetoothSocket', 'createRfcomm', 'subscribe', 'connect(']:
            out[f'kw_{kw}'] = raw_txt.count(kw)

    return out

for p in sys.argv[1:]:
    print('=' * 70)
    print('APK:', p)
    print('=' * 70)
    try:
        r = analyze(p)
        for k, v in r.items():
            if isinstance(v, list) and len(v) > 0:
                print(f'\n## {k} ({len(v)}):')
                for item in v:
                    print('  -', item)
            elif isinstance(v, dict) and v:
                print(f'\n## {k}:')
                for kk, vv in v.items():
                    print(f'  {kk}: {vv}')
            elif v:
                print(f'{k}: {v}')
    except Exception as e:
        print('ERROR:', e)
    print()
