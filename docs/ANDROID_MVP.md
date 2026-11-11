# Android MVP integration

## Scope
The first implementation milestone is deliberately narrow:
- A real Android application module.
- GeckoView as the rendering engine.
- A minimal address/search field.
- HTTPS-first navigation.
- No first-party analytics or telemetry.
- CI compilation and a short-lived debug APK artifact.

## Toolchain
- Android Gradle Plugin: 8.13.2
- Gradle: 8.13
- JDK: 17
- Android compile/target SDK: 36
- Minimum Android SDK: 26
- GeckoView: pinned Nightly integration spike

The GeckoView dependency is intentionally a Nightly pin for API and artifact validation. It is not a release recommendation. Before distributing Aether, validate a current Stable GeckoView artifact and review Mozilla licensing and redistribution requirements.

## Known limitations
This is an engineering smoke-test shell, not a feature-complete privacy browser. It does not yet include:
- uBlock Origin or any other extension.
- Persistent history, bookmarks, tabs, downloads, or settings.
- Cookie controls, tracker-protection UI, or private browsing mode.
- A complete navigation/download/permission delegate or crash recovery.
- Release signing configuration.

Do not describe the app as having ad blocking or comprehensive privacy protections until those features are implemented and tested.
