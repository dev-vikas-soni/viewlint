> **Status on main:** M7 implementation is merged. Static CI profiles and evidence-packaging checks are distinct from exercising the reusable runtime action on a configured self-hosted emulator runner; that runtime-action validation remains pending.

# M7 — CI and ecosystem integration

## Verification profiles

ViewLint keeps static analysis as the default CI path and makes device execution explicit.

| Profile | Trigger | Runner | Work performed |
|---|---|---|---|
| Static-only | Push, pull request, schedule, or manual dispatch | GitHub-hosted Ubuntu | JDK 17/21 build, tests, static audit, benchmark reports |
| Selected-emulator | Manual dispatch | Self-hosted Linux runner labelled `android-emulator` | The caller-selected Gradle runtime task against one explicitly selected online emulator |
| Full-verification | Manual dispatch | Hosted + self-hosted jobs | Static matrix and selected-emulator runtime task |

The workflow never starts a device farm or silently assumes a hosted runner has an emulator. Configure a self-hosted runner with labels `self-hosted`, `linux`, `x64`, and `android-emulator`, Android platform-tools, and a booted local emulator. The runtime action accepts an explicit adb serial; if omitted, it requires exactly one online local emulator.

## Runtime configuration adapter

The plugin's `viewlintRuntimeConfig.emulatorSerial` can be supplied explicitly in the Gradle DSL or through the `ANDROID_SERIAL` environment variable. An explicit DSL value still takes precedence. The reusable composite action validates the selected adb target and exports `ANDROID_SERIAL` before invoking the configured Gradle task.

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

Use `.github/actions/viewlint-runtime` from a workflow after checkout. Inputs include the Gradle task, JDK version, optional emulator serial, artifact name, and artifact paths. The action checks that the adb device is online, runs only the requested task, and uploads reports even when the Gradle task fails.

This action is an integration adapter, not a device provisioner. It does not install Android system images, boot emulators, provision signing credentials, or modify app data beyond the configured ViewLint runtime task.

## Evidence artifacts

The workflow publishes static reports, test reports, M1 benchmark outputs, and runtime evidence as separate GitHub Actions artifacts. Runtime evidence includes the existing scenario JSON, screenshots, hierarchy XML, and optional baseline comparison output.

`scripts/package_viewlint_evidence.sh` writes:
- `evidence-manifest.sha256`: sorted SHA-256 entries for report files present at packaging time, with repository-relative paths
- `evidence-metadata.txt`: schema version, source commit, invoked task, Java environment, and Gradle wrapper marker

The manifest is integrity metadata, not a signature or attestation. Artifact retention is 14 days by default in the provided workflow/action; consumers can override artifact paths and names in their own workflows. Evidence may contain user data, so apply repository access and retention policies.

## Boundaries and acceptance

- Pull requests and pushes remain static-only; no emulator is required to contribute.
- Runtime CI is opt-in and uses an explicitly selected device.
- Static SARIF findings remain distinct from scenario outcomes and visual evidence.
- Missing runtime artifacts are not reported as successful verification.
- A self-hosted runner is an execution target, not a hosted device-farm service.
- M7 is complete when the static matrix, packaging tests, and workflow contract are green and the runtime action is exercised on a configured emulator runner.
- M5/M6 acceptance still separately requires emulator-backed execution and visual evidence; adding CI wiring does not retroactively satisfy those gates.
