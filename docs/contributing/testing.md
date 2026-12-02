# Testing guidelines

Use the Gradle wrapper and run tests with the JDK selected by the CI matrix. Static/unit/TestKit tests should remain runnable without an Android Emulator.

## Full repository verification

~~~bash
./gradlew clean check
./gradlew check --configuration-cache
~~~

## Module-focused tests

Run the relevant module test task while iterating:

~~~bash
./gradlew :viewlint-api:test
./gradlew :viewlint-core:test
./gradlew :viewlint-runtime:test
./gradlew :viewlint-analyzer:test
./gradlew :viewlint-gradle-plugin:test
~~~

## TestKit and AGP integration

The Gradle plugin module contains TestKit coverage for plugin application, task registration, Android variant behavior, baseline isolation, aggregate gate outcomes, configuration-cache behavior, and runtime task configuration. Keep fixtures isolated in temporary project directories and use the plugin-under-test classpath rather than depending on a published portal artifact.

Explicitly exercised Android compatibility pairs are AGP 8.7.3 + Gradle 8.9 and AGP 8.13.2 + Gradle 8.13. Do not infer support for untested combinations. See [compatibility](../engineering/compatibility.md).

## Rule and parser tests

For every rule change, add positive and negative fixtures plus boundary cases. Assert the rule ID, severity, confidence, evidence, remediation, and source location. Include malformed or ambiguous source cases where relevant. Synthetic fixtures are regression tests, not a production-wide accuracy benchmark.

## Runtime and visual tests

The runtime module uses deterministic fakes for ADB/process interactions and tests failure paths without requiring a live emulator. Visual tests should cover invalid images, hierarchy parsing, missing baselines, dimension mismatches, pixel thresholds, and correlation confidence.

A real emulator is still required for end-to-end acceptance of device discovery, install, launch, driver execution, screenshot/hierarchy capture, baseline comparison, and cleanup. Record the emulator image/API level, serial/target details, app artifact, scenario plan, and result artifacts. A green JVM/TestKit run is not a substitute for this validation.

## CI profiles

The repository workflow separates static-only verification from selected-emulator and full-verification profiles. The emulator profile requires a configured self-hosted runner and an online target; a skipped or unavailable emulator job is not evidence of runtime acceptance.

See [M5 runtime contract](../architecture/M5_RUNTIME_CONTRACT.md), [M6 visual verification](../architecture/M6_VISUAL_VERIFICATION.md), and [M7 CI integration](../architecture/M7_CI_ECOSYSTEM_INTEGRATION.md).
