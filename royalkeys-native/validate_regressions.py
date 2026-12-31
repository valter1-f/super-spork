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
assert 'action.run();' in key and 'activation_mode' not in key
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
readme = files["RoyalKeys/README.md"]
assert "450 ms" in readme and "á à â ã ä ª" in readme
assert "não houve teste num dispositivo" in readme.lower()
assert "Atalhos de texto" in readme
assert "A validação desta revisão é exclusivamente estática sobre o código-fonte" in readme
assert "No toque físico, a tecla mostra estado premido" in readme
assert "A activação por acessibilidade continua independente" in readme or "A acção padrão de acessibilidade" in readme
assert "estão implementados também atalhos de texto" not in readme
assert "toque único usa apenas um callback físico em `ACTION_UP`" not in readme
assert "não houve teste físico com dispositivo ou TalkBack" in readme.lower() or "não houve teste num dispositivo" in readme.lower() or "não houve teste em dispositivo" in readme.lower()

# ExtractedText selection offsets are relative to extracted.text. Composition
# region coordinates are absolute: startOffset + relative selection position.
suggestion = ime[ime.index('private void showSuggestions(String[] suggestions,String word)'):ime.index('private void openSetup()')]
for source_contract in (
    'extracted.startOffset<0', 'extracted.selectionStart<0', 'extracted.selectionEnd<0',
    'extracted.selectionStart!=extracted.selectionEnd',
    'extracted.selectionEnd>extracted.text.length()',
    'int localEnd=extracted.selectionEnd;',
    'extracted.text.subSequence(localEnd-word.length(),localEnd).toString().equals(word)',
    '(long)extracted.startOffset+localEnd', 'absoluteStart<extracted.startOffset',
    'ic.setComposingRegion(start,finish)', 'ic.finishComposingText();return;',
    'ic.getTextAfterCursor(1,0)', 'after==null||after.length()>0',
    'selected!=null&&selected.length()>0',
):
    assert source_contract in suggestion, source_contract
assert 'extracted.selectionEnd-offset' not in suggestion
assert 'int finish=extracted.selectionEnd' not in suggestion
# Independent numeric examples, including zero/nonzero offsets and invalid ranges.
def composing_range(start_offset, selection_start, selection_end, text, word):
    if start_offset < 0 or selection_start < 0 or selection_end < 0:
        return None
    if selection_start != selection_end or selection_end > len(text) or not word:
        return None
    local_end = selection_end
    if local_end < len(word) or text[local_end-len(word):local_end] != word:
        return None
    finish = start_offset + local_end
    start = finish - len(word)
    if finish > 2**31-1 or start < start_offset:
        return None
    return (start, finish)
assert composing_range(100,20,20,'x'*15+'hello','hello') == (115,120)
assert composing_range(0,5,5,'hello','hello') == (0,5)
assert composing_range(-1,5,5,'hello','hello') is None
assert composing_range(100,4,4,'hell','hello') is None
assert composing_range(100,20,20,'x'*15+'hello','hello') == (115,120) # exact text-end boundary
assert composing_range(100,19,20,'x'*15+'hello','hello') is None # non-collapsed selection
assert composing_range(100,20,21,'x'*15+'hello','hello') is None # selection beyond text
assert composing_range(100,2,2,'hi','hello') is None # too short
assert composing_range(100,5,5,'world','hello') is None # stale/wrong word
print('ExtractedText relative/absolute coordinate regression cases passed.')

# ExtractedText offsets are relative; composing regions use absolute positions.
suggestion = ime[ime.index('private void showSuggestions(String[] suggestions,String word)'):ime.index('private void openSetup()')]
for contract in ('extracted.startOffset<0','extracted.selectionStart<0','extracted.selectionEnd<0','extracted.selectionStart!=extracted.selectionEnd','extracted.selectionEnd>extracted.text.length()','int localEnd=extracted.selectionEnd;','extracted.text.subSequence(localEnd-word.length(),localEnd).toString().equals(word)','(long)extracted.startOffset+localEnd','absoluteStart<extracted.startOffset','ic.setComposingRegion(start,finish)','ic.finishComposingText();return;','ic.getTextAfterCursor(1,0)','selected!=null&&selected.length()>0'):
    assert contract in suggestion, contract
assert 'extracted.selectionEnd-offset' not in suggestion and 'int finish=extracted.selectionEnd' not in suggestion
# Independent arithmetic cases, including offset=100, selectionEnd=20 -> [115,120).
def region(offset, selstart, selend, text, word):
    if offset<0 or selstart<0 or selend<0 or selstart!=selend or selend>len(text) or not word: return None
    if selend<len(word) or text[selend-len(word):selend]!=word: return None
    end=offset+selend; start=end-len(word)
    if end>2**31-1 or start<offset: return None
    return start,end
assert region(100,20,20,'x'*15+'hello','hello')==(115,120)
assert region(0,5,5,'hello','hello')==(0,5)
assert region(-1,5,5,'hello','hello') is None
assert region(100,4,4,'hell','hello') is None
assert region(100,19,20,'x'*15+'hello','hello') is None
assert region(100,20,21,'x'*15+'hello','hello') is None
assert region(100,2,2,'hi','hello') is None
assert region(100,5,5,'world','hello') is None
print('ExtractedText relative/absolute coordinate regression cases passed.')

# Mapping and fallback regression checks for the requested adaptive Enter slice.
enter_code = ime[ime.index("private int enterAction()"):ime.index("private void closeSpellChecker()")]
assert "EditorInfo.IME_MASK_ACTION" in enter_code
assert "EditorInfo.IME_FLAG_NO_ENTER_ACTION" in enter_code
for constant in ("GO", "SEARCH", "SEND", "NEXT", "DONE", "PREVIOUS"):
    assert f"case EditorInfo.IME_ACTION_{constant}:" in enter_code
    assert f'return "{constant.title()}";' in enter_code
assert "ic.performEditorAction(action)" in enter_code
assert 'commitLearningBoundary("\\n")' in enter_code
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
assert "Enter adaptável" in readme and "não houve build local" in readme.lower()
for deferred in ("expansão automática de atalhos", "corrector próprio"):
    assert deferred in readme.lower()
assert "tradução explícita de texto seleccionado" in readme.lower()
# Physical backspace has a bounded held-touch repeat; accessibility retains a one-click step and custom word action.
assert "BACKSPACE_REPEAT_START_MS = 360L" in ime
assert "BACKSPACE_REPEAT_INTERVAL_MS = 55L" in ime
assert "ACCESSIBILITY_DELETE_PREVIOUS_WORD" in key and "Apagar palavra anterior" in key
assert 'final boolean isBackspace = "⌫".equals(text)' in key
assert "if(isBackspace && !secureField){deleteOne();" in key
assert "if(isTouchExplorationEnabled()) return false;" in key
assert "activation_mode" not in key
assert "mainHandler.postDelayed(repeatDelete[0],BACKSPACE_REPEAT_START_MS)" in key
assert "mainHandler.postDelayed(this,BACKSPACE_REPEAT_INTERVAL_MS)" in key
assert "mainHandler.removeCallbacks(repeatDelete[0])" in key
assert "MotionEvent.ACTION_CANCEL" in key
assert 'action.run();' in key and 'activation_mode' not in key
assert "private void cancelActiveTouchCallbacks()" in ime
assert "onFinishInputView(boolean finishingInput)" in ime
assert "onFinishInput(){cancelActiveTouchCallbacks()" in ime and "onDestroy(){cancelActiveTouchCallbacks()" in ime
assert "v.setPressed(true)" in key and "v.setPressed(false)" in key
# Immediate physical press feedback must not commit a key before a clean release,
# nor duplicate haptic/tone on ACTION_UP. Accessibility remains on Button's normal click.
assert 'b.setOnClickListener(v->{ playKeyFeedback(v); action.run(); });' in key
press = key[key.index('if(eventAction==MotionEvent.ACTION_DOWN)'):key.index('if(eventAction==MotionEvent.ACTION_UP)')]
release = key[key.index('if(eventAction==MotionEvent.ACTION_UP)'):key.index('if(eventAction==MotionEvent.ACTION_CANCEL)')]
assert 'v.setPressed(true);' in press and 'playKeyFeedback(v);' in press
assert 'action.run()' not in press and 'commit(' not in press and 'onKey(' not in press
assert 'playKeyFeedback(v)' not in release, 'Physical release must not duplicate press feedback'
assert 'action.run();' in release, 'Text insertion/action still occurs on a clean release'
assert 'if(isTouchExplorationEnabled()) return false;' in key
assert 'b.setContentDescription(accessibleLabel)' in key and 'b.setFocusable(true)' in key
assert 'String accessibleLabel=text.equals("⌫")?"Apagar"' in key
assert 'ACCESSIBILITY_DELETE_PREVIOUS_WORD' in key and 'deletePreviousWord(); return true;' in key
assert 'b.setOnLongClickListener(v->{if(isTouchExplorationEnabled()){deleteOne();return true;}return false;});' in key
assert 'if(!accents.isEmpty() && description.equals(text)) b.setOnLongClickListener' in key
assert 'showAccentPopup(b,accents);return true;' in key
assert 'Accessibility long-click stays bounded' in key
assert 'only a physical touch gesture has an explicitly paired repeat cancellation path' in key or 'physical repeat requires paired down/up events' in key
assert 'repeatDelete[0]' in key and 'b.isPressed()' in key, 'Physical repeat must remain bounded to pressed/released touch callbacks'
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
assert "360 ms" in readme and "55 ms" in readme and "não houve build local" in readme.lower()
assert "repetição" in readme.lower() and "ACTION_DOWN" in readme
assert "BACKSPACE_REPEAT_INTERVAL_MS" in ime and "BACKSPACE_REPEAT_START_MS" in ime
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
assert 'não houve teste' in readme.lower() and ('dispositivo' in readme.lower() or 'aparelho' in readme.lower())
# Explicit personal-word manager: local JSON persistence and isolated UI only.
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
print("RoyalKeys accents, adaptive Enter, word-delete, local shortcut-manager, and isolated personal-word-manager checks passed.")

# Transient notices are individual FIFO entries, delayed before the first display,
# and spaced apart; they are never merged, replaced, or deduplicated.
queue_path = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/TransientNoticeQueue.java"
queue = files[queue_path]
assert "INITIAL_DELAY_MS = 900L" in queue
assert "MIN_NOTICE_GAP_MS = 4200L" in queue
assert "Queue<String> PENDING = new ArrayDeque<>()" in queue
assert "PENDING.add(message)" in queue and "PENDING.poll()" in queue
assert "Toast.LENGTH_LONG" in queue and "Toast.makeText(context, message, Toast.LENGTH_LONG).show()" in queue
assert "message.equals(pending)" not in queue and "pending = message" not in queue
assert "lastShownAt + MIN_NOTICE_GAP_MS - now" in queue
assert "SystemClock.elapsedRealtime()" in queue
assert "root.announceForAccessibility" not in ime
assert ime.count("announceForAccessibility(") == 1, "Only dictated correction text may use explicit accessibility announcement"
assert "TransientNoticeQueue.post(this,message)" in ime
assert "TransientNoticeQueue.post(this,s)" in ime
assert "private void notifyUi(String message){TransientNoticeQueue.post(this,message);}" in ime
assert "private void say(String s){TransientNoticeQueue.post(this,s);}" in ime
assert "Toast.makeText" not in ime and "Toast.makeText" not in files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
setup = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
assert "private void toast(String s){TransientNoticeQueue.post(this,s);}" in setup
assert "TransientNoticeQueue.post(this,\"Definições do RoyalKeys abertas\")" in setup
assert "liveService.announceCaseMode" not in setup
assert 'learningInfo' not in setup
assert 'Desactivada por predefinição. Se activada, aprende apenas palavras' not in setup
assert 'Escolher intensidade da vibração em cada tecla' not in setup
assert 'operationStatus' not in setup
assert 'A consultar modelos Mistral' not in setup
assert 'activation_mode' not in setup and 'chooseActivation' not in setup
assert 'Verifica a chave e a ligação' in setup
assert 'vibrator.hasAmplitudeControl()' in ime
assert 'int[] amplitudes={64,144,255}' in ime
assert 'long[] durations={22L,38L,58L}' in ime
assert 'vibrator.vibrate(VibrationEffect.createOneShot(45,amplitudes[level]))' in ime
assert 'level' in ime and 'DEFAULT_AMPLITUDE));' in ime
assert 'ACTION_DOWN' in key and 'playKeyFeedback(v)' in key
assert 'A consultar modelos Mistral' not in setup
client = files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java']
emoji_instruction = client[client.index('static String correctionInstruction'):client.index('static String correct(')]
assert 'não apenas no fim' in emoji_instruction
assert 'Distribui-os naturalmente junto das ideias que representam' not in emoji_instruction
assert '1 a 3 no total' not in emoji_instruction
assert "dictationProgressView.setText(\"A corrigir o texto ditado…\")" in ime
assert 'say("A corrigir o texto ditado…")' not in ime
speech = ime[ime.index("public void startSpeechAfterPermission()"):ime.index("private String speechError(")]
assert "onBeginningOfSpeech(){}" in speech and "onEndOfSpeech(){}" in speech
assert "onResults(Bundle b)" in speech and "offerDictation(a.get(0))" in speech
assert "Toast" not in speech and "TransientNoticeQueue" not in speech
assert "commitDictationToHost" in ime
assert "900 ms" in readme and "4,2 segundos" in readme and "não consegue medir o fim da fala" in readme

# Deterministic notice policy: retain each message, preserve FIFO order, add first delay and spacing.
class NoticePolicy:
    def __init__(self): self.queue=[]; self.output=[]; self.last=None
    def post(self, now, message): self.queue.append(message)
    def flush(self, now):
        if not self.queue:return
        due=900 if self.last is None else self.last+4200
        if now<due:return
        msg=self.queue.pop(0);self.output.append((now,msg));self.last=now
policy=NoticePolicy();policy.post(0,"A");policy.post(50,"B");policy.post(80,"C")
policy.flush(899);assert policy.output==[]
policy.flush(900);assert policy.output==[(900,"A")]
policy.flush(5099);assert len(policy.output)==1
policy.flush(5100);assert policy.output==[(900,"A"),(5100,"B")]
policy.flush(9299);assert len(policy.output)==2
policy.flush(9300);assert policy.output==[(900,"A"),(5100,"B"),(9300,"C")]
assert [m for _,m in policy.output]==["A","B","C"]
assert all(b[0]-a[0]>=4200 for a,b in zip(policy.output,policy.output[1:]))
print("RoyalKeys per-action FIFO notice delay/spacing and dictation-progress checks passed.")

# Suggestion labels contain only the candidate phrase; selection in any text field
# replaces the exact validated prefix with candidate + one space in a single commit.
suggestion_ui=ime[ime.index('private void showSuggestions(String[] suggestions,String word)'):ime.index('private void openSetup()')]
assert 'addKey(suggestionRow,replacement,replacement,""' in suggestion_ui
assert '"Sugestão: "' not in suggestion_ui
assert 'TYPE_TEXT_FLAG_MULTI_LINE' not in suggestion_ui
assert 'currentEditor' not in suggestion_ui
assert 'ic.commitText(replacement+" ",1)' in suggestion_ui
assert 'nova linha automática' not in suggestion_ui
assert 'ic.performEditorAction' not in suggestion_ui and 'ic.deleteSurroundingText' not in suggestion_ui
assert 'ic.setComposingRegion(start,finish)' in suggestion_ui
print("RoyalKeys candidate-only label and guarded space completion checks passed.")

# Enter behavior intentionally remains unchanged; no patch changes this existing path.
enter_base = Path(__file__).with_name("enter_baseline.txt")
if enter_base.exists():
    assert enter_base.read_text() == ime[ime.index("private int enterAction()"):ime.index("private void closeSpellChecker()")]


# Selected-text translation: explicit, ordinary-text-only, review-before-insert, stale-selection safe.
client_path = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java"
client = files[client_path]
assert 'static String translate(String token,String model,String selectedText,String targetLanguage)' in client
assert 'request("chat/completions",token,"POST",payload)' in client
assert 'new JSONObject().put("role","user").put("content",selectedText)' in client
assert 'JSONArray messages=new JSONArray().put(sys).put(usr)' in client
assert 'selectedText==null||selectedText.isEmpty()' in client and 'result.trim().isEmpty()' in client
assert 'HttpURLConnection' in client and 'Authorization' in client and 'https://api.mistral.ai/v1/' in client
assert 'Log.' not in client and 'System.out' not in client
assert 'DEFAULT_TRANSLATION_TARGET_LANGUAGE = "Portuguese (Portugal)"' in ime
assert 'prefs.getString("translation_target_language",DEFAULT_TRANSLATION_TARGET_LANGUAGE)' in ime
assert 'MistralClient.translate(token,model,captured.text,targetLanguage)' in ime
assert 'activeTranslationTarget' in ime and 'Rever tradução para '+''+'"+activeTranslationTarget' in ime
assert 'Idioma de destino da tradução' in setup
assert '"Portuguese (Brazil)"' in setup and '"English"' in setup and '"Spanish"' in setup and '"French"' in setup
assert 'putString("translation_target_language",vals[w])' in setup
assert 'captureSelectedText()!=null' in ime and 'this::beginSelectedTextTranslation' in ime
assert 'private boolean isOrdinaryTextEditor()' in ime
ordinary = ime[ime.index('private boolean isOrdinaryTextEditor()'):ime.index('private SelectedTextSnapshot captureSelectedText()')]
assert 'secureField||isSecure(editor)' in ordinary
assert 'TYPE_CLASS_TEXT' in ordinary and 'TYPE_TEXT_VARIATION_NORMAL' in ordinary and 'TYPE_TEXT_FLAG_AUTO_COMPLETE' in ordinary
assert 'getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0)' in ime
for guard in ('extracted.startOffset<0','extracted.selectionStart<0','extracted.selectionEnd<0','extracted.selectionStart>=extracted.selectionEnd','extracted.selectionEnd>extracted.text.length()','original.contentEquals(selected)','extracted.startOffset+extracted.selectionStart','extracted.startOffset+extracted.selectionEnd'):
    assert guard in ime, guard
assert 'showTranslationReview(translated,false)' in ime
assert 'Inserir tradução' in ime and 'Cancelar' in ime
insert = ime[ime.index('private void insertSelectedTranslation'):ime.index('private void refreshOptionsRow')]
for guard in ('captureSelectedText()','translationOriginal.equals(current.text)','current.start!=translationSelectionStart','current.end!=translationSelectionEnd','ic.setSelection(translationSelectionStart,translationSelectionEnd)','ic.commitText(translated,1)'):
    assert guard in insert, guard
assert 'A selecção mudou. A tradução não foi inserida' in insert
assert 'Log.' not in ime and 'System.out' not in ime
assert 'translationOriginal="";translationSelectionStart=translationSelectionEnd=-1' in ime
assert 'Não houve teste físico' in readme
assert 'Português (Brasil)' in readme and 'Idioma de destino da tradução' in readme and 'não há tradução automática' in readme.lower()
print("RoyalKeys selected-text translation: endpoint/JSON, ordinary-field gating, explicit review, stale-selection guards, and no-log checks passed.")

# Predictive candidates and explicit Space autocorrection: source-level safety contracts.
assert 'addKey(bottom,"Espaço","Espaço","",this::commitSpaceBoundary,2.5f)' in ime
assert 'private void commitSpaceBoundary(){' in ime and 'commitLearningBoundary(" ");' in ime[ime.index('private void commitSpaceBoundary()'):ime.index('private void requestAutoCorrectionForLastWord()')]
assert 'requestAutoCorrectionForLastWord();' in ime[ime.index('private void commitSpaceBoundary()'):ime.index('private void requestAutoCorrectionForLastWord()')]
assert 'addToggleStatus(root,"Correcção automática ao tocar em Espaço","auto_correct_enabled",true)' in setup
assert 'prefs.getBoolean("auto_correct_enabled",true)' in ime and 'prefs.getBoolean("spellcheck_enabled",true)' in ime
assert 'TYPE_CLASS_TEXT' in ime and 'TYPE_TEXT_VARIATION_EMAIL_ADDRESS' in ime and 'TYPE_TEXT_VARIATION_URI' in ime
assert 'suggestionsAllowedInCurrentField()' in ime and 'secureField' in ime
assert 'getSelectedText(0)' in ime and 'after.length()>0' in ime
assert 'getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0)' in ime
assert 'pendingAutoCorrection=new PendingAutoCorrection' in ime
assert 'suggestionHandler.postDelayed(()->{if(pendingAutoCorrection==queued)pendingAutoCorrection=null;},1200)' in ime
assert 'if(pending!=null&&pending.sequence==resultSequence)' in ime
assert 'applyAutoCorrectionIfUnchanged(pending,results)' in ime
assert 'pending.generation!=inputGeneration' in ime and 'pending.connection!=getCurrentInputConnection()' in ime
assert 'pending.extractedText.contentEquals(now.text)' in ime
assert 'now.startOffset!=pending.startOffset' in ime and 'now.selectionStart!=pending.selectionStart' in ime
assert 'now.text.charAt(end-1)!=' '' in ime and 'now.text.subSequence(start,end-1).toString().equals(pending.word)' in ime
assert 'ic.setComposingRegion((int)absoluteStart,(int)absoluteEnd)' in ime
assert 'ic.commitText(candidate+" ",1)' in ime
assert 'deleteSurroundingText' not in ime[ime.index('private void applyAutoCorrectionIfUnchanged'):ime.index('private boolean endsWordBoundary')]
assert 'SpellCheckerSession' in ime and 'getSuggestions(new TextInfo(word,0,sequence),3)' in ime
assert 'Mistral' not in ime[ime.index('private void requestAutoCorrectionForLastWord'):ime.index('private boolean endsWordBoundary')]
assert 'private boolean isActiveWordStillAtCursor(String word)' in ime
assert 'if(!isActiveWordStillAtCursor(requestedWord))' in ime
assert 'showSuggestions(mergeLocalCandidates(out,requestedWord),requestedWord)' in ime
assert 'if(ic==null||!suggestionsAllowedInCurrentField()||!isConservativeAutoWord(replacement))return' in ime
assert 'ic.setComposingRegion(start,finish)' in ime and 'ic.commitText(replacement+" ",1)' in ime
assert 'deleteSurroundingText' not in ime[ime.index('private void showSuggestions(String[] suggestions,String word)'):ime.index('private void openSetup()')]
assert 'if(pendingAutoCorrection==queued)pendingAutoCorrection=null' in ime
assert 'private void closeSpellChecker(){pendingAutoCorrection=null;' in ime
assert 'NO_PERSONALIZED_LEARNING' in ime or '0x01000000' in ime
assert 'Correcção automática ao tocar em Espaço' in readme
print("RoyalKeys predictive row and conservative Space autocorrection source checks passed.")

# Behavioral model for candidate completion and deferred replacement: only exact same token/editor
# state may mutate; a chosen candidate appends one space in either field layout.
def complete_token(text, cursor, token, candidate, selected=False):
    if selected or cursor != len(text) or cursor < len(token) or text[cursor-len(token):cursor] != token:
        return text
    return text[:cursor-len(token)] + candidate + text[cursor:]
def choose_candidate(text, cursor, token, candidate, selected=False):
    if selected or cursor < len(token) or text[cursor-len(token):cursor] != token:
        return text
    return text[:cursor-len(token)] + candidate + " " + text[cursor:]
assert choose_candidate("Isto e bon", 10, "bon", "bom") == "Isto e bom "
assert choose_candidate("Isto e bo", 9, "bo", "bom") == "Isto e bom "
assert choose_candidate("Isto e bon", 10, "bon", "bom", selected=True) == "Isto e bon"
assert choose_candidate("Isto e bon,", 10, "bon", "bom") == "Isto e bom ,"

def deferred_space(text, cursor, word, candidate, *, same_connection=True, same_generation=True, enabled=True, ordinary=True, age_ms=100):
    if not (same_connection and same_generation and enabled and ordinary and age_ms <= 1200 and word.isalpha()): return text
    if cursor != len(text) or cursor < len(word)+1 or text[cursor-1] != " ": return text
    start=cursor-1-len(word)
    if text[start:cursor-1] != word or (start>0 and not text[start-1].isspace()): return text
    return text[:start] + candidate + " " + text[cursor:]
assert deferred_space("Isto e bon ", 11, "bon", "bom") == "Isto e bom "
for changed in ({"same_connection":False},{"same_generation":False},{"enabled":False},{"ordinary":False},{"age_ms":1201}):
    assert deferred_space("Isto e bon ",11,"bon","bom",**changed)=="Isto e bon "
assert deferred_space("Isto e bon,",11,"bon","bom")=="Isto e bon,"
assert deferred_space("http://bon ",11,"bon","bom")=="http://bon "
assert deferred_space("abc123bon ",10,"abc123bon","abccorrect")=="abc123bon "
assert 'if((info.getSuggestionsAttributes()&SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY)!=0)continue' in ime
assert '!isConservativeAutoWord(proposed)' in ime
assert 'isPersonalWord(word)' in ime
print("RoyalKeys predictive completion and deferred-space behavioral cases passed.")
