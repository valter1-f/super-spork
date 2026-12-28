#!/usr/bin/env python3
"""Fail-closed English UI coverage check for literal tr() UI strings."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app/src/main/java/mz/dr/mario/galeriaia"

def main():
    main_java = (SRC / "MainActivity.java").read_text(encoding="utf-8")
    match = re.search(r'if\s*\("en"\.equals\(uiLanguage\)\)\s*\{\s*switch\s*\(source\)\s*\{(.*?)\}\s*\}', main_java, re.S)
    if not match:
        print("FAIL: English translation switch not found")
        return 1
    cases = set(re.findall(r'case\s+"((?:\\.|[^"\\])*)"\s*:', match.group(1)))
    missing = {}
    count = 0
    for path in sorted(SRC.glob("*.java")):
        source = path.read_text(encoding="utf-8")
        literals = set(re.findall(r'\btr\s*\(\s*"((?:\\.|[^"\\])*)"\s*\)', source))
        count += len(literals)
        gaps = sorted(literals - cases)
        if gaps:
            missing[path.name] = gaps
    base = ROOT / "app/src/main/res/values/strings.xml"
    english = ROOT / "app/src/main/res/values-en/strings.xml"
    def resource_names(file):
        root = ET.parse(file).getroot()
        return {n.attrib["name"] for n in root if n.tag in {"string", "plurals", "string-array"}}
    lost = sorted(resource_names(base) - resource_names(english))
    if lost:
        missing["values-en/strings.xml missing resource keys"] = lost
    if missing:
        print(f"FAIL: {sum(map(len, missing.values()))} uncovered UI entries; {len(cases)} explicit English translator cases")
        for filename, gaps in missing.items():
            print(f"{filename}: " + " | ".join(gaps))
        return 1
    print(f"PASS: {count} distinct literal UI call strings covered by {len(cases)} explicit English mappings; resource keys present")
    return 0

if __name__ == "__main__":
    sys.exit(main())
