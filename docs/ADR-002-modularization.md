# ADR-002 — Modularization

- Status: Accepted for the current foundation; revisit when a real boundary is introduced.
- Date: 2026-12-18
- Context: The repository is a small MVP. Creating many Gradle modules before code ownership and dependency direction are proven would add build complexity without delivering isolation.
- Decision: Keep one `:app` module during Stage 1. Introduce modules incrementally only when a feature has a concrete independent contract and tests. First candidate boundaries are `:core:engine` (engine contracts/adapters) and `:core:tabs` (tab state and policy); later candidates may include data, security/image-filter and UI design system.
- Rules: No empty modules. UI must depend on engine interfaces, not engine implementations. Persistence must not own WebView objects. Private browsing data must never enter persistent repositories. Each new module needs a written responsibility, allowed dependencies and test value.
- Alternatives: Modularize all proposed features immediately; rejected because the current codebase does not yet justify the extra Gradle graph.
- Consequences: The first refactor may move files and add interfaces inside `:app`; module extraction follows only after contracts stabilize.
