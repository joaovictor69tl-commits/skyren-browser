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

The foundation branch contains the initial browser hardening slice: URL/search resolution, Google and DuckDuckGo selection, navigation progress/error feedback, renderer recovery, TLS-error cancellation, restrictive WebView defaults and manifest privacy defaults.

The Android build uses minSdk 26, compileSdk 37.2 and targetSdk 36. The lower targetSdk is deliberate: Android 17 runtime behavior is not yet validated on the Stage 9 device/emulator matrix. Lint's OldTargetApi check is therefore explicitly deferred and must be re-enabled after that review; all other Lint warnings remain errors. Toolchain pins are AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.12.00, Gradle 9.9.4 and JDK 17. The Gradle 9.9.4 binary distribution is pinned to the official SHA-256 published at https://gradle.org/release-checksums/. Static analysis uses ktlint Gradle plugin 15.0.1 and Detekt 2.0.0-alpha.7. Detekt 2 remains an alpha dependency; its adoption is documented as a tooling risk and must be revisited when a compatible stable release is available.

The CI workflow has four gated jobs: wrapper validation; static analysis and unit tests after wrapper validation; assembleDebug after all three preceding jobs succeed. It uses current GitHub Actions major versions and uploads the debug APK only as an internal CI artifact plus reports, with 14-day retention. This artifact is not a user release.

The latest validation run for the current implementation commit is https://github.com/joaovictor69tl-commits/skyren-browser/actions/runs/50373801475. Gradle Wrapper validation has passed; Android Lint and unit tests are running. The static job will then run ktlint and Detekt. The assemble job remains gated until both static analysis and unit tests pass. No stage is approved based solely on queued or in-progress checks.

Android instrumentation and physical-device tests have not been run. The Redmi 12 variant/chipset is still not confirmed. The browser remains an early foundation, not a complete product.
