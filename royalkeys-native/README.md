# RoyalKeys — native Android keyboard (work in progress)

RoyalKeys is a Java Android `InputMethodService`; no Lua interpreter, WebView, or bridge is used. It remains isolated in this folder, its own build package, and its own build workflow. Display name and original watermark-free launcher icon are unchanged.

Build: extract `royalkeys-native-project.zip`, then run `gradle assembleDebug` from `RoyalKeys/` with JDK 17 and Android SDK platform 35. Application ID: `mz.valterfernandomanuessa.royalkeys`; min SDK 23; target/compile SDK 35.

## Implemented in this update

- Removed the redundant setup/onboarding description and microphone-permission button. The app retains buttons that open Android's system IME settings and keyboard picker.
- Dictation asks for RECORD_AUDIO only after the user taps the microphone key. Permission denial, absent speech service, no speech, network/service failures, and recognizer busy/error states have user-facing feedback. No microphone permission is requested during launch or keyboard setup.
- Detects text, visible-text, web-text, and numeric password fields. In secure fields the keyboard hides voice, clipboard, speech-language and emoji entry points and stops active recognition.
- Adds a built-in emoji panel with category tabs and up to 30 recently used emojis, stored locally.
- Adds a clipboard panel that reads Android's current clipboard only after the user taps Clipboard. It maintains a local history of up to 10 text items and has a clear-history control in preferences. Android may restrict clipboard reads depending on OS version/focus; no background polling occurs.
- Adds persisted key-height options (44/49/58/68 dp) and letter-case modes (automatic, lowercase, uppercase, shift-controlled). Existing haptic preference and speech locale persistence are retained.
- Adds more descriptive key/control accessibility labels and selection-aware deletion.

## Known limits

This is not full feature parity with the previous keyboard. It has a modest built-in emoji set (not a complete Unicode emoji browser), and Android clipboard privacy rules can limit access. It does not implement suggestions/autocorrection, multilingual layouts, dictated-text AI correction/model management, themes/high contrast, or complete accessibility/device-specific polish. The current case and layout options are basic. No physical-device testing was possible here; CI compilation does not demonstrate installation or usability. Validate TalkBack, IME selection, permission flows, password privacy, dictation providers, and Android-version behavior on devices before release. The workflow produces an unsigned debug APK only; it does not sign or certify a release.

## Icon

The original midnight-navy rounded tile, white keyboard glyph, gold crown accent, turquoise keyline/indicator dots and RoyalKeys app label are retained. See `assets/royalkeys-icon.svg` and Android resources in `app/src/main/res/`.
