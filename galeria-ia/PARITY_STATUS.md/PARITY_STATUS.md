# Galeria com IA — WORK IN PROGRESS

This is an incomplete native Android Java scaffold, not a parity-complete app, verified build, or release candidate. The source Lua document is behavior reference only and must never be compiled, interpreted, or packaged with the app. No API keys belong in source control.

## Individually added files

On `main`, each of these was added in its own commit, with exactly one file added and no existing files modified or deleted:

- `settings.gradle` — initial Android project setup.
- `build.gradle` — Android Gradle plugin declaration.
- `app/build.gradle` — application module setup.
- `app/src/main/AndroidManifest.xml` — permissions, launcher and image-share declarations.
- `app/src/main/res/values/styles.xml` — basic theme colors.
- `app/src/main/java/mz/dr/mario/galeriaia/HistoryRepository.java` — local analysis-history persistence helper; not wired into UI.
- `app/src/main/java/mz/dr/mario/galeriaia/MainActivity.java` — minimal native placeholder Activity; navigation sections show implementation notices and image-selection is explicitly a placeholder.

The existing root test app and documentation were not altered. The repository's existing root workflow may build the separate TEST app on pushes; that is not a Galeria build. No Galeria build or device test has been run.

## Current state and gaps

The scaffold uses Java 17, Android Gradle Plugin 8.7.3, compile SDK 35, minimum SDK 23 and target SDK 35; compatibility is unverified. The Activity displays creator text “Dr. Mário · Waresta, Nampula”, native controls and the system navigation bars. It does not implement image picking/analysis, Mistral, camera, chat, history UI, translations, settings or exports. Manifest permissions and intent filters are declarations only. HistoryRepository supports local text/model/time/source URI/favorite records up to 100, with list/favorite/delete/clear; images are not saved, it is not UI-integrated, and it is unbuilt/untested.

Parity still remains for multi-image intake; camera/person/document modes and framing; preprocessing/OCR and Mistral model fallback, caching, cancellation/retry/errors; chat/session lifecycle and image attachments; image-backed analysis history, search/export; ten languages and RTL; accessibility/TalkBack, voice and preferences; translation, sharing, exports, privacy/security, lifecycle/state restoration; build, tests, icon, and release review. Nothing is claimed as parity-complete.

Keep root/test-app files and workflows untouched; Galeria work belongs only under `galeria-ia/`. Never report a root TEST workflow run as a Galeria build. Continue one file at a time. No Lua source, interpreter/runtime, or Lua dependency is part of this app.
