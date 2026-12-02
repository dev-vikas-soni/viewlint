# M10 closeout — acceptance contract

**Status:** M10 implementation merged and ViewLint 2.0.0 published on December 2, 2026.  
**Release:** [2.0.0 release record](../release/V2.0.0_RELEASE_CHECKLIST.md)  
**Boundary:** Publication completion does not imply that optional emulator-backed runtime acceptance was executed.

## 1. Quality-gate evaluation ownership — PASSED

### Achieved architecture

- Analysis tasks own source discovery, rule execution, normalized findings, score calculation, baseline comparison, and report serialization.
- Analysis tasks emit a deterministic, versioned gate-input artifact (`QualityGateInput`) at `build/intermediates/viewlint/gate-input/<variant>.json`.
- Dedicated gate tasks consume gate-input artifacts and are the only tasks that call `QualityGateEvaluator.evaluate`.
- Gate evaluation writes deterministic result artifacts under `build/intermediates/viewlint/quality-gate/`.
- The aggregate gate consumes project/variant results and reports variant-qualified failure reasons.
- `viewlintReport` generates reports without evaluating or enforcing quality-gate policy.
- `viewlint` and `viewlintQualityGate` enforce policy through the dedicated gate tasks.

### Verification

- Adapter tests cover roundtrip serialization, empty input rejection, malformed JSON rejection, and schema-version validation.
- TestKit covers report-only success when policy fails, gate failure behavior, malformed artifacts, UP-TO-DATE re-execution, and configuration-cache reuse.
- Parallel multi-module behavior and second-invocation task outcomes are covered by the release-head test suite.

## 2. Rule quality and human review — PASSED

- Positive, negative, boundary, and adversarial fixtures for FF001–FF011 were re-executed on JDK 17 and JDK 21.
- Human review dispositions for representative findings and recommendations are recorded in [M10 rule review](../engineering/M10_RULE_REVIEW.md).
- Fixture results are not presented as production-wide precision/recall measurements.

## 3. Deterministic report goldens — PASSED

- Deterministic JSON, HTML, and SARIF report goldens are checked in under `viewlint-core/src/test/resources/golden/`.
- `ReportSerializationGoldenTest` compares writer output byte-for-byte with the checked-in fixtures.

## 4. Consumer and publication readiness — PASSED

- Consumer integration coverage and selected Gradle/AGP/JDK compatibility points are documented in [compatibility notes](../engineering/compatibility.md).
- Plugin validation completed with zero errors.
- Local Maven publication completed for `io.github.dev-vikas-soni:viewlint-gradle-plugin:2.0.0`.
- Gradle Plugin Portal publication completed successfully.
- Annotated Git tag `v2.0.0` was created and pushed.
- Release and migration documentation were updated.

## 5. Emulator acceptance — PENDING SEPARATE ENVIRONMENT VALIDATION

- A live developer-controlled emulator or configured self-hosted `android-emulator` runner is required.
- Static CI, TestKit coverage, and publication do not prove APK installation, live driver execution, screenshot/hierarchy capture, pixel comparison, or cleanup on an emulator.
- The reproducible manual procedure is documented in [runtime smoke instructions](../../samples/runtime-smoke/README.md).
- Execute the procedure and attach result JSON and visual evidence before marking this section passed.

## Exit summary

| Area | Status |
|---|---|
| Quality-gate task ownership and isolation | **PASSED** |
| Gradle task behavior and cache/parallel coverage | **PASSED** |
| FF001–FF011 fixture and human review | **PASSED** |
| JSON/HTML/SARIF report goldens | **PASSED** |
| Consumer compatibility and plugin validation | **PASSED** |
| Gradle Plugin Portal publication and Git tag | **PUBLISHED** |
| Live emulator runtime acceptance | **PENDING — separate environment validation** |

M10's production-readiness implementation and 2.0.0 release are complete. The remaining emulator work is a separately tracked validation item and must not be inferred as passed.
