# SKYREN Browser — Architecture

## Product direction
SKYREN is an Android browser with an integrated AI copilot and a minimalist premium interface. The first milestone is a dependable browser foundation. AI, advanced customization, account sync, and selective image protection will be developed in separate milestones.

## Technical baseline
- Kotlin and Jetpack Compose + Material 3
- Android WebView for the first browser engine
- Minimum Android version: Android 8.0 (API 26)
- Room (planned) for structured local data; DataStore (planned) for preferences
- Supabase (planned) for optional accounts and synchronization
- A secure backend (planned) for AI provider requests; API secrets must never be embedded in the app

## Planned modules
| Module | Responsibility |
| --- | --- |
| ui | Screens, reusable components and design system |
| browser | WebView lifecycle, tabs, navigation and page state |
| data | History, bookmarks, tabs and persistence |
| ai | Page context, assistant interface and conversations |
| settings | Themes, preferences and user controls |
| security | Site permissions, privacy controls and safe data handling |

The starter implementation is intentionally small and currently lives in MainActivity.kt. It will be separated as features are introduced.

## Engineering decisions
1. WebView is an MVP engine, not a custom Chromium browser. Its capabilities must be tested against real websites.
2. AI requests will go through a backend. Never put private API keys in the APK or source repository.
3. History and bookmarks should work locally without requiring an account.
4. Cloud synchronization must be opt-in with clear controls.
5. Selective image protection requires a technical proof of concept. Do not promise accuracy or compatibility before testing.
6. Incognito mode must avoid persisting browsing data and be tested separately.

## Security baseline
- Use HTTPS for remote services.
- Keep Android cleartext traffic disabled by default.
- Do not commit API keys, signing credentials, access tokens or personal data.
- Review WebView JavaScript bridges carefully; never expose privileged native methods to untrusted pages.
- Document permissions before adding them.

## Current status
This repository contains an initial Android project scaffold and a minimal WebView navigation screen. It is source code, not a verified release build. Compilation and on-device testing remain necessary.
