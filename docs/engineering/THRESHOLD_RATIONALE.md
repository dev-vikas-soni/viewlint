# Static-analysis heuristic rationale and evidence limits

## Purpose

This page records design considerations for heuristic thresholds used during earlier ViewLint rule development. It is not a normative Android/Material specification and must not be used as a substitute for reading the current analyzer implementation and rule tests.

The previous version stated that every threshold was grounded in Android Platform Guidelines, Material Design 3, or Android Accessibility Guidelines. That statement was too broad and is withdrawn.

## Distinguish guidance from analyzer heuristics

| Value recorded in earlier rule work | Earlier rule area | What can responsibly be said |
|---|---|---|
| 48dp | Compose fixed-size heuristics | Android accessibility guidance commonly recommends a 48 × 48dp touch target. That is a recommendation for interactive target size; it does not establish that every dimension at or below 48dp is adaptive-safe or should be suppressed. |
| 64dp | Compose leaf/control heuristics | A heuristic boundary used in earlier analysis. It is not a universal Material Design upper bound for icons, thumbnails, avatars, or chips. |
| 120dp | Compose fixed-height/content heuristics | A heuristic intended to distinguish larger fixed-height content regions. It is not an Android platform clipping threshold. |
| 300dp | XML inner-dimension heuristics | A heuristic discussed in relation to compact windows. It is not a guarantee that a 300dp child overflows or that all compact windows have a 320dp usable width. |
| 15 XML nodes | XML layout complexity | A structural complexity heuristic. Node count alone does not prove that a layout needs a qualified resource variant. |

## Interpretation requirements

- A fixed dimension is not inherently a defect. Component role, axis, parent constraints, scrolling, content variability, and adaptive alternatives matter.
- Accessibility touch-target recommendations must not be confused with the size of a visual element.
- Confidence should reflect the evidence available to the source parser. Unresolved symbols, aliases, helper functions, and incomplete parent/child context should reduce certainty.
- Missing a recognized adaptive cue does not prove that adaptive behavior is absent.
- A source-level rule cannot establish actual runtime clipping, letterboxing, or interaction behavior.

## Maintenance rule

Before changing or documenting a threshold, inspect the current analyzer implementation and its positive/negative/boundary tests. Update this page only with values verified in code. Cite the exact external platform guidance for normative claims and label implementation-specific values as heuristics. If a threshold is no longer present, remove it from the current rule rationale rather than preserving it as an active contract.

See the [rule contract matrix](RULE_CONTRACT_MATRIX.md), [benchmark methodology](benchmark-methodology.md), and [rule catalog](../rules/README.md).
