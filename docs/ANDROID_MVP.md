# Android MVP integration

## Scope
The Android MVP currently includes:
- A real Android application module.
- GeckoView as the rendering engine, isolated behind `BrowserEngine` and `BrowserSession` interfaces.
- A minimal address/search field with HTTPS-first address handling and Google search fallback.
- Multiple tabs backed by separate browser sessions.
- Basic tab creation, selection, closing, and active-tab URL restoration.
- No first-party analytics or telemetry.
- CI compilation, lint, unit tests, and a short-lived debug APK artifact.

## Tab behavior
Each browser tab owns a separate `BrowserSession`. The tab manager owns ordering and active-tab selection without depending on GeckoView or Android UI classes. The GeckoView adapter attaches only the selected session to the browser view and marks hidden sessions inactive.

The current state-restoration behavior stores each tab's last known URL and the selected tab index in the Activity state. After Activity recreation, the pages are reopened from those URLs. Full session restoration (back/forward history, scroll position, form state, and other session data) is not implemented yet.

## Toolchain
- Android Gradle Plugin: 8.13.2
- Gradle: 8.13
- JDK: 17
- Android compile/target SDK: 36
- Minimum Android SDK: 26
- GeckoView: pinned Nightly integration spike

The GeckoView dependency is intentionally a Nightly pin for API and artifact validation. It is not a release recommendation. Before distributing Aether, validate a current Stable GeckoView artifact and review Mozilla licensing and redistribution requirements.

## Known limitations
This is still an early engineering MVP, not a feature-complete privacy browser. It does not yet include:
- uBlock Origin or any other extension.
- Persistent browsing history or bookmarks.
- Download management.
- Configurable search providers.
- Complete site-permission and download delegates.
- Private browsing mode or user-facing cookie controls.
- Full GeckoSession state persistence or crash recovery.
- Release signing configuration.

Do not describe the app as having ad blocking or comprehensive privacy protections until those features are implemented and tested.
