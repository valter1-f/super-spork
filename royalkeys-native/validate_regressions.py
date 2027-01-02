#!/usr/bin/env python3
"""Static regression checks against the exact packaged RoyalKeys project ZIP."""
from pathlib import Path
import hashlib
import zipfile

base = Path(__file__).parent
archive = base / "royalkeys-native-project.zip"
with zipfile.ZipFile(archive) as zf:
    assert zf.testzip() is None, "Corrupt source archive"
    names = zf.namelist()
    assert len(names) == 27 and len(set(names)) == 27, f"Expected 27 unique files, got {len(names)}"
    expected = {
        "RoyalKeys/README.md", "RoyalKeys/app/build.gradle", "RoyalKeys/app/src/main/AndroidManifest.xml",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralKeyStore.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/PersonalWordStore.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/OfflineWordLearner.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/TransientNoticeQueue.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/UiLocalization.java",
        "RoyalKeys/app/src/main/res/drawable/ic_royalkeys_foreground.xml",
        "RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
        "RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml",
        "RoyalKeys/app/src/main/res/mipmap-hdpi/ic_launcher.png", "RoyalKeys/app/src/main/res/mipmap-mdpi/ic_launcher.png",
        "RoyalKeys/app/src/main/res/mipmap-xhdpi/ic_launcher.png", "RoyalKeys/app/src/main/res/mipmap-xxhdpi/ic_launcher.png",
        "RoyalKeys/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png", "RoyalKeys/app/src/main/res/values/royalkeys_icon_colors.xml",
        "RoyalKeys/app/src/main/res/values/strings.xml", "RoyalKeys/app/src/main/res/values-en/strings.xml", "RoyalKeys/app/src/main/res/xml/method.xml",
        "RoyalKeys/assets/royalkeys-icon.svg", "RoyalKeys/build.gradle", "RoyalKeys/gradle.properties", "RoyalKeys/settings.gradle",
    }
    assert set(names) == expected, "Unexpected/missing packaged project files"
    files = {n: zf.read(n).decode("utf-8", "replace") for n in names if n.endswith((".java", ".xml", ".md"))}

ime = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java"]
client = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java"]
readme = files["RoyalKeys/README.md"]
base_enter = (base / "enter_baseline.txt").read_text()
current_enter = ime[ime.index("private int enterAction()"):ime.index("private void closeSpellChecker()")]
assert base_enter == current_enter, "Enter baseline changed"

# Exact, preference-gated user-requested correction guidance; the off branch adds nothing.
exact_emoji_instruction = "exactamente 1 emoji Unicode imediatamente depois de cada palavra que exprima uma emoção ou uma acção concreta mencionada"
assert exact_emoji_instruction in client
prompt = client[client.index("static String correctionInstruction"):client.index("static String correct(")]
assert "if (allowContextualEmoji)" in prompt and exact_emoji_instruction in prompt
assert "return base+\" Não acrescentes emojis.\";" in prompt
assert "text=dictated" in ime and "textWithoutEmoji" not in ime
assert "MistralClient.correct(token,model,text,keepEmoji)" in ime

# Translation: translate the complete active ordinary text field, with no selection prerequisite or review UI.
assert "private ActiveTextSnapshot captureActiveText()" in ime
capture = ime[ime.index("private ActiveTextSnapshot captureActiveText"):ime.index("private void beginActiveTextTranslation")]
assert "extracted.selectionStart>=extracted.selectionEnd" not in capture
assert "extracted.selectionStart!=extracted.selectionEnd" not in capture
assert "getSelectedText(" not in capture
assert "extracted.startOffset!=0" in capture and "extracted.partialStartOffset!=-1" in capture
assert 'l10n_ime_001' in ime and 'Translate the active field text with Mistral into ' in files["RoyalKeys/app/src/main/res/values-en/strings.xml"]
assert "@Override public void onFinishInput(){inputGeneration++;" in ime
assert "private void applyActiveTextTranslation(" in ime
apply = ime[ime.index("private void applyActiveTextTranslation"):ime.index("private void refreshOptionsRow")]
for phrase in ("getCurrentInputConnection()!=capturedConnection", "generation!=inputGeneration", "captureActiveText()", "captured.text.equals(verified.text)", "captured.selectionStart!=verified.selectionStart", "captured.selectionEnd!=verified.selectionEnd", "capturedConnection.setSelection(0,captured.text.length())", "capturedConnection.commitText(translated,1)", "ui(R.string.l10n_ime_021)"):
    assert phrase in apply, phrase
assert "showTranslationReview" not in ime and "reviewField" not in ime and "translationProgressView" not in ime
assert "MistralClient.translate(token,model,captured.text,targetLanguage)" in ime
assert 'prefs.getString("translation_target_language",DEFAULT_TRANSLATION_TARGET_LANGUAGE)' in ime
assert 'addKey(tools,ui(R.string.l10n_ime_000),ui(R.string.l10n_ime_000)' in ime

# Concise, exact panel headings and no action-prefix for clipboard item labels.
clip = ime[ime.index("private void showClipboardItems"):ime.index("private void onCreate") ] if "private void onCreate" in ime[ime.index("private void showClipboardItems"): ] else ime[ime.index("private void showClipboardItems"):ime.index("private void say(")]
assert 'title.setText(ui(R.string.ui_clipboard_title))' in clip
assert 'title.setContentDescription(ui(R.string.ui_clipboard_title))' in clip
assert 'empty.setText(ui(R.string.l10n_ime_024))' in clip
assert 'b.setText(item);' in clip and 'b.setContentDescription(item);' in clip
for forbidden in ("toque num item", "toca para inserir", "Colar item guardado:", "toque num item para inserir"):
    assert forbidden not in clip, forbidden
assert 'clear.setText(ui(R.string.l10n_ime_029))' in clip and 'clear.setContentDescription(ui(R.string.l10n_ime_029))' in clip
shortcuts = ime[ime.index("private void showTextShortcuts"):ime.index("private void showPersonalWords")]
shortcuts += ime[ime.index("private void addShortcutEntryPanel"):ime.index("private android.widget.EditText activeShortcutInput")]
assert 'title.setText(ui(R.string.l10n_ime_051))' in shortcuts and 'title.setContentDescription(ui(R.string.l10n_ime_051))' in shortcuts
assert 'addKey(actions,ui(R.string.l10n_ime_052),ui(R.string.l10n_ime_052)' in shortcuts
assert "Crie uma abreviatura" not in shortcuts and "expansão automática ao escrever" not in shortcuts
personal = ime[ime.index("private void showPersonalWords"):ime.index("private void confirmRemovePersonalWord")]
assert 'title.setText(ui(R.string.l10n_ime_067))' in personal and 'title.setContentDescription(ui(R.string.l10n_ime_067))' in personal
assert 'Gerir palavras pessoais guardadas localmente' not in personal
assert 'Adicione manualmente uma palavra de cada vez' not in personal

# Accent key: short click retained, physical touch staging, native long-click fallback, accessible action.
key = ime[ime.index("private void addKey"):ime.index("/** One feedback event per activated key")]
assert 'b.setOnLongClickListener(v->{accentLongPressConsumed[0]=true;showAccentPopup(b,accents,false);return true;});' in key
assert 'b.setLongClickable(true);' in key
assert 'Escolher acento' in key
assert 'showAccentPopup(b, accents, true); return true;' in key
assert 'if(isTouchExplorationEnabled()) return false;' in key
assert 'if(activateBase) v.performClick();' in key
assert 'MotionEvent.ACTION_CANCEL' in key and 'if(popupShown[0]){ dismissAccentPopup(); popupShown[0]=false; }' in key
assert "b.setOnClickListener(v->{ if(accentLongPressConsumed[0])" in key and "playKeyFeedback(v); action.run();" in key

# Space-triggered Android SpellChecker correction remains guarded and falls back to a literal space.
auto = ime[ime.index("private void commitSpaceBoundary"):ime.index("private boolean isConservativeAutoWord")]
assert 'if(!requestAutoCorrectionForLastWord())commitRaw(" ");' in auto
assert 'if(!Character.isWhitespace(previous))return false;' in auto
assert 'pendingAutoCorrection=null;commitSpaceIfSnapshotStillCurrent(queued);' in auto
apply_auto = ime[ime.index("private void applyAutoCorrectionIfUnchanged"):ime.index("private boolean endsWordBoundary")]
assert 'if(candidate==null){commitSpaceIfSnapshotStillCurrent(pending);return;}' in apply_auto
assert 'commitText(candidate+" ",1)' in apply_auto

assert "validação estática" in readme.lower() and "não houve teste" in readme.lower()
assert 'private void savePersonalWordDraft()' in ime and 'personalWordEntryVisible=true' in ime
assert 'Button copy=new Button(this);copy.setText("Guardar texto seleccionado no histórico")' not in ime
assert 'ui(R.string.l10n_ime_035)' in ime and 'ui(R.string.l10n_ime_066)' in ime
assert "exactamente 1 emoji Unicode imediatamente depois de cada palavra" in client
assert "Estou feliz 😊 hoje vou à praia 🏖️ com amigos 👥." in client
assert "Nunca agrupes emojis no fim" in client

# Composer fields are embedded in the IME, use RoyalKeys keys, and avoid launching a second system keyboard.
assert 'private boolean personalWordManagerVisible' in ime and 'shortcutManagerVisible' in ime
assert 'personalWordInput.setShowSoftInputOnFocus(false)' in ime
assert 'personalWordInput.setOnFocusChangeListener' not in ime
assert 'personalWordInput.setContentDescription(ui(R.string.l10n_ime_069))' in ime
assert 'shortcutAbbreviationInput.setShowSoftInputOnFocus(false)' in ime
assert 'shortcutExpansionInput.setShowSoftInputOnFocus(false)' in ime
assert 'shortcutAbbreviationInput.setOnFocusChangeListener((v,focused)->{if(focused)shortcutDraftTarget=0;});' in ime
assert 'shortcutExpansionInput.setOnFocusChangeListener((v,focused)->{if(focused)shortcutDraftTarget=1;});' in ime
assert 'private void commitComposerEnter()' in ime
assert 'private void commitComposerSpace()' in ime
assert 'private void commitComposerBoundary(String boundary)' in ime
assert 'l10n_ime_069' in ime
assert 'private void addPersonalWordManagerPanel()' in ime and 'private void addShortcutEntryPanel()' in ime
assert 'private void appendShortcutDraft(String text)' in ime and 'private void saveShortcutDraft()' in ime
assert 'field.getText().replace(lo,hi,text)' in ime and 'insertPersonalWordText(value)' in ime
assert 'addPanelButton(itemRow,ui(R.string.l10n_ime_040)' in ime
assert 'l10n_ime_069' in ime
assert 'Texto traduzido e substituído.' not in ime
# Normal host backspace and its long-press repeat callback remain exactly at the established implementation.
def digest_part(text, begin, end):
    piece=text[text.index(begin):text.index(end,text.index(begin))].strip()
    return hashlib.sha256(piece.encode()).hexdigest()
assert digest_part(ime,'private void deleteOne(){','private void deleteComposerBackspace(){') == 'd5e1d967363a5b4a71840d54bd019b70bcfa085af4c0a9649f76b6a406bdd329'
assert digest_part(ime,'if(!accents.isEmpty() && description.equals(text)) {','if(isBackspace) {') == 'f05f2969fda3e1aff52f5ce87b11591d2f91864ccdf6c09e60a3b1a3aa59daac'

assert 'private void deleteOne(){' in ime
assert 'deleteComposerBackspace();mainHandler.postDelayed(this,BACKSPACE_REPEAT_INTERVAL_MS);' in ime
def method_body(text, marker):
    start=text.index(marker); brace=text.index('{',start); depth=0; quote=False; esc=False
    for index in range(brace,len(text)):
        char=text[index]
        if quote:
            if esc: esc=False
            elif char=='\\': esc=True
            elif char=='"': quote=False
        else:
            if char=='"': quote=True
            elif char=='{': depth+=1
            elif char=='}':
                depth-=1
                if depth==0:return text[start:index+1]
    raise AssertionError('unclosed method '+marker)
backspace = method_body(ime,'if(isBackspace) {').replace('deleteComposerBackspace();','deleteOne();')
# Check original long-press body, including scheduling, aside from the input-target dispatch.
assert hashlib.sha256(backspace.strip().encode()).hexdigest() == 'b557f8a61923270a7cee4ab8a373ecbb5a814b94f7867fdeb03783bb725c14bc' 
# Accent activation remains a long-press gesture with a native click fallback and does not commit the base character on release.
assert 'b.setOnLongClickListener(v->{accentLongPressConsumed[0]=true;showAccentPopup(b,accents,false);return true;});' in key
assert 'longPress[0]=()->{' in key and 'showAccentPopup(b,accents,false);' in key
assert 'boolean activateBase=!moved[0] && !popupShown[0];' in key
assert 'if(activateBase) v.performClick();' in key
assert 'commitAccentVariant(value);' in ime
assert 'private void commitAccentVariant(String value)' in ime
print("RoyalKeys packaged ZIP regression checks passed: 27 entries, exact Enter baseline, emoji guidance, guarded direct translation, concise panels/clipboard labels, accent activation, and guarded Space-triggered SpellChecker autocorrection with literal-space fallback.")

# Writing-language coverage: persisted selector IDs, Unicode rows, explicit spell locale,
# RTL row direction, and unchanged Enter baseline. Ensure normal alphabetic mode actually
# obtains its rows from writingLetters(), while symbol/digit/phone precedence stays intact.
rows_source = ime[ime.index("String[][] rows="):ime.index(";", ime.index("String[][] rows="))]
assert "phoneField?phoneDigits" in rows_source
assert "digitsOnly?new String[][]" in rows_source
assert "symbols?(moreSymbols?extraSymbols:digits)" in rows_source
assert rows_source.endswith(":writingLetters())"), rows_source
assert "private String[][] writingLetters()" in ime
writing_method = method_body(ime, "private String[][] writingLetters()")
for locale in ("uk-UA", "fr-FR", "id-ID", "ar", "fa-IR", "hi-IN", "bn-BD", "km-KH"):
    assert f'"{locale}".equals(writingLocale)' in writing_method, locale
assert 'if("hi-IN".equals(writingLocale))return new String[][]{{"ौ","ै","ा","ी","ू","ब","ह","ग","द","ज","ड","़"},{"ो","े","्","ि","ु","प","र","क","त","च","ट"},{"⇧","अ","आ","इ","ई","उ","म","न","व","ल","स","⌫"}};' in writing_method
assert 'if("ar".equals(writingLocale))return new String[][]{{"ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج","د"},{"ش","س","ي","ب","ل","ا","ت","ن","م","ك","ط"},{"⇧","ئ","ء","ؤ","ر","لا","ى","ة","و","ز","ظ","⌫"}};' in writing_method
assert 'if("fa-IR".equals(writingLocale))return new String[][]{{"ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج","چ"},{"ش","س","ی","ب","ل","ا","ت","ن","م","ک","گ"},{"ظ","ط","ز","ر","ذ","د","پ","و","⌫"}};' in writing_method
assert 'line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL)' in ime
assert "writingLetters()" not in ime[ime.index("String[][] rows="):ime.index("private String[][] writingLetters()")].split("String[][] rows=")[0]
# Writing-language coverage: persisted selector IDs, Unicode rows, explicit spell locale,
# RTL row direction, and unchanged Enter baseline.
setup = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
for locale in ("id-ID", "ar", "hi-IN", "fa-IR", "bn-BD", "km-KH"):
    assert f'"{locale}"' in setup, locale
assert 'putString("writing_locale",vals[w])' in setup
assert 'Locale.forLanguageTag(writingLocale)' in ime
for phrase in ('"ض"','"ص"','"ौ"','"ৌ"','"ឆ"','"q","w","e"'):
    assert phrase in ime, phrase
assert 'line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL)' in ime
assert 'Hindi, Bengali and Khmer' in readme or 'Hindi/Bengali/Khmer' in readme
print("RoyalKeys writing-locale coverage and locale-specific spell session checks passed.")

# PT/EN selector is fully localized for its bounded scope and separated from all other locale preferences.
ui = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/UiLocalization.java"]
assert 'PREF_UI_LANGUAGE = "ui_language"' in ui
assert 'return "en".equals(v)?"en":"pt";' in ui
assert "setLocale(Locale.forLanguageTag(getLanguage(context)))" in ui
assert '<string name="app_name">RoyalKeys</string>' in files["RoyalKeys/app/src/main/res/values/strings.xml"]
assert "chooseUiLanguage()" in setup and 'putString(UiLocalization.PREF_UI_LANGUAGE,next)' in setup
assert 'ui_language_label' in setup and 'ui_options_accessibility' in ime
assert 'onUiLanguageChanged()' in ime and 'refreshKeyboard();' in setup
assert 'writing_locale' not in setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert 'speech_locale' not in setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert 'translation_target_language' not in setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert 'onUiLanguageChanged(){if(root==null)return;' in ime and 'personalWordDraft.append(personalWordInput.getText())' in ime
assert 'ui(R.string.ui_write_pt)' in setup and 'ui(R.string.ui_write_en)' in setup
assert 'buildEmojiPanel()' in ime and 'private void buildEmojiPanel()' in ime
assert 'writingLetters()' in ime and 'private String[][] writingLetters()' in ime
assert 'PREF_UI_LANGUAGE' in ui and 'ui_language_description' in setup
assert "settings_enable_keyboard" in files["RoyalKeys/app/src/main/res/values/strings.xml"]
assert "settings_enable_keyboard" in files["RoyalKeys/app/src/main/res/values-en/strings.xml"]
assert 'ui_clipboard_title' in ime and 'l10n_ime_035' in ime and 'l10n_ime_066' in ime
assert 'onUiLanguageChanged(){' in ime
assert 'ui_language_portuguese' in files["RoyalKeys/app/src/main/res/values/strings.xml"]
assert 'ui_language_english' in files["RoyalKeys/app/src/main/res/values-en/strings.xml"]
assert "Idioma da interface" not in ime and "Interface language" not in ime
assert 'private void chooseUiLanguage()' in setup
assert 'ui(R.string.ui_language_label)' in setup and setup.count('chooseUiLanguage()') == 2
assert 'putString(UiLocalization.PREF_UI_LANGUAGE,next)' in setup
assert 'onUiLanguageChanged(){if(root==null)return;' in ime
assert 'clipboardPanelVisible' in ime and 'showClipboardItems(loadClipboardHistory())' in ime
assert 'personalWordDraft.append(personalWordInput.getText())' in ime
assert 'shortcutExpansionDraft.append(shortcutExpansionInput.getText())' in ime
# Emoji category panel is on the lower emoji action; excluded from options-above-keyboard scope.
emoji_panel=ime[ime.index('private void buildEmojiPanel()'):ime.index('private void refreshEmojiGrid()')]
assert 'addKey(bottom,"☺","Emojis"' in ime
assert 'String[] labels={"Recentes","Rostos","Pessoas","Animais e natureza","Comida","Viagens","Actividades","Símbolos e bandeiras"}' in emoji_panel
assert 'writingLetters()' in ime and 'selected_ui_locale' not in ime
assert 'writing_locale' not in setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert 'speech_locale' not in setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert 'translation_target_language' not in setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert 'RoyalKeys/app/build.gradle' in names

# Mistral API-key creation opens the official console outside the app.
setup = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
assert 'addButton(root,getString(R.string.settings_query_models)' in setup
assert setup.index('addButton(root,getString(R.string.settings_create_key)') > setup.index('addButton(root,getString(R.string.settings_query_models)')
assert 'https://console.mistral.ai/api-keys' in setup
assert 'intent.setPackage("com.android.chrome")' in setup and 'intent.setPackage(null)' in setup
assert 'startActivity(intent);\n            finish();' in setup
assert 'getString(R.string.settings_no_browser)' in setup
assert 'intent.putExtra' not in setup and 'WebView' not in setup
print("Mistral API-key creation browser launch and fallback checks passed.")

# Ensure both string resources include the existing base settings catalog too.
assert "settings_enable_keyboard" in files["RoyalKeys/app/src/main/res/values/strings.xml"]
assert "settings_enable_keyboard" in files["RoyalKeys/app/src/main/res/values-en/strings.xml"]
print("PT/EN interface localization selector and scoped text resources verified in packaged ZIP.")
# Final audit: Mistral/dictation notices and speech error fixed messages must use localized resources.
for legacy in (
    'O campo activo mudou ou não pôde ser confirmado; o ditado não foi inserido.',
    'Não há texto para corrigir.',
    'Escolhe primeiro um modelo Mistral nas definições.',
    'Não foi possível ler a chave cifrada.',
    'Guarda a tua chave API Mistral nas definições.',
    'O campo activo mudou; a correcção não foi inserida.',
    'Falha na correção Mistral. Verifica a chave, o modelo, a ligação ou os limites da conta.',
    'Falha na gravação de áudio', 'O reconhecimento de voz foi interrompido',
    'É necessária a permissão do microfone', 'Verifica a ligação à Internet e tenta novamente',
    'Não foi reconhecida fala; tenta novamente', 'O reconhecimento de voz está ocupado',
    'Erro no serviço de voz', 'Não foi detetada fala', 'Falha no reconhecimento de voz'):
    assert legacy not in ime, f'Unlocalized legacy message: {legacy}'
for rid in range(85, 102):
    assert f'R.string.l10n_ime_{rid:03d}' in ime
    assert f'<string name="l10n_ime_{rid:03d}"' in files['RoyalKeys/app/src/main/res/values/strings.xml']
    assert f'<string name="l10n_ime_{rid:03d}"' in files['RoyalKeys/app/src/main/res/values-en/strings.xml']
print('Final PT/EN audit passed: dictation/Mistral and speech-error fixed messages resolve through both locale resources.')

# Preserve existing error notices; suppress translation start and success notices.
translation = ime[ime.index("private void beginActiveTextTranslation()"):ime.index("private void refreshOptionsRow")]
assert "l10n_ime_018" not in translation
for rid in [14,15,16,17,19,20,21,22,23]: assert f'l10n_ime_{rid:03d}' in translation
assert translation.count("say(") == 12
assert 'name="l10n_ime_018"' not in files['RoyalKeys/app/src/main/res/values/strings.xml']
assert 'name="l10n_ime_018"' not in files['RoyalKeys/app/src/main/res/values-en/strings.xml']
dictation=ime[ime.index("private void offerDictation("):ime.index("private String speechError(")]
assert "l10n_ime_085" in dictation and "l10n_ime_092" in dictation
assert "public void onReadyForSpeech(Bundle p){}" in dictation and "public void onBeginningOfSpeech(){}" in dictation
assert "settings_mic_denied" in files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
print("Error notices retained, translation start and success notices absent; no speech-start callbacks.")

# Real speech recognizer errors must be announced to the user, not discarded.
recognition = ime[ime.index("public void startSpeechAfterPermission()"):ime.index("private String speechError(")]
assert "public void onError(int e){String error=speechError(e);stopRecognizer();if(!secureField)say(error);}" in recognition
assert "if(!secureField)say(speechError(SpeechRecognizer.ERROR_CLIENT));" in recognition
assert "speechError(e)" in recognition and "say(ui(R.string.ui_speech_unavailable))" in recognition
print("Speech recognizer error callbacks announce the mapped localized error; start/success notices remain absent.")

# Report actual recognizer errors; keep start/success announcements absent.
recognition = ime[ime.index("public void startSpeechAfterPermission()"):ime.index("private String speechError(")]
assert "public void onError(int e){String error=speechError(e);stopRecognizer();if(!secureField)say(error);}" in recognition
assert "if(!secureField)say(speechError(SpeechRecognizer.ERROR_CLIENT));" in recognition
assert "say(ui(R.string.ui_speech_unavailable))" in recognition
translation = ime[ime.index("private void beginActiveTextTranslation()"):ime.index("private void refreshOptionsRow")]
assert "l10n_ime_018" not in translation
print("Speech errors are announced; dictation-start and translation-start/success notices remain absent.")
