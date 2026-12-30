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
# The mic is the last fixed cell in the weighted 10-column top row regardless of drawer visibility.
keyboard = ime[ime.index('private void buildKeyboard()'):ime.index('private String spokenKey')]
assert 'View spacer=new View(this); top.addView(spacer,new LinearLayout.LayoutParams(0,dp(44),8f));' in keyboard
assert 'addKey(top,"🎙"' in keyboard and 'if(optionsExpanded&&!secureField)' in keyboard
# No click + touch double-dispatch for physical input; action is called only once per ACTION_UP.
key = ime[ime.index('private void addKey'):ime.index('private void playKeyFeedback')]
assert 'b.setOnClickListener' in key and 'b.setOnTouchListener' in key
assert key.count('action.run();') == 3, 'Accessibility click plus single/double ACTION_UP routes expected'
assert 'else{playKeyFeedback(v);action.run();}' in key, 'Single physical tap must activate exactly once on ACTION_UP'
assert 'if(key.equals(pendingTapKey)' in key, 'Double-tap mode must activate only on its second deliberate UP'
assert 'if(isTouchExplorationEnabled()) return false;' in key
assert 'if(event.getActionMasked()==MotionEvent.ACTION_UP)' in key
# Exact TalkBack labels and digits-only control label.
assert 'text.equals("⌫")?"Apagar":(text.equals("↵")?"Enter":description)' in key
assert 'String modeLabel=digitsOnly?"Teclado de letras":"Teclado só de dígitos.";' in keyboard
assert '"Abrir teclado só de dígitos"' not in ime
# Orthography uses Android's SpellCheckerSession and is controlled by a persisted preference.
assert 'newSpellCheckerSession' in ime and 'spellcheck_enabled' in ime
assert 'if(!prefs.getBoolean("spellcheck_enabled",true))closeSpellChecker();' in ime
# Dictation remains a native provider feature; Mistral remains explicit and emoji preference defaults off.
assert 'SpeechRecognizer.createSpeechRecognizer(this)' in ime
assert 'mistral_keep_emojis",false' in all_text
assert 'MistralClient.correct(token,model,text,keepEmoji)' in ime
mistral = files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java']
assert 'static String correctionInstruction(boolean allowContextualEmoji)' in mistral
assert 'if (allowContextualEmoji)' in mistral
assert 'de 1 a 3 emojis' in mistral
assert 'Preserva todos os emojis que já existam' in mistral
assert 'Não acrescentes emojis' in mistral
assert 'não os reproduza' in mistral
assert 'Emojis contextuais na correção Mistral' in files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'Manter emojis na correção Mistral' not in files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'if(secureField||!prefs.getBoolean("mistral_correction",false))return false;' in ime
assert 'String dictated=formatDictation(text);if(!canOfferMistralCorrection())' in ime
assert 'commitDictationToHost(dictated);say("Texto ditado inserido.");' in ime
assert 'pendingDictation=dictated;showDictationReview("Rever texto ditado",pendingDictation,false);' in ime
# Once microphone permission exists, dictation stays in the IME; the result callback cannot launch Settings.
assert 'checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)' in ime[ime.index('private void startDictation'):ime.index('private String formatDictation')]
assert 'if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission' in ime
assert 'onResults(Bundle b)' in ime and 'offerDictation(a.get(0))' in ime
result_path = ime[ime.index('public void startSpeechAfterPermission'):ime.index('private String speechError')]
assert 'offerDictation(a.get(0))' in result_path
assert 'startActivity(' not in result_path and 'Settings.ACTION_' not in result_path
assert 'showDictationReview("Rever texto ditado"' in ime
assert 'commitDictationToHost(dictated)' in ime
assert 'captureDictationSelection();' in ime and 'dictationSelectionStart=dictationSelectionEnd=-1;' in ime
setup = files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'liveService.onMicrophonePermissionGranted();finish();' in setup
assert 'liveService.startSpeechAfterPermission()' not in setup
assert 'mainHandler.postDelayed(()->{if(!secureField)startSpeechAfterPermission();},350);' in ime
assert 'commitDictationToHost(reviewField.getText().toString())' in ime
assert 'correctionSelectionStart=dictationSelectionStart;correctionSelectionEnd=dictationSelectionEnd;' in ime
assert 'if(!prefs.getBoolean("mistral_correction",false))' in ime
assert 'keepEmoji?pendingDictation:textWithoutEmoji(pendingDictation)' in ime
assert 'setMessage("A chave não é incluída no projeto; será cifrada neste dispositivo.")' not in all_text
assert 'Apagar itens guardados localmente' not in all_text
case = ime[ime.index('private void onKey'):ime.index('private boolean shouldAutoCapitalize')]
for state in ('Automático ativado','Minúsculas ativadas','Maiúsculas ativadas'):
    assert state in case, f'Missing case state announcement {state}'
assert 'putString("case_mode",next)' in case
assert 'key_vibration_intensity",0' in ime, 'Light haptic default expected'
assert 'key_sound",false' in ime
assert 'case "upper":return "Maiúsculas ativadas"' in files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'mistral_keep_emojis",false' in files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'caseState(vals[w])' in files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'offline depends' not in all_text.lower()
assert 'RoyalKeys.apk' in (Path(__file__).with_name('README.md')).read_text()
assert 'no Lua' not in all_text.lower()
assert not any(x in all_text for x in ('sk-live-', 'MISTRAL_API_KEY=', 'Bearer sk-')), 'Credential-like secret embedded in project'

# All source files in the extracted archive are the authoritative build inputs.
with zipfile.ZipFile(archive) as zf:
    assert zf.testzip() is None, 'Corrupt source archive'
    assert 'RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java' in zf.namelist()
workflow = Path(__file__).with_name('..').resolve() / '.github/workflows/royalkeys-ci.yml'
if workflow.exists():
    wf = workflow.read_text()
    assert "name: RoyalKeys" in wf and 'RoyalKeys.apk' in wf
    assert 'royalkeys-native-project.zip' in wf

# Explicit recognition-provider independence (API key only appears in Mistral correction methods).
assert 'if(!SpeechRecognizer.isRecognitionAvailable(this))' in ime
assert 'if(secureField)return;if(!SpeechRecognizer.isRecognitionAvailable(this))' in ime
assert 'MistralKeyStore.load(this)' in ime[ime.index('private void correctDictation'):ime.index('public void startSpeechAfterPermission')]
assert 'MistralKeyStore.load(this)' not in ime[ime.index('public void startSpeechAfterPermission'):ime.index('private String speechError')]
print('RoyalKeys focus, accessibility, input and privacy regression checks passed.')

manifest = files["RoyalKeys/app/src/main/AndroidManifest.xml"]
strings = files["RoyalKeys/app/src/main/res/values/strings.xml"]
assert 'android:label="@string/app_name"' in manifest
assert 'android:label="RoyalKeys"' in manifest
assert '<string name="app_name">RoyalKeys</string>' in strings
print("RoyalKeys focused regression checks passed.")
