# M4 — Risk-driven adaptive scenario planning

M4 selects a bounded set of meaningful UI environment scenarios. It does not provision emulators, run instrumentation, capture screenshots, or claim validation coverage.

## Scenario matrix

The default catalog includes compact and large phones, phone landscape, medium and expanded tablets, folded and unfolded foldables, half-width and narrow split-screen windows, a resizable medium window, and font-scale stress cases at 1.3x, 1.5x, and 2.0x.

Each scenario has a stable ID, concrete window dimensions, posture, font scale, category, tags, and human-readable description. The planner uses the existing `AdaptiveScenario` and `DevicePosture` domain enums.

## Risk-driven selection

Call `AdaptiveScenarioPlanning.plan(risks, budget)` with explicit risk signals. Risk areas map to candidates as follows:

| Risk area | Candidate scenarios |
| --- | --- |
| `WIDTH_ADAPTATION` | Phone, tablet, folded and unfolded foldable |
| `POSTURE` | Folded and unfolded foldable |
| `WINDOW_RESIZING` | Split-screen and resizable-window |
| `TEXT_SCALING` | Scenarios with fontScale above 1.0 and the large-font tag |
| `ORIENTATION` | Landscape-tagged scenarios |

Risk severity (1–5) is the weight used for prioritization. Selection uses deterministic greedy coverage: at each step, choose the candidate covering the greatest total severity of risks not yet covered. Ties are broken by scenario ID. A risk contributes its severity only once to a candidate's marginal score and is removed from subsequent scoring after it is covered. Risk IDs and scenario IDs must be unique. Risk explanations are retained in selection reasons.

The budget is a hard upper bound. `unaddressedRiskIds` reports each unique risk that could not be covered within that budget. A zero budget selects nothing and leaves every supplied risk unaddressed; an empty risk list selects nothing.

## Boundaries

A selected scenario is a plan, not execution evidence. Selection reasons are retained for auditability. The catalog is intentionally explicit and stable; adding or changing scenario IDs should be accompanied by tests and documentation updates.
