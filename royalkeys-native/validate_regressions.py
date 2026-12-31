#!/usr/bin/env python3
"""Focused source checks for the first RoyalKeys accent-popup increment."""
from pathlib import Path
import zipfile

archive = Path(__file__).with_name("royalkeys-native-project.zip")
allowed = {
    "RoyalKeys/build.gradle", "RoyalKeys/gradle.properties", "RoyalKeys/README.md",
    "RoyalKeys/settings.gradle", "RoyalKeys/assets/royalkeys-icon.svg",
    "RoyalKeys/app/build.gradle", "RoyalKeys/app/src/main/AndroidManifest.xml",
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralKeyStore.java",
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java",
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java",
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java",
    "RoyalKeys/app/src/main/res/mipmap-xhdpi/ic_launcher.png",
    "RoyalKeys/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png",
    "RoyalKeys/app/src/main/res/xml/method.xml",
    "RoyalKeys/app/src/main/res/drawable/ic_royalkeys_foreground.xml",
    "RoyalKeys/app/src/main/res/mipmap-mdpi/ic_launcher.png",
    "RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml",
    "RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
    "RoyalKeys/app/src/main/res/values/royalkeys_icon_colors.xml",
    "RoyalKeys/app/src/main/res/values/strings.xml",
    "RoyalKeys/app/src/main/res/mipmap-hdpi/ic_launcher.png",
    "RoyalKeys/app/src/main/res/mipmap-xxhdpi/ic_launcher.png",
}
with zipfile.ZipFile(archive) as zf:
    assert zf.testzip() is None, "Corrupt source archive"
    assert set(zf.namelist()) == allowed, "Unexpected or missing source archive paths"
    files = {name: zf.read(name).decode("utf-8", errors="replace")
             for name in zf.namelist() if name.endswith((".java", ".xml", ".md"))}

ime_path = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java"
ime = files[ime_path]
accent = ime[ime.index("private static String accentVariants"):ime.index("private void addKey")]
expected = {
    "a": "á à â ã ä ª", "e": "é ê è ë", "i": "í ì î ï",
    "o": "ó ô ò õ ö º", "u": "ú ü ù û", "c": "ç", "n": "ñ",
}
for letter, variants in expected.items():
    assert f"case '{letter}': variants = \"{variants}\";" in accent
for letter in "bdfghjklmpqrstvwxyz":
    assert f"case '{letter}':" not in accent, f"Ineligible letter {letter} has accents"
assert 'default: return "";' in accent, "All non-listed keys must have no alternatives"
assert "variant.toUpperCase(Locale.ROOT)" in accent
assert "Character.isLetter(variant.charAt(0))" in accent, "ª/º must remain symbols"
assert "ACCENT_LONG_PRESS_MS = 450L" in ime
key = ime[ime.index("private void addKey"):ime.index("/** One feedback event per activated key")]
assert 'if(isTouchExplorationEnabled()) return false;' in key, "Do not steal TalkBack touch exploration"
assert "ACCESSIBILITY_SHOW_ACCENTS" in key and "Mostrar caracteres acentuados" in key
assert "description.equals(text)" in key, "Only eligible base letters can open accents"
assert "long held = event.getEventTime() - event.getDownTime();" in key
assert "held >= ACCENT_LONG_PRESS_MS" in key
assert "gestureMoved[0]" in key and "MotionEvent.ACTION_CANCEL" in key
assert 'if("double".equals(prefs.getString("activation_mode","single")))' in key
assert "if(gestureMoved[0]) { v.setPressed(false); return true; }" in key
popup = ime[ime.index("private void showAccentPopup"):ime.index("private void dismissAccentPopup")]
assert "Fechar opções de acentuação" in popup
assert "popup.setOutsideTouchable(true)" in popup
assert 'commit(value);' in popup, "Alternative is committed through normal InputConnection path"
assert "SpellCheckerSession" not in accent
assert "Mistral" not in accent and "correct(" not in accent
assert "private void deleteOne()" in ime and "private void enter()" in ime
assert "key_vibration" in ime and '"⇧"' in ime and "extraSymbols" in ime
assert "optionsExpanded" in ime and "SpeechRecognizer" in ime
readme = Path(__file__).with_name("README.md").read_text()
assert "450 ms" in readme and "á à â ã ä ª" in readme
assert "não houve teste num dispositivo" in readme.lower()
assert "Nenhuma outra funcionalidade proposta" in readme
print("RoyalKeys accent mapping, eligibility, interaction and source-scope regression checks passed.")
