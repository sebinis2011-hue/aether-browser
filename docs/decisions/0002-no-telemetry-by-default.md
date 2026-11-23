# ADR 0002: No telemetry by default

- **Status:** Accepted
- **Date:** 2026-11-11

## Context

Aether's central product requirement is privacy-first browsing and transparent data handling.

## Decision

Do not include analytics, advertising identifiers, behavioral telemetry, or third-party tracking SDKs. Do not transmit browsing data to Aether-operated services in the MVP.

## Consequences

- Product decisions must rely on opt-in feedback, reproducible bug reports, and local diagnostics.
- Crash reporting, if ever considered, requires a separate decision, explicit disclosure, and a genuinely opt-in design.
- Dependencies must be reviewed for telemetry behavior, not merely their stated purpose.
- Privacy claims must be tested and documented.

## Revisit when

Only through a documented decision that explains the necessity, data collected, retention, endpoint, consent, and opt-out mechanism.
