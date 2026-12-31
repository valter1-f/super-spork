#!/usr/bin/env python3
"""Source archive regression checks; no device/build claims."""
from pathlib import Path
import zipfile

archive = Path("royalkeys-native/royalkeys-native-project.zip")
with zipfile.ZipFile(archive) as zf:
    files = {name: zf.read(name).decode("utf-8", errors="replace")
             for name in zf.namelist() if name.endswith((".java", ".xml", ".md"))}
all_text = "\n".join(files.values())
for forbidden in (
    "A chave é introduzida por ti neste dispositivo e cifrada com Android Keystore. "
    "O texto ditado só é enviado à Mistral quando pedires correção. Nunca incluas uma "
    "chave no código ou partilhes o APK com uma chave.",
    "Festa também deve ser removida.", "Sugestões do corretor do Android (se disponível)",
    "Está a trabalhar. Teclado RoyalKeys", "Estado do teclado",
):
    assert forbidden not in all_text, f"Forbidden visible text: {forbidden}"
base = "RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/"
ime, setup, learner = (files[base + n] for n in ("RoyalKeysImeService.java", "SetupActivity.java", "OfflineWordLearner.java"))
assert 'root.setContentDescription(' not in ime and 'setAccessibilityPaneTitle(' not in ime
assert 'announceForAccessibility("Teclado RoyalKeys")' not in ime
assert 'b.setContentDescription(rendered);' in ime
assert 'Inserir "+rendered' not in ime
assert 'ic.commitText(text,1);' in ime
assert 'if(endsWordBoundary(text))scheduleSpellCheck();' in ime
assert 'buildKeyboard();' not in ime[ime.index('private void commit(String text)'):ime.index('private boolean endsWordBoundary')]
manifest, strings = files['RoyalKeys/app/src/main/AndroidManifest.xml'], files['RoyalKeys/app/src/main/res/values/strings.xml']
assert 'android:label="@string/app_name"' in manifest and 'android:label="RoyalKeys"' in manifest
assert '<string name="app_name">RoyalKeys</string>' in strings

# Offline learner's data model and privacy-bounded behavior.
assert 'MAX_WORDS = 1000' in learner and 'Math.min(1000000, old + 1)' in learner
assert 'toLowerCase(Locale.ROOT)' in learner and 'Character.isTitleCase(cp)' in learner
assert 'if (!first && Character.isUpperCase(cp)) return false;' in learner
assert 'addToggleStatus(root,"Aprendizagem local offline","offline_learning_enabled",false)' in setup
assert 'confirmClearLearnedWords' in setup and 'OfflineWordLearner.clear' in setup
assert 'learningToken' in ime and 'commitTypedLetter(emitted)' in ime
assert 'Character.isLetter(emitted.codePointAt(0))' in ime
assert all(x in ime for x in ('commitLearningBoundary(" ")','commitLearningBoundary(",")','commitLearningBoundary(".")'))
assert 'commitLearningBoundary("\\n")' in ime
assert 'if(action!=EditorInfo.IME_ACTION_UNSPECIFIED){ic.performEditorAction(action);return;}\n        commitLearningBoundary("\\n");' in ime
assert 'learningContextValid' in ime and 'getSelectedText(0)' in ime
assert 'clearLearningToken();' in ime and 'caret!=learningExpectedCursor' in ime and 'learningExpectedCursor>=0' in ime
assert 'learningAllowedField=attribute!=null&&!secureField&&fieldClass==android.text.InputType.TYPE_CLASS_TEXT&&!emailOrWeb&&!phoneField' in ime
assert 'suggestionsAllowedInCurrentField()' in ime and 'if(!prefs.getBoolean("spellcheck_enabled",true))return' in ime
assert 'OfflineWordLearner.matching(prefs,word,3)' in ime
assert 'setComposingRegion(start,finish)' in ime and 'deleteSurroundingText(word.length()' not in ime
assert 'ic.commitText(replacement,1)' in ime
assert 'https://' not in learner and 'HttpURLConnection' not in learner

# Independent model cases: lowercasing happens before the validator is applied.
def accepted(w):
    if not 4 <= len(w) <= 32:
        return False
    return all(c.isalpha() and (i == 0 or not c.isupper()) for i, c in enumerate(w))
assert accepted('Valter') and accepted('coração') and accepted('ação')
assert not accepted('ValTer') and not accepted('VALTER')
assert not accepted('abc1') and not accepted('abc') and not accepted('a' * 33)
assert 'String key = normalized(word);' in learner
print('RoyalKeys offline-prediction source checks passed.')
