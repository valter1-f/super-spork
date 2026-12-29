#!/usr/bin/env python3
"""Check catalog/key consistency, not full English UI coverage."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / 'app/src/main/java/mz/dr/mario/galeriaia'

def main():
    files = [ROOT/'app/src/main/res/values/strings.xml', ROOT/'app/src/main/res/values-en/strings.xml']
    catalog = []
    for f in files:
        root = ET.parse(f).getroot()
        names = [(e.tag, e.get('name')) for e in root if e.tag in {'string','plurals','string-array'}]
        if len(names) != len(set(names)):
            print('FAIL duplicate resource name:', f)
            return 1
        catalog.append(set(names))
    if catalog[0] != catalog[1]:
        print('FAIL locale key mismatch:', sorted(catalog[0] ^ catalog[1]))
        return 1
    available = {name for typ,name in catalog[0] if typ == 'string'}
    missing = {}
    for p in SRC.glob('*.java'):
        # Only app-owned R.string references. android.R.string is not part of this catalog.
        ids = set(re.findall(r'(?<!android\.)\bR\.string\.([a-zA-Z0-9_]+)',p.read_text(encoding='utf-8')))
        gap = sorted(ids - available)
        if gap: missing[p.name] = gap
    if missing:
        print('FAIL missing resource references:',missing)
        return 1
    print('PASS resource-key parity and references:',len(catalog[0]),'entries per locale.')
    print('IMPORTANT: dynamic UI, translations, runtime behavior, and TalkBack are not covered by this check.')
    return 0
if __name__ == '__main__':
    sys.exit(main())
