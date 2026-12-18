# SKYREN Browser — Roadmap

## Phase 0 — Foundation
- [x] Initial Android project structure
- [x] Kotlin, Compose and WebView baseline
- [x] Architecture and engineering constraints documented
- [x] Static review of starter code and initial issue register
- [x] Research open-source browser architectures and official Android WebView guidance
- [x] Add initial GitHub Actions build/test/lint workflow (first execution still unverified)
- [ ] Generate Gradle wrapper and verify a clean reproducible build
- [ ] Resolve all build, lint and test findings
- [ ] Run on emulator and physical device

## Phase 1 — Core browser
- [ ] Address bar with URL and search handling
- [ ] Back, forward, refresh and loading state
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
