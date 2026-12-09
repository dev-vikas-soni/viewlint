> **Status on main:** M7 implementation is merged. Static CI profiles and evidence-packaging checks are distinct from exercising the reusable runtime action on a configured self-hosted emulator runner; that runtime-action validation remains pending.

# M7 — CI and ecosystem integration

> **Status:** The static CI workflow, evidence packaging, and reusable runtime action are implemented. Device execution is opt-in and requires an explicitly selected, already-online emulator.

## Verification profiles

ViewLint keeps static analysis as the default CI path and makes device execution explicit.

| Profile | Trigger | Runner | Work performed |
|---|---|---|---|
| Static-only | Push, pull request, schedule, or manual dispatch | GitHub-hosted Ubuntu | JDK 17/21 build, tests, static audit, benchmark reports |
| Hosted runtime acceptance | Pull request, push to main, or full-verification dispatch | GitHub-hosted Ubuntu with a provisioned API 35 Google APIs emulator | Builds the runtime smoke consumer, executes one registered scenario, captures screenshot/hierarchy, and verifies checksums, source correlation, and cleanup |
| Selected-emulator | Manual dispatch | Self-hosted Linux runner labelled `android-emulator` | Caller-selected Gradle runtime task against one explicitly selected online emulator |
| Full-verification | Manual dispatch | Hosted static matrix + hosted API 35 emulator | JDK 17/21 static matrix plus the reproducible hosted runtime acceptance job |

The hosted runtime profile provisions a controlled API 35 emulator for the repository's smoke consumer, so release acceptance no longer depends on an unavailable self-hosted runner. The separate self-hosted profile remains available for consumer-specific runtime tasks and persistent emulator fleets.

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
- With `provision_emulator: true`, the action uses `reactivecircus/android-emulator-runner` to provision an emulator. M17 enables this mode for the repository's controlled API 35 runtime smoke on pull requests, pushes to main, and full-verification dispatches.

The `samples/runtime-smoke` app is a controlled integration fixture exercised by the hosted API 35 runtime acceptance job. A green job proves only the checked-in scenario and evidence pipeline; it does not imply broad device or application compatibility.

The action does not provision signing credentials or modify app data beyond the configured ViewLint runtime task. App uninstall remains opt-in in the runtime extension.

## Evidence artifacts

The workflow publishes static reports, test reports, M1 benchmark outputs, and runtime evidence as separate GitHub Actions artifacts when the corresponding task is run. Runtime evidence includes the scenario result JSON, screenshots, hierarchy XML, and optional baseline comparison output.

`scripts/package_viewlint_evidence.sh` writes:
- `evidence-manifest.sha256`: sorted SHA-256 entries for report files present at packaging time, with repository-relative paths
- `evidence-metadata.txt`: schema version, source commit, invoked task, Java environment, and Gradle wrapper marker

The manifest is integrity metadata, not a signature or attestation. Artifact retention is 14 days by default in the provided workflow/action; consumers can override artifact paths and names in their own workflows. Evidence may contain user data, so apply repository access and retention policies.

## Boundaries and acceptance

- Pull requests and pushes run the static JDK 17/21 matrix and a separate controlled API 35 runtime smoke; the ordinary `check` task remains emulator-free.
- Downstream application runtime verification remains opt-in and uses an explicitly selected emulator.
- The optional selected-emulator profile remains available on a configured self-hosted runner.
- Static SARIF findings remain distinct from scenario outcomes and visual evidence.
- Missing, skipped, or cancelled runtime artifacts are not reported as successful verification.
- M7 acceptance requires both the static/evidence-packaging checks and the hosted API 35 runtime smoke; the two results are reported separately.
