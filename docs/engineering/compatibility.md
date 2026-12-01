# Compatibility and verification

This page distinguishes the project's build toolchain from combinations exercised by consumer integration tests. A tested point is not a promise that every release in the surrounding major-version range is supported.

## Project build configuration

The repository currently declares Kotlin Gradle Plugin `2.3.20`, sets Kotlin JVM target to Java 17, and sets Java compilation release to 17. The plugin module uses Gradle TestKit.

## Consumer integration coverage

The checked-in TestKit suite includes fixtures for:
- Applying the plugin to a plain Gradle project with Android-style source files.
- Android application and library-like project setups.
- Java-only projects (without applying the Kotlin plugin).
- Multi-module builds.
- Custom ViewLint rules.
- Configuration-cache reuse.

These fixtures verify plugin behavior under the Gradle runtime used by the repository's test execution. They do not constitute a complete Cartesian compatibility matrix across all AGP, Gradle, JDK, and Kotlin plugin versions.

## Runtime dependency isolation

ViewLint's analyzer uses lightweight Kotlin source parsing rather than Kotlin compiler PSI/FIR. The plugin build does not declare a Kotlin compiler embeddable dependency as a consumer runtime requirement. This avoids the specific classpath coupling that motivated the 1.1.1 stability work; it should not be generalized into a guarantee of compatibility with every future Kotlin/Gradle combination.

## Reporting compatibility

The 1.1.1 release preserves built-in rules FF001–FF011, the public custom-rule SPI, baseline/quality-gate behavior, and Console/JSON/HTML/SARIF reporting as described in the changelog.

## How to report a compatibility issue

Include:
- ViewLint version and plugin ID.
- Gradle wrapper version and JDK version.
- AGP and Kotlin Gradle Plugin versions, if applied.
- Whether the project is Android application, Android library, Java-only, or multi-module.
- Full error and stack trace.
- A minimal reproducible project where possible.

Avoid claiming a version is verified unless a reproducible TestKit fixture or CI job covers that exact combination.
