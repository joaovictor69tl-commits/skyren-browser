# ADR-001 — Browser engine

- Status: Provisional; no final engine selected.
- Date: 2026-12-18
- Context: SKYREN needs a maintainable Android browser engine, session isolation, downloads, permissions, renderer recovery and eventually selective image filtering. The current implementation uses Android System WebView.
- Decision: Keep System WebView as the initial adapter for the foundation and tab-core work. Define an engine boundary before tabs depend on WebView types. Do not lock the product to WebView yet.
- Alternatives:
  - GeckoView: browser-oriented engine with stronger control over engine/runtime lifecycle, but adds binary size, update responsibility, integration work and Mozilla dependency/licensing review.
  - System WebView: smaller app footprint and engine updates supplied by Android System WebView; behavior and supported APIs depend on the installed provider and Android version.
- Consequences: The UI and tab domain must not import `android.webkit` or GeckoView types. Build a comparable GeckoView prototype and measure startup, RAM, APK size, compatibility, media, downloads, private profiles and recovery on the Redmi 12 before final selection.
- Gate: No final engine ADR amendment without repeatable measurements on the same device and test pages.
- Evidence: Android WebView lifecycle docs https://developer.android.com/develop/ui/views/layout/webapps/handle-termination ; GeckoView consumer docs https://mozilla.github.io/geckoview/consumer/docs/geckoview-quick-start ; current repository review in `docs/ENGINE_EVALUATION.md`.
