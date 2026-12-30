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
# Numbers/symbols panel itself has a persistent accessible return-to-letters button.
assert 'if(symbols&&!phoneField){LinearLayout returnRow=row();addKey(returnRow,"ABC","Voltar para teclados","Voltar para teclados"' in ime
assert '()->{symbols=false;moreSymbols=false;digitsOnly=false;buildKeyboard();announceMode("Teclado de letras");}' in ime
# Options drawer toggles incrementally, rather than rebuilding the whole keyboard.
assert 'private void toggleOptions()' in ime
assert 'this::toggleOptions' in ime
assert 'announceMode(optionsExpanded?"Opções do teclado abertas":"Opções fechadas")' in ime
assert 'createOptionsRow()' in ime
# Clipboard item tap uses the currently active InputConnection and commits immediately.
clip = ime[ime.index('private void showClipboardItems'):ime.index('private void say(')]
assert 'InputConnection active=getCurrentInputConnection()' in clip
assert 'active.commitText(item,1)' in clip
assert 'Texto do histórico inserido no campo activo' in clip
assert 'Área de transferência aberta' in clip
# Native dictation no longer announces the distracting processing state.
assert 'A processar o ditado' not in ime
assert 'public void onEndOfSpeech(){}' in ime
# Screen announcements/focus for mode/screen transitions, options closure, settings.
assert 'announceMode("Teclado de emojis")' in ime
assert 'announceMode(digitsOnly?"Teclado de números"' in ime
assert 'title.announceForAccessibility("Definições do RoyalKeys abertas")' in setup
assert 'title.announceForAccessibility("Área de transferência aberta")' in ime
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
