# M10 CI validation contract

This document records the automated validation that must be observed on the M10 pull request before merge.

## Pull-request checks

The `Viewlint CI` workflow runs for pull requests targeting `main` or `master`. Its static job uses a JDK matrix (17 and 21) and executes:

```bash
./gradlew check viewlint
```

The job also validates the evidence-packaging scripts and uploads test results and ViewLint reports as workflow artifacts.

A successful workflow run is required on the latest PR head before merging. A missing status is not a passing status.

## Runtime verification

The selected-emulator job is a separate, manually dispatched verification path that requires a self-hosted runner labelled `android-emulator`. Static PR checks do not prove emulator installation, scenario execution, screenshot capture, hierarchy capture, visual comparison, or runtime cleanup.

Those runtime acceptance claims must remain open until the selected-emulator workflow produces and uploads the corresponding evidence.

## Evidence discipline

- Record the exact PR head SHA associated with the successful CI run.
- Inspect both JDK matrix jobs; do not infer success from a single job.
- Treat missing, skipped, pending, or cancelled required checks as incomplete validation.
- Do not publish, tag, or release ViewLint 2.0.0 as part of this CI trigger commit.
