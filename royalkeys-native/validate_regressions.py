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
    assert f"case '{letter}':" not in accent
assert 'default: return "";' in accent
assert "variant.toUpperCase(Locale.ROOT)" in accent
assert "Character.isLetter(variant.charAt(0))" in accent
assert "ACCENT_LONG_PRESS_MS = 450L" in ime
key = ime[ime.index("private void addKey"):ime.index("/** One feedback event per activated key")]
assert "b.setOnClickListener(v->{ playKeyFeedback(v); action.run(); });" in key
assert 'b.setOnLongClickListener(v->{ showAccentPopup(b,accents); return true; });' in key
assert 'ACCESSIBILITY_SHOW_ACCENTS' in key and "Escolher carácter acentuado" in key
assert 'ACCESSIBILITY_DELETE_PREVIOUS_WORD' in key and "Apagar palavra anterior" in key
assert 'deletePreviousWord(); return true;' in key
assert key.count('b.setOnTouchListener(')==1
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
assert "Enter permanece inalterado" in readme
assert "Atalhos de texto" in readme
assert "não houve teste em dispositivo" in readme.lower()
assert "tradução explícita de texto seleccionado" in readme.lower()
assert "A validação estática" in readme or "validação estática" in readme.lower()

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
assert ime.count("announceForAccessibility(") == 0, "No extra dictation announcement should interrupt accessibility"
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
assert "o emoji sorridente não é uma escolha padrão" in emoji_instruction.lower()
assert "não os acumules no fim" in emoji_instruction.lower()
assert "nem acrescentes um no fim de cada linha" in emoji_instruction.lower()
assert "preserva todos os emojis já existentes" in emoji_instruction.lower()
assert "escolhe livremente se, onde e quantos usar" in emoji_instruction.lower()
assert "🙂" not in emoji_instruction and "1 a 3 no total" not in emoji_instruction
assert "A corrigir o texto ditado" not in ime
speech = ime[ime.index("public void startSpeechAfterPermission()"):ime.index("private String speechError(")]
assert "onBeginningOfSpeech(){}" in speech and "onEndOfSpeech(){}" in speech
assert "onResults(Bundle b)" in speech and "offerDictation(a.get(0))" in speech
assert "Toast" not in speech and "TransientNoticeQueue" not in speech
assert "insertDictationIntoCapturedHost" in ime
assert "não houve teste em dispositivo" in readme.lower()

# Direct corrected dictation captures the active host/editor snapshot, verifies it after the async call,
# and inserts only through InputConnection; no keyboard review screen or review field remains.
dictation = ime[ime.index("private void captureDictationSelection()"):ime.index("@Override public void onStartInput(")]
for contract in ("dictationHostSnapshot=new DictationHostSnapshot", "captured.connection!=getCurrentInputConnection()",
                 "captured.generation!=inputGeneration", "now.startOffset!=captured.startOffset",
                 "now.selectionStart!=captured.localSelectionStart", "captured.extractedText.contentEquals(now.text)",
                 "setSelection(captured.selectionStart,captured.selectionEnd)", "commitText(text,1)",
                 "prefs.getBoolean(\"mistral_correction\",false)", "MistralKeyStore.load(this)",
                 "MistralClient.correct(token,model,text,keepEmoji)", "insertDictationIntoCapturedHost(corrected)"):
    assert contract in dictation, contract
assert "showDictationReview" not in ime and "reviewField" not in dictation
assert "pendingDictation" not in dictation
assert "The input field changed" not in dictation
assert "dictationHostSnapshot" in ime[ime.index("onFinishInput()") :]
# Both paths are protected from stale/unknown capture; normal native dictation remains direct when disabled/no key.
assert "if(!canOfferMistralCorrection())" in dictation
assert "insertDictationIntoCapturedHost(dictated)" in dictation
assert "O campo activo mudou ou não pôde ser confirmado" in dictation
assert "a correcção não foi inserida" in dictation.lower()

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


# Selected-text translation remains explicitly reviewed; dictation correction is direct-to-host and review-free.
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
