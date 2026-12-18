# ADR-003 — Dependency injection

- Status: Accepted for Stage 1; reassess when application graph grows.
- Date: 2026-12-18
- Context: The app currently has a single Activity and a small number of collaborators. Tabs and engine adapters will introduce object lifetimes, but those boundaries are not implemented yet.
- Decision: Use constructor injection and a small explicit application composition root initially (manual DI). Do not add Hilt in Stage 1.
- Alternatives:
  - Hilt: useful when multiple Android entry points, ViewModels, workers, scoped repositories and test replacement create a substantial graph. Adds Gradle plugin/compiler setup and generated-code/build complexity.
  - Koin: runtime-oriented alternative, but still unnecessary for the current graph.
- Consequences: Dependencies remain explicit and testable; fake engine/repository implementations can be passed directly in tests. Revisit Hilt when Stage 2 has multiple scoped services and Android entry points; record the migration cost and test value before adding it.
- Rule: No service locator or global mutable singleton as a substitute for DI.
