# Agent instructions for Aether Browser

## Project rules
- Treat this file and the documents in `docs/` as the project baseline.
- Read `docs/ARCHITECTURE.md`, `docs/PRIVACY_MODEL.md`, and the relevant decision records before changing architecture.
- Keep changes small, reviewable, and buildable. Do not claim a build or test passed unless it was actually run and its output inspected.
- Prefer stable, officially documented Android and GeckoView APIs. Verify the exact GeckoView artifact/version and API signatures before implementation.
- Do not add analytics, telemetry, crash-reporting upload, remote configuration, advertising SDKs, or third-party tracking libraries.
- Do not add network requests except those required for browser navigation, explicitly user-requested services, or documented update mechanisms.
- Never commit credentials, tokens, signing keys, keystores, personal data, browser history, cookies, or real user profiles.
- Never disable TLS validation or certificate checks.
- Do not silently weaken Android sandboxing, Gecko content isolation, extension permission prompts, or site permission controls.
- Do not bundle third-party extension code until its provenance, version, integrity, compatibility, and license obligations have been reviewed.
- Do not describe uBlock Origin compatibility as confirmed until a reproducible integration test passes on a supported GeckoView build.

## Engineering workflow
1. Inspect the repository and current branch before editing.
2. State assumptions and identify affected modules.
3. Implement the smallest coherent change.
4. Run relevant formatting, unit tests, lint, and build tasks when available.
5. Report exact commands and outcomes; distinguish not-run from failed.
6. Update documentation and decision records when behavior or architecture changes.

## Android constraints
- The primary development target is Android.
- Keep the application compatible with the project's declared minSdk and targetSdk; do not guess these values before the initial Gradle project is established.
- Keep GeckoView behind the `BrowserEngine` abstraction.
- Do not add a second rendering engine in the MVP.
- Use Android Keystore for secrets if any are introduced; avoid storing secrets unless essential.

## Git hygiene
- Use descriptive commits and focused branches.
- Do not force-push or rewrite shared history.
- Do not modify unrelated repositories or files.
