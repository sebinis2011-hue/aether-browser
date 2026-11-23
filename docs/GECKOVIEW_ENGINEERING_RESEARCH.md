# GeckoView Engineering Research for Aether Browser

**Research completed:** 2026-11-23  
**Scope:** GeckoView lifecycle, state persistence, release channels, Android architecture, permissions, WebExtensions, testing, and ARM64 performance.  
**Evidence priority:** Mozilla official documentation and Javadocs, Android Developers, Mozilla Maven metadata, then implementation examples.

## Executive conclusions

1. Aether's choice of GeckoView and its internal BrowserEngine / BrowserSession boundary is appropriate for the Android MVP.
2. GeckoRuntime must live for the app process, not for an Activity. The current static shared runtime in GeckoViewBrowserEngine follows that lifetime; an explicit Application-owned provider would make ownership clearer later.
3. Each Aether tab should own one GeckoSession. A GeckoView displays one session at a time; releaseSession() before setSession() is the correct switching model.
4. ProgressDelegate.onSessionStateChange, SessionState.toString()/fromString(), restoreState(), and flushSessionState() are the canonical state persistence APIs.
5. flushSessionState() is asynchronous. It requests a fresh state callback but does not guarantee that the callback has completed before Android kills the process. Persist every delivered snapshot and treat lifecycle flush as a best-effort final update.
6. Session state can contain form data. It must not be stored as plaintext. Aether's new Android Keystore AES-GCM storage is a suitable local-first baseline; it still needs physical-device verification.
7. Do not put full Gecko session blobs in Bundle or SavedStateHandle. Keep only small identifiers in saved UI state and keep serialized state in app-private persistent storage.
8. GeckoView does not automatically provide the browser's history database, permission UI, downloads UI, or browser chrome. Aether must implement those features deliberately.
9. GeckoView WebExtensions are not equivalent to desktop Firefox extensions. uBlock Origin compatibility must be tested against the selected Release artifact before designing an extension store.
10. Do not upgrade GeckoView, AGP, Gradle, and Kotlin simultaneously. Update one dependency/toolchain axis at a time, run CI, then perform physical-device regression tests.

## 1. Release channels and dependency strategy

Mozilla publishes separate GeckoView artifacts for Release, Beta, and Nightly channels:

| Artifact | Channel | Engineering policy |
|---|---|---|
| org.mozilla.geckoview:geckoview | Release | Default choice for Aether production builds |
| org.mozilla.geckoview:geckoview-beta | Beta | Evaluation only, with explicit test coverage |
| org.mozilla.geckoview:geckoview-nightly | Nightly | Research and API experiments only |

As of this research snapshot, Mozilla Maven metadata showed Release artifacts through 160.0.20261116130455, while mozilla-central Javadocs described v163 nightly. These are different tracks; a higher major number in nightly is not evidence that it is the correct stable dependency.

Aether currently pins:

org.mozilla.geckoview:geckoview:152.0.20260713164047

The Maven repository contains a later Release candidate:

org.mozilla.geckoview:geckoview:160.0.20261116130455

**Decision:** do not bump it in this hardening pass. First inspect the Release metadata and changelog from v152 through v160, inspect the resolved dependency graph, then build a dedicated upgrade commit. Keep the known-good artifact available for rollback.

### Toolchain compatibility

Current project toolchain:

| Component | Current pin |
|---|---|
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.13 |
| Kotlin Android plugin | 2.3.21 |
| JDK / Java source target | 17 |
| compileSdk / targetSdk | 36 |
| GeckoView | 152.0.20260713164047 |

The research did not find an official GeckoView Kotlin compiler minimum-version matrix. A newer GeckoView POM may declare a newer Kotlin standard library, but that alone does not prove that Aether's Kotlin compiler plugin is incompatible. Verify the exact POM, Gradle metadata, transitive graph, and compile/test result instead of inferring a failure from the stdlib number.

AGP 9.x introduces additional migration considerations, including built-in Kotlin support and a newer Gradle requirement. That migration is independent of updating GeckoView and should not be bundled into the same change.

## 2. Runtime, session, and view ownership

Mozilla defines three distinct objects:

- GeckoRuntime: one running Gecko engine instance in the app process. Normally one per process.
- GeckoSession: one web-content session, corresponding naturally to one browser tab.
- GeckoView: an Android View that paints one attached GeckoSession.

The runtime should not be created in an Activity constructor or recreated on Activity rotation. The current shared runtime in the GeckoView adapter is process-scoped and uses the application context. A later cleanup may move runtime construction to an Application-level provider, but this is not required to fix current session persistence.

A GeckoSession begins closed. open(runtime) creates its underlying Gecko objects. close() frees those objects and does not automatically restore page state if reopened.

### Tab switching

Aether should maintain these invariants:

- At most one GeckoSession is attached to the browser's single GeckoView.
- Release the old session before attaching the new session.
- Mark hidden sessions inactive.
- Mark the selected session active and focused.
- Close a session when its tab is permanently closed.

The current adapter uses releaseSession(), setSession(), setActive(), and setFocused() to implement this model. GeckoView normally manages the visible attached session, but background sessions not attached to a view still need explicit inactive-state management.

## 3. Session-state persistence

The official lifecycle is:

1. Register a GeckoSession.ProgressDelegate.
2. Receive onSessionStateChange(session, sessionState) when navigation, scroll, zoom, or form state changes.
3. Serialize with sessionState.toString().
4. Persist the serialized representation outside the Activity's saved-state Bundle.
5. Recreate and open a GeckoSession.
6. Parse with GeckoSession.SessionState.fromString(serialized).
7. If parsing succeeds, call restoreState(state).

The restored state can include history, scroll position, zoom, and form data.

### Flush semantics

flushSessionState() asks GeckoView to publish its current state through the registered delegate. It is asynchronous. The callback may arrive after the call returns, and process termination can still happen before the callback is delivered and persisted.

Therefore:

- Persist every state callback as it arrives.
- Flush all sessions on onStop() and when they become inactive.
- Do not assume the flush call is a synchronous disk-save barrier.
- Do not claim perfect recovery after abrupt process death.
- Add a test that force-stops/relaunches the app and checks restored history and scroll state.

### Aether's implementation

The hardening branch now:

- exposes opaque state operations through BrowserSession;
- uses the GeckoView ProgressDelegate callback and serialization APIs;
- tags state with the exact GeckoView artifact version;
- encrypts snapshots with AES-GCM and a key managed by Android Keystore;
- authenticates the tab ID as additional authenticated data;
- stores the small tab index and active tab ID as non-sensitive metadata;
- discards snapshots that cannot be decrypted, parsed, or recognized for the current engine version;
- bounds a snapshot to one million characters;
- requests a flush when the Activity stops.

This is a privacy-conscious MVP, not yet a complete data-management feature. A clear-browsing-data UI must later remove snapshots and delete/rotate the Keystore key. A background I/O strategy should be considered if profiling shows that encryption or preference writes cause UI jank.

## 4. Android lifecycle and architecture

Android distinguishes:
- in-memory UI state (e.g. ViewModel), which survives configuration changes but not system process death;
- saved state (e.g. SavedStateHandle), suitable for small identifiers and primitives;
- persistent local storage, suitable for larger state needed after process death.

Aether should eventually evolve toward:

Application
  └── GeckoRuntime provider (one runtime per process)
       └── Browser screen state holder / ViewModel
            └── BrowserController / TabManager
                 └── BrowserSession contract
                      └── GeckoSession adapter
Activity
  └── GeckoView (ephemeral rendering surface)

The Activity should own Android Views and view attachment. It should not become the permanent owner of all browser business logic. The current Activity still coordinates tabs, navigation, and persistence; extracting a small browser controller is a future architecture task. Do not introduce a large dependency-injection framework solely for this extraction.

Do not store large serialized GeckoSession state in onSaveInstanceState or SavedStateHandle; persist the data locally and store only identifiers in saved UI state.

## 5. Navigation, permissions, history, and security

GeckoView delegates are the boundary between web content and browser behavior. Relevant areas include:

- NavigationDelegate: load requests, navigation changes, external schemes, and navigation policy.
- ContentDelegate: page lifecycle, new windows, fullscreen, and crashes.
- PermissionDelegate: Android, content, and media permission requests.
- PromptDelegate: web prompts and authentication UI.
- HistoryDelegate: history events and visited-link state.
- Progress/security callbacks: load progress, errors, and security information.

GeckoView retains some content-permission decisions internally because permissions are tied to security principals. When changing a permission, use the actual ContentPermission object supplied by GeckoView; do not grant permission by passing an arbitrary URL.

GeckoView does not provide a complete browser history database. Aether must implement HistoryDelegate and local storage before claiming to provide persistent browsing history.

The current MVP does not yet have user-facing site-permission flows, download handling, certificate error UX, or comprehensive new-window/external-intent policy. Those are required before a privacy/security release. Never disable TLS validation to make a failing page load.

## 6. WebExtensions and uBlock Origin

GeckoView provides a WebExtension controller and APIs for extensions. Mozilla documents built-in extensions packaged under the APK's assets and installed through installBuiltIn / ensureBuiltIn. Extension installation persists beyond the lifetime of a runtime, so repeated installation should be avoided when possible.

However, GeckoView WebExtensions are not a guarantee of desktop Firefox parity. Browser UI APIs, tabs/windows behavior, permissions, background processing, and extension-specific APIs need explicit validation.

For uBlock Origin, the next research spike must test:

1. The official extension package against the exact Release artifact.
2. Installation and extension API compatibility.
3. Required permissions and background behavior.
4. Filter-list update endpoints and update cadence.
5. Integrity/provenance and license handling.
6. Memory, startup, and page-load impact on the target ARM64 device.

Do not build AOKO Aozaki or an extension marketplace before this compatibility spike and the browser core are stable.

## 7. Version-specific migration hazards

The GeckoView API changelog documents changes across recent releases. Examples identified in this research include:

- v144: flushSessionState() was added.
- v145: Certificate Transparency behavior changed.
- v147–148: Local Network Access APIs were restructured.
- v149: some GeckoResult thread annotations changed.
- v150: runtime child-process warm-up behavior changed; warmUp() can be used to pre-warm.
- v152: WebAuthn related-origin prompt API and extension installation metadata additions.
- v154: several delegate setter thread annotations changed to UI-thread expectations; Cookie Banner API was removed.
- v160+: additional scroll capture and Picture-in-Picture APIs.

These examples are not an exhaustive migration checklist. Before moving from v152 to v160, read the complete changelog for every intervening version and compare the exact Release artifact's API signatures. Do not copy APIs from v163 mozilla-central Javadocs without confirming they exist in the chosen Release artifact.

## 8. Testing strategy

### Unit tests
- Keep TabManager and NavigationResolver independent of GeckoView.
- Test active-tab selection and close semantics.
- Test URL parsing, IDN, IPv6, ports, malformed input, encoded paths, and unsafe schemes.
- Add fake-engine tests for attach/detach, session closure, stale callbacks, and restore failures.

### GeckoView integration tests
- Test real navigation delegates and session state on the exact pinned GeckoView version.
- Verify restore after Activity recreation and system process death.
- Verify corrupted and version-mismatched state is rejected.
- Verify permission requests are not silently granted.
- Verify new-window and external-intent handling.

### Physical-device tests

On an ARM64 device, measure:
- cold startup;
- first page load;
- tab-switch latency;
- memory with 1, 3, and 5 tabs;
- repeated open/close cycles;
- background/foreground behavior;
- process-death restoration.

Do not add tab-discarding or process-isolation changes without measurements.

## 9. Prioritized next work

| Priority | Work | Reason |
|---|---|---|
| P0 | Complete CI and physical-device validation of encrypted session restore | New behavior must be proven, not assumed |
| P1 | Move browser coordination out of MainActivity into a small controller/state holder | Makes lifecycle and engine behavior testable |
| P1 | Add fake-engine lifecycle tests | Current tests cover tab ordering, not session ownership |
| P1 | Implement site-permission UX and safe navigation/error handling | Security boundary for web content |
| P1 | Review GeckoView 152→160 changelog and test a separate Release upgrade | Engine security maintenance |
| P2 | Implement HistoryDelegate and local history | GeckoView does not store browser history for the embedder |
| P2 | Profile startup, memory, and tab-switch latency on physical ARM64 | Avoid premature optimization |
| P2 | Run uBlock Origin compatibility spike | Establish extension feasibility with evidence |
| P3 | Only after stability: AOKO Aozaki architecture and extension management | Avoid building on an unproven core |

## Primary sources

- Mozilla GeckoView architecture: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/contributor/geckoview-architecture.html
- Mozilla GeckoView quick start: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/geckoview-quick-start.html
- Mozilla GeckoView breaking changes: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/design/breaking-changes.html
- Mozilla GeckoView WebExtensions: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html
- Mozilla GeckoView permissions: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/permissions.html
- Mozilla GeckoSession Javadoc: https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoSession.html
- Mozilla GeckoSession.ProgressDelegate Javadoc: https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoSession.ProgressDelegate.html
- Mozilla SessionState Javadoc: https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/GeckoSession.SessionState.html
- Mozilla Maven Release metadata: https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/maven-metadata.xml
- Android saved state: https://developer.android.com/topic/libraries/architecture/saving-states
- Android architecture recommendations: https://developer.android.com/topic/architecture/recommendations
- Android ViewModel: https://developer.android.com/topic/libraries/architecture/viewmodel
