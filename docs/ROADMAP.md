# Aether Browser — Roadmap

This roadmap is provisional. A milestone is complete only when its acceptance criteria are demonstrated on CI and, where relevant, on a physical Android device.

## M0 — Repository and build foundation
- [x] Create private GitHub repository.
- [x] Add engineering, architecture, and privacy documents.
- [x] Initialize Android Gradle project and pin the build toolchain.
- [x] Pin a GeckoView artifact and build against it.
- [x] Run lint, unit tests, and debug APK assembly in GitHub Actions.
- [x] Install and launch the debug APK on a physical ARM64 Android device.

## M1 — GeckoView navigation and tab MVP
- [x] Create a GeckoRuntime and GeckoSessions.
- [x] Display GeckoView in the app.
- [x] Load HTTPS URLs and perform basic address/search input.
- [x] Implement back and forward navigation using GeckoSession history state.
- [x] Implement tab creation, selection, and closing.
- [x] Add a compact tab overview so open pages are organized in one scrollable list instead of a crowded horizontal strip.
- [x] Manually validate basic navigation, YouTube playback, and tab switching on a physical device.
- [ ] Verify runtime/session lifecycle across backgrounding, activity recreation, and process death.
- [x] Implement version-tagged GeckoSession.SessionState save/restore behind the engine contract.
- [x] Encrypt local session snapshots with Android Keystore AES-GCM and bind them to tab IDs.
- [ ] Validate restoration across Activity recreation and system process death on a physical device.
- [ ] Implement stop and reload navigation controls.
- [ ] Handle navigation errors, external intents, new-window requests, and certificate errors with explicit UX.
- [ ] Replace the example-domain startup page with a private, local-first new-tab experience. (The current hardening branch uses about:blank as the interim default.)

## M2 — Core browser architecture
- [x] Extract browser coordination and navigation policy from MainActivity into testable application-layer components.
- [ ] Keep BrowserEngine and BrowserSession contracts small and engine-independent.
- [x] Add a pure Kotlin address-bar resolver with HTTP(S)-only navigation and unsafe-scheme rejection.
- [ ] Add a configurable search-provider abstraction.
- [x] Add address-bar resolver unit tests for domains, ports, IDN, IPv6, encoded paths, and unsafe schemes.
- [x] Add lifecycle, tab-management, and back/forward navigation tests with fake engine/session implementations.
- [ ] Add bookmarks and local history with clear-history controls.
- [ ] Add downloads using Android scoped-storage-compatible APIs.
- [ ] Add site permission prompts backed by GeckoView's documented permission APIs.

## M3 — Privacy and security controls
- [ ] Verify that the app emits no telemetry or analytics traffic.
- [ ] Define and test private-browsing behavior.
- [ ] Implement clear-browsing-data controls.
- [ ] Review mixed content, TLS/certificate handling, permissions, and safe browsing defaults.
- [ ] Document DNS, fingerprinting, IP-address, and network-level limitations.
- [ ] Add dependency inventory, provenance checks, and a repeatable dependency-update process.
- [ ] Evaluate the current GeckoView pin against the latest stable release and Mozilla security advisories; update only after CI and physical-device regression testing.

## M4 — Performance and extension/content-blocking validation
- [ ] Measure startup time, memory use, and tab-switch latency on a physical ARM64 device.
- [x] Add lazy GeckoSession creation so restoring many tabs does not open every native session at startup.
- [x] Add a bounded LRU cache for inactive native sessions; preserve state before suspending old sessions.
- [ ] Measure memory growth and tab-switch latency with multiple background tabs on a physical ARM64 device; tune the cache limit from measurements.
- [ ] Run a uBlock Origin compatibility spike against the selected GeckoView release.
- [ ] Record supported WebExtension APIs, limitations, and reproducible test cases.
- [ ] Validate extension provenance, integrity, update process, permissions, and license.
- [ ] Measure content-blocking impact on startup, memory, and page loading.

## M5 — Release preparation
- [ ] Accessibility and localization review.
- [ ] Dependency and license inventory.
- [ ] Security review and privacy verification.
- [ ] Reproducible release build and secure signing procedure.
- [ ] User-facing privacy documentation.

## Non-goals for MVP
- Multiple browser engines.
- Cloud account or sync.
- AI assistant built into the browser.
- Extension marketplace.
- Custom proxy/VPN or Tor functionality.
- AOKO Aozaki extension framework.

AOKO Aozaki remains a later architectural project. It must not be used to expand the MVP before the browser core, session lifecycle, security behavior, and performance are stable.
