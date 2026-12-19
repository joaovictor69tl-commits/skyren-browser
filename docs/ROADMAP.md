# SKYREN Browser — Roadmap

## Current milestone status
- [x] Stage 0 — repository inspection, architecture decisions and engineering baseline
- [x] Stage 1 — CI hardening, static analysis, unit tests and debug assembly (all four jobs green on commit `822901b106c1104b7085391ffafcfa3de53dc52b`)
- [ ] Stage 2 — browser engine contract, tab manager, session metadata and lifecycle/recovery tests

## Phase 0 — Foundation
- [x] Initial Android project structure
- [x] Kotlin, Compose and WebView baseline
- [x] Architecture and engineering constraints documented
- [x] Static review of starter code and initial issue register
- [x] Research open-source browser architectures and official Android WebView guidance
- [x] Add GitHub Actions build/test/lint workflow and verify all gated jobs
- [x] Generate Gradle wrapper and verify a clean reproducible build
- [x] Resolve all Stage 1 build, lint and unit-test findings
- [ ] Run on emulator and physical device

## Phase 1 — Complete everyday browser (highest product priority)
### Navigation and tabs
- [x] Initial address/search resolver with Google and DuckDuckGo selection (9 unit tests; CI passed)
- [x] Initial back/forward/refresh controls and loading/error feedback
- [x] Initial WebView lifecycle cleanup and restrictive navigation settings
- [ ] Complete browser navigation correctness, renderer recovery and lifecycle test coverage
- [ ] Multiple tabs, tab switcher and session restoration
- [ ] Find in page, share link, copy link and desktop-site option

### Personal library and downloads
- [ ] Bookmarks: add, edit, remove, search and folders
- [ ] Browsing history: list, search, delete entries and clear all
- [ ] Download manager with progress, pause/resume where supported, retry and open/share
- [ ] Download images and files; handle video downloads when the site and platform permit them
- [ ] File upload handling and Android download/storage integration

### Privacy, permissions and site controls
- [ ] Incognito session with isolated, non-persistent browsing data
- [ ] Clear browsing data: history, cookies, cache and site data, with clear scope
- [ ] Per-site permissions and settings (camera, microphone, location, notifications)
- [ ] Safe handling of external intents, pop-ups, redirects and renderer termination

## Phase 2 — Premium experience
- [ ] SKYREN design system and polished home screen
- [ ] Obsidian, Pure, Midnight and Crimson theme presets
- [ ] Custom accent color, typography and component shape
- [ ] Customizable start page, shortcuts and recently visited sites
- [ ] Motion, responsive layouts and accessibility review

## Phase 3 — Integrated AI and everyday translation
- [ ] Select AI provider and define browser-to-backend contract
- [ ] Secure backend proxy; no private provider API keys in the app
- [ ] Contextual assistant for the current page, only with user awareness/permission
- [ ] Summarize, explain, rewrite and answer questions about page content
- [ ] Translate ordinary web pages and selected text
- [ ] Conversation history, privacy controls and deletion
- [ ] Confirmation before consequential actions; clear boundaries for browser actions

## Phase 4 — Accounts and synchronization
- [ ] Optional account creation
- [ ] Supabase integration
- [ ] User-controlled sync for bookmarks, settings and selected data
- [ ] Account deletion and data export flows

## Phase 5 — Advanced visual intelligence (deferred until core browser and AI are stable)
- [ ] Real-time manhwa/manga image translation: OCR, text-region detection, translation and localized overlay
- [ ] Evaluate on-device and/or backend processing, language support, latency and cost
- [ ] Selective intimate-image protection proof of concept
- [ ] Evaluate classification and region segmentation, false positives/negatives, performance and battery
- [ ] Add user controls only after validation

## Phase 6 — Quality and release
- [ ] Website compatibility tests
- [ ] Security and privacy review
- [ ] Performance, memory and battery profiling
- [ ] Accessibility and localization
- [ ] Run on emulator and physical devices; verify real download, privacy and tab flows
- [ ] Release signing and distribution preparation

## Working rule
A task is complete only after implementation is reviewed and relevant behavior is tested. A source-code commit does not imply that the app has been compiled or tested on a device. CI success does not replace testing on a physical Android device.
