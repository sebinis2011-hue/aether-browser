# Aether Browser

**Aether** is an Android browser project focused on privacy, transparent controls, and a maintainable architecture. The current Android MVP uses **Mozilla GeckoView** behind an internal browser-engine contract.

> **Project status:** Early Android MVP. CI has successfully run lint, unit tests, and a debug APK build. The user has manually validated basic navigation, YouTube playback, and tab creation/switching/closing on a physical Android device. Full session restoration, security UX, and performance characterization remain incomplete.

## Goals

- Android-first browser with a user-controlled interface.
- Combine Zen Browser-inspired comfort and productivity with Firefox-inspired privacy, openness, and user control, while keeping a distinct Aether identity.
- GeckoView as the only engine in the MVP, isolated behind an internal engine contract.
- No app telemetry, analytics, advertising SDKs, or behavioral tracking by default.
- Local-first browsing data and explicit site-permission handling.
- Evaluate official uBlock Origin compatibility early; do not assume it works until tested on the selected GeckoView release.

## Current status

See the [Aether experience charter](docs/AETHER_EXPERIENCE.md), [roadmap](docs/ROADMAP.md), and [foundation review](docs/FOUNDATION_REVIEW.md) for product direction and engineering acceptance criteria.

| Area | Status |
|---|---|
| Repository and Android Gradle project | Implemented |
| CI lint, unit tests, debug APK | Passing on the latest recorded run |
| GeckoView basic navigation | User-validated on a physical Android device |
| Tab creation, selection, closing | User-validated on a physical Android device |
| Encrypted GeckoSession state save/restore | Implemented; device/process-death validation pending |
| Address/search input | HTTP(S)-only resolver with unsafe-scheme rejection and IDN handling; Google search is currently hardcoded |
| Search provider configuration | Not implemented |
| Site permission prompts and controls | Not implemented |
| uBlock Origin compatibility | Not tested |
| History, bookmarks and downloads | Not implemented |
| Performance and memory benchmarks | Not measured |

## Documentation

- [Aether experience charter](docs/AETHER_EXPERIENCE.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Android MVP](docs/ANDROID_MVP.md)
- [Privacy model](docs/PRIVACY_MODEL.md)
- [Roadmap](docs/ROADMAP.md)
- [Foundation review](docs/FOUNDATION_REVIEW.md)
- [GeckoView engineering research](docs/GECKOVIEW_ENGINEERING_RESEARCH.md)
- Session snapshots are locally encrypted with Android Keystore AES-GCM; restoration across process death still requires physical-device validation.
- [Agent instructions](AGENTS.md)
- [Contribution guide](CONTRIBUTING.md)
- [ADR 0001: GeckoView](docs/decisions/0001-geckoview-primary-engine.md)
- [ADR 0002: No telemetry by default](docs/decisions/0002-no-telemetry-by-default.md)

## Development principles

1. Privacy by default; no telemetry by default.
2. Verify APIs and dependency versions against official documentation.
3. Keep engine-specific code behind a small interface.
4. Never commit secrets, signing keys, browser profiles, cookies, or personal browsing data.
5. Report tests honestly: distinguish passed, failed, and not run.
6. Do not claim extension compatibility without a reproducible test.

## Technical references

- [GeckoView documentation](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/)
- [GeckoView quick start](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/geckoview-quick-start.html)
- [GeckoView architecture](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/contributor/geckoview-architecture.html)
- [GeckoView WebExtensions](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html)

## License

No project license has been selected yet. Until a license is added, all rights are reserved by default. Third-party components will retain their own licenses and notices.
