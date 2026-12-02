# M7 — CI and ecosystem integration

> **Status:** The workflow contract and reusable runtime action are implemented. The hosted-emulator acceptance profile below is being added to exercise M5/M6 and the reusable M7 action end to end; release acceptance remains pending until that job has produced and verified emulator evidence.

## Verification profiles

ViewLint keeps static analysis as the default CI path and makes device execution explicit.

| Profile | Trigger | Runner | Work performed |
|---|---|---|---|
| Static-only | Push, pull request, schedule, or manual dispatch | GitHub-hosted Ubuntu | JDK 17/21 build, tests, static audit, benchmark reports |
| Selected-emulator | Manual dispatch | Self-hosted Linux runner labelled `android-emulator` | Caller-selected Gradle runtime task against one explicitly selected online emulator |
| Hosted-emulator | Manual dispatch | GitHub-hosted Ubuntu with a provisioned Android emulator | Builds the repository's smoke consumer, runs M5/M6 through the reusable M7 action, and verifies result JSON, screenshot integrity, and UI hierarchy |
| Full-verification | Manual dispatch | Hosted static matrix + hosted-emulator | Static matrix plus the hosted runtime and visual-evidence acceptance profile |

The self-hosted profile remains available for teams with a persistent emulator. The hosted profile provisions a disposable API 35 Google APIs x86_64 emulator and does not require repository-owned self-hosted infrastructure. Full-verification uses the hosted profile, so it does not wait for a separately configured self-hosted runner.

## Release acceptance smoke consumer

`samples/runtime-smoke` is a small Android application used only for integration acceptance. It has a visible activity label, one explicit ServiceLoader scenario driver, and a deterministic selected-scenario plan.

The hosted-emulator profile:

1. Builds the ViewLint shaded plugin artifact from this repository.
2. Builds the smoke APK and driver using the documented AGP 8.13.2 / Gradle 8.13 test point.
3. Invokes `viewlintRuntime` through `.github/actions/viewlint-runtime`, with the action provisioning the emulator.
4. Installs and launches the APK, executes the selected scenario driver, captures a screenshot and UIAutomator hierarchy, and performs normal session cleanup.
5. Runs `scripts/verify_runtime_smoke_evidence.py` to assert the scenario passed, the driver observation exists, the PNG is valid and matches its SHA-256, and the hierarchy contains the smoke activity label.

The smoke scenario proves the integration path works for this controlled sample. It is not a claim of exhaustive device, posture, font-scale, accessibility, or app-navigation coverage. A passing smoke run is one release gate, not a substitute for product-specific testing.

## Runtime configuration adapter

The plugin's `viewlintRuntimeConfig.emulatorSerial` can be supplied explicitly in Gradle DSL or through the `ANDROID_SERIAL` environment variable. An explicit DSL value still takes precedence.

Example consumer configuration:

```kotlin
viewlintRuntimeConfig {
    apkFile.set(layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk"))
    scenarioPlanFile.set(layout.projectDirectory.file("viewlint-selected-scenarios.json"))
    applicationId.set("com.example.app")
    captureVisualEvidence.set(true)
}
```

The selected plan and runtime driver providers remain project-owned. Pass the task that matches the consumer's setup through the workflow's `runtime_task` input; the default is `viewlintRuntime`. The task must be configured before dispatch. Do not put credentials or private app data in workflow inputs.

## Reusable action

Use `.github/actions/viewlint-runtime` from a workflow after checkout. Inputs include the Gradle task, JDK version, optional emulator serial, optional emulator provisioning, consumer working directory, Gradle executable, artifact name, and artifact paths.

- With `provision_emulator: false` (default), the action validates an already-online adb target and runs the configured task.
- With `provision_emulator: true`, the action uses `reactivecircus/android-emulator-runner` to provision a hosted emulator before running the task.

The action does not provision signing credentials or modify app data beyond the configured ViewLint runtime task. App uninstall remains opt-in in the runtime extension.

## Evidence artifacts

The workflow publishes static reports, test reports, M1 benchmark outputs, and runtime evidence as separate GitHub Actions artifacts. Runtime evidence includes the scenario result JSON, screenshots, hierarchy XML, and optional baseline comparison output.

`scripts/package_viewlint_evidence.sh` writes:
- `evidence-manifest.sha256`: sorted SHA-256 entries for report files present at packaging time, with repository-relative paths
- `evidence-metadata.txt`: schema version, source commit, invoked task, Java environment, and Gradle wrapper marker

The manifest is integrity metadata, not a signature or attestation. Artifact retention is 14 days by default in the provided workflow/action; consumers can override artifact paths and names in their own workflows. Evidence may contain user data, so apply repository access and retention policies.

## Boundaries and acceptance

- Pull requests and pushes remain static-only; no emulator is required to contribute.
- Runtime CI is opt-in and uses an explicitly selected or provisioned emulator.
- Static SARIF findings remain distinct from scenario outcomes and visual evidence.
- Missing runtime artifacts are not reported as successful verification.
- The hosted smoke profile exercises installation, launch, driver discovery/execution, screenshot capture, hierarchy capture, and cleanup for the controlled sample.
- M7 release acceptance requires the static matrix, packaging tests, workflow contract, and a passing run of the reusable runtime action on an emulator.
- M5/M6 acceptance still requires emulator-backed execution and visual evidence; unit tests alone do not satisfy those gates.
