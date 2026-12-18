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
- Clean reproducible Gradle build through the committed Gradle Wrapper.
- Unit and instrumentation tests pass.
- Android Lint, ktlint and detekt pass.
- Dependency and license review pass.
- Manual smoke test on the primary Redmi 12 / Android 15 target.
- Regression test of core navigation after every browser-engine change.
- No release claim until an installable build has been produced and tested.
- No APK is distributed to the user until the browser is feature-complete and release gates pass.

## 6. Current validation status

The foundation branch currently contains the initial browser hardening slice: URL/search resolution, Google and DuckDuckGo selection, navigation progress/error feedback, renderer recovery, TLS-error cancellation, restrictive WebView defaults and manifest privacy defaults.

The build was updated to compile/target Android API 36 (minSdk 26). Toolchain pins currently are AGP 8.13.2, Kotlin 2.5.0, Compose BOM 2026.12.00, Gradle 8.14.8 and JDK 17. The Gradle 8.14.8 binary distribution is pinned to the official SHA-256 published at https://gradle.org/release-checksums/. Detekt is pinned to 1.23.8; its compatibility with the updated Kotlin toolchain must be confirmed by the current CI run.

The CI workflow now has four gated jobs: wrapper validation; static analysis and unit tests after wrapper validation; assembleDebug after all three preceding jobs succeed. It uses current Node 24-compatible GitHub Actions major versions and uploads the debug APK only as an internal CI artifact plus reports, with 14-day retention. This artifact is not a user release.

The latest run for the current head is https://github.com/joaovictor69tl-commits/skyren-browser/actions/runs/50372310473. At documentation update time, only the wrapper job had been created and was queued; no result is yet available for this head. The prior failure log identified ktlint violations in BrowserInputResolver.kt and MainActivity.kt; those source files have been reformatted in commits 9cc2e5e and e33cd47. The current run is the first validation of those corrections together with the updated toolchain and workflow.

The previous successful checks (Android Lint, unit tests, assembleDebug and wrapper validation) apply only to earlier commits and must not be treated as proof for the current head. Android instrumentation and physical-device tests have not been run. The Redmi 12 variant/chipset is still not confirmed.
