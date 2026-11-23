# Aether Browser — Foundation Engineering Review

**Review date:** 2026-11-22
**Reviewed branch:** `bootstrap/project-foundation` at `f4a48f66b2f4406ef1d489f66dce661cf858ccb2`
**Hardening branch:** `hardening/foundation-baseline`
**Scope:** Android/Kotlin structure, GeckoView integration, lifecycle, privacy/security, dependency maintenance, CI, and roadmap accuracy.

This source-based review uses Mozilla documentation, Mozilla Maven metadata, Exa/TinyFish research, web search, and the current GitHub repository. It is not a penetration test, complete code audit, or device benchmark.

## Executive assessment

Aether has a sound prototype boundary: the tab model and browser UI use internal contracts, while GeckoView-specific code is isolated in an adapter. The user has manually validated basic navigation, YouTube playback, and tab creation/selection/closing on a physical Android device. The recorded CI pipeline runs lint, unit tests, and debug APK assembly.

The project is a functioning early MVP, not yet a hardened browser. The next engineering effort should focus on lifecycle correctness, session persistence, engine maintenance, navigation/security behavior, and measurable performance—not an extension marketplace or a second engine.

## Findings and priorities

### P0 — Establish a current, tested GeckoView security-update policy

The app currently pins `org.mozilla.geckoview:geckoview:152.0.20260713164047`. Mozilla Maven metadata and the official Maven POM confirm that a later release artifact exists: `org.mozilla.geckoview:geckoview:160.0.20261116130455`.

The newer POM is from Mozilla's `mozilla-release` source repository. The app currently uses Android Gradle Plugin 8.13.2, Gradle 8.13, and Kotlin Android plugin 2.3.21. The research did not identify an official GeckoView Kotlin compiler minimum-version matrix; a newer Kotlin standard library declaration alone does not prove compiler incompatibility. This is not a safe one-line dependency bump: inspect the exact POM and transitive graph, verify the intervening GeckoView changelog, and compile/test the candidate before device regression tests.

Mozilla published MFSA 2026-125 for Firefox 160 on November 10 and MFSA 2026-130 for Firefox 160.0.1 on November 17; both advisories include high-impact issues. These advisories are for Firefox, not proof that every listed issue affects GeckoView. Mozilla's GeckoView guidance explains that most, but not all, Firefox vulnerabilities may affect GeckoView and recommends keeping the embedded engine current.

**Action:** create a dedicated dependency-upgrade change, verify the selected stable artifact and transitive dependencies, run lint/tests/build, inspect the dependency graph, then test install, navigation, media, tabs, and memory on a physical ARM64 device. Keep the known-good build available until the candidate passes.

### P1 — Persist real session state, not only URLs

`MainActivity.onSaveInstanceState()` currently stores each tab's last URL and the active tab index. On recreation, it creates new sessions and reloads those URLs. It does not preserve back/forward history, scroll position, zoom, or form state.

Mozilla documents `GeckoSession.onSessionStateChange` as the mechanism for observing serialized state changes and restoring a session with `GeckoSession.SessionState`. State should be captured and persisted with a bounded, privacy-conscious local strategy.

**Action:** extend the internal `BrowserSession` contract with opaque save/restore state operations; implement them in the GeckoView adapter using the exact pinned-version APIs; persist locally with clear-data semantics; restore safely and lazily to avoid starting every saved tab's network load at once; add tests for empty/malformed state, multiple tabs, active-tab selection, and process recreation.

### P1 — Separate browser coordination from MainActivity

`MainActivity` currently owns view construction, tab orchestration, URL resolution, navigation, state saving, and engine attachment. This makes the Activity the de facto application controller and complicates lifecycle testing.

**Action:** extract a small application-layer browser controller or state holder that owns tab operations and navigation commands. Keep Android Views in the Activity, GeckoView in its adapter, and the tab model independent. A ViewModel can retain in-memory screen state across configuration changes, while durable session data still belongs in local persistence. Do not introduce a large framework or dependency-injection stack just for this extraction.

### P1 — Define explicit navigation and site-permission behavior

The current adapter registers title, location, back-state, and page-progress callbacks. It does not yet implement complete browser-facing behavior for load errors, new windows, external intents, downloads, or user-mediated site permissions.

**Action:** add a documented navigation policy and explicit user-facing flows. Do not silently grant permissions. Preserve TLS validation and never work around certificate errors by disabling checks. Treat popup/new-window requests and external schemes as untrusted input.

### P1 — Add lifecycle and engine-contract tests

The current automated unit coverage focuses on five `TabManager` cases. It does not test engine attachment/detachment, session closure, Activity recreation, process-death restoration, or navigation input classification.

**Action:** add fake-engine tests for create/attach/detach/reattach; close active and inactive sessions exactly once; ignore callbacks from closed or unknown sessions; preserve selected-tab state through restoration; and ensure a closed session is never left attached. Test address/search resolution separately from Android UI code.

### P2 — Replace ad-hoc URL classification with a tested navigation resolver

The current resolver treats any whitespace-free value containing a dot as a host and sends other text to a hardcoded Google search endpoint. This is acceptable for a prototype but not a robust address-bar policy.

**Action:** move the logic into a pure Kotlin component with tests for domains, ports, paths, IPv4/IPv6, explicit HTTP/HTTPS schemes, Unicode/IDN hostnames, whitespace/search queries, malformed or dangerous schemes, and empty input. Add a configurable search-provider abstraction only after the resolver is independently testable.

### P2 — Measure performance before adding more tabs/features

The user has confirmed basic tab operations work, but no startup, memory, tab-switch latency, or long-session benchmarks have been collected.

**Action:** record cold startup, first page load, tab-switch latency, memory with 1/3/5 tabs, background-tab behavior, and repeated open/close cycles on the target ARM64 device. Use results—not guesses—to decide whether lazy session creation, tab discard, or memory limits are necessary.

### P2 — Verify privacy claims with evidence

The manifest requests Internet access, disables Android backup, and disallows cleartext traffic at the application level. This is a good starting point, but it does not prove that Aether emits no app-originated telemetry or that all site-permission paths are correctly mediated.

**Action:** inspect the resolved dependency graph and APK, monitor app-originated network traffic in a controlled test, review logs for URL/cookie/token leakage, and test deletion/private-session behavior before making stronger privacy claims.

## Confirmed strengths

- `TabManager` has no GeckoView or Android View dependency.
- `BrowserEngine` and `BrowserSession` provide a useful initial seam for the engine adapter.
- GeckoView is the only rendering engine in the MVP; no premature multi-engine abstraction is required.
- The GeckoView runtime is shared at process scope rather than recreated for every tab.
- The adapter releases the currently attached session before attaching another one.
- Hidden sessions are marked inactive; closing a tab closes its underlying session.
- The manifest disables backup and cleartext traffic.
- Project rules prohibit telemetry by default, unsafe TLS workarounds, and unverified extension compatibility.

## Changes made on the hardening branch

- Replaced the reserved documentation-domain startup page `https://example.com` with `about:blank`. This avoids the confusing example-domain response and avoids an unsolicited initial network request. A richer local new-tab page can be designed later.
- Updated README and roadmap to reflect actual device validation and remaining work.
- Added this review as the prioritized engineering baseline.

No GeckoView version bump, session persistence implementation, extension installation, PR merge, or change to `main` was made as part of this review.

## Research references

- Mozilla GeckoView architecture: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/contributor/geckoview-architecture.html
- Mozilla GeckoView quick start: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/geckoview-quick-start.html
- Mozilla GeckoView WebExtensions: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html
- Mozilla GeckoView breaking-change policy: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/design/breaking-changes.html
- Mozilla Maven repository: https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/
- Mozilla MFSA 2026-125: https://www.mozilla.org/en-US/security/advisories/mfsa2026-125/
- Mozilla MFSA 2026-130: https://www.mozilla.org/en-US/security/advisories/mfsa2026-130/
- Android app architecture: https://developer.android.com/topic/architecture
- Android saved UI state: https://developer.android.com/topic/libraries/architecture/views/saving-states-views
- Android activity lifecycle: https://developer.android.com/guide/components/activities/activity-lifecycle

## Acceptance gate for the next hardening phase

Do not proceed to AOKO Aozaki, an extension marketplace, or a second rendering engine until session state survives Activity recreation and system process death; engine lifecycle tests pass; navigation and permission behavior is explicit; GeckoView is on a reviewed, maintained release; lint, unit tests, and APK build pass; the candidate APK passes physical-device regression checks; and startup, memory, and tab-switch baselines are recorded.

## Second hardening pass — implementation added

The following changes were made on `hardening/foundation-baseline` after the initial source review:

- Added opaque save/restore/flush operations to the internal `BrowserSession` contract.
- Implemented GeckoView `ProgressDelegate.onSessionStateChange`, `SessionState.toString/fromString`, and `flushSessionState()` integration. The snapshot format is tagged with the pinned GeckoView artifact version so a future engine upgrade does not blindly deserialize a snapshot from another engine version.
- Added local tab/session metadata persistence. Session snapshots are encrypted with AES-GCM using a non-exportable key managed by Android Keystore; the tab ID is authenticated as additional data. The serialized state is bounded to one million characters.
- Restore attempts reject malformed, unrecognized, or incompatible snapshots and discard the invalid snapshot instead of treating it as trusted state.
- Flushes session state when the Activity stops and before instance-state saving. The latest delivered snapshot is persisted; this remains best-effort because Android may terminate the process without a shutdown callback.
- Added a pure Kotlin address-bar resolver. It accepts HTTP(S), defaults host-like input to HTTPS, handles IDN and IPv6 literals, preserves raw encoded paths, encodes search queries, rejects non-HTTP schemes, and rejects URLs containing user-info credentials.
- Added unit tests for address parsing, unsafe schemes, IDN, IPv6, ports, encoded paths, and malformed IPv4 input.

### Remaining verification

- GitHub Actions must pass lint, unit tests, and APK assembly on the final commit.
- Install the candidate APK on a physical Android device and test: open multiple tabs, navigate in each, switch tabs, close tabs, background/foreground, rotate the device, and force-stop/relaunch.
- Confirm each restored tab recovers back/forward history and scroll position where GeckoView provides it.
- Confirm an intentionally corrupted or version-mismatched snapshot is discarded safely.
- Inspect the app's private preferences to verify session snapshots are ciphertext and not plaintext. Do not publish real browsing data or screenshots containing private form values.
- Measure cold start and memory before deciding whether to add lazy restoration or a tab-discard policy.

The new implementation is not yet considered device-validated. The previous known-good APK and `bootstrap/project-foundation` branch remain unchanged.
