# Aether Browser — Architecture

**Status:** Initial proposal (not yet implemented)  
**Target:** Android  
**Primary engine:** Mozilla GeckoView  
**Primary language:** Kotlin

## 1. Product goal

Aether is an Android browser whose defaults prioritize user privacy, transparent controls, and a maintainable codebase. The first milestone is deliberately narrow: build an Android application that embeds GeckoView and can load a user-entered URL.

## 2. High-level design

```text
Android application
├── UI (Kotlin; Compose may host Android Views)
├── Browser application services
│   ├── tabs and navigation
│   ├── bookmarks and history
│   ├── site permissions
│   └── settings
├── Core contracts
│   ├── BrowserEngine
│   ├── BrowserSession
│   └── BrowserPrivacyPolicy
└── GeckoView adapter
    └── Mozilla GeckoView runtime/session/view
```

The diagram describes intended boundaries, not existing source code.

## 3. Engine abstraction

The application must not expose GeckoView types throughout the UI or storage layers. Define a small internal `BrowserEngine` contract and a session abstraction for operations actually needed by the MVP (open URL, navigate, stop, reload, back/forward, observe loading and title).

GeckoView is the only planned engine for the MVP. A second engine is a future research item, not a current implementation requirement. Engine abstraction must not become a premature plugin framework.

## 4. Android UI

Kotlin is the implementation language. Jetpack Compose is a candidate for browser chrome (address bar, toolbar, tab UI, settings). GeckoView is an Android View, so the integration must use the supported Android View interop mechanism and lifecycle handling. A conventional View-based UI remains acceptable if it materially reduces complexity.

## 5. GeckoView integration

Use Mozilla's official Maven repository and a verified GeckoView release artifact. Pin an explicit version; do not use dynamic versions such as `+`. Confirm Java compatibility and Android SDK requirements from the selected release documentation before implementation.

GeckoView runtime lifecycle, session lifecycle, navigation delegates, permission delegates, downloads, and WebExtensions must be handled through documented APIs. Do not assume Firefox Android's internal APIs are public GeckoView APIs.

Official references:
- GeckoView overview: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/
- Quick start: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/geckoview-quick-start.html
- WebExtensions: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html

## 6. Extensions and content blocking

WebExtensions are the preferred GeckoView integration path for extension behavior. uBlock Origin is the intended primary content blocker, subject to an early compatibility spike.

The spike must verify:
- whether the selected GeckoView release supports the required WebExtension APIs;
- whether the official uBlock Origin package can be installed and run in the embedding app;
- whether required permissions and background behavior work;
- whether updates and signature/integrity checks can be handled safely;
- memory, startup, and page-load impact on a physical ARM64 device.

Do not ship a modified or repackaged extension until its license and update model have been reviewed. If uBlock Origin cannot be supported through documented and maintainable APIs, stop and evaluate alternatives rather than silently substituting a weaker blocker.

## 7. Data and storage

Keep browsing data local by default. Separate history, bookmarks, settings, and session state. Define explicit clear-data operations. Cookies and site storage remain under Gecko's supported profile/storage mechanisms; do not invent a parallel cookie store.

No account, synchronization service, or cloud backup is part of the MVP.

## 8. Build and quality

Use Gradle Wrapper committed to the repository once the Android project is initialized. CI should use a pinned JDK and Android SDK setup, run unit tests and lint, then assemble a debug APK. Release signing must never use repository-stored plaintext keys.

## 9. MVP exit criteria

- Reproducible Gradle build on CI.
- Debug APK installs on Android ARM64.
- GeckoView loads HTTPS pages and handles basic navigation.
- No app-originated telemetry or analytics endpoints.
- Privacy and permission behavior is documented.
- uBlock Origin compatibility has a recorded pass/fail result; it is not assumed.
