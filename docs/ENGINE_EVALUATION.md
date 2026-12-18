# Engine evaluation — SKYREN

Date: 2026-12-18

## Current evidence

Mozilla's current Android Components documentation describes browser-state and browser-engine as core layers, with interchangeable System WebView and GeckoView engine implementations. It also documents toolbar, search, tab tray, menu and error-page building blocks:
- https://mozac.org/components/
- https://github.com/mozilla-mobile/firefox-android/tree/main/android-components

Mozilla's GeckoView documentation explicitly positions GeckoView for embedding in apps and browsers, describes it as self-contained, and notes that it is based on the engine used by Firefox:
- https://mozilla.github.io/geckoview/
- https://mozilla.github.io/geckoview/consumer/docs/geckoview-quick-start

Android's WebView documentation explains renderer termination recovery and navigation-state preservation. The app must destroy a WebView whose renderer has terminated and create a new instance; state restoration also has size constraints:
- https://developer.android.com/develop/ui/views/layout/webapps/managing-webview
- https://developer.android.com/develop/ui/views/layout/webapps/handle-termination

Android's WebView documentation also says Safe Browsing is enabled by default on supported devices and recommends keeping it enabled:
- https://developer.android.com/develop/ui/views/layout/webapps/managing-webview

The Android API reference deprecates the old WebView private-browsing constructor and recommends fine-grained privacy handling instead:
- https://developer.android.com/reference/android/webkit/WebView

## Preliminary conclusion

WebView is acceptable as a small proof-of-concept engine, but we should not assume it is the final engine for a browser product. GeckoView deserves a direct prototype because Mozilla explicitly designs it for browser embedding and provides a browser-components ecosystem.

No final engine choice is made until a representative prototype is built and measured on the Redmi 12.

## Comparison protocol

Build the same small feature slice on both engines:
- HTTPS navigation and redirects
- JavaScript-heavy modern websites
- media playback
- file download and upload chooser
- popup and external-scheme policy
- navigation history and restoration
- at least 5 open tabs, tab switching and tab closure
- renderer crash/recovery behavior
- private-session separation and deletion
- startup time, APK size, RAM, CPU, battery and scroll smoothness

Run the same test pages and repeat measurements. Record device model, Android version, engine version, network and test conditions. Do not compare a debug build against a release build.

## Privacy warning

The deprecated WebView private-browsing constructor is not a valid foundation for SKYREN's incognito feature. We must implement and verify session/data isolation explicitly. The exact privacy architecture depends on the selected engine and its supported profile/session APIs. Never claim that an incognito label alone provides privacy.

## Licensing

Before adopting Mozilla Android Components or GeckoView, preserve the MPL-2.0 notices and comply with the exact license terms of each dependency and any redistributed source. Audit transitive dependencies and notices before release.

## Decision status

- WebView proof-of-concept: existing starter screen, now under hardening.
- GeckoView proof-of-concept: not yet implemented.
- Device measurements: not run.
- Final engine selection: pending evidence.
