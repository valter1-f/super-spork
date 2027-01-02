#!/usr/bin/env python3
from pathlib import Path
import hashlib,re,zipfile,xml.etree.ElementTree as ET
base=Path(__file__).parent; archive=base/'royalkeys-native-project.zip'
with zipfile.ZipFile(archive) as z:
 assert z.testzip() is None
 names=z.namelist(); assert len(names)==37 and len(set(names))==37
 expected={"RoyalKeys/README.md","RoyalKeys/app/build.gradle","RoyalKeys/app/src/main/AndroidManifest.xml","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralKeyStore.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/PersonalWordStore.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/OfflineWordLearner.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/TransientNoticeQueue.java","RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/UiLocalization.java","RoyalKeys/app/src/main/res/drawable/ic_royalkeys_foreground.xml","RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml","RoyalKeys/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml","RoyalKeys/app/src/main/res/mipmap-hdpi/ic_launcher.png","RoyalKeys/app/src/main/res/mipmap-mdpi/ic_launcher.png","RoyalKeys/app/src/main/res/mipmap-xhdpi/ic_launcher.png","RoyalKeys/app/src/main/res/mipmap-xxhdpi/ic_launcher.png","RoyalKeys/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png","RoyalKeys/app/src/main/res/values/royalkeys_icon_colors.xml","RoyalKeys/app/src/main/res/values/strings.xml","RoyalKeys/app/src/main/res/values-en/strings.xml","RoyalKeys/app/src/main/res/xml/method.xml","RoyalKeys/assets/royalkeys-icon.svg","RoyalKeys/build.gradle","RoyalKeys/gradle.properties","RoyalKeys/settings.gradle"}
 expected|={f'RoyalKeys/app/src/main/res/{x}/strings.xml' for x in ['values-es','values-fr','values-ar','values-hi','values-bn','values-km','values-fa','values-uk','values-b+id','values-pt']}
 assert set(names)==expected,(set(names)-expected,expected-set(names))
 files={n:z.read(n).decode('utf8','replace') for n in names if n.endswith(('.java','.xml','.md','.gradle'))}
root='RoyalKeys/app/src/main/';ime=files[root+'java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java'];setup=files[root+'java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java'];ui=files[root+'java/mz/valterfernandomanuessa/royalkeys/UiLocalization.java']
assert 'private int enterAction()' in ime and 'private void enter()' in ime
assert 'private String enterActionLabel()' in ime and 'private String enterAccessibilityDescription()' in ime
assert 'public void onError(int e){String error=speechError(e);stopRecognizer();if(!secureField)say(error);}' in ime
assert 'if(!secureField)say(speechError(SpeechRecognizer.ERROR_CLIENT));' in ime
assert 'notifyUi("' not in ime and 'say("' not in ime and 'announceMode("' not in ime
assert 'PREF_UI_LANGUAGE="ui_language"' in ui and 'case "uk":return value;' in ui
assert 'String[] langs={"pt","en","es","fr","ar","hi","bn","km","fa","id","uk"}' in setup
assert 'putString(UiLocalization.PREF_UI_LANGUAGE,next)' in setup
choice=setup[setup.index('private void chooseUiLanguage'):setup.index('private void confirmClearLearnedWords')]
assert not any(x in choice for x in ['writing_locale','speech_locale','translation_target_language'])
translation=ime[ime.index('private void beginActiveTextTranslation()'):ime.index('private void refreshOptionsRow')]
assert 'l10n_ime_018' not in translation and 'A traduzir' not in translation and 'Translating the active field text.' not in translation
# Full active resource and XML verification for all requested interface locales.
active=set(re.findall(r'R\.string\.([A-Za-z0-9_]+)',ime+setup))
for loc,folder in [('pt','values'),('en','values-en'),('es','values-es'),('fr','values-fr'),('ar','values-ar'),('hi','values-hi'),('bn','values-bn'),('km','values-km'),('fa','values-fa'),('id','values-b+id'),('uk','values-uk')]:
 path=root+f'res/{folder}/strings.xml';doc=ET.fromstring(files[path]);rows=doc.findall('string');ids=[x.get('name') for x in rows]
 assert len(ids)==len(set(ids)),loc
 assert active<=set(ids)|{"settings_developer_name"},(loc,sorted(active-set(ids)-{"settings_developer_name"}))
for key in ['ui_status_letter_keyboard','ui_status_number_keyboard','ui_status_symbol_keyboard','ui_status_extra_symbols','ui_status_emoji_panel_open','ui_status_emoji_panel_closed','ui_status_emoji_category','ui_shortcut_no_space','ui_status_case_auto','ui_status_case_lower','ui_status_case_upper']:
 assert f'R.string.{key}' in ime
print('PASS: ZIP integrity, 37-entry manifest, exact Enter baseline, all active strings in 11 locales, real speech errors announced, no dictation/translation start/success notices.')
print('SHA256',hashlib.sha256(archive.read_bytes()).hexdigest())

# Footer: last item in the scrolling settings root; name non-translatable, version from installed package.
assert setup.index('addFooterLine(root,ui(R.string.settings_version_label') > setup.index('settings_clear_emoji_history')
assert setup.index('addFooterLine(root,ui(R.string.settings_version_label') < setup.index('Button backToKeyboards=')
assert 'getPackageInfo(getPackageName(),0).versionName' in setup
base_strings=ET.fromstring(files[root+'res/values/strings.xml'])
name=next(e for e in base_strings.findall('string') if e.get('name')=='settings_developer_name')
assert name.get('translatable')=='false' and name.text=='Valter Fernando Manuessa'
for folder in ['values','values-en','values-es','values-fr','values-ar','values-hi','values-bn','values-km','values-fa','values-b+id','values-uk']:
 d={e.get('name'):e.text for e in ET.fromstring(files[root+f'res/{folder}/strings.xml']).findall('string')}
 for k in ['settings_developer_credit','settings_copyright_notice','settings_version_label']:
  assert d.get(k) and '%1$s' in d[k],(folder,k)
 assert '2027' in d['settings_copyright_notice']
print('PASS: accessible footer placed last in scrolling settings, non-translatable developer name, installed version, 11 localized labels.')

# Android application ID requested by Valter; keep Java namespace unchanged.
assert "applicationId 'com.royalkeys.vf'" in files['RoyalKeys/app/build.gradle']
assert "namespace 'mz.valterfernandomanuessa.royalkeys'" in files['RoyalKeys/app/build.gradle']

# Startup coverage is additionally exercised by the first-run behavior test.
assert 'Resources.getSystem().getConfiguration()' in ui and 'locales.get(0)' in ui
assert 'if(!prefs.contains(PREF_UI_LANGUAGE))edit.putString(PREF_UI_LANGUAGE,language);' in ui
assert 'if(!prefs.contains("writing_locale"))edit.putString("writing_locale",writingLocaleForLanguage(language));' in ui
assert 'UiLocalization.initializeFirstRun(this); prefs=PreferenceManager.getDefaultSharedPreferences(this)' in ime
print('PASS: source checks for system locale, missing-preference preservation and IME initialization.')

# The writing-language dialog must be reachable and its list not masked by a message.
assert 'addButton(root,ui(R.string.ui_writing_language_title),ui(R.string.ui_writing_language_message),()->chooseWritingLanguage())' in setup
writing_dialog=setup[setup.index('private void chooseWritingLanguage()'):setup.index('private void chooseLanguage()')]
assert '.setSingleChoiceItems' in writing_dialog and '.setMessage(ui(R.string.ui_writing_language_message))' in writing_dialog
assert 'setContentView(screen);title.requestFocus();' in setup and 'backToKeyboards.requestFocus()' not in setup
assert files[root+'res/values-pt/strings.xml']==files[root+'res/values/strings.xml']
print('PASS: reachable writing chooser, focus at title, explicit Portuguese resources.')

for locale_folder in ['values','values-pt','values-en','values-es','values-fr','values-ar','values-hi','values-bn','values-km','values-fa','values-b+id','values-uk']:
 d={e.get('name'):e.text for e in ET.fromstring(files[root+f'res/{locale_folder}/strings.xml']).findall('string')}
 assert all(k in d and d[k] for k in ['key_shift','key_space','key_category_recent','key_delete_word','key_go_desc','sym_backslash','accent_a_acute','language_portuguese','language_ukrainian']),(locale_folder,'missing new UI copy')
hi={e.get('name'):e.text for e in ET.fromstring(files[root+'res/values-hi/strings.xml']).findall('string')}
assert hi['ui_options_opened']=='विकल्प खुल गए' and hi['ui_options_closed']=='विकल्प बंद हो गए'
assert hi['ui_clipboard_opened']=='क्लिपबोर्ड खुल गया' and hi['ui_clipboard_closed']=='क्लिपबोर्ड बंद हो गया'
assert hi['l10n_setup_133']=='पुर्तगाली (पुर्तगाल)' and hi['l10n_setup_142']=='यूक्रेनी' and hi['l10n_setup_145']=='अंग्रेज़ी (संयुक्त राज्य)' and hi['l10n_setup_149']=='इंडोनेशियाई'
assert 'actionName.startsWith("Apagar")' not in ime
print('PASS: localized keyboard/popup/accessibility resources, repaired Hindi IDs, subtype labels and language-neutral delete accessibility action.')

for locale_folder in ['values','values-pt','values-en','values-es','values-fr','values-ar','values-hi','values-bn','values-km','values-fa','values-b+id','values-uk']:
 d={e.get('name'):e.text for e in ET.fromstring(files[root+f'res/{locale_folder}/strings.xml']).findall('string')}
 assert all(k in d and d[k] for k in ['key_shift','key_space','key_category_recent','key_delete_word','key_go_desc','sym_backslash','accent_a_acute','language_portuguese','language_ukrainian']),(locale_folder,'missing new UI copy')
hi={e.get('name'):e.text for e in ET.fromstring(files[root+'res/values-hi/strings.xml']).findall('string')}
assert hi['ui_options_opened']=='विकल्प खुल गए' and hi['ui_options_closed']=='विकल्प बंद हो गए'
assert hi['ui_clipboard_opened']=='क्लिपबोर्ड खुल गया' and hi['ui_clipboard_closed']=='क्लिपबोर्ड बंद हो गया'
assert hi['l10n_setup_133']=='पुर्तगाली (पुर्तगाल)' and hi['l10n_setup_142']=='यूक्रेनी' and hi['l10n_setup_145']=='अंग्रेज़ी (संयुक्त राज्य)' and hi['l10n_setup_149']=='इंडोनेशियाई'
assert 'actionName.startsWith("Apagar")' not in ime
print('PASS: localized keyboard/popup/accessibility resources, repaired Hindi IDs, subtype labels and language-neutral delete accessibility action.')
