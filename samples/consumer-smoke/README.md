# Published ViewLint consumer smoke test

This is a standalone Gradle project. It resolves the published plugin marker from the
Gradle Plugin Portal rather than using includeBuild, TestKit's plugin-under-test
classpath, or repository-local module dependencies.

It checks consumer-facing plugin resolution, application, task registration, source
discovery, and report generation.

## Run from the repository root

    bash benchmarks/run_m16_consumer_smoke.sh

The script uses a fresh temporary GRADLE_USER_HOME by default, preventing cached plugin
artifacts from hiding a resolution or publication problem. Set
VIEWLINT_KEEP_GRADLE_USER_HOME=1 to retain that isolated home for debugging.

The consumer runs viewlintReport and verifies non-empty JSON, HTML, and SARIF outputs.
The fixture includes a manifest, XML layout, and Kotlin source file.

## Scope and limitations

- Uses the published io.github.dev-vikas-soni.viewlint:2.0.0 plugin coordinate.
- Does not build an Android APK or require an Android SDK; it validates the generic
  Gradle project path and source/report pipeline.
- It is not a substitute for AGP application/library variant integration tests.
- It does not claim emulator, screenshot, hierarchy, or runtime-driver acceptance.
- A passing smoke test proves this exact fixture and environment, not every Gradle,
  AGP, Kotlin, or Android project combination.
