# SKYREN — Reference Research and Foundation Rebuild Plan
Date: 2026-12-18

## Objective
Stabilize the browser foundation before adding advanced features or preparing an APK. This document records reference projects, platform guidance, architectural choices to investigate, and the validation plan. It does not mean any referenced code has been copied or any feature has been implemented.

## Open-source references reviewed

### 1. Mozilla Firefox for Android / Android Components
- Repository: https://github.com/mozilla-mobile/firefox-android
- Component overview: https://github.com/mozilla-mobile/firefox-android/tree/main/android-components
- Useful ideas:
  - Separate browser engine adapters from browser UI.
  - Centralized browser/session state rather than UI-owned WebView state.
  - Reusable components for address bar, tab tray, toolbar, error pages, icons and session storage.
  - Explicit browser engine abstraction, including system WebView and GeckoView options.
- Why it matters to SKYREN: this is the strongest architectural reference for avoiding a single giant Activity/Composable.
- Constraints: Mozilla's code and components have their own licensing, dependency and integration requirements. Review exact licenses and compatibility before adopting any component. The legacy mozilla-mobile repositories point to the newer Firefox Android development location; use the current upstream repository when investigating code.

### 2. Archie Browser
- Repository: https://github.com/samyyy2311/archie
- Described stack: Kotlin, Jetpack Compose, Android WebView.
- Useful ideas:
  - Modern Compose browser UI.
  - Clean separation around navigation and privacy controls.
  - Android WebView as a lightweight first engine.
- Caution: repository describes itself as experimental/in development. Treat it as a learning reference, not proof of production readiness. Verify current source, license, test coverage and maintenance before borrowing anything.

### 3. Aura Browser
- Repository: https://github.com/AryaXzell/Aura-Browser
- Useful ideas described by its project documentation:
  - Multi-tab design and bounded WebView pooling.
  - Memory-conscious tab management.
  - Search engine choice and privacy controls.
- Caution: inspect implementation, test coverage, issue history and license before adopting patterns. A README feature claim is not a verified quality result.

### 4. Android browser reference implementation
- Repository: https://github.com/mozilla-mobile/reference-browser
- Useful ideas:
  - A reference browser built on Mozilla Android Components.
  - Demonstrates how browser-specific features can be composed from reusable components.
- Caution: Mozilla describes it as a technology preview/reference implementation, not a finished consumer product.

### 5. Additional feature reference
- Repository: https://github.com/mahfuz0712/Browser
- Useful ideas described in its README:
  - Tabs, private tabs, address/search suggestions, downloads, bookmarks, history, permission handling and clearing data.
- Caution: treat the README as a feature checklist, not independent verification. Audit source and license before reuse.

## Official Android platform guidance

### WebView lifecycle and stability
- https://developer.android.com/develop/ui/views/layout/webapps/managing-webview
- Important requirements to incorporate:
  - Handle WebView renderer process termination.
  - Preserve and restore navigation state carefully.
  - Check WebView package/version and feature support when using Jetpack Webkit APIs.
  - Keep Safe Browsing enabled where supported.
  - Manage WebView lifecycle and memory deliberately.

### Android security guidance
- https://developer.android.com/privacy-and-security/security-best-practices
- Important requirements:
  - Treat web content as untrusted.
  - Avoid JavaScript bridges to arbitrary websites.
  - Minimize enabled WebView capabilities.
  - Explicitly handle navigation and external schemes.
  - Never bypass TLS certificate errors.
  - Keep cleartext traffic disabled unless a narrowly justified exception exists.

## Engine decision: WebView vs GeckoView

Do not make a permanent engine decision based on appearance or one sample app.

### System WebView
Potential advantages:
- Smaller integration surface and use of the Android system's installed browser engine.
- Likely simpler initial build and maintenance for a personal-use app.
- Good fit for proving navigation, tabs, privacy UX and Compose UI.

Risks:
- Behavior and feature support depend on the WebView provider installed on the device.
- Browser-level capabilities and deep engine customization are limited.
- Correct session isolation, downloads, popups, permissions, media and renderer lifecycle need careful engineering.

### GeckoView
Potential advantages:
- Browser engine designed to be embedded, with Mozilla's Android Components ecosystem.
- A path toward more browser-specific control and reusable browser components.

Risks:
- Larger integration and maintenance surface.
- More complex dependency, release and engine update strategy.
- Must validate APK size, memory, battery, compatibility and licensing for the target device.

### Decision gate
Keep the current WebView implementation only as a prototype until we:
1. Build a minimal representative WebView proof of concept.
2. Build or evaluate a minimal GeckoView proof of concept.
3. Compare APK size, cold start, page load, memory, battery, media playback, downloads, tab switching, private-session isolation and renderer recovery on the target Redmi 12.
4. Record the evidence and choose the engine based on actual tests.

No claim that one engine is faster or safer on this exact device is made before measurement.

## Foundation architecture proposed for evaluation

Use clear boundaries so the UI does not own browser behavior:

- `app`: application entry point, dependency setup and navigation between app-level screens.
- `core/model`: tab, navigation, search engine, permission and browser settings models.
- `core/browser-engine`: engine interface and engine-specific implementation (WebView first, GeckoView only if selected).
- `feature/browser`: browser screen and user interactions.
- `feature/tabs`: tab list, switching, closing and restoration.
- `feature/search`: URL parsing, search engine selection and suggestions.
- `feature/history`: local history and clear-history actions.
- `feature/bookmarks`: local bookmarks.
- `feature/downloads`: download queue, status and file handoff.
- `feature/privacy`: private sessions, cookie/cache/site-data cleanup and permission controls.
- `feature/settings`: search defaults, privacy preferences and appearance.
- `core/storage`: Room/DataStore repositories and migration strategy.
- `core/designsystem`: colors, typography, shapes, icons, motion and reusable components.

This is a proposed boundary map, not a mandate to create empty modules prematurely. Add modules when there is real code and clear ownership.

## Interaction contract: no dead controls

Every visible interactive element must have:
1. A documented action and expected state transition.
2. Correct enabled/disabled behavior.
3. Loading/progress feedback when work is asynchronous.
4. Success feedback when the result is not otherwise obvious.
5. A recoverable error state.
6. Accessibility semantics and labels.
7. Tests for normal, repeated, interrupted and failure interactions.

If a feature is not implemented, hide the control or clearly mark it unavailable. Never ship a decorative button that silently does nothing.

## Core correctness checklist

### Navigation and address bar
- Distinguish valid HTTP/HTTPS URLs, hostnames, search queries and unsupported schemes.
- Normalize input without corrupting percent encoding, internationalized domains or query text.
- Do not allow arbitrary schemes to invoke privileged native behavior.
- Keep displayed URL, loading progress, title and navigation history synchronized.
- Handle redirects, SSL errors, Safe Browsing interstitials, offline errors and renderer crashes.
- System Back should navigate WebView history before leaving the browser screen, with a clear policy for tabs.

### Tabs and sessions
- Each tab has explicit identity, engine/session ownership and lifecycle.
- Bound live WebView count and memory usage; do not keep unbounded renderer instances.
- Preserve active tab and navigation state safely.
- Confirm tab-close behavior and prevent state leaking between tabs.
- Private tabs must use genuinely isolated browsing state supported by the chosen engine; a dark theme or flag is not incognito.

### Privacy and data clearing
- Separate normal and private profiles/sessions.
- Ensure private navigation is excluded from normal history and persistent storage.
- Test cookies, cache, DOM storage, service workers, IndexedDB, permissions and downloads separately.
- Clear-data screen must explain what each option removes.
- Clear-all must confirm destructive action and report completion/failure.
- Downloads stored in shared device storage must not be falsely represented as deleted by clearing WebView cache.

### Downloads and permissions
- Handle download destination, duplicate names, cancellation, progress and failure.
- Handle file chooser, camera/microphone/location prompts and fullscreen media only with explicit permission UX.
- Never silently grant a website a dangerous permission.
- Validate external intents and content URIs.

### Design and accessibility
- Establish one design system before polishing individual screens.
- Motion should be short, interruptible and not block input.
- Respect system animation/reduced-motion settings where practical.
- Test touch targets, screen readers, contrast, keyboard navigation and font scaling.
- Measure frame pacing on the actual phone; avoid expensive always-on blur/shadow effects.

## Test strategy

### Automated
- Unit tests: URL parsing, search routing, tab reducer/state transitions, clear-data policy, settings serialization.
- UI tests: all toolbar controls, search selection, tab tray, dialogs, error and empty states.
- Instrumentation tests: WebView navigation, back/forward, redirects, renderer loss, downloads and data cleanup.
- CI: clean debug build, unit tests, lint/static analysis, dependency/license report, APK artifact retention.

### Manual device matrix
Primary target: Redmi 12, Android 15, 8 GB RAM; exact 4G/5G variant still to be confirmed.
Test:
- Wi-Fi and mobile data.
- Slow/offline/interrupted network.
- Portrait/landscape and activity recreation.
- Low-memory pressure and long sessions.
- Multiple tabs and media-heavy pages.
- Private session start/close/reopen.
- Granular clear data and clear-all.
- Download and upload flows.
- Battery and thermal behavior.

## Delivery gates
1. Reproducible build setup and CI.
2. Browser engine proof-of-concept comparison.
3. Stable navigation and address/search handling.
4. Tabs and session lifecycle.
5. History, bookmarks and downloads.
6. Private browsing and data clearing with verification.
7. Permission/security review.
8. Design system and motion polish.
9. AI and image-protection work only after the browser base is reliable.
10. Signed APK only after CI and physical-device smoke tests.

## Current truth
As of this review, SKYREN is still an early scaffold. The static code review found a minimal WebView screen and missing browser lifecycle, privacy, error handling and test infrastructure. No clean Android build, emulator test or physical-device test has been completed. This plan is intended to close those gaps in a measured order.
