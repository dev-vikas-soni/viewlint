# Compatibility and verification

This page distinguishes the repository build toolchain from exact Android Gradle Plugin (AGP)/Gradle combinations exercised by consumer integration tests. A tested point is not a promise that every release in the surrounding range is supported.

## Project build configuration

The repository declares Kotlin Gradle Plugin `2.3.20`, targets Java 17 bytecode, and uses Gradle TestKit. CI runs the main build/test suite on JDK 17 and JDK 21.

## Explicitly tested Android combinations

| AGP | Gradle wrapper | Coverage |
|---|---|---|
| 8.7.3 | 8.9 | Variant task registration, merged/source-manifest provenance, variant-scoped source discovery, aggregate task behavior |
| 8.13.2 | 8.13 | Same multi-flavor assertions plus variant baseline isolation and deterministic aggregate quality-gate behavior |

These are verified points only. Do not infer compatibility for every AGP/Gradle pairing between them or for future major versions.

## Other consumer integration coverage

TestKit includes plain Gradle projects with Android-style sources, Android application/library/dynamic-feature variants, Java-only projects without the Kotlin plugin, multi-module builds, custom rules, configuration-cache reuse, first-run baseline creation, and Android multi-variant baseline/gate behavior.

## Runtime dependency isolation

ViewLint uses source parsing rather than Kotlin compiler PSI/FIR and does not require the consumer to apply the Kotlin plugin. This avoids unnecessary compiler implementation coupling; it is not a guarantee for every future Kotlin/Gradle combination.

## CI verification profiles

The repository workflow runs the static build/test matrix on JDK 17 and 21. Manual dispatch also supports selected-emulator and full-verification profiles. Runtime verification uses a self-hosted Linux runner labelled `android-emulator`; it is not assumed to exist on GitHub-hosted runners. The reusable action validates an online adb target before invoking the consumer-configured Gradle task. See [M7 CI and ecosystem integration](../architecture/M7_CI_ECOSYSTEM_INTEGRATION.md).

## Reporting and platform boundaries

Main includes variant-specific report metadata, merged-manifest input, source-manifest provenance, and variant-scoped source discovery. XML parsing does not claim to reproduce every AAPT2/runtime resource-selection behavior. Emulator execution and screenshot verification remain explicit opt-in workflows and require developer-controlled emulator infrastructure.

## Reporting a compatibility issue

Include ViewLint version/plugin ID, Gradle wrapper and JDK versions, AGP/Kotlin Gradle Plugin versions, project type, full error/stack trace, and a minimal reproduction where possible. Avoid claiming a version is verified unless a reproducible TestKit fixture or CI job covers that exact combination.
