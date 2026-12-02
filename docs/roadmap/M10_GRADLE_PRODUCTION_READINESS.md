# M10 — Gradle Production Readiness

**Status:** In progress  
**Scope:** M10-A through M10-F  
**Release policy:** This milestone does not publish an artifact, change the published version, create a tag, or create a GitHub release. Release actions require a separate explicit approval.

M10 hardens the existing ViewLint Gradle integration before the next public release. The authoritative remaining-work and exit criteria are tracked in [M10 closeout acceptance contract](M10_CLOSEOUT_ACCEPTANCE_CONTRACT.md). Implementation merged to a development branch is not acceptance evidence; every compatibility or runtime claim must be backed by an executed test or a recorded human review.

## M10-A — Gradle task architecture (P0)

- [x] Establish one project-level analysis task for non-Android builds.
- [x] Make public report and gate entry points lifecycle tasks rather than duplicate owners of the same report directory.
- [x] Separate report-only invocation from quality-gate failure enforcement.
- [x] Give each Android variant its own report and gate-result outputs.
- [x] Narrow Android variant task source inputs to AGP-selected source/resource providers and its merged manifest.
- [x] Close custom-rule URL classloaders after rule execution.
- [ ] Move policy evaluation itself fully behind the dedicated gate task; the current analysis artifact still contains the evaluated gate outcome for report metadata.
- [ ] Verify task graph behavior for project, Android application, and Android library consumers under TestKit.

## M10-B — Gradle reliability (P0)

- [x] Preserve configuration-cache TestKit coverage.
- [x] Add report-only and dedicated gate task behavior coverage.
- [x] Add parallel multi-module and second-run UP-TO-DATE TestKit coverage.
- [ ] Execute the complete JDK 17/21 CI matrix on the final PR head.
- [ ] Verify parallel Android variant execution and output isolation.
- [ ] Verify failure/recovery and configuration-cache reuse on the final task graph.
- [ ] Expand exact Gradle 8.x compatibility points only when a reproducible consumer fixture runs successfully.

## M10-C — Android compatibility (P0)

- [x] Retain AGP public variant/artifact API integration.
- [x] Retain application flavor/build-type coverage for AGP 8.7.3 + Gradle 8.9 and AGP 8.13.2 + Gradle 8.13.
- [x] Add Android library flavor/build-type report coverage.
- [ ] Execute the Android TestKit matrix on the final PR head.
- [ ] Verify manifest/resource/Kotlin source isolation for every exercised plugin type.
- [ ] Publish only the exact combinations exercised by CI in the compatibility matrix.

## M10-D — Rule accuracy and trust (P1)

- [x] Preserve the FF001–FF011 acceptance matrix and existing positive, negative, boundary, adversarial, and uncertainty contracts.
- [ ] Re-run all rule-specific fixtures and inspect failures on the final PR head.
- [ ] Review representative findings and recommendations against real Android repositories.
- [ ] Record human review dispositions and known false-positive/false-negative examples in [M10 rule review](../engineering/M10_RULE_REVIEW.md).
- [ ] Keep fixture counts separate from production precision/recall claims.

## M10-E — Runtime acceptance (P1)

- [ ] Run the hosted/self-hosted emulator acceptance workflow on a configured Android emulator runner.
- [ ] Verify APK installation and launch.
- [ ] Verify explicit scenario-driver execution and result reporting.
- [ ] Verify screenshot and UIAutomator hierarchy capture.
- [ ] Verify visual baseline comparison against known evidence.
- [ ] Verify cleanup after success, scenario failure, timeout, and launch/install failure.
- [ ] Attach reproducible evidence artifacts to the PR; do not infer acceptance from static CI.

## M10-F — Release engineering (P1)

- [ ] Verify Plugin Portal metadata and plugin marker without publishing.
- [ ] Review version and compatibility documentation against actual CI evidence.
- [x] Add deterministic JSON/HTML/SARIF snapshot generation to the CI artifact path.
- [ ] Promote the captured snapshots to checked-in golden fixtures and compare full output on subsequent runs.
- [ ] Validate the consumer sample and CI integration example from a clean checkout.
- [x] Draft task-behavior and migration notes in [M10 migration](../release/M10_MIGRATION.md).
- [ ] Complete release checklist and validate the migration note against the final accepted implementation.
- [ ] Keep publish, tag, and GitHub release actions outside M10 implementation unless separately approved.

## Acceptance rule

M10 is complete only when all P0 items pass on the final PR head, P1 evidence and human review are recorded, the PR checks are green, and the release documentation matches the tested behavior. A missing emulator runner is a pending acceptance item, not a pass.
