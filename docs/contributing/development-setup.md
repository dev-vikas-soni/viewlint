# Development setup

## Prerequisites

- JDK 17 or JDK 21 for the repository CI matrix.
- Git.
- Use the checked-in Gradle wrapper; do not install or select a different Gradle version for routine builds.
- Android SDK platform-tools and a booted local Android Emulator only when validating the opt-in runtime path.

The plugin targets Java 17 bytecode. Exact tested AGP/Gradle pairs are listed in [compatibility](../engineering/compatibility.md).

## Clone and build

~~~bash
git clone https://github.com/dev-vikas-soni/viewlint.git
cd viewlint
./gradlew clean check
~~~

Run the configuration-cache verification as a separate check:

~~~bash
./gradlew check --configuration-cache
~~~

## Module layout

- :viewlint-api — public rule and finding contracts.
- :viewlint-core — static engine, scenario planning, reporting, baselines, and gates.
- :viewlint-runtime — runtime contracts, local ADB adapter, scenario execution, screenshot/hierarchy evidence.
- :viewlint-analyzer — manifest, XML, and Compose analysis.
- :viewlint-gradle-plugin — plugin entry point, extensions, Gradle tasks, and AGP integration.
- :samples:custom-rules — custom-rule provider example.

## Optional emulator setup

The static build and test suite do not require an emulator. To validate runtime behavior:

1. Install Android SDK platform-tools and create/start a local Android Emulator.
2. Confirm adb devices reports exactly the intended target as device state.
3. Build an APK for the application variant being tested.
4. Prepare a selected M4 scenario-plan JSON file.
5. Provide a ScenarioDriver implementation through the runtime driver dependency configuration.
6. Configure the APK/application ID, scenario plan, and explicit emulator serial in viewlintRuntimeConfig.
7. Run the explicit runtime task and inspect its result JSON, logs, cleanup diagnostics, and (if enabled) visual artifacts.

Do not use a personal device or production app data for automated experiments without appropriate authorization. Runtime tasks install the configured APK; uninstall-after-run is disabled by default.

See [runtime contract](../architecture/M5_RUNTIME_CONTRACT.md), [visual evidence](../architecture/M6_VISUAL_VERIFICATION.md), and [testing](testing.md).
