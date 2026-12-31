#!/usr/bin/env python3
"""Focused source checks for RoyalKeys accents, adaptive Enter, and one-shot long-press word deletion."""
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
assert "Nesta revisão também foi implementada somente a gestão manual local" in readme

# Mapping and fallback regression checks for the requested adaptive Enter slice.
enter_code = ime[ime.index("private int enterAction()"):ime.index("private void closeSpellChecker()")]
assert "EditorInfo.IME_MASK_ACTION" in enter_code
assert "EditorInfo.IME_FLAG_NO_ENTER_ACTION" in enter_code
for constant in ("GO", "SEARCH", "SEND", "NEXT", "DONE", "PREVIOUS"):
    assert f"case EditorInfo.IME_ACTION_{constant}:" in enter_code
    assert f'return "{constant.title()}";' in enter_code
assert "ic.performEditorAction(action)" in enter_code
assert 'ic.commitText("\\n",1)' in enter_code
assert "return EditorInfo.IME_ACTION_UNSPECIFIED" in enter_code
for description in ("Go: executar", "Search: pesquisar", "Send: enviar", "Next: avançar", "Done: concluir", "Previous: voltar", "Enter: inserir uma nova linha"):
    assert description in enter_code
# Exact numeric IME_MASK_ACTION contract: 0/1 are not actions; 2..7 are.
def resolve_action(options, no_enter_flag=0x40000000):
    if options is None or options & no_enter_flag:
        return 0
    value = options & 0xFF
    return value if value in (2, 3, 4, 5, 6, 7) else 0
assert [resolve_action(v) for v in range(8)] == [0, 0, 2, 3, 4, 5, 6, 7]
assert resolve_action(0x40000002) == 0
assert resolve_action(None) == 0
assert resolve_action(0x108) == 0
assert "Enter adaptável" in readme and "não houve compilação local" in readme.lower()
for deferred in ("expansão automática de atalhos", "palavras pessoais", "corrector personalizado", "tradução mistral"):
    assert deferred in readme.lower()
# One-shot long-press backspace safety: only the ⌫ key gets the 550 ms timer;
# normal single/double tap path remains separate, and accessibility has an explicit action.
assert "BACKSPACE_WORD_LONG_PRESS_MS = 550L" in ime
assert "ACCESSIBILITY_DELETE_PREVIOUS_WORD" in key and "Apagar palavra anterior" in key
assert 'final boolean isBackspace = "⌫".equals(text)' in key
assert "if (isBackspace && !secureField) deleteWord[0]" in key
assert "if(isTouchExplorationEnabled()) return false;" in key
assert "mainHandler.postDelayed(deleteWord[0], BACKSPACE_WORD_LONG_PRESS_MS)" in key
assert "mainHandler.removeCallbacks(deleteWord[0])" in key
assert "if(isBackspace && held >= BACKSPACE_WORD_LONG_PRESS_MS)" in key
assert "wordLongPressed[0]" in key and "gestureMoved[0]=true" in key
assert "MotionEvent.ACTION_CANCEL" in key
assert 'if("double".equals(prefs.getString("activation_mode","single")))' in key
word = ime[ime.index("private void deletePreviousWord()"):ime.index("private void commit(")]
assert "if(secureField)return" in word and "isSecure(editor)" in word
assert "getCurrentInputEditorInfo()" in word and "getCurrentInputConnection()" in word
assert "getSelectedText(0)" in word and "if(selected!=null&&selected.length()>0)return" in word
assert "getTextBeforeCursor(10000,0)" in word
assert "Character.isWhitespace(cp)" in word and "Character.isLetterOrDigit(previous)" in word
assert "Character.isLetterOrDigit(cp)" in word
assert "ic.deleteSurroundingText(count,0)" in word
assert "if(index==0)return" in word and "if(!Character.isLetterOrDigit(previous))return" in word
assert "deleteSurroundingTextInCodePoints" not in word, "word deletion must preserve punctuation and use exact selected span"
assert "correct(" not in word and "SpellChecker" not in word
assert "550 ms" in readme and "não foi feita compilação local" in readme.lower()
assert "pontuação adjacente não é incluída" in readme.lower()
assert "repetição automática" in readme.lower()
# Manual text shortcut manager: local-only persistence, deliberate insertion, secure-field gating.
assert 'TEXT_SHORTCUTS_KEY = "text_shortcuts_json"' in ime
assert 'prefs.getString(TEXT_SHORTCUTS_KEY' in ime
assert 'prefs.edit().putString(TEXT_SHORTCUTS_KEY,a.toString()).apply()' in ime
assert 'addKey(tools,"Abc","Atalhos de texto","Gerir atalhos de texto guardados localmente",this::showTextShortcuts,1f)' in ime
manager = ime[ime.index("private void showTextShortcuts()"):ime.index("private void announceMode")]
for phrase in ('if(secureField)return', 'Guardar atalho', 'Inserir expansão', 'Eliminar atalho', 'Voltar ao teclado', 'commit(item[1])', 'selected!=null&&selected.length()>0', 'entries.size()>=100', 'ex.length()>500'):
    assert phrase in manager, phrase
assert 'matches(' in manager and '{1,32}' in manager and 'p{L}' in manager and 'p{N}' in manager
assert 'não são enviados pela rede' in manager
assert 'MistralClient' not in manager and 'HttpURLConnection' not in manager and 'new Thread' not in manager
commit_code = ime[ime.index("private void commit(String text)"):ime.index("private boolean endsWordBoundary")]
assert 'loadTextShortcuts' not in commit_code and 'deleteSurroundingText' not in commit_code
assert 'expansão automática ao escrever uma abreviatura ainda não está activa' in manager
assert 'atalhos de texto' in readme.lower() and 'SharedPreferences locais' in readme
assert 'não houve teste num dispositivo' in readme.lower() or 'não foi feita compilação local nem teste em dispositivo' in readme.lower() or 'não foi feita compilação local nem teste em dispositivo' in readme.lower()
print("RoyalKeys accents, adaptive Enter, word-delete, and local shortcut-manager checks passed.")
