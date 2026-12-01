# M1-B External Corpus — Second-Pass Technical Review

**Review date:** 2026-12-01  
**Corpus basis:** immutable upstream revisions listed in `README.md`  
**Review type:** model-assisted source/analyzer second pass, followed by independent human sign-off reported by the project owner  
**Independent sign-off:** Received 2026-12-01. The project owner confirmed that an independent review sign-off was given and confirmed the Sunflower PlantListScreen FF009 finding as a **true positive**. The reviewer’s name/handle was not supplied for this public record; the sign-off is recorded as reported, not independently attributable here.

## Review method and limits

For each checked-in source, this pass re-read the source, compared the expected layout/adaptive behavior with the analyzer implementation, and cross-checked the existing regression test assertions. No upstream project was built, no emulator/device behavior was exercised, and no screenshots or design specifications were available. The review therefore distinguishes observed analyzer output from ground-truth defect labels.

Labels used here:
- **Expected negative / regression control:** source features justify expecting no finding for the selected rule; the existing test asserts no finding.
- **Unverified candidate:** analyzer reports a finding, but available evidence is insufficient to determine whether the UI is defective.
- **Not evaluated:** the source/test does not exercise that rule.
- **TP / FP / FN / TN:** deliberately not assigned without independent ground truth.

## Per-file review

| Project / pinned source | Rules evaluated | Source review and observed test result | Second-pass disposition |
|---|---|---|---|
| Google I/O Schedule — `res/layout/activity_main.xml` | FF003–FF006 | ConstraintLayout root is `match_parent`; child content uses ConstraintLayout constraints and flexible 0dp/match_parent dimensions. Paired with same-name `layout-w720dp/activity_main.xml`. The corpus test asserts no FF003/4/5/6 findings across the supplied I/O Schedule layout set. | Expected negative / regression control for selected XML rules. |
| Google I/O Schedule — `res/layout-w720dp/activity_main.xml` | FF003–FF006 | Same-name wide-window variant changes the bottom-navigation composition to a NavigationRail and retains flexible constraint sizing. Included in the same aggregate no-finding assertions. | Expected negative / regression control for selected XML rules. |
| Google I/O Schedule — `res/layout/event_card_content.xml` | FF003–FF006 | Root is a `merge` wrapper; inner ConstraintLayout is flexible. Image uses 0dp width and 192dp height; text and action elements use match_parent/wrap_content. Included in aggregate no-finding assertions. | Expected negative for selected XML rules. This file alone does not exercise fixed-root-width pairing. |
| Google I/O Schedule — `res/layout-w500dp/event_card_content.xml` | FF003–FF006 | Same-name `w500dp` variant uses flexible ConstraintLayout sizing and a guideline. Included in aggregate no-finding assertions. | Expected negative for selected XML rules. **Important correction:** `w500dp` is not one of the four width buckets currently accepted by `AdaptiveLayoutQualifier`; because the default root is `merge` and has no fixed root width, this fixture does not prove FF003 variant-pair suppression. |
| Android Architecture Components — `res/layout/contributor_item.xml` | FF003–FF006 | Data-binding wrapper contains CardView and ConstraintLayout with match_parent/wrap_content sizing. Image dimensions use `@dimen/photo_size`, not numeric dp literals. Included in aggregate no-finding assertions. | Expected negative / regression control for selected XML rules. |
| Android Architecture Components — `res/layout/repo_item.xml` | FF003–FF006 | Root CardView and inner ConstraintLayout are flexible. A TextView has 368dp width but wrap_content height, so it does not meet FF004's both-axes fixed-dp condition. `tools:layout_editor_absoluteX` is in the tools namespace and must not be treated as Android runtime positioning. Included in aggregate no-finding assertions. | Expected negative / regression control for selected XML rules; useful FF006 namespace negative control. |
| Sunflower — `res/layout/item_plant_description.xml` | FF003–FF006 | Data-binding wrapper contains a TextView with match_parent/wrap_content dimensions and resource-based padding. Included in aggregate no-finding assertions. | Expected negative / regression control for selected XML rules. |
| Now in Android — `BookmarksScreen.kt` | FF009 | `BookmarksScreen` delegates populated content to `BookmarksGrid`; the latter uses `StaggeredGridCells.Adaptive(300.dp)` and a lazy staggered grid. Existing test checks parsed adaptive/internal-scroll cues and asserts no FF009 finding for the screen. | Expected negative / regression control. Source and observed analyzer result agree. |
| Sunflower — `PlantListScreen.kt` | FF009 | Two overloads are present. The data overload uses `LazyVerticalGrid(columns = GridCells.Fixed(2))` with testTag/imePadding modifiers; the analyzer test observes an FF009 finding. No responsive branch, product requirement, design spec, screenshot, or device evidence is included in this corpus. | **True positive (TP) — independently signed off.** The analyzer reports FF009 for the fixed two-column `GridCells.Fixed(2)` screen, and the independent reviewer sign-off reported by the project owner confirms this is a genuine adaptive-layout defect. |
| Adaptive Apps Samples — `AdaptiveNavigationSample/MainActivity.kt` | FF009 | `NavigationSample` uses `NavigationSuiteScaffold`; existing test asserts parser adaptive-cue recognition and no FF009 finding. | Expected negative / regression control. |
| Adaptive Apps Samples — `CanonicalLayouts/feed-compose/SweetsFeed.kt` | FF009 | `SweetsFeed` accepts `WindowSizeClass`; `rememberColumns` selects fixed 1/2-column layouts for compact/medium and `GridCells.Adaptive(240.dp)` for expanded. The helper is expression-bodied and is not independently extracted by the lexical parser; the screen's WindowSizeClass cue is visible in its own body. Existing test asserts the cue and no FF009 finding. | Expected negative / regression control for the screen-level cue. The helper's expression body is source-reviewed context, not parser-extraction evidence. |

## Per-rule evidence accounting

| Rule | Checked-in corpus scope | Observed test outcome | Adjudication |
|---|---|---|---|
| FF001 | No manifests in the selected corpus tests | Not evaluated | No TP/FP/FN/TN labels |
| FF002 | No manifests in the selected corpus tests | Not evaluated | No TP/FP/FN/TN labels |
| FF003 | 7 XML resources across I/O Schedule, Architecture Components, and Sunflower | No findings in the aggregate XML regression assertions | Expected-negative regression controls only; no statistical TN claim |
| FF004 | Same 7 XML resources | No findings in the aggregate XML regression assertions | Expected-negative regression controls only; no statistical TN claim |
| FF005 | Same 7 XML resources | No findings in the aggregate XML regression assertions | Expected-negative regression controls only; no statistical TN claim |
| FF006 | Same 7 XML resources | No findings in the aggregate XML regression assertions | Expected-negative regression controls only; no statistical TN claim |
| FF007 | No dedicated external-corpus assertions | Not evaluated | No labels |
| FF008 | No dedicated external-corpus assertions | Not evaluated | No labels |
| FF009 | 4 Kotlin/Compose sources across Now in Android, Sunflower, and Adaptive Apps Samples | 3 expected-negative controls produce no finding; Sunflower PlantListScreen produces one independently signed-off finding | 1 TP (Sunflower); 3 expected-negative regression controls. These selected cases are not a complete ground-truth dataset and do not support precision/recall claims. |
| FF010 | No dedicated external-corpus assertions | Not evaluated | No labels |
| FF011 | No manifests in the selected corpus tests | Not evaluated | No TP/FP/FN/TN labels |

The XML assertions are aggregate assertions over the selected `LayoutResource` list: each analyzer returns an empty finding list for that supplied set. The tests do not emit or persist a separate analyzer-output record for each file. The table's per-file descriptions are source-review dispositions, not independently captured per-file analyzer logs.

## Reconciled totals and decision

- Pinned source inventory: **7 XML resources + 4 Kotlin/Compose sources = 11 source files across 5 upstream projects**.
- Rule-specific observed no-finding controls: **7 XML resources × 4 rules** in aggregate assertions; **3 FF009 Compose controls**.
- Observed FF009 finding: **1**, Sunflower PlantListScreen, independently signed off as a **true positive (TP)**.
- Independently adjudicated labels recorded: **1 TP**. No false-positive, false-negative, or statistically representative true-negative set is established by this corpus.
- Precision / recall: **not calculated**. One signed-off TP and selected regression controls are insufficient for a defensible corpus-wide metric.

## M1-B exit status

**M1-B review gate: SIGNED OFF.** On 2026-12-01, the project owner reported that an independent reviewer had provided sign-off and confirmed the Sunflower PlantListScreen FF009 finding as a **true positive**. The reviewer identity was not provided for this public record. The classification is recorded as the supplied independent-review disposition; no precision/recall claim is made.

The pinned corpus inventory and source-level negative-control limitations remain unchanged. The sign-off adjudicates the one observed FF009 finding; it does not convert this curated set into a statistically representative accuracy corpus.

