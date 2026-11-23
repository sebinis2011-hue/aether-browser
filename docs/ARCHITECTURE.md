# Aether Browser — Architecture

**Status:** Initial Android architecture implemented; feature work remains in progress  
**Target:** Android  
**Primary engine:** Mozilla GeckoView  
**Primary language:** Kotlin

## 1. Product goal

Aether is an Android browser whose defaults prioritize user privacy, transparent controls, and a maintainable codebase. The current MVP embeds GeckoView and supports basic web navigation and session-backed tabs.

## 2. High-level design

```text
Android application
├── UI (Kotlin Views)
├── Browser application services
│   ├── TabManager
│   ├── address and search handling
│   ├── bookmarks and history (planned)
│   ├── site permissions (planned)
│   └── downloads (planned)
├── Core contracts
│   ├── BrowserEngine
│   └── BrowserSession
└── GeckoView adapter
    ├── GeckoRuntime
    ├── GeckoSession
    └── GeckoView
```

The core contracts and GeckoView adapter now exist in the Android source. History, bookmarks, permissions UI, and downloads remain future work.

## 3. Engine abstraction

The UI and tab model depend on the internal `BrowserEngine` and `BrowserSession` contracts rather than GeckoView classes. The current contract covers view creation, session creation, attachment/detachment, URL loading, back navigation, visibility, and session closure.

GeckoView is the only engine in the MVP. Its implementation lives behind `GeckoViewBrowserEngine`. A second engine is a future research item, not a current implementation requirement. The abstraction should stay small and must not become a premature plugin framework.

## 4. Tabs and sessions

Aether owns tab concepts; GeckoView does not provide the browser's tab UI or tab-order model. Each Aether tab owns a separate `BrowserSession`, implemented by one `GeckoSession` in the current adapter.

The engine adapter attaches the selected session to the single `GeckoView` and releases it when switching tabs. Hidden sessions are marked inactive; closing a tab closes its underlying session. `TabManager` owns ordering and active-tab selection independently of Android Views and GeckoView.

The MVP saves each tab's last known URL and the active tab index for Activity-state restoration. Full `GeckoSession.SessionState` serialization and restoration is a separate task.

## 5. Android UI

The browser chrome currently uses native Android Views to keep the MVP small. It contains an address/search field, back button, horizontal tab strip, close controls, new-tab control, browser surface, and a minimal loading/status label.

## 6. GeckoView integration

Use Mozilla's official Maven repository and a verified GeckoView release artifact. Pin an explicit version; do not use dynamic versions such as `+`. Confirm Java compatibility and Android SDK requirements from the selected release documentation before implementation.

GeckoView runtime lifecycle, session lifecycle, navigation delegates, permission delegates, downloads, and WebExtensions must be handled through documented APIs. Do not assume Firefox Android's internal APIs are public GeckoView APIs.

Official references:
- GeckoView overview: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/
- Quick start: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/geckoview-quick-start.html
- Architecture: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/contributor/geckoview-architecture.html
- WebExtensions: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html

## 7. Extensions and content blocking

WebExtensions are the preferred GeckoView integration path for extension behavior. uBlock Origin is the intended primary content blocker, subject to an early compatibility spike.

The spike must verify:
- whether the selected GeckoView release supports the required WebExtension APIs;
- whether the official uBlock Origin package can be installed and run in the embedding app;
- whether required permissions and background behavior work;
- whether updates and signature/integrity checks can be handled safely;
- memory, startup, and page-load impact on a physical ARM64 device.

Do not ship a modified or repackaged extension until its license and update model have been reviewed. If uBlock Origin cannot be supported through documented and maintainable APIs, stop and evaluate alternatives rather than silently substituting a weaker blocker.

## 8. Data and storage

Keep browsing data local by default. Separate history, bookmarks, settings, and session state. Define explicit clear-data operations. Cookies and site storage remain under Gecko's supported profile/storage mechanisms; do not invent a parallel cookie store.

No account, synchronization service, or cloud backup is part of the MVP.

## 9. Build and quality

CI should use a pinned JDK and Android SDK setup, run unit tests and lint, then assemble a debug APK. Release signing must never use repository-stored plaintext keys.

## 10. MVP exit criteria

- Reproducible Gradle build on CI.
- Debug APK installs on Android ARM64.
- GeckoView loads HTTPS pages and handles basic navigation.
- Multiple tabs can be opened, selected, and closed without losing each open session during the same process lifetime.
- No app-originated telemetry or analytics endpoints.
- Privacy and permission behavior is documented.
- uBlock Origin compatibility has a recorded pass/fail result; it is not assumed.
