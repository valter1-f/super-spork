#!/usr/bin/env python3
"""Focused regression checks for the RoyalKeys source archive used by CI."""
from pathlib import Path
import re
import zipfile

archive = Path(__file__).with_name("royalkeys-native-project.zip")
with zipfile.ZipFile(archive) as zf:
    files = {name: zf.read(name).decode("utf-8", errors="replace")
             for name in zf.namelist() if name.endswith((".java", ".xml", ".md"))}

all_text = "\n".join(files.values())
for forbidden in (
    "A chave é introduzida por ti neste dispositivo e cifrada com Android Keystore. "
    "O texto ditado só é enviado à Mistral quando pedires correção. Nunca incluas uma "
    "chave no código ou partilhes o APK com uma chave.",
    "Festa também deve ser removida.",
    "Sugestões do corretor do Android (se disponível)",
    "Está a trabalhar. Teclado RoyalKeys",
    "Estado do teclado",
):
    assert forbidden not in all_text, f"Forbidden visible text returned: {forbidden}"

ime = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java"]
assert 'root.setContentDescription(' not in ime, "Keyboard root must not add an app-name announcement"
assert 'setAccessibilityPaneTitle(' not in ime
assert 'announceForAccessibility("Teclado RoyalKeys")' not in ime
assert 'announceForAccessibility("Está a trabalhar. Teclado RoyalKeys")' not in ime
assert 'b.setContentDescription(rendered);' in ime, "Letter accessibility label must be only the rendered character"
assert 'Inserir "+rendered' not in ime, "Letter key label must not append an insertion verb"
assert 'ic.commitText(text,1);' in ime, "Key text must commit directly"
assert 'if(endsWordBoundary(text))scheduleSpellCheck();' in ime, "Spell-check must not run on every character"
assert 'buildKeyboard();' not in ime[ime.index('private void commit(String text)'):ime.index('private boolean endsWordBoundary')]

manifest = files["RoyalKeys/app/src/main/AndroidManifest.xml"]
strings = files["RoyalKeys/app/src/main/res/values/strings.xml"]
assert 'android:label="@string/app_name"' in manifest
assert 'android:label="RoyalKeys"' in manifest
assert '<string name="app_name">RoyalKeys</string>' in strings
print("RoyalKeys focused regression checks passed.")
