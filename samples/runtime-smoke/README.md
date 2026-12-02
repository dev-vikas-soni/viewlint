# ViewLint Runtime Smoke Consumer

This small Android application exists to exercise the opt-in runtime path in CI. It is not a production app or a UI test suite.

The app exposes a single launcher activity with a stable visible label. A Java `ScenarioDriver` is registered through `META-INF/services` and executes the deterministic scenario plan in `runtime-smoke-scenario-plan.json`.

## Local preparation

From the repository root:

```bash
./gradlew :viewlint-gradle-plugin:shadowJar
mkdir -p build/runtime-smoke
cp viewlint-gradle-plugin/build/libs/viewlint-gradle-plugin-*.jar build/runtime-smoke/viewlint-runtime-plugin.jar
```

Use JDK 17, Android SDK platform/build tools 35, Gradle 8.13, and an Android API 35 emulator. Then build the consumer:

```bash
gradle -p samples/runtime-smoke :app:assembleDebug :app:runtimeSmokeDriverJar
```

Boot one emulator and run:

```bash
ANDROID_SERIAL=emulator-5554 gradle -p samples/runtime-smoke :app:viewlintRuntime
```

The runtime task installs and launches the APK, executes the registered driver, captures a screenshot and UIAutomator hierarchy, and force-stops the app during cleanup. Uninstall remains disabled.

## Evidence validation

The runtime result is written to:

```text
samples/runtime-smoke/app/build/reports/viewlint/runtime/project/runtime-results.json
```

Visual evidence is written beside it under `visual/`. Validate the result, screenshot digest, and hierarchy label with:

```bash
python3 scripts/verify_runtime_smoke_evidence.py samples/runtime-smoke/app/build/reports/viewlint/runtime/project/runtime-results.json
```

The workflow can provision a disposable emulator by manually dispatching `.github/workflows/viewlint.yml` with `verification_mode=hosted-emulator`. The `full-verification` profile runs the static matrix and hosted-emulator acceptance. The self-hosted selected-emulator profile remains separately available.

A passing smoke run validates the integration plumbing for this controlled scenario only. It does not establish general UI correctness, adaptive-layout coverage, accessibility compliance, or behavior on foldables and physical devices.
