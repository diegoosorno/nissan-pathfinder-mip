# -*- coding: utf-8 -*-
"""Extraccion profunda: tabla de strings del DEX, clases BT/HAP, certificados."""
import re, sys, zipfile, os
from androguard.core.dex import DEX

OUT = r'C:\Users\ieyo\nissan pathfinder'
OUTDIR = os.path.join(OUT, 'apk_extracted')
os.makedirs(OUTDIR, exist_ok=True)

KEYWORDS = re.compile(r'(bluetooth|rfcomm|spp|serial|uuid|socket|packet|json|xml|command|cmd|hu_|head_?unit|denso|airbiquity|viaaq|nissan|navi|climate|hvac|ac_|audio|door|lock|start|vin|pin|connect)', re.I)

for path in sys.argv[1:]:
    base = os.path.splitext(os.path.basename(path))[0]
    tag = 'v138' if '1.3.8' in path else 'v150'
    print(f'\n{"="*70}\n{tag}: {os.path.basename(path)}\n{"="*70}')
    apk = DEX(zipfile.ZipFile(path).read('classes.dex'))

    # 1) Strings de la tabla DEX (limpias, sin basura binaria)
    strings = [s if isinstance(s, str) else s.get_string() for s in apk.get_strings()]
    print(f'\n### Total strings en DEX: {len(strings)}')
    interesting = []
    for s in strings:
        if not s or len(s) < 4 or len(s) > 120:
            continue
        if KEYWORDS.search(s) and not s.startswith(('http://schemas', 'android.')):
            interesting.append(s)
    # dedup y orden por categoría
    interesting = sorted(set(interesting))
    print(f'### Strings interesantes ({len(interesting)}):')
    with open(os.path.join(OUTDIR, f'{tag}_dex_strings.txt'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(interesting))
    # mostrar solo las mas prometedoras (protocolo/comandos, no UI)
    show = [s for s in interesting if re.match(r'^[A-Z][A-Z0-9_\-\.:]{3,}$', s) or re.search(r'(rfcomm|uuid|socket|bluetooth|packet|json)', s, re.I)]
    print(f'### Candidatas a protocolo ({len(show)}):')
    for s in show[:200]:
        print('  ', s[:110])

    # 2) Clases BT/HAP
    classes = sorted(set(c.get_name() if hasattr(c, 'get_name') else str(c) for c in apk.get_classes()))
    bt_classes = [c for c in classes if re.search(r'(blue|bt|hap|airbiquity|connect)', c, re.I)]
    print(f'\n### Clases BT/HAP/Airbiquity ({len(bt_classes)} de {len(classes)}):')
    with open(os.path.join(OUTDIR, f'{tag}_classes.txt'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(classes))
    for c in bt_classes[:120]:
        print('  ', c)

    # 3) Extraer assets (certificados BKS, zips de apps)
    with zipfile.ZipFile(path) as z:
        for n in z.namelist():
            if n.startswith('assets/certs/') or n.startswith('assets/apps/'):
                dest = os.path.join(OUTDIR, tag, n)
                os.makedirs(os.path.dirname(dest), exist_ok=True)
                with open(dest, 'wb') as f:
                    f.write(z.read(n))
    print(f'\n### Assets extraidos en {OUTDIR}\\{tag}\\')
