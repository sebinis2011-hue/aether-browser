# Aether Browser — Privacy Model

**Status:** Initial requirements  
**Default posture:** Local-first, no telemetry

## 1. Data principles

1. Browsing data stays on the device unless the user explicitly initiates an export or a future opt-in service.
2. No analytics, advertising identifiers, behavioral profiling, telemetry upload, or third-party tracking SDKs.
3. No account or synchronization requirement for the MVP.
4. Collect and retain only data required to provide browser functions.
5. Make data deletion understandable and accessible.

## 2. Network behavior

A browser necessarily makes network requests on behalf of websites. Aether must distinguish:
- **User/site traffic:** requests caused by navigation and site functionality.
- **Aether service traffic:** requests initiated by the application itself, such as update checks.

For the MVP, Aether service traffic should be absent unless technically required and documented. Any future update service must disclose its endpoint, payload, cadence, and opt-out behavior.

Do not claim that Aether is anonymous or prevents all tracking. Site fingerprinting, IP address exposure, DNS behavior, and network-level observation require separate threat analysis.

## 3. Permissions

Request Android permissions only when a feature needs them and explain the reason in context. Site permissions (camera, microphone, location, notifications, downloads, clipboard, etc.) must be mediated by GeckoView's supported permission APIs and explicit user choices.

Do not automatically grant website permissions.

## 4. Storage and deletion

Browsing history, bookmarks, settings, downloads metadata, cookies, and site storage have different purposes and lifecycles. Document what is retained, where it is retained, and how users clear it. The current tab-restoration feature persists GeckoView session snapshots locally; those snapshots can contain form data and are encrypted using AES-GCM with a key held by Android Keystore. The tab index and active-tab ID are stored as non-sensitive metadata. Session snapshots are version-tagged to prevent blind restoration across GeckoView upgrades and are excluded from Android backup by the app's backup policy. This reduces exposure at rest but does not protect against a compromised OS, malicious code running as the app, or an unlocked device.

Private browsing must not persist history or session state beyond the behavior guaranteed by the selected GeckoView implementation. Verify rather than assume the semantics.

## 5. Content blocking

uBlock Origin is the planned primary content blocker. Its filter lists and extension behavior can involve network updates; document the extension's own update and list-update behavior, and verify the exact endpoints and settings. Do not create duplicate ad/tracker filtering engines without a measured reason.

## 6. Threat model (initial)

Protect against:
- unnecessary collection by Aether itself;
- accidental leakage of local browsing data into logs, crash reports, or backups;
- overbroad Android and site permissions;
- malicious or compromised third-party extensions;
- unsafe update or dependency supply chains.

Out of scope for the initial MVP:
- protection against a compromised Android OS or rooted-device malware;
- complete resistance to browser fingerprinting;
- hiding the user's IP address from websites or network operators;
- protection equivalent to Tor Browser.

## 7. Verification

Privacy claims require evidence. At minimum:
- inspect declared Android permissions;
- inspect dependencies for analytics/telemetry SDKs;
- inspect app-originated network traffic in a controlled test;
- verify that debug logs do not contain URLs, tokens, cookies, or page content;
- test clear-data and private-session behavior;
- verify encrypted session snapshots are not written as plaintext and that tampering or a missing Keystore key causes safe snapshot rejection.
