# SKYREN — Static Code Review (2026-12-18)

## Scope
Reviewed the current default-branch contents of:
- `MainActivity.kt`
- `AndroidManifest.xml`
- app/root Gradle build files and settings
- `gradle.properties`
- architecture, roadmap, product requirements and quality gates

This is a source review only. No Android SDK/Gradle build, emulator, instrumentation test or physical-device test was run. Findings below are not a claim that the project compiles or runs.

## Findings

### Critical before feature expansion
1. **The AI button is a no-op.** Its click handler contains only a comment. It must not be presented as an active feature until an assistant flow exists. Remove it from the active UI or render it explicitly disabled with an explanation.
2. **There is no reproducible Gradle Wrapper yet.** The repository has no checked-in wrapper scripts/JAR/properties, so a clean build cannot be reproduced through the expected `./gradlew` workflow.
3. **No CI build/test workflow is present.** A commit currently has no automatic Android build gate.
4. **Incognito is not implemented.** The current single WebView uses the normal profile. Do not label any current mode private/incognito.
5. **Clear-data controls are not implemented.** No history, cookies, cache or website-storage clearing UI exists.

### Browser correctness and lifecycle
6. The address field is initialized to a URL and also used as the editable query. URL detection is simplistic: any whitespace-free input containing a dot is treated as a hostname, while malformed URLs and non-HTTP schemes are not handled deliberately.
7. Google is hard-coded as the only search engine. DuckDuckGo and a user-selectable default are not implemented.
8. Back/forward buttons do not expose enabled/disabled state based on navigation history.
9. There is no loading/progress, offline, network-error or WebView-renderer failure state.
10. WebView lifecycle cleanup is missing: the view is not explicitly stopped/detached/destroyed when its owning screen/activity is disposed. Activity recreation/state restoration is not addressed.
11. System Back is not connected to WebView history.
12. There are no tabs, history, bookmarks, download handling, file chooser handling or explicit site-permission UX.
13. WebView settings are minimal. JavaScript and DOM storage are enabled, but Safe Browsing, navigation-scheme allowlisting, mixed-content policy, popup handling and external-intent handling need explicit review and tests.
14. The UI has no automated tests and no browser behavior tests.

### Build and delivery
15. Gradle plugin/dependency versions are pinned, but without a wrapper and CI there is no verified reproducible build result.
16. No release signing, APK artifact workflow or release validation exists.
17. The manifest uses a platform light theme while Compose draws a dark UI; splash/system-bar/window behavior should be unified during the design-system pass.

## Immediate action plan
- Remove or clearly disable controls that have no implementation; never leave dead buttons.
- Establish Gradle Wrapper and CI before broad refactoring.
- Split browser engine/state from Compose UI so lifecycle, navigation and test seams are explicit.
- Implement URL/search parsing and Google/DuckDuckGo selection with unit tests.
- Implement loading/error states and correct system Back behavior.
- Design incognito around genuine WebView data isolation, not a visual toggle; verify behavior on the target WebView version.
- Implement granular clear-data actions and destructive clear-all confirmation; explain the scope of each action.
- Add UI/instrumentation tests for every interactive control and privacy operation.
- Only then refine motion and premium visuals, measuring performance on the Redmi 12.

## Acceptance rule for every control
A control is considered ready only when:
- its action is implemented;
- tap/activation produces the expected result;
- loading, success, disabled and failure states are handled where relevant;
- repeated taps and interrupted operations do not corrupt state;
- accessibility label/state is present;
- automated or documented manual test covers it.

## Current result
The project is an early scaffold. The most important immediate defect found is the active-looking AI button that does nothing. The current code also lacks the lifecycle, error handling, privacy features and tests required for a dependable browser. No release or APK readiness is asserted.
