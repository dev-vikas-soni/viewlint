# M9 Human Recommendation Review Matrix

## Purpose
Record human review of the deterministic recommendation catalog for FF001–FF011. Automated completeness and determinism tests are necessary but do not count as human approval.

## Review protocol
For each rule, inspect the rule implementation, representative source examples, and generated recommendation. Review at least:
1. Positive example: the rule correctly identifies the intended source pattern.
2. Negative example: a nearby safe/adaptive pattern should not receive misleading advice.
3. Boundary example: intentional fixed sizing, custom design-system abstractions, parent constraints, or product-specific exceptions are considered.
4. Recommended action: does not prescribe a blind mechanical replacement.
5. Verification steps: distinguish a planned configuration from one actually tested.

## Sign-off status

| Rule | Positive | Negative | Boundary | Reviewer | Status |
|---|---|---|---|---|---|
| FF001 | Pending | Pending | Pending | Pending | Not reviewed |
| FF002 | Pending | Pending | Pending | Pending | Not reviewed |
| FF003 | Pending | Pending | Pending | Pending | Not reviewed |
| FF004 | Pending | Pending | Pending | Pending | Not reviewed |
| FF005 | Pending | Pending | Pending | Pending | Not reviewed |
| FF006 | Pending | Pending | Pending | Pending | Not reviewed |
| FF007 | Pending | Pending | Pending | Pending | Not reviewed |
| FF008 | Pending | Pending | Pending | Pending | Not reviewed |
| FF009 | Pending | Pending | Pending | Pending | Not reviewed |
| FF010 | Pending | Pending | Pending | Pending | Not reviewed |
| FF011 | Pending | Pending | Pending | Pending | Not reviewed |

## Acceptance gate
M9 human-review acceptance remains pending until each row has a named reviewer, evidence links or fixture references, and an explicit approved/revision-required decision. Do not mark this matrix complete based only on CI success.

Unknown/custom rule fallback is reviewed separately: provider remediation must be preserved and impact must remain explicitly unknown unless the custom rule supplies evidence-backed context.
