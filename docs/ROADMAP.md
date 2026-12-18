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

## Phase 1 — Core browser
- [x] Initial address/search resolver with Google and DuckDuckGo selection (9 unit tests; CI passed)
- [x] Initial back/forward/refresh controls and loading/error feedback
- [x] Initial WebView lifecycle cleanup and restrictive navigation settings
- [ ] Full browser navigation correctness, renderer recovery and lifecycle test coverage
- [ ] Multiple tabs and tab switcher
- [ ] Bookmarks and browsing history
- [ ] Downloads and file handling
- [ ] Permission prompts and site settings
- [ ] Incognito session with non-persistent browsing data

## Phase 2 — Premium experience
- [ ] SKYREN design system and polished home screen
- [ ] Obsidian, Pure, Midnight and Crimson theme presets
- [ ] Custom accent color, typography and component shape
- [ ] Customizable start page
- [ ] Motion and accessibility review

## Phase 3 — Integrated AI
- [ ] Select AI provider and define backend contract
- [ ] Secure backend proxy; no API secrets in the app
- [ ] Ask questions about the current page
- [ ] Summarize, explain and translate page content
- [ ] Conversation history and privacy controls
- [ ] Confirmation before consequential actions

## Phase 4 — Selective image protection
- [ ] Standalone technical proof of concept
- [ ] Evaluate on-device classification and region segmentation
- [ ] Test selective blur overlays on static and dynamic pages
- [ ] Measure false positives, false negatives, performance and battery
- [ ] Add user controls only after validation

## Phase 5 — Accounts and synchronization
- [ ] Optional account creation
- [ ] Supabase integration
- [ ] User-controlled sync for bookmarks, settings and selected data
- [ ] Account deletion and data export flows

## Phase 6 — Quality and release
- [ ] Website compatibility tests
- [ ] Security and privacy review
- [ ] Performance, memory and battery profiling
- [ ] Accessibility and localization
- [ ] Release signing and distribution preparation

## Working rule
A task is complete only after implementation is reviewed and relevant behavior is tested. A source-code commit does not imply that the app has been compiled or tested on a device.
