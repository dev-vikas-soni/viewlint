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
- [ ] Root-cause grouping across multiple findings.
- [ ] Evidence-aware affected-configuration inference from scenario plans/runtime results.
- [ ] Baseline-aware before/after report comparison and explicit risk delta.
- [ ] Golden HTML/JSON/SARIF report fixtures and CI quality thresholds for guidance completeness.
- [ ] Human review of every rule recommendation against positive, negative, and boundary examples.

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
