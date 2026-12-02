# M9 — Actionable Report Intelligence

## Product objective

Make a ViewLint report directly useful to an Android engineer: identify the matched source pattern, explain its likely cause and user-facing risk, recommend a safe direction for change, and provide a concrete verification checklist.

## Architecture

```text
Static analyzers
      |
      v
ViewlintFinding (source evidence, rule ID, confidence, priority)
      |
      v
FindingInsightEngine (deterministic rule catalog)
      |
      +---- HTML finding details
      +---- JSON per-finding insight object
      +---- future console/SARIF/CI consumers
```

The insight engine is deterministic and lives in viewlint-core. It does not change the public ViewlintFinding contract, does not require network access, and does not introduce an LLM dependency. The engine is intentionally evidence-bounded: known built-in rules receive reviewed guidance; unknown/custom rule IDs preserve provider remediation and receive conservative fallback language.

## Insight contract

Each enriched finding exposes:

- `rootCause`: the source pattern represented by the matched rule.
- `userImpact`: a plausible impact, qualified as a risk rather than an observed defect.
- `recommendedAction`: a concrete engineering direction, not an unconditional patch.
- `verificationSteps`: suggested manual/device/UI-test checks.
- `affectedConfigurations`: relevant dimensions to review.

## Initial implementation scope

- [x] Deterministic guidance for FF001–FF011.
- [x] Conservative fallback for unknown/custom rules.
- [x] HTML rendering of root cause, impact, recommended action, verification steps, and configurations.
- [x] JSON per-finding `insight` object while preserving existing finding fields.
- [x] Unit tests for built-in rule coverage and fallback behavior.
- [x] Reporting tests asserting the new report content.
- [x] Console output integration.
- [x] SARIF insight properties; source region improvements remain follow-up.
- [x] Additive deterministic root-cause grouping across multiple findings; individual findings remain intact.
- [x] Additive evidence-aware configuration inference with distinct potential/planned/selected/executed/passed/failed/skipped states.
- [x] Additive before/after finding comparison with severity-weighted risk delta and new/resolved/escalated/de-escalated classifications.
- [x] CI-executed deterministic insight completeness/catalog tests.
- [x] Additive report-level root-cause groups, evidence-aware configuration states, and optional baseline risk deltas in HTML, JSON, and SARIF.
- [x] Cross-format report integration tests assert evidence semantics and deterministic repeated serialization.
- [ ] Whole-output HTML/JSON/SARIF golden digests and JSON/SARIF structural compatibility checks are being added in the M9 acceptance follow-up.
- [ ] Human review/sign-off of every rule recommendation against positive, negative, and boundary examples (tracked in the review matrix; requires reviewer action).

## Guardrails

1. Never represent a heuristic finding as proof of a runtime defect.
2. Never claim a configuration was tested unless execution evidence says it was executed.
3. Do not generate code fixes from generic rule metadata alone.
4. Do not infer impact for unknown custom rules.
5. Keep static findings, scenario plans, executed scenarios, screenshot comparisons, and accessibility assertions separate.
6. Preserve existing report fields and schema compatibility for current JSON consumers.
7. Recommendations must acknowledge intentional constraints and custom design-system behavior where applicable.

## Acceptance criteria

- Every built-in rule ID has a non-empty, reviewed root cause, user-impact statement, recommended action, and at least one verification step.
- Unknown rules preserve their provider-supplied remediation and do not receive fabricated impact claims.
- HTML escapes all insight strings and remains offline/self-contained.
- JSON output remains valid and includes deterministic insight data.
- Existing report metadata, findings, baseline, score, and quality-gate fields remain available.
- Unit and report tests cover all rule IDs, fallback behavior, escaping, and serialization.
- CI runs the core and plugin test suites; any unsupported validation environment is documented rather than inferred as passing.

## Follow-up direction

After the initial deterministic catalog is validated, extend the model with evidence-backed grouping, root-cause clusters, module/file aggregation, baseline deltas, and scenario-plan correlation. AI-assisted explanations may be explored later as an optional layer, but deterministic evidence and guardrails remain authoritative.


## M9 follow-up implementation notes

The follow-up APIs are additive and do not change the public finding model or existing report schema:

- FindingRootCauseGrouper groups by deterministic insight root-cause text, with stable IDs and sorted file/rule summaries. It never suppresses findings.
- EvidenceAwareConfigurationInference accepts explicit scenario evidence. A configuration without evidence remains POTENTIAL; it is never reported as executed or passed.
- ReportRiskDeltaAnalyzer compares stable finding signatures and severity changes, returning before/after weighted risk totals and new/resolved/escalated/de-escalated counts.
- FindingInsightQualityGate validates required insight fields and verification/configuration checklists. Unit tests exercise the built-in catalog and deterministic output and run through the existing core test task.

The aggregate group, inferred-configuration, and risk-delta models are derived by ReportIntelligenceBuilder and emitted in HTML, JSON, and run-level SARIF properties. Source-derived configurations remain POTENTIAL unless scenario evidence advances them; risk deltas are unavailable unless a prior finding set is supplied. Individual findings remain intact. The M9 acceptance follow-up adds whole-output golden digests and structural JSON/SARIF compatibility checks. A source-level recommendation review is documented separately; independent human validation of positive, negative, and boundary examples remains a required sign-off gate.
