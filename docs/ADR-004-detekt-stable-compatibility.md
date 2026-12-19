# ADR-004: Keep Detekt 2.0.0-alpha.7 until a compatible stable release exists

- Status: Accepted
- Date: 2026-12-18

## Context

The project currently uses Kotlin Gradle Plugin 2.4.21, Gradle 9.9.4, and Android Gradle Plugin 9.5.3. Detekt 2.0.0-alpha.7 is built against Kotlin 2.4.21 and AGP 9.5.3, with Gradle 9.9.3 in its published compatibility matrix. The project's Gradle wrapper is 9.9.4.

The latest stable Detekt release identified during this review is 1.23.8. Its published compatibility baseline is Kotlin 2.0.21, Gradle 8.12.1, and AGP 8.8.1. This is not a supported or validated match for the project's current toolchain. Detekt 2.0.0-alpha.8 is also a pre-release and is built against Kotlin 2.5.0, so it is not a compatible drop-in upgrade for the current Kotlin 2.4.21 project.

## Decision

Keep Detekt 2.0.0-alpha.7 for now. Do not downgrade to Detekt 1.23.8 solely to obtain a stable label, because doing so would move the project outside Detekt's published tested toolchain combination. Do not upgrade to alpha.8 until the project intentionally upgrades Kotlin and validates the complete Android toolchain.

This is a temporary toolchain-compatibility decision, not an endorsement of using alpha software indefinitely.

## Consequences

- CI continues to run Detekt with warnings treated as errors.
- No Detekt rule is suppressed or disabled to work around findings.
- Re-evaluate this decision when Detekt publishes a stable 2.x release compatible with the project's Kotlin/Gradle/AGP versions, or when the project deliberately adopts a toolchain supported by stable Detekt.
- Any future Detekt version change must be isolated in its own build commit and validated by the full CI workflow.

## References

- Detekt compatibility table: https://detekt.dev/docs/introduction/compatibility/
- Detekt 1.23.8 release: https://github.com/detekt/detekt/releases/tag/v1.23.8
- Detekt 2.0.0-alpha.7 release: https://github.com/detekt/detekt/releases/tag/v2.0.0-alpha.7
- Detekt 2.0.0-alpha.8 release: https://github.com/detekt/detekt/releases/tag/v2.0.0-alpha.8

## Related code-boundary decision

The tab manager now catches only the domain-specific `BrowserEngineException`. Engine implementations are responsible for translating understood platform failures into this type while preserving the original cause. Unexpected exceptions are not converted into routine renderer failures. This keeps the exception policy explicit and allows the JVM unit tests to exercise factory-creation and renderer-load failure paths without depending on Android classes.
