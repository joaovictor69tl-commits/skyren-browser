# SKYREN Browser — Product Requirements (v1)

## Product direction
A personal Android browser for the user's Redmi 12, with a minimalist premium interface, fluid motion, privacy controls and an integrated AI assistant. Quality, predictable behavior and device performance take priority over rushing features.

## Confirmed user requirements
- Product name: SKYREN.
- Primary platform: Android.
- Visual direction: minimalist, premium, dark, restrained accents; polished transitions and fluid interactions inspired by the feel of modern AI apps, without copying their branding or interface.
- Search engines: Google and DuckDuckGo must both be available. The user should be able to choose the default search engine; search queries use the selected engine while explicit URLs navigate directly.
- Private browsing: a distinct incognito mode. Incognito pages must not be added to normal history and must not share persistent cookies/cache with the regular profile. Session data should be cleared when the incognito session is closed, subject to Android/WebView platform behavior.
- Privacy/data controls: allow clearing browsing history, cookies, cache and website data, with a clear-all action. Explain what each action removes and confirm destructive all-data clearing.
- Browser basics: address/search bar, back, forward, reload, loading/progress state, tabs and tab switching/closing.
- Integrated AI: available from the browser without leaving the current page. Page content must only be shared with the AI after a clear user action and privacy notice.
- Selective image protection: a separate research and validation milestone; no accuracy or compatibility promises before tests.

## UX and motion principles
- Keep the interface visually quiet: strong hierarchy, generous spacing, restrained color, consistent iconography.
- Use motion to communicate state changes (opening/closing tabs, navigation progress, panels, assistant entry), not as decoration everywhere.
- Animations should be short, smooth, interruptible and respectful of Android reduced-motion/accessibility settings where available.
- Avoid expensive blur, oversized shadows, continuous animation and effects that cause dropped frames or excess battery use.
- Preserve readability and browser content area; controls should not obstruct webpages.
- Define loading, empty, error, offline and permission states rather than leaving blank or stuck screens.

## Privacy behavior
- Normal browsing: history and site data may persist locally according to user settings.
- Incognito: no normal-history entries; isolate cookies and cache from regular browsing; clear temporary session data on exit. Verify WebView profile/data isolation on the selected Android/WebView version before claiming full isolation.
- Clear data: provide granular controls and a clearly labeled clear-all action. Clearing all should include the applicable browser history, cookies, cache, site storage and other locally stored browsing data. Do not claim that this removes downloads saved separately in shared device storage unless those files are explicitly selected and deleted.
- Do not upload browsing history, page contents or images without explicit user action and clear disclosure.

## Performance target
Primary target device: Xiaomi Redmi 12, 8 GB RAM, Android 15 (exact 4G/5G variant and chipset not yet confirmed).
- Keep UI animations and browser controls responsive while pages load.
- Run image inference and other heavy work off the main thread.
- Measure memory, battery, frame pacing and navigation latency on the actual device.
- Prefer graceful degradation over crashing or freezing under memory pressure.

## Delivery sequence
1. Stabilize project setup and establish reproducible Android builds.
2. Implement reliable browser navigation and search-engine selection.
3. Implement tabs, history, bookmarks and downloads.
4. Implement incognito isolation and granular privacy/data clearing; test each behavior.
5. Build and refine the visual design system and motion.
6. Integrate AI through a secure backend with explicit page-sharing controls.
7. Research, prototype and validate selective image protection.
8. Run automated checks and manual tests on the target phone; produce a signed installable APK only after release gates pass.

## Non-goals / constraints
- Do not treat the current starter screen as a finished browser.
- Do not claim incognito isolation, data deletion, AI integration, image filtering or APK readiness until implemented and tested.
- Do not embed AI provider secrets in the APK or public repository.
- Do not copy third-party code or model weights without verifying license obligations.
