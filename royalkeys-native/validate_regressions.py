#!/usr/bin/env python3
"""Focused source checks for RoyalKeys accents, emoji guidance, and preserved regressions."""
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
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/TransientNoticeQueue.java",
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/PersonalWordStore.java",
    "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/OfflineWordLearner.java",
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
    assert f"case '{letter}':" not in accent
assert 'default: return "";' in accent
assert "variant.toUpperCase(Locale.ROOT)" in accent
assert "Character.isLetter(variant.charAt(0))" in accent
assert "ACCENT_LONG_PRESS_MS = 450L" in ime
key = ime[ime.index("private void addKey"):ime.index("/** One feedback event per activated key")]
assert "b.setOnClickListener(v->{ playKeyFeedback(v); action.run(); });" in key
assert 'b.setOnLongClickListener(v->{ showAccentPopup(b,accents); return true; });' not in key
assert 'ACCESSIBILITY_SHOW_ACCENTS' in key and "Escolher carácter acentuado" in key
assert 'ACCESSIBILITY_DELETE_PREVIOUS_WORD' in key and "Apagar palavra anterior" in key
assert 'deletePreviousWord(); return true;' in key
assert key.count('b.setOnTouchListener(')==2
accent_touch = key[key.index('if(!accents.isEmpty() && description.equals(text)) {'):key.index('if(isBackspace) {')]
assert 'if(isTouchExplorationEnabled()) return false;' in accent_touch
assert 'MotionEvent.ACTION_DOWN' in accent_touch and 'MotionEvent.ACTION_MOVE' in accent_touch
assert 'MotionEvent.ACTION_UP' in accent_touch and 'MotionEvent.ACTION_CANCEL' in accent_touch
assert 'mainHandler.postDelayed(longPress[0],ACCENT_LONG_PRESS_MS)' in accent_touch
assert 'mainHandler.removeCallbacks(longPress[0])' in accent_touch
assert 'getScaledTouchSlop()' in accent_touch and 'dismissAccentPopup()' in accent_touch
assert 'showAccentPopup(b,accents,false)' in accent_touch
assert 'if(activateBase) v.performClick();' in accent_touch
assert accent_touch.index('boolean activateBase=!moved[0] && !popupShown[0];') < accent_touch.index('if(activateBase) v.performClick();')
assert 'activeTouchCallbacks.add(longPress[0])' in accent_touch and 'activeTouchCallbacks.remove(longPress[0])' in accent_touch
popup = ime[ime.index('private void showAccentPopup'):ime.index('private void dismissAccentPopup')]
assert 'showAccentPopup(View anchor, String variants, boolean focusFirstForAccessibility)' in popup
assert 'if (focusFirstForAccessibility && firstChoice != null)' in popup
assert 'first.requestFocus()' in popup and 'first.requestAccessibilityFocus()' in popup
# Deterministic event-state simulation: short click, held open, move, cancel, exploration delegation.
def gesture(events, touch_exploration=False):
    if touch_exploration: return 'android'
    held=False; moved=False; popup=False; base=0; timer=False
    for event in events:
        if event=='down': held=True; timer=True
        elif event=='timeout' and held and not moved: popup=True; timer=False
        elif event=='move': moved=True; timer=False; popup=False
        elif event=='up':
            timer=False
            if held and not moved and not popup: base+=1
            held=False
        elif event=='cancel': timer=False; popup=False; held=False
    return (base,popup,timer)
assert gesture(['down','up']) == (1,False,False)
assert gesture(['down','timeout','up']) == (0,True,False)
assert gesture(['down','move','timeout','up']) == (0,False,False)
assert gesture(['down','timeout','cancel']) == (0,False,False)
assert gesture(['down','cancel']) == (0,False,False)
assert gesture(['down','timeout','up'],True) == 'android'
physical = key[key.index('if(isBackspace) {'):key.index('LinearLayout.LayoutParams lp=')]
assert all(action in physical for action in ('MotionEvent.ACTION_DOWN','MotionEvent.ACTION_UP','MotionEvent.ACTION_CANCEL'))
assert physical.index('deleteOne();') < physical.index('postDelayed(repeat[0],BACKSPACE_REPEAT_START_MS)')
assert 'mainHandler.postDelayed(this,BACKSPACE_REPEAT_INTERVAL_MS)' in physical
assert 'mainHandler.removeCallbacks(repeat[0])' in physical
assert 'if(isTouchExplorationEnabled()) return false;' in physical
assert 'action.run()' not in physical
assert 'v.setPressed(true)' in physical and 'v.setPressed(false)' in physical
assert 'repeat[0]!=null' in physical and 'b.isPressed()' in physical
assert 'BACKSPACE_REPEAT_START_MS = 360L' in ime and 'BACKSPACE_REPEAT_INTERVAL_MS = 55L' in ime
assert 'private void deleteOne()' in ime
assert 'private void cancelActiveTouchCallbacks()' in ime
assert 'onFinishInputView(boolean finishingInput)' in ime
assert 'onFinishInput(){cancelActiveTouchCallbacks()' in ime and 'onDestroy(){cancelActiveTouchCallbacks()' in ime
assert 'activation_mode' not in key
word = ime[ime.index("private void deletePreviousWord()"):ime.index("private void commit(")]
assert "if(secureField)return" in word and "isSecure(editor)" in word
assert "getCurrentInputEditorInfo()" in word and "getCurrentInputConnection()" in word
assert "getSelectedText(0)" in word and "if(selected!=null&&selected.length()>0)return" in word
assert "getTextBeforeCursor(10000,0)" in word
assert "Character.isWhitespace(cp)" in word and "Character.isLetterOrDigit(previous)" in word
assert "Character.isLetterOrDigit(cp)" in word
assert "ic.deleteSurroundingText(count,0)" in word
assert "deleteSurroundingTextInCodePoints" not in word
assert "correct(" not in word and "SpellChecker" not in word
readme = files["RoyalKeys/README.md"]
assert "Enter adaptável" in readme and "não solicita o fecho do IME" in readme
assert "Atalhos de texto" in readme
assert "não houve teste em dispositivo" in readme.lower()
assert "tradução explícita de texto seleccionado" in readme.lower()
assert "validação estática" in readme.lower()
# Manual text shortcut manager.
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
assert 'não houve teste' in readme.lower() and ('dispositivo' in readme.lower() or 'aparelho' in readme.lower())
# Explicit personal-word manager.
personal_path = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/PersonalWordStore.java"
personal = files[personal_path]
assert 'KEY = "personal_words_json"' in personal
assert 'preferences.edit().putString(KEY, array.toString()).apply()' in personal
assert "public static boolean add(" in personal and "public static boolean remove(" in personal
assert "Character.isWhitespace(cp) || Character.isSpaceChar(cp)" in personal
assert "equalsIgnoreCase" in personal
assert "trim()" in personal
assert "Mistral" not in personal and "SpellChecker" not in personal and "HttpURLConnection" not in personal
assert "PersonalWordStore.load(prefs)" in ime[ime.index("private ArrayList<String> localCandidates"):ime.index("private String adaptCandidateCase")]
manager = ime[ime.index("private void showPersonalWords()"):ime.index("private void announceMode")]
for phrase in ('if(secureField)return', 'Adicionar palavra', 'Remover palavra', 'AlertDialog.Builder', 'PersonalWordStore.add(prefs,value)', 'PersonalWordStore.remove(prefs,word)', 'PersonalWordStore.load(prefs)', 'não são usadas nas sugestões nem na correcção', 'não é recolhido automaticamente'):
    assert phrase in manager, phrase
assert 'this::showPersonalWords' in ime and 'Palavras pessoais' in ime
assert 'MistralClient' not in manager and 'HttpURLConnection' not in manager and 'new Thread' not in manager
assert 'Palavras pessoais' in readme and 'não recolhe nem envia o texto digitado à Mistral' in readme
assert 'palavras pessoais ainda não' not in readme.lower()
# The contextual instruction mirrors semantics only; no canned emoji or numerical cap.
mistral_path = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java"
mistral = files[mistral_path]
prompt = mistral[mistral.index('static String correctionInstruction'):mistral.index('static String correct(')]
enabled_start = prompt.index('if (allowContextualEmoji)')
enabled = prompt[enabled_start:prompt.index('\n        }\n        return base+', enabled_start)]
disabled = prompt[prompt.index('\n        return base+', prompt.index('\n        }\n        return base+', enabled_start)+1):]
for phrase in ('Quando a opção de emojis contextuais está activada', 'correspondência clara e natural', 'palavra, expressão ou sentimento', 'ao longo de todo o texto', 'junto das ideias ou segmentos relevantes', 'sem excesso ou repetição desnecessária', 'Se um segmento não tiver um emoji adequado', 'Preserva os emojis já existentes', 'sentido original'):
    assert phrase in enabled, phrase
for forbidden in ('😀','🙂','1–3','1 a 3','no máximo três','sorridente','postProcess','replaceEmoji'):
    assert forbidden not in enabled, forbidden
assert 'Quando a opção de emojis contextuais está activada' not in disabled
assert 'Não acrescentes emojis' in disabled
assert 'Podes acrescentar emojis' not in enabled
correction_flow = ime[ime.index('private void correctDictation'):ime.index('public void onMicrophonePermissionGranted')]
assert 'MistralClient.correct(token,model,text,keepEmoji)' in correction_flow
assert 'replaceEmoji' not in correction_flow and 'postProcess' not in correction_flow
assert 'manter a tecla premida por 450 ms abre as alternativas e não insere a letra base' in readme
assert 'não houve teste num dispositivo, emulador ou TalkBack' in readme
assert 'não se pode garantir que o modelo siga a instrução' in readme
print("RoyalKeys accent gesture, contextual-emoji prompt, adaptive Enter, word-delete, and local manager checks passed.")

# Transient notice queue checks: individual FIFO entries with minimum spacing.
queue_path = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/TransientNoticeQueue.java"
queue = files[queue_path]
assert "INITIAL_DELAY_MS = 900L" in queue
