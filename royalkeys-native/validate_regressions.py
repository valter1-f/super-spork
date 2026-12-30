#!/usr/bin/env python3
"""Focused regression checks for the RoyalKeys source archive used by CI."""
from pathlib import Path
import zipfile

here = Path(__file__).parent
archive = here / "royalkeys-native-project.zip"
with zipfile.ZipFile(archive) as zf:
    assert zf.testzip() is None, "Corrupt source archive"
    files = {n: zf.read(n).decode("utf-8", errors="replace")
             for n in zf.namelist() if n.endswith((".java", ".xml", ".md"))}
all_text = "\n".join(files.values())
ime = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java"]
setup = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java"]
mistral = files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java"]

# User-requested settings removals: no settings clear-history control and no digits-only mode control.
assert "Limpar o histórico local da área de transferência" not in all_text
assert 'addButton(root,"Limpar histórico da área de transferência"' not in setup
assert "Teclado só de dígitos" not in ime
assert "modeControls" not in ime
# Numbers/symbols: primary symbols expose an accessible secondary-symbols action,
# and secondary symbols / digits provide a return-to-letters route.
assert 'symbolLabel=(digitsOnly||symbols&&moreSymbols)?"ABC":(symbols?"Mais":"?123")' in ime
assert 'symbols?"Mais símbolos":"Números e símbolos"' in ime
assert 'symbols?"Mostrar mais símbolos":"Alternar para números ou símbolos"' in ime
assert 'if(symbols&&!phoneField){LinearLayout returnRow=row();addKey(returnRow,"ABC","Voltar para teclados"' in ime
assert 'moreSymbols?extraSymbols:digits' in ime
assert '()->{symbols=false;moreSymbols=false;digitsOnly=false;buildKeyboard();notifyUi("Teclado de letras");}' in ime
# Options drawer mutates only its own row and top control; no full layout rebuild.
assert 'private void toggleOptions()' in ime and 'this::toggleOptions' in ime
options = ime[ime.index('private void toggleOptions()'):ime.index('private void announceMode')]
assert 'buildKeyboard()' not in options and 'removeView(old)' in options and 'createOptionsRow()' in options
assert 'notifyUi(optionsExpanded?"Opções abertas":"Opções fechadas")' in options
assert 'private void notifyUi(String message)' in ime and 'Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT)' in ime
# Emoji category changes replace only grid contents, rather than rebuilding the panel.
emoji_category = ime[ime.index('String[] labels={"Recentes"'):ime.index('private void refreshEmojiGrid')]
assert 'emojiCategory=c;refreshEmojiGrid();notifyUi("Emojis: "+labels[c])' in emoji_category
assert 'buildKeyboard()' not in emoji_category.split('LinearLayout bottom=')[0]
assert 'notifyUi("Painel de emojis aberto")' in ime
assert 'notifyUi("Painel de emojis fechado")' in ime
assert 'emojiList.removeAllViews()' in ime
# The automatic/lower/upper cycle is visibly and accessibly labelled exactly “Shift”; state
# announcements remain available and taps update labels without rebuilding the layout.
assert 'label.equals("⇧")?"Shift"' in ime
assert 'label.equals("⇧")?"Shift":spokenKey(rendered)' in ime
assert 'next.equals("auto")?"Automático ativado":next.equals("lower")?"Minúsculas activadas":"Maiúsculas activadas"' in ime
# Shift/case toggle updates existing letter labels rather than reinflating layout.
key_handler = ime[ime.index('private void onKey('):ime.index('private boolean shouldAutoCapitalize')]
assert 'refreshLetterLabels()' in key_handler and 'buildKeyboard()' not in key_handler
# Clipboard item tap uses the currently active InputConnection and commits immediately.
clip = ime[ime.index('private void showClipboardItems'):ime.index('private void say(')]
assert 'InputConnection active=getCurrentInputConnection()' in clip
assert 'active.commitText(item,1)' in clip
assert 'Texto do histórico inserido no campo activo' in clip
assert 'notifyUi("Área de transferência aberta")' in ime
# Native SpeechRecognizer lifecycle is silent: no start/end/completion notices, and direct
# host insertion never announces "texto inserido". AI/Mistral processing notice is preserved.
listener = ime[ime.index('recognizer.setRecognitionListener'):ime.index('Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)')]
assert 'onReadyForSpeech(Bundle p){}' in listener and 'onBeginningOfSpeech(){}' in listener and 'onEndOfSpeech(){}' in listener
assert 'say(' not in listener and 'notifyUi(' not in listener and 'Toast' not in listener
assert 'Texto ditado inserido' not in ime and 'texto inserido' not in ime.lower()
offer = ime[ime.index('private void offerDictation'):ime.index('private String textWithoutEmoji')]
assert 'commitDictationToHost(dictated);return;' in offer and 'say(' not in offer
# Native commit path contains no success announcement; Mistral processing/correction remains.
commit_dictation = ime[ime.index('private void commitDictationToHost'):ime.index('private String formatDictation')]
assert 'say(' not in commit_dictation and 'notifyUi(' not in commit_dictation
assert 'say("A corrigir o texto ditado…")' in ime
assert 'title.announceForAccessibility("Definições do RoyalKeys abertas")' in setup
assert 'title.setText("RoyalKeys")' in setup and 'title.setContentDescription("RoyalKeys")' in setup
assert "Definições do RoyalKeys. Percorra os controlos disponíveis." not in setup
assert 'note.setText("Definições do teclado")' not in setup
# Mistral prompt permits context-appropriate emoji additions placed naturally through the sentence.
assert 'acrescentar de 1 a 3 emojis' not in mistral
assert 'ao longo da frase corrigida' in mistral
assert 'não apenas copies os emojis de entrada' in mistral
assert 'Preserva todos os emojis que já existam' in mistral
# The camera cue source was inspected: GuidedCameraController uses STREAM_NOTIFICATION / ACK / 180ms,
# plus a 120ms default-amplitude haptic. RoyalKeys follows that pattern, with configurable intensity.
assert 'new ToneGenerator(AudioManager.STREAM_NOTIFICATION,80)' in ime
assert 'ToneGenerator.TONE_PROP_ACK,180' in ime
assert 'createOneShot(120,VibrationEffect.DEFAULT_AMPLITUDE)' in ime
# Preserve the user's existing settings defaults and core accessibility touch routing.
assert 'addFeedbackToggle(root,"key_vibration","Vibração das teclas",false)' in setup and 'addFeedbackToggle(root,"key_sound","Som das teclas",false)' in setup
assert 'key_vibration_intensity",0' in ime
assert 'b.setOnClickListener' in ime and 'b.setOnTouchListener' in ime
assert 'if(isTouchExplorationEnabled()) return false;' in ime
assert 'ic.commitText(text,1);' in ime
assert 'newSpellCheckerSession' in ime and 'spellcheck_enabled' in ime
assert 'SpeechRecognizer.createSpeechRecognizer(this)' in ime
assert 'mistral_keep_emojis",false' in setup
assert 'static String correctionInstruction(boolean allowContextualEmoji)' in mistral
assert 'RoyalKeys.apk' in (here / 'README.md').read_text()
assert not any(x in all_text for x in ('sk-live-', 'MISTRAL_API_KEY=', 'Bearer sk-')), 'Credential-like secret embedded in project'
workflow = here.parent / '.github/workflows/royalkeys-ci.yml'
if workflow.exists():
    wf = workflow.read_text()
    assert 'name: RoyalKeys' in wf and 'RoyalKeys.apk' in wf
    assert 'royalkeys-native-project.zip' in wf
print('RoyalKeys requested regressions passed (source-only checks; no device testing).')
