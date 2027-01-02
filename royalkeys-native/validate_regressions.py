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
    assert len(names) == 25 and len(set(names)) == 25, f"Expected 25 unique files, got {len(names)}"
    expected = {
        "RoyalKeys/README.md", "RoyalKeys/app/build.gradle", "RoyalKeys/app/src/main/AndroidManifest.xml",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralKeyStore.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/PersonalWordStore.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/OfflineWordLearner.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java",
        "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/TransientNoticeQueue.java",
        "RoyalKeys/app/src/main/res/drawable/ic_royalkeys_foreground.xml",
        "RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
        "RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml",
        "RoyalKeys/app/src/main/res/mipmap-hdpi/ic_launcher.png", "RoyalKeys/app/src/main/res/mipmap-mdpi/ic_launcher.png",
        "RoyalKeys/app/src/main/res/mipmap-xhdpi/ic_launcher.png", "RoyalKeys/app/src/main/res/mipmap-xxhdpi/ic_launcher.png",
        "RoyalKeys/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png", "RoyalKeys/app/src/main/res/values/royalkeys_icon_colors.xml",
        "RoyalKeys/app/src/main/res/values/strings.xml", "RoyalKeys/app/src/main/res/xml/method.xml",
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
assert "Traduzir o texto do campo activo com Mistral" in ime
assert "@Override public void onFinishInput(){inputGeneration++;" in ime
assert "private void applyActiveTextTranslation(" in ime
apply = ime[ime.index("private void applyActiveTextTranslation"):ime.index("private void refreshOptionsRow")]
for phrase in ("getCurrentInputConnection()!=capturedConnection", "generation!=inputGeneration", "captureActiveText()", "captured.text.equals(verified.text)", "captured.selectionStart!=verified.selectionStart", "captured.selectionEnd!=verified.selectionEnd", "capturedConnection.setSelection(0,captured.text.length())", "capturedConnection.commitText(translated,1)", "O texto ou cursor mudou; tradução cancelada."):
    assert phrase in apply, phrase
assert "showTranslationReview" not in ime and "reviewField" not in ime and "translationProgressView" not in ime
assert "MistralClient.translate(token,model,captured.text,targetLanguage)" in ime
assert 'prefs.getString("translation_target_language",DEFAULT_TRANSLATION_TARGET_LANGUAGE)' in ime
assert 'addKey(tools,"Traduzir","Traduzir"' in ime

# Concise, exact panel headings and no action-prefix for clipboard item labels.
clip = ime[ime.index("private void showClipboardItems"):ime.index("private void onCreate") ] if "private void onCreate" in ime[ime.index("private void showClipboardItems"): ] else ime[ime.index("private void showClipboardItems"):ime.index("private void say(")]
assert 'title.setText("Área de Transferência")' in clip
assert 'title.setContentDescription("Área de Transferência")' in clip
assert 'empty.setText("Histórico vazio.")' in clip
assert 'b.setText(item);' in clip and 'b.setContentDescription(item);' in clip
for forbidden in ("toque num item", "toca para inserir", "Colar item guardado:", "toque num item para inserir"):
    assert forbidden not in clip, forbidden
assert 'clear.setText("Limpar")' in clip and 'clear.setContentDescription("Limpar")' in clip
shortcuts = ime[ime.index("private void showTextShortcuts"):ime.index("private void showPersonalWords")]
shortcuts += ime[ime.index("private void addShortcutEntryPanel"):ime.index("private android.widget.EditText activeShortcutInput")]
assert 'title.setText("Atalhos")' in shortcuts and 'title.setContentDescription("Atalhos")' in shortcuts
assert 'addKey(actions,"Guardar","Guardar"' in shortcuts
assert "Crie uma abreviatura" not in shortcuts and "expansão automática ao escrever" not in shortcuts
personal = ime[ime.index("private void showPersonalWords"):ime.index("private void confirmRemovePersonalWord")]
assert 'title.setText("Palavras do Utilizador")' in personal and 'title.setContentDescription("Palavras do Utilizador")' in personal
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
assert 'Atalhos abertos.' in ime and 'Palavras do Utilizador aberto.' in ime
assert "exactamente 1 emoji Unicode imediatamente depois de cada palavra" in client
assert "Estou feliz 😊 hoje vou à praia 🏖️ com amigos 👥." in client
assert "Nunca agrupes emojis no fim" in client

# Composer fields are embedded in the IME, use RoyalKeys keys, and avoid launching a second system keyboard.
assert 'private boolean personalWordManagerVisible' in ime and 'shortcutManagerVisible' in ime
assert 'personalWordInput.setShowSoftInputOnFocus(false)' in ime
assert 'personalWordInput.setOnFocusChangeListener' not in ime
assert 'personalWordInput.setContentDescription("Campo para escrever uma palavra pessoal usando o teclado RoyalKeys")' in ime
assert 'shortcutAbbreviationInput.setShowSoftInputOnFocus(false)' in ime
assert 'shortcutExpansionInput.setShowSoftInputOnFocus(false)' in ime
assert 'shortcutAbbreviationInput.setOnFocusChangeListener((v,focused)->{if(focused)shortcutDraftTarget=0;});' in ime
assert 'shortcutExpansionInput.setOnFocusChangeListener((v,focused)->{if(focused)shortcutDraftTarget=1;});' in ime
assert 'private void commitComposerEnter()' in ime
assert 'private void commitComposerSpace()' in ime
assert 'private void commitComposerBoundary(String boundary)' in ime
assert 'Campo para escrever uma palavra pessoal usando o teclado RoyalKeys' in ime
assert 'private void addPersonalWordManagerPanel()' in ime and 'private void addShortcutEntryPanel()' in ime
assert 'private void appendShortcutDraft(String text)' in ime and 'private void saveShortcutDraft()' in ime
assert 'field.getText().replace(lo,hi,text)' in ime and 'insertPersonalWordText(value)' in ime
assert 'addPanelButton(itemRow,"Inserir expansão"' in ime
assert 'A palavra pode ser escrita com as teclas RoyalKeys' in ime or 'Campo para escrever uma palavra pessoal usando o teclado RoyalKeys' in ime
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
print("RoyalKeys packaged ZIP regression checks passed: 25 entries, exact Enter baseline, emoji guidance, guarded direct translation, concise panels/clipboard labels, accent activation, and guarded Space-triggered SpellChecker autocorrection with literal-space fallback.")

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

# Mistral API-key creation opens the official console outside the app.
setup = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
assert 'addButton(root,"Consultar modelos da conta"' in setup
assert setup.index('addButton(root,"Criar chave API"') > setup.index('addButton(root,"Consultar modelos da conta"')
assert 'https://console.mistral.ai/api-keys' in setup
assert 'intent.setPackage("com.android.chrome")' in setup and 'intent.setPackage(null)' in setup
assert 'startActivity(intent);\n            finish();' in setup
assert 'Não foi encontrado um navegador' in setup
assert 'intent.putExtra' not in setup and 'WebView' not in setup
print("Mistral API-key creation browser launch and fallback checks passed.")
