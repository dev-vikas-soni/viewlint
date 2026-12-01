# Rule Acceptance Matrix — M1-A

**Scope:** Built-in rules FF001–FF011. This matrix is the auditable test-coverage index for the M1 acceptance gate. It distinguishes existing regression evidence from remaining gaps; a documented limitation is not counted as a passing test.

**Required categories for each rule:**
- **Trigger:** a source fixture expected to produce the rule.
- **Negative control:** a nearby legitimate pattern expected not to produce the rule.
- **Boundary:** values or syntax immediately around the rule's decision threshold.
- **Adversarial:** lookalike syntax, wrong scope/namespace, comments, literals, aliases, or unrelated declarations that must not produce a finding.
- **Uncertainty:** unsupported input must be diagnosed or explicitly described as outside the analyzer contract.

## Rule-by-rule evidence

| Rule | Trigger evidence | Negative / suppression evidence | Boundary evidence | Adversarial evidence | Remaining M1-A work |
|---|---|---|---|---|---|
| FF001 — orientation | `OrientationRestrictionAnalyzerTest`: restricted orientation declarations | Flexible/unspecified orientation values | API 36/37 platform behavior and target-SDK cases in orientation/compatibility tests | User-constrained orientation values; manifest scope and compatibility opt-out regressions | Map each accepted/rejected orientation constant and target-SDK branch to a named test; confirm unsupported alias/merged-manifest scope remains explicit. |
| FF002 — aspect ratio | `AspectRatioAnalyzerTest`: activity/application aspect-ratio declarations | Effective resizable activity and activity override cases | SDK 23/24/35/36 default-resizability behavior | Activity/application inheritance and override isolation | Map each inheritance branch and platform downgrade to a named test; keep activity-alias and merged-manifest exclusions explicit. |
| FF003 — fixed root width | `LayoutAnalyzersTest`: fixed-width default root layout | Flexible root dimensions and qualified alternatives | Supported width qualifier buckets | Orientation-only qualifier and unrelated resource variants | Record exact qualifier bucket and resource-name pairing tests; add any missing just-below/at/above qualifier cases. |
| FF004 — large fixed inner dimensions | `LayoutAnalyzersTest`: fixed inner width and height | Single-axis, flexible, and scroll-container exclusions | Strict 300dp threshold on both axes | Non-dp values, resource references, and scroll-container lookalikes | Add/verify explicit 299dp/300dp cases independently for width and height, plus px/sp/resource-reference negatives. |
| FF005 — complex layout without width variants | `LayoutAnalyzersTest`: complex default layout | Width-qualified variant suppresses finding | Strict greater-than-15 XML-node threshold | Orientation-only `layout-land` does not count as width adaptation | Ensure exact 15/16-node and same-name qualifier cases are individually named in the matrix. |
| FF006 — absolute positioning | `LayoutAnalyzersTest`: AbsoluteLayout and Android positioning attributes | Custom app/tools namespace attributes | Namespace alias normalization | Wrong-namespace `layout_x` / `layout_y` lookalikes | Keep canonical Android namespace, alias-prefix, and unrelated-namespace cases explicitly linked. |
| FF007 — hardcoded Compose dimensions | `ComposeAnalyzersTest`: fixed width/height/size | Small controls, flexible bounds, adaptive cues, and scroll mitigation | 48/64/65/120/121dp cases | Comments/literals, utility calls, modifier order, and leaf/input lookalikes | Map every threshold and suppression to an assertion; note unresolved imported aliases/type resolution as parser limitations. |
| FF008 — required Compose size | `ComposeAnalyzersTest`: role/severity behavior; `ComposeRuleAcceptanceMatrixTest`: exact required modifier calls | Small required-size severity and `required*In` negative controls | 48dp role/size severity boundary needs explicit paired assertions | Comments/string lookalikes; `requiredWidthIn`, `requiredHeightIn`, and `requiredSizeIn` must not match exact required-size calls | Add paired 48dp/49dp non-screen role tests and verify argument-expression handling; PR #39 adds exact-name and lexical adversarial coverage. |
| FF009 — missing adaptive handling | `ComposeAnalyzersTest`: screen-level missing adaptive handling | Leaf/state-holder and adaptive/delegated adaptive suppression | Modifier-count trigger and substantial-body trigger | Fixed vs adaptive grid; cross-file overload/delegation fixtures | Add exact body-length boundary tests (250/251 characters) and ensure cross-file delegation tests distinguish same-file from multi-file evidence. |
| FF010 — restrictive modifier chain | `ComposeAnalyzersTest`: fixed width + height and duplicate suppression; `ComposeRuleAcceptanceMatrixTest`: fixed `size()` | Leaf/input controls, scroll mitigation, adaptive cues, bounded modifiers | Fixed-vs-bounded dimensions; current tests cover representative forms | Comments/string lookalikes and `widthIn`/`heightIn`/`sizeIn` controls | Add order permutations and mixed required/fixed/bounded chains; confirm aliases remain documented as unsupported. |
| FF011 — disabled resizability | `ResizabilityCompatibilityAnalyzerTest`: explicit activity false | Activity true override and omitted declaration | API 35/36 compatibility behavior | Application inheritance and activity override scope | Map application false → inherited activity false, activity true override, and explicit activity false to separate named tests. |

## Canonical test sources

- Manifest orientation: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/OrientationRestrictionAnalyzerTest.kt`
- Manifest aspect ratio: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/AspectRatioAnalyzerTest.kt`
- Manifest resizability: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/ResizabilityCompatibilityAnalyzerTest.kt`
- Manifest scope: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/ManifestOptOutScopeTest.kt`
- XML layout rules: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/LayoutAnalyzersTest.kt`
- Compose rules: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/compose/ComposeAnalyzersTest.kt`
- New Compose adversarial cases: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/compose/ComposeRuleAcceptanceMatrixTest.kt`
- Compose lexical parsing: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/compose/ComposeSourceParserTest.kt`
- Synthetic cross-rule fixtures: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt`

## Acceptance policy

1. A rule is not considered covered merely because a single positive fixture exists.
2. Every category above must point to a test or an explicit, bounded non-goal/uncertainty contract.
3. A negative control must assert absence of the specific rule ID, not merely a non-empty or empty aggregate result where unrelated findings could mask the outcome.
4. Boundary tests must assert the exact threshold and adjacent value(s), not only a representative value.
5. Adversarial tests must assert both the absence of the false-positive finding and the presence of the intended finding when both appear in one fixture.
6. Unverified external-corpus candidates are not acceptance fixtures and are not counted as true positives.
7. This document is an index, not evidence by itself. The referenced test assertions and CI results remain authoritative.

**M1-A status: IN PROGRESS.** This first matrix pass makes the known evidence and remaining gaps explicit. M1-A is not complete until the open items are either covered by tests or resolved as documented non-goals, and the full JDK 17/21 suite passes.
