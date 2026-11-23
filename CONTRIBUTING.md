# Contributing to Aether Browser

Thank you for helping build Aether Browser.

## Before changing code
1. Read `AGENTS.md`.
2. Read the architecture and privacy documents under `docs/`.
3. Check existing issues and open pull requests to avoid duplicate work.

## Development principles
- Privacy by default; no telemetry by default.
- Minimize dependencies and permissions.
- Prefer platform APIs and documented GeckoView APIs.
- Keep engine-specific code behind interfaces.
- Make security-sensitive behavior explicit and testable.
- Document trade-offs rather than hiding them.

## Pull requests
A pull request should include:
- What changed and why.
- Security/privacy impact.
- Tests executed and their actual results.
- Screenshots for visible UI changes where practical.
- License/provenance notes for bundled third-party components.

Do not include credentials, browser profiles, cookies, personal browsing data, or signing material in commits.
