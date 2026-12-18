# SKYREN — Engineering Quality Gates

These gates apply to every feature. A feature is not considered complete because code was committed; it is complete only after its checks pass.

## 1. Definition of done
- Requirements and edge cases are documented.
- Implementation is isolated in the correct module and reviewed for security and lifecycle issues.
- Unit tests cover normal cases, invalid inputs and failure paths.
- UI behavior is tested on supported Android versions where practical.
- No secrets, personal browsing data or image content are committed or logged.
- Build and lint checks pass in CI.
- Device performance is measured for performance-sensitive work.
- Known limitations are recorded in the repository.

## 2. Browser quality gates
- URL parsing handles schemes, domains, whitespace and search queries safely.
- Reject unsafe URL schemes and URLs containing embedded credentials.
- Reject invalid ports and keep user search text encoded without changing its meaning.
- Handle WebView renderer termination by disposing the dead instance and creating a fresh one.
- Explicitly cancel TLS certificate errors; never provide a proceed-through-error path.
- Keep Safe Browsing enabled where supported and restrict file/content access unless a reviewed feature requires it.
- Back/forward/reload state remains consistent with the WebView.
- WebView lifecycle is handled across activity recreation and app backgrounding.
- Tabs are isolated and do not leak state across sessions.
- Downloads, file chooser and site permissions require explicit safe handling.
- Incognito data is not persisted to normal history, cookies or caches.
- Navigation to unsafe or unsupported schemes is blocked or explicitly handled.

## 3. Image-filter quality gates
- Inference never runs on the main thread.
- Image decoding is bounded to avoid memory spikes and decompression-bomb behavior.
- Repeated images use a bounded cache with a safe cache key.
- Model failure, timeout and unsupported formats follow an explicit fail-closed or user-selected policy.
- When protection is enabled, do not reveal an image while its analysis is pending; use a covered placeholder where the integration path permits it.
- Test anime and photographs as separate domains.
- Track false negatives, false positives, region overlap quality, inference latency, dropped frames, memory and battery.
- Never claim perfect detection or zero delay.
- Do not upload page images or browsing data for inference.
- Confirm model and source-code licenses before distribution or bundling.

## 4. AI quality and privacy gates
- AI calls go through a backend; provider credentials are never embedded in the app.
- Page content is shared with the AI only after clear user action and with an understandable privacy notice.
- Treat page content as untrusted input; webpages cannot override system instructions or authorize actions.
- Require user confirmation before consequential actions.
- Provide controls to clear conversation history.

## 5. Release gates
- Clean reproducible Gradle build.
- Unit and instrumentation tests pass.
- Static analysis and dependency review pass.
- Manual smoke test on the primary Redmi 12 / Android 15 target.
- Regression test of core navigation after every browser-engine change.
- No release claim until an installable build has been produced and tested.

## 6. Current validation status
The foundation branch contains an initial hardening slice: URL/search resolution, Google and DuckDuckGo selection, navigation progress/error feedback, renderer recovery, TLS-error cancellation, restrictive WebView defaults and manifest privacy defaults. The pure Kotlin resolver compiles with the available Kotlin compiler and its representative smoke cases pass. The JUnit suite has been added but has not yet been run by Gradle. No clean Android build, Android lint, emulator test or physical-device test has been confirmed. These remain mandatory gates, not assumed successes.