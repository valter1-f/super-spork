#!/usr/bin/env python3
from pathlib import Path
import hashlib,re,zipfile,xml.etree.ElementTree as ET,collections
base=Path(__file__).parent
archive=base/'royalkeys-native-project.zip'
with zipfile.ZipFile(archive) as z:
    assert z.testzip() is None
    names=z.namelist(); assert len(names)==36 and len(set(names))==36,(len(names),len(set(names)))
    files={n:z.read(n).decode('utf-8') for n in names if n.endswith(('.java','.xml','.md'))}
root='RoyalKeys/app/src/main/'
# Baseline and required existing workflows
ime=files[root+'java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java']
setup=files[root+'java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
ui=files[root+'java/mz/valterfernandomanuessa/royalkeys/UiLocalization.java']
assert (base/'enter_baseline.txt').read_text()==ime[ime.index('private int enterAction()'):ime.index('private void closeSpellChecker()')]
assert 'PREF_UI_LANGUAGE="ui_language"' in ui
for tag in ('en','es','fr','ar','hi','bn','km','fa','id','uk'): assert f'case "{tag}"' in ui
assert 'String[] langs={"pt","en","es","fr","ar","hi","bn","km","fa","id","uk"}' in setup
assert 'putString(UiLocalization.PREF_UI_LANGUAGE,next)' in setup
# Existing unrelated locales remain independent.
langfunc=setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert all(k not in langfunc for k in ['writing_locale','speech_locale','translation_target_language'])
assert 'onError(int e){String error=speechError(e);stopRecognizer();if(!secureField)say(error);}' in ime
assert 'if(!secureField)say(speechError(SpeechRecognizer.ERROR_CLIENT));' in ime
translation=ime[ime.index('private void beginActiveTextTranslation()'):ime.index('private void refreshOptionsRow')]
assert 'l10n_ime_018' not in translation and 'A traduzir' not in translation and 'Translating the active field text.' not in translation
assert 'notifyUi("' not in ime and 'say("' not in ime and 'announceMode("' not in ime
# Resource catalogs: same complete ID set as canonical English+two legacy PT-only name keys.
baseids={e.get('name') for e in ET.fromstring(files[root+'res/values/strings.xml']).findall('string')}
enids={e.get('name') for e in ET.fromstring(files[root+'res/values-en/strings.xml']).findall('string')}
assert len(baseids)==425 and len(enids)==423 and enids<=baseids
refids=set(re.findall(r'R\.string\.([A-Za-z0-9_]+)',setup+ime))
for tag,folder in [('pt','values'),('en','values-en'),('es','values-es'),('fr','values-fr'),('ar','values-ar'),('hi','values-hi'),('bn','values-bn'),('km','values-km'),('fa','values-fa'),('id','values-b+id'),('uk','values-uk')]:
    path=root+f'res/{folder}/strings.xml'; assert path in files,path
    doc=ET.fromstring(files[path]); rows=doc.findall('string'); ids=[x.get('name') for x in rows]
    assert len(ids)==len(set(ids)),tag
    missing=refids-set(ids); assert not missing,(tag,sorted(missing))
    assert (baseids & refids)<=set(ids),(tag,sorted((baseids & refids)-set(ids)))
# All newer dynamic/transient scoped notices use resources.
for rid in ['ui_status_letter_keyboard','ui_status_number_keyboard','ui_status_symbol_keyboard','ui_status_extra_symbols','ui_status_emoji_panel_open','ui_status_emoji_panel_closed','ui_status_emoji_category','ui_shortcut_no_space','ui_status_case_auto','ui_status_case_lower','ui_status_case_upper']:
    assert f'R.string.{rid}' in ime
    for folder in ['values','values-en','values-es','values-fr','values-ar','values-hi','values-bn','values-km','values-fa','values-b+id','values-uk']:
        assert f'name="{rid}"' in files[root+f'res/{folder}/strings.xml']
print('PASS: exact Enter baseline, 11 UI locale catalogs, active resource coverage, selector independence, error notices announced, no dictation/translation start/success notice.')
print('ZIP SHA-256:',hashlib.sha256(archive.read_bytes()).hexdigest())
