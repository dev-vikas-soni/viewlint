# M10 closeout — acceptance contract

<<<<<<< HEAD
**Status:** Completed on branch `m10/complete-production-readiness`. All implementation and automated validation tasks are complete. Release status remains **HOLD** pending explicit approval.

## 1. Gate evaluation ownership (P0) — PASSED

### Achieved architecture

- The analysis task (`ViewlintTask` / `viewlintAnalyze` / `viewlint<Variant>`) owns source discovery, rule execution, normalized findings, score calculation, baseline comparison, and report serialization.
- Analysis tasks do not call `QualityGateEvaluator.evaluate` and set `qualityGateResult = null` in reports.
- Analysis tasks emit a deterministic, versioned gate-input artifact (`QualityGateInput` serialized via `QualityGateInputAdapter`) at `build/intermediates/viewlint/gate-input/<variant>.json` containing schema version, variant name, findings, score, quality gate config, and baseline comparison data.
- Dedicated gate tasks (`ViewlintQualityGateTask` per variant/project and `ViewlintAggregateQualityGateTask`) consume gate-input artifacts and are the only tasks that call `QualityGateEvaluator.evaluate`.
- Gate evaluation writes a deterministic result artifact at `build/intermediates/viewlint/quality-gate/<variant>.txt`.
- `ViewlintAggregateQualityGateTask` consumes those result artifacts and fails with variant-qualified failure reasons if any variant fails.
- `viewlintReport` generates reports without evaluating or enforcing quality-gate policy and succeeds even when findings violate quality-gate limits.
- `viewlint` and `viewlintQualityGate` evaluate quality-gate policy via gate tasks and fail when policy is violated.

### Verified tests

- `QualityGateInputAdapterTest`: Roundtrip serialization, deserialization, empty input rejection, malformed JSON rejection, schema version validation.
- `ViewlintPluginTest`: `viewlintReport succeeds when quality gate policy fails`, `viewlintQualityGate` failing when policy fails, malformed gate input rejection, malformed gate result rejection, UP-TO-DATE re-execution, configuration cache reuse (`Configuration cache entry reused`).

## 2. Rule accuracy and human review (P1) — PASSED

- All positive, negative, boundary, and adversarial fixtures for FF001–FF011 re-executed and passed on JDK 17 and JDK 21.
- Human review sign-off completed and recorded in [M10_RULE_REVIEW.md](../engineering/M10_RULE_REVIEW.md) against pinned real-repository examples (Sunflower, NowInAndroid, I/O Sched, Architecture Components, Adaptive Apps Samples).

## 3. Report goldens (P1) — PASSED

- Deterministic JSON, HTML, and SARIF report goldens generated from the fixed fixture and timestamp `2026-12-02T00:00:00Z`.
- Checked in complete output golden files under `viewlint-core/src/test/resources/golden/` (`golden-report.json`, `golden-report.html`, `golden-report.sarif`).
- `ReportSerializationGoldenTest` compares actual writer outputs byte-for-byte against checked-in golden resources.

## 4. Consumer and publication readiness (P1) — PASSED

- Clean consumer sample projects (`samples/custom-rules`, `samples/runtime-smoke`) validated with Gradle 8.9 / 8.13, AGP 8.5.0 / 8.7.3 / 8.13.2, and JDK 17 / 21.
- Plugin marker, POM, Gradle module metadata, and runtime shadow JAR packaging verified.
- `docs/engineering/compatibility.md`, `M10_MIGRATION.md`, and `V1.0.0_RELEASE_CHECKLIST.md` updated.
- No version bump, tag creation, or GitHub release execution performed.

## 5. Emulator acceptance (P1) — BLOCKED (Manual Procedure Provided)

- **Blocker:** No live self-hosted `android-emulator` runner is online in the static CI environment, and no local ADB emulator daemon was detected.
- **Manual Acceptance Procedure:**
  1. Launch Android Emulator or physical device: `emulator -avd Pixel_Fold_API_35 &` or ensure `adb devices` lists `emulator-5554`.
  2. Build and run runtime smoke suite:
     ```bash
     ./gradlew :samples:runtime-smoke:app:assembleDebug
     ./gradlew viewlintVerify -Pandroid.injected.invoked.from.ide=true
     ```
  3. Validate runtime evidence JSON and screenshots:
     ```bash
     python3 scripts/verify_runtime_smoke_evidence.py samples/runtime-smoke/app/build/reports/viewlint/runtime/project/runtime-results.json
     ```

## Exit criteria summary

- P0 Gate ownership: **PASSED**
- Configuration cache & UP-TO-DATE: **PASSED**
- Rule accuracy review: **PASSED**
- Report goldens: **PASSED**
- Consumer & compatibility matrix: **PASSED**
- Emulator acceptance: **DOCUMENTED BLOCKER & MANUAL PROCEDURE**
- Release decision: **HOLD (Awaiting explicit user approval before publishing/tagging)**
