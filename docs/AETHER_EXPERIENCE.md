# Aether Experience Charter

**Status:** Product direction for the Android browser. This document defines design principles and a proposed experience map; it does not claim that the listed features are implemented.

## Product promise

Aether should make everyday browsing feel clear, comfortable, fast, and under the user's control. It takes inspiration from:

- **Zen Browser:** thoughtful tab organization, workspaces, focus, and low-friction productivity.
- **Mozilla Firefox:** privacy, user choice, open-web compatibility, transparency, and respect for the web platform.
- **Aether's own identity:** an Android-first experience that combines those strengths without copying either product's interface or feature set.

The goal is not to maximize the number of features. The goal is to make the useful things feel natural.

## Product principles

1. **Comfort before feature count.** Every control must solve a real browsing problem and be easy to discover.
2. **Privacy is a default, not a decoration.** Avoid telemetry, behavioral tracking, and unnecessary data collection. Explain privacy controls in plain language.
3. **The user stays in control.** Make important choices visible: permissions, browsing data, search provider, content blocking, and session behavior.
4. **Android first.** Design for touch, narrow screens, system navigation, accessibility settings, keyboard use, and different screen sizes. Desktop patterns must be adapted, not squeezed onto a phone.
5. **Fast without pretending.** Keep UI work lightweight, avoid needless redraws and background work, and measure startup, memory, and tab-switching before claiming performance improvements.
6. **Accessible by default.** Respect font scaling, contrast, touch-target size, screen readers, reduced motion, and clear focus order.
7. **Open-web compatibility.** Preserve normal web behavior and handle unsupported capabilities honestly. Never promise extension or blocker compatibility before testing it.
8. **Coherent, not crowded.** Prefer a small number of clear surfaces over nested menus and duplicated controls.

## Inspiration translated into Aether

| Inspiration | What Aether may learn | What Aether should avoid |
|---|---|---|
| Zen Browser | Workspaces, tab grouping, pinned destinations, focus-oriented layouts, thoughtful motion | Copying desktop-only layouts or adding complex tab chrome to a phone |
| Firefox | Privacy controls, transparent permissions, open standards, user choice, extension research | Hiding important privacy behavior behind technical settings |
| Aether | Simple navigation, adaptable mobile controls, clear states, calm visual hierarchy | Becoming a clone or promising features before they work |

## Proposed experience map

These are design targets, not implemented features.

### 1. New tab and home
- A calm starting surface with a clear address/search field.
- Optional shortcuts and recently visited pages, controlled by the user.
- Private browsing entry point that is easy to understand.
- No feed, sponsored content, or unsolicited recommendations.

### 2. Browsing surface
- Page content remains the visual priority.
- Address and navigation controls are reachable with one hand where practical.
- Loading, secure connection, and permission states are understandable without overwhelming the page.
- Browser controls should not obscure content unnecessarily.

### 3. Tabs and workspaces
- A compact tab overview designed for touch.
- Pinned tabs and groups only when they improve real workflows.
- Workspaces can separate contexts such as study, personal browsing, or research, while keeping data local unless the user explicitly chooses otherwise.
- Split view is a later experiment and must be evaluated against screen size, accessibility, memory, and GeckoView constraints.

### 4. Privacy and site controls
- Per-site permissions with clear explanations and revocation.
- Straightforward controls for cookies, site data, history, and private browsing.
- Content blocking and extension support are subject to compatibility, security, and performance testing.
- No misleading security badges or claims that Aether makes users anonymous.

### 5. Library
- Bookmarks, history, and downloads should be easy to find and manage.
- Clear controls for deleting individual items or all relevant data.
- Local-first storage and explicit confirmation for destructive actions.

### 6. Settings and personalization
- Search provider, appearance, accessibility, privacy, and browser behavior.
- Themes and animation options must not reduce readability or performance.
- Advanced controls may exist, but common tasks should remain simple.

## Visual and interaction language

- Use a restrained, consistent color system with clear light and dark themes.
- Establish spacing, corner radius, typography, icon, elevation, and motion tokens before expanding screen-by-screen styling.
- Use rounded surfaces only where they clarify grouping; avoid turning every control into a floating card.
- Keep primary actions visually distinct and secondary actions quiet.
- Provide pressed, focused, disabled, loading, error, and selected states.
- Motion should communicate state changes, remain brief, respect reduced-motion settings, and never block interaction.
- Use native Android accessibility semantics and sufficiently large touch targets.

## Engineering guardrails

- Keep GeckoView and browser-engine-specific behavior behind the existing engine boundary.
- Do not add a UI dependency solely for decoration.
- Do not change session ownership, persistence, permission handling, or security policy as part of a visual-only change.
- Do not introduce analytics, ad SDKs, remote fonts, or remote UI assets.
- Avoid expensive view reconstruction during frequent engine callbacks.
- Validate with CI and, when possible, on a physical Android device at more than one display/font scale.
- Record what was tested and what remains unverified.

## Delivery order

1. **Foundation:** stabilize navigation, session lifecycle, error handling, and the basic browser surface.
2. **Experience system:** define color, typography, spacing, components, accessibility states, and responsive behavior.
3. **Daily essentials:** new-tab experience, tabs, bookmarks, history, downloads, and search-provider selection.
4. **Trust and privacy:** site permissions, private browsing, clear-data controls, content-blocking evaluation, and transparent privacy UX.
5. **Productivity:** workspaces, pinned tabs, groups, and carefully scoped split view.
6. **Polish:** measured performance improvements, localization, accessibility review, and release hardening.

A feature advances only when its user benefit is clear, its security and privacy impact is understood, and its behavior is tested. The roadmap remains provisional and implementation status must be tracked separately from design intent.
