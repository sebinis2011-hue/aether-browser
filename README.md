# Aether Browser

**Aether** is an Android browser project focused on privacy, transparent controls, and a maintainable architecture. The initial implementation targets **Mozilla GeckoView**.

> **Project status:** Foundation and technical planning. The Android application has not been implemented yet.

## Goals

- Android-first browser with a user-controlled interface.
- GeckoView as the only engine in the MVP, isolated behind an internal engine contract.
- No app telemetry, analytics, advertising SDKs, or behavioral tracking by default.
- Local-first browsing data and explicit site-permission handling.
- Evaluate official uBlock Origin compatibility early; do not assume it works until tested on the selected GeckoView release.

## Current status

See [the roadmap](docs/ROADMAP.md) for milestones and acceptance criteria.

| Area | Status |
|---|---|
| Repository foundation | In progress |
| Architecture and privacy requirements | Drafted |
| Android Gradle project | Not started |
| GeckoView proof of concept | Not started |
| uBlock Origin compatibility | Not tested |

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Privacy model](docs/PRIVACY_MODEL.md)
- [Roadmap](docs/ROADMAP.md)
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
- [GeckoView WebExtensions](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html)

## License

No project license has been selected yet. Until a license is added, all rights are reserved by default. Third-party components will retain their own licenses and notices.
