# Aether Browser — Roadmap

This roadmap is provisional. A milestone is complete only when its acceptance criteria are demonstrated.

## M0 — Repository and technical validation
- [x] Create private GitHub repository.
- [x] Add initial engineering and privacy documents.
- [ ] Initialize Android Gradle project and wrapper.
- [ ] Select and pin a GeckoView release after checking current compatibility.
- [ ] Confirm the build can run in GitHub Actions.
- [ ] Validate that the generated APK installs on the target ARM64 phone.

## M1 — GeckoView proof of concept
- [ ] Create GeckoRuntime and GeckoSession with correct lifecycle.
- [ ] Display GeckoView in the app.
- [ ] Load HTTPS URLs.
- [ ] Implement address entry, stop, reload, back, and forward.
- [ ] Handle navigation and errors without exposing sensitive data in logs.

## M2 — Browser essentials
- [ ] Tabs and session lifecycle.
- [ ] Bookmarks.
- [ ] Local history with clear-history control.
- [ ] Downloads with Android scoped-storage-compatible handling.
- [ ] Site permission prompts.

## M3 — Privacy controls
- [ ] Verify no app telemetry or analytics.
- [ ] Private browsing behavior and tests.
- [ ] Clear browsing data.
- [ ] Secure defaults for mixed content, certificates, and permissions.
- [ ] Document DNS, fingerprinting, and network limitations.

## M4 — Extension/content-blocking validation
- [ ] Run uBlock Origin compatibility spike against the pinned GeckoView build.
- [ ] Record supported APIs, limitations, and test cases.
- [ ] Validate extension provenance, signatures/integrity, update process, and license.
- [ ] Measure startup, memory, and page-load impact.

## M5 — Release preparation
- [ ] Accessibility and localization review.
- [ ] Dependency/license inventory.
- [ ] Security review.
- [ ] Reproducible release build and signing procedure.
- [ ] User-facing privacy documentation.

## Non-goals for MVP
- Multiple browser engines.
- Cloud account or sync.
- AI assistant built into the browser.
- Extension marketplace.
- Custom proxy/VPN or Tor functionality.
