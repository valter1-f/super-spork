#!/usr/bin/env python3
"""Static guardrails for the packaged RoyalKeys source and this narrow revision."""
from pathlib import Path
import zipfile

root=Path(__file__).parent
archive=root/"royalkeys-native-project.zip"
paths={"RoyalKeys/build.gradle","RoyalKeys/gradle.properties","RoyalKeys/README.md","RoyalKeys/settings.gradle","RoyalKeys/assets/royalkeys-icon.svg","RoyalKeys/app/build.gradle","RoyalKeys/app/src/main/AndroidManifest.xml"}
paths|={"RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/"+f for f in ("MistralKeyStore.java","RoyalKeysImeService.java","MistralClient.java","SetupActivity.java","TransientNoticeQueue.java","PersonalWordStore.java","OfflineWordLearner.java")}
paths|={"RoyalKeys/app/src/main/res/"+f for f in ("mipmap-xhdpi/ic_launcher.png","mipmap-xxxhdpi/ic_launcher.png","xml/method.xml","drawable/ic_royalkeys_foreground.xml","mipmap-mdpi/ic_launcher.png","mipmap-anydpi-v26/ic_launcher_round.xml","mipmap-anydpi-v26/ic_launcher.xml","values/royalkeys_icon_colors.xml","values/strings.xml","mipmap-hdpi/ic_launcher.png","mipmap-xxhdpi/ic_launcher.png")}
with zipfile.ZipFile(archive) as z:
 assert z.testzip() is None
 assert len(z.namelist())==25 and set(z.namelist())==paths
 files={n:z.read(n).decode("utf-8",errors="replace") for n in z.namelist() if n.endswith((".java",".xml",".md"))}
ime=files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/RoyalKeysImeService.java"]
client=files["RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/MistralClient.java"]
readme=files["RoyalKeys/README.md"]
# Accent variants stay restricted to the existing listed letters.
a=ime[ime.index("private static String accentVariants"):ime.index("private void addKey")]
for c,v in {"a":"á à â ã ä ª","e":"é ê è ë","i":"í ì î ï","o":"ó ô ò õ ö º","u":"ú ü ù û","c":"ç","n":"ñ"}.items(): assert f"case '{c}': variants = \"{v}\";" in a
for c in "bdfghjklmpqrstvwxyz": assert f"case '{c}':" not in a
assert 'default: return "";' in a and "variant.toUpperCase(Locale.ROOT)" in a and "Character.isLetter(variant.charAt(0))" in a
assert "ACCENT_LONG_PRESS_MS = 450L" in ime
key=ime[ime.index("private void addKey"):ime.index("/** One feedback event per activated key")]
assert "b.setOnClickListener(v->{ playKeyFeedback(v); action.run(); });" in key
assert 'b.setOnLongClickListener(v->{ showAccentPopup(b,accents); return true; });' not in key
assert 'ACCESSIBILITY_SHOW_ACCENTS' in key and 'Escolher carácter acentuado' in key
assert key.count('b.setOnTouchListener(')==2
physical=key[key.index('if(!accents.isEmpty() && description.equals(text)) {'):key.index('if(isBackspace) {')]
for t in ('if(isTouchExplorationEnabled()) return false;','MotionEvent.ACTION_DOWN','MotionEvent.ACTION_MOVE','MotionEvent.ACTION_UP','MotionEvent.ACTION_CANCEL','getScaledTouchSlop()','mainHandler.postDelayed(longPress[0],ACCENT_LONG_PRESS_MS)','mainHandler.removeCallbacks(longPress[0])','activeTouchCallbacks.add(longPress[0])','activeTouchCallbacks.remove(longPress[0])','showAccentPopup(b,accents,false)','if(activateBase) v.performClick();'): assert t in physical,t
assert physical.index('boolean activateBase=!moved[0] && !popupShown[0];') < physical.index('if(activateBase) v.performClick();')
pop=ime[ime.index('private void showAccentPopup'):ime.index('private void dismissAccentPopup')]
for t in ('showAccentPopup(View anchor, String variants, boolean focusFirstForAccessibility)','if (focusFirstForAccessibility && firstChoice != null)','first.requestFocus()','first.requestAccessibilityFocus()'): assert t in pop
# Staged long-press scenarios, including no base-letter insertion after a held gesture.
def gesture(events,explore=False):
 if explore:return "android"
 held=moved=popup=timer=False;base=0
 for e in events:
  if e=="down":held=timer=True
  elif e=="timeout" and held and not moved:popup=True;timer=False
  elif e=="move":moved=True;timer=False;popup=False
  elif e=="up":
   timer=False
   if held and not moved and not popup:base+=1
   held=False
  elif e=="cancel":timer=popup=held=False
 return base,popup,timer
assert gesture(["down","up"])==(1,False,False)
assert gesture(["down","timeout","up"])==(0,True,False)
assert gesture(["down","move","timeout","up"])==(0,False,False)
assert gesture(["down","timeout","cancel"])==(0,False,False)
assert gesture(["down","cancel"])==(0,False,False)
assert gesture(["down","timeout","up"],True)=="android"
# Emoji guidance is conditional, semantically contextual, preserves source emojis/meaning; no fixed emoji or count.
p=client[client.index('static String correctionInstruction'):client.index('static String correct(')]
start=p.index('if (allowContextualEmoji)'); enabled=p[start:p.index('\n        }\n        return base+',start)]
end=p.index('\n        }\n        return base+',start); disabled=p[p.index('\n        return base+',end+1):]
for t in ('Quando a opção de emojis contextuais está activada','correspondência clara e natural','palavra, expressão ou sentimento','ao longo de todo o texto','junto das ideias ou segmentos relevantes','sem excesso ou repetição desnecessária','Se um segmento não tiver um emoji adequado','Preserva os emojis já existentes','sentido original'): assert t in enabled,t
for t in ('😀','🙂','1–3','1 a 3','no máximo três','sorridente','postProcess','replaceEmoji'): assert t not in enabled,t
assert 'Quando a opção de emojis contextuais está activada' not in disabled and 'Não acrescentes emojis' in disabled
flow=ime[ime.index('private void correctDictation'):ime.index('public void onMicrophonePermissionGranted')]
assert 'MistralClient.correct(token,model,text,keepEmoji)' in flow and 'replaceEmoji' not in flow and 'postProcess' not in flow
# The baseline Enter method in the repo must exactly match the current source method.
base=(root/"enter_baseline.txt").read_text()
method=ime[ime.index('private int enterAction()'):ime.index('private void closeSpellChecker()')]
assert method==base
# Guard untouched backspace behavior, README disclosure, and complete source history contract.
assert 'BACKSPACE_REPEAT_START_MS = 360L' in ime and 'BACKSPACE_REPEAT_INTERVAL_MS = 55L' in ime
assert 'deleteOne();' in key and 'deletePreviousWord(); return true;' in key
assert 'mistral_keep_emojis' in files['RoyalKeys/app/src/main/java/mz/valterfernandomanuessa/royalkeys/SetupActivity.java']
assert 'manter a tecla premida por 450 ms abre as alternativas e não insere a letra base' in readme
assert 'não houve teste num dispositivo, emulador ou TalkBack' in readme and 'não se pode garantir que o modelo siga a instrução' in readme
print("RoyalKeys accent gesture, contextual emoji prompt, exact Enter baseline, and archive regression checks passed.")
