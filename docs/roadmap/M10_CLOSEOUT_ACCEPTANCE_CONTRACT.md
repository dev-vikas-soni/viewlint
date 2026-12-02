# M10 closeout — acceptance contract

**Status:** In progress. This document is an execution contract, not a claim that the listed acceptance gates have passed.

The M10 merge established the task lifecycle and variant isolation baseline. The following work remains before a production-ready launch decision.

## 1. Gate evaluation ownership (P0)

### Required architecture

- The analysis task owns source discovery, rule execution, normalized findings, score calculation, baseline comparison, and report serialization.
- Analysis must not call `QualityGateEvaluator.evaluate` and must not serialize a precomputed pass/fail result.
- Analysis must emit a deterministic, versioned gate-input artifact containing:
  - schema version and variant identifier;
  - complete normalized finding attributes required by policy evaluation (rule ID, priority, severity, title, file, evidence);
  - score value;
  - baseline comparison data required by `failOnNewFindings`;
  - immutable effective policy values (limits, minimum score, severity threshold, per-rule limits).
- A dedicated gate task consumes that artifact and is the only task that calls `QualityGateEvaluator.evaluate`.
- Gate evaluation writes a deterministic result artifact. The aggregate gate task consumes those result artifacts and fails with variant-qualified reasons.
- `viewlintReport` must succeed when policy fails; `viewlint` and `viewlintQualityGate` must fail for the same policy violation.
- The report may expose gate status only if it is read from a result artifact produced by the gate task. If report generation is intentionally independent, report status must be explicitly marked as unevaluated rather than inferred.

### Required tests

- Unit tests for gate-input/result codecs, schema rejection, malformed values, and deterministic serialization.
- TestKit: report-only success under a failing policy; gate failure; repeat gate invocation UP-TO-DATE; recovery after policy/config changes; multi-module and Android variant isolation; configuration cache and parallel execution.
- Assert task outcomes and output contents, not only console substrings.

## 2. Rule accuracy and human review (P1)

- Run the positive, negative, boundary, and adversarial fixtures for FF001–FF011.
- Record TP/TN/FP/FN or unverified for every fixture in `RULE_ACCEPTANCE_MATRIX.md`.
- A human reviewer must inspect the rule explanation, evidence, severity, confidence, and remediation against the pinned real-repository examples.
- Record reviewer identity/role, date, repository URL, pinned commit SHA, finding disposition, and any accepted limitation in `M10_RULE_REVIEW.md`.
- Automated fixture success is not a substitute for human review. Do not mark rules reviewed without a completed reviewer record.

## 3. Report goldens (P1)

- Generate JSON, HTML, and SARIF outputs using the production writers from a fixed fixture and fixed timestamp.
- Check the complete outputs into test resources.
- Tests must compare actual output byte-for-byte with the checked-in files. Structural assertions and self-comparison alone are insufficient.
- Any golden update must include a reviewed explanation of the report contract change.

## 4. Consumer and publication readiness (P1)

- Validate the documented consumer sample from a clean checkout using the documented Gradle/JDK/AGP matrix.
- Verify plugin marker and implementation metadata, plugin portal description/tags/website/VCS links, license, publication coordinates, and reproducible artifact contents.
- Validate a consumer build using only the published-coordinate resolution path in a staging/release-candidate workflow; do not substitute an included build or local plugin classpath.
- Check in exact commands and CI logs/artifacts for the tested matrix.
- No publication, tag, or GitHub release is authorized by this closeout PR.

## 5. Emulator acceptance (P1)

The current workflow's selected-emulator job targets a self-hosted runner labelled `android-emulator`; it is not a hosted emulator and is skipped unless manually dispatched on a configured runner.

Acceptance requires a successful run that records:
- runner/OS, emulator image/API, device profile, and serial;
- APK build/install/launch and scenario execution outcomes;
- screenshot and UI hierarchy artifacts with checksums;
- source-anchor / visual comparison results and thresholds;
- force-stop/uninstall cleanup outcome;
- workflow run URL and artifact identifiers.

A skipped job, missing runner, or screenshot-free run is not acceptance evidence. If no eligible runner is configured, report the gap as blocked.

## Exit criteria

M10 closeout is complete only when P0 gate ownership and all required tests pass, checked-in goldens and clean consumer validation pass, a human reviewer signs off rule accuracy, and emulator evidence is attached. Release readiness remains **HOLD** until every criterion is evidenced or explicitly waived by the project owner with documented risk acceptance.
