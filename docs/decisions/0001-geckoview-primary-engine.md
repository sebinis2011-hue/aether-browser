# ADR 0001: GeckoView as the primary engine

- **Status:** Accepted for MVP
- **Date:** 2026-11-11

## Context

Aether is an Android-first browser project developed with a phone-only local environment. The project needs a maintainable way to embed a full browser engine without building a browser engine from source.

## Decision

Use Mozilla GeckoView as the sole rendering engine for the MVP. Isolate engine-specific APIs behind a small internal `BrowserEngine` / session contract.

## Consequences

Positive:
- GeckoView is designed to be embedded in Android applications and is suitable for browser use cases.
- It provides documented integration points for navigation and WebExtensions.
- The app can own its UI and privacy defaults without forking the full Firefox codebase.

Trade-offs:
- GeckoView artifacts and native libraries increase APK size.
- API compatibility must be checked for each pinned release.
- uBlock Origin compatibility in a custom embedder must be proven experimentally.
- Supporting another engine later would require a separate implementation and extensive behavior parity work.

## Revisit when

Revisit only if GeckoView cannot meet a documented product requirement, licensing/maintenance constraints change, or a tested alternative provides a compelling advantage.
