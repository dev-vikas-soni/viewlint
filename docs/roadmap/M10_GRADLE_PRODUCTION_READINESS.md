# M10 — Gradle Production Readiness

**Status:** Complete; ViewLint 2.0.0 published December 2, 2026.  
**Scope:** M10-A through M10-F.  
**Release record:** [ViewLint 2.0.0 checklist](../release/V2.0.0_RELEASE_CHECKLIST.md).

M10 hardens ViewLint's Gradle integration for production consumers. It establishes clear task ownership, separates report generation from quality-gate policy, strengthens Gradle/AGP integration tests, records rule-review evidence, and prepares the 2.0.0 release. Publication is complete. Optional live-emulator acceptance remains a separate environment-dependent validation item.

## M10-A — Gradle task architecture — PASSED

- [x] Establish one project-level analysis task for non-Android builds.
- [x] Make public report and gate entry points lifecycle tasks rather than duplicate owners of the same report directory.
- [x] Separate report-only invocation from quality-gate failure enforcement.
- [x] Give each Android variant its own report and gate-result outputs.
- [x] Narrow Android variant task source inputs to AGP-selected source/resource providers and its merged manifest.
- [x] Close custom-rule URL classloaders after rule execution.
- [x] Move quality-gate policy evaluation behind dedicated project/variant gate tasks.
- [x] Verify task graph behavior and report-only/gate semantics with TestKit.

## M10-B — Gradle reliability — PASSED

- [x] Preserve configuration-cache TestKit coverage.
- [x] Cover report-only and dedicated gate task behavior.
- [x] Cover parallel multi-module and second-run UP-TO-DATE TestKit behavior.
- [x] Execute the final release-head CI matrix on JDK 17 and JDK 21.
- [x] Verify configuration-cache reuse and task output ownership on the accepted task graph.

## M10-C — Android compatibility — PASSED FOR DOCUMENTED TEST POINTS

- [x] Retain AGP public variant/artifact API integration.
- [x] Cover Android application and library variants, flavors, and build types.
- [x] Verify the exact combinations listed in [compatibility notes](../engineering/compatibility.md).
- [x] Verify manifest/resource/Kotlin source scoping for exercised plugin types.
- [x] Document tested points without claiming untested combinations.

## M10-D — Rule accuracy and trust — PASSED FOR DOCUMENTED SCOPE

- [x] Preserve the FF001–FF011 acceptance matrix and positive, negative, boundary, adversarial, and uncertainty contracts.
- [x] Re-run rule-specific fixtures on JDK 17 and JDK 21.
- [x] Review representative findings and recommendations against pinned Android repositories.
- [x] Record human review dispositions and known limitations in [M10 rule review](../engineering/M10_RULE_REVIEW.md).
- [x] Keep fixture counts separate from production precision/recall claims.

## M10-E — Runtime acceptance — SEPARATE VALIDATION

- [ ] Run the runtime smoke sample on a developer-controlled emulator.
- [ ] Verify APK installation, launch, explicit scenario-driver execution, and result reporting.
- [ ] Verify screenshot and UIAutomator hierarchy capture.
- [ ] Verify visual baseline comparison against known evidence.
- [ ] Verify cleanup after success, scenario failure, timeout, and launch/install failure.
- [ ] Execute the reusable runtime action on a configured self-hosted emulator runner.
- [ ] Attach reproducible evidence artifacts.

These checks are not implied by the merged implementation, static CI, or successful publication. They remain post-release validation work.

## M10-F — Release engineering — PASSED

- [x] Verify plugin validation; `:viewlint-gradle-plugin:validatePlugins` completed with zero errors.
- [x] Verify plugin marker, POM, Gradle module metadata, and runtime artifact packaging.
- [x] Verify consumer samples and documented compatibility points.
- [x] Check in deterministic JSON, HTML, and SARIF report goldens and compare writer output.
- [x] Complete migration and release notes.
- [x] Merge M10 implementation to `main`.
- [x] Publish plugin version 2.0.0 to the Gradle Plugin Portal.
- [x] Create and push annotated Git tag `v2.0.0`.

## Milestone closeout

M10 implementation and the ViewLint 2.0.0 release are complete. The only outstanding item in this document is live emulator-backed acceptance of the optional runtime workflow. Track it independently; do not describe it as passed until the documented procedure has been executed and evidence reviewed.
