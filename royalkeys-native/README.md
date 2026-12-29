# RoyalKeys — native Android keyboard (work in progress)

This is a Java Android application and `InputMethodService`; it contains no Lua interpreter, Lua source, WebView, or Lua-to-Java bridge. It follows the root Gradle/Android Gradle Plugin 8.7.3 pattern used by the native Ai Gallery project, but is isolated under its own folder and its own GitHub Actions workflow.

- Display name: **RoyalKeys**.
- Build settings: namespace/application ID `mz.valterfernandomanuessa.royalkeys`, min SDK 23, compile SDK 35, target SDK 35, Java 17.
- Android 12 compatibility: targets API 35 (thus meets Android 12's API 31 target baseline); input-method service is explicitly exported and protected by `BIND_INPUT_METHOD`, the launcher Activity is explicitly exported, and the Android runtime permission is requested for microphone.
- Build: extract `royalkeys-native-project.zip`, then from `RoyalKeys/` run `gradle assembleDebug` using JDK 17 and Android SDK platform 35.

## Current native prototype / parity statement

The Java prototype has actual input-connection operations for letters, basic symbol/digit page, space, punctuation, backspace, editor action/newline, one-shot shift, a speech-recognition action (Android `SpeechRecognizer`), and initial enable/select/microphone onboarding. The dictated-language selector cycles among ten locale tags and settings are persisted; haptic feedback has a preference.

This is **not feature parity** with the supplied Lua build. The Lua source has substantially more: multilingual layout/locale behavior and accessible label logic; large emoji browser and recent emojis; clipboard history; configurable row/letter layout, key sizes and case modes; speech status/error UX and retry/permission handling; optional Mistral-based dictated-text correction/model management; more complete settings/theme/high contrast and accessibility polish; secure-field detection; and fuller IME callbacks. These are not yet implemented in the native prototype. Recognition-service availability, all key actions, TalkBack behavior, IME activation/selection and device/API-level behavior still need tests on real Android devices.

The workflow only compiles and uploads a debug APK; it does not sign a release, install or certify the keyboard. Do not use a successful CI build as proof that the IME is usable.

## Launcher icon

The original, no-watermark design is a midnight-navy rounded tile with a high-contrast white keyboard glyph, a gold crown accent and turquoise keyline/indicator dots. Android app label is RoyalKeys. Source SVG: `assets/royalkeys-icon.svg`; native scalable Android vector foreground: `app/src/main/res/drawable/ic_royalkeys_foreground.xml`; adaptive/round adaptive icon XML: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`; background color: `app/src/main/res/values/royalkeys_icon_colors.xml`; legacy launcher PNG density assets: `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`. Manifest names these launcher icons. The app label and icon are separate: label stays exactly RoyalKeys.
