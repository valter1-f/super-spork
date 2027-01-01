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
exact_emoji_instruction = "Utilize emojis Unicode adequados ao contexto de cada resposta. Escolha emojis que representem corretamente as emoções, ações, objetos e situações mencionadas. Distribua-os naturalmente, sem exageros e sem repetições. Não substitua palavras importantes por emojis. Mantenha a compatibilidade com leitores de ecrã."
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
assert 'title.setText("Atalhos")' in shortcuts and 'title.setContentDescription("Atalhos")' in shortcuts
assert 'addPanelButton(panel,"Guardar","Guardar"' in shortcuts
assert "Crie uma abreviatura" not in shortcuts and "expansão automática ao escrever" not in shortcuts
personal = ime[ime.index("private void showPersonalWords"):ime.index("private void showAddPersonalWordDialog")]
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
assert 'Coloque cada emoji junto da frase ou ideia específica' in client
print("RoyalKeys packaged ZIP regression checks passed: 25 entries, exact Enter baseline, emoji guidance, guarded direct translation, concise panels/clipboard labels, accent activation, and guarded Space-triggered SpellChecker autocorrection with literal-space fallback.")
