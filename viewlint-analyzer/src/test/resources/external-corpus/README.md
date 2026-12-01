# Pinned external Android UI regression corpus

This corpus contains selected, unmodified source files from Apache-2.0 Android projects. The tests exercise the ViewLint analyzers directly against these files; they do not build the upstream applications, execute emulator scenarios, or establish statistically representative production precision/recall.

## Pinned projects and source files

| Project | Immutable commit | Source files | Purpose |
|---|---|---|---|
| [Google I/O Schedule](https://github.com/google/iosched) | `738e1e008096fad5f36612325275e80c33dbe436` | `mobile/src/main/res/layout/activity_main.xml`, `mobile/src/main/res/layout-w720dp/activity_main.xml` | Base + wide-window navigation layout pair; negative controls for FF003/FF004/FF005/FF006. |
| [Google I/O Schedule](https://github.com/google/iosched) | `738e1e008096fad5f36612325275e80c33dbe436` | `mobile/src/main/res/layout/event_card_content.xml`, `mobile/src/main/res/layout-w500dp/event_card_content.xml` | Source-level negative controls for flexible ConstraintLayout sizing. The w500dp qualifier is not one of ViewLint's currently supported adaptive-width buckets, and these merge roots do not exercise fixed-root-width variant suppression. |
| [Now in Android](https://github.com/android/nowinandroid) | `2982e63cb691ad49cd009aab43dc206fee6699c2` | `feature/bookmarks/impl/src/main/kotlin/com/google/samples/apps/nowinandroid/feature/bookmarks/impl/BookmarksScreen.kt` | Delegated `BookmarksScreen` / `BookmarksGrid` using `StaggeredGridCells.Adaptive`; negative control for FF009 and scroll/adaptive cue extraction. |
| [Android Architecture Components samples](https://github.com/android/architecture-components-samples) | `e849ce3004ccd1132a121cf513bbcb7996d95c30` | `GithubBrowserSample/app/src/main/res/layout/contributor_item.xml`, `repo_item.xml` | Data-binding and ConstraintLayout negative controls; includes a design-time `tools:layout_editor_absoluteX` attribute that must not be treated as Android runtime positioning. |
| [Sunflower](https://github.com/android/sunflower) | `2a357a31551bb53f3fe80382a9ce6d30bcc8b960` | `app/src/main/res/layout/item_plant_description.xml` | Simple data-binding XML negative control with resource-based padding and flexible dimensions. |
| [Sunflower](https://github.com/android/sunflower) | `2a357a31551bb53f3fe80382a9ce6d30bcc8b960` | `app/src/main/java/com/google/samples/apps/sunflower/compose/plantlist/PlantListScreen.kt` | Overloaded Compose screen using `GridCells.Fixed(2)`; retained as an FF009 finding and independently signed off as a true positive (TP) on 2026-12-01. |
| [Adaptive Apps Samples](https://github.com/android/adaptive-apps-samples) | `fd63bdc8ea013a526d8f651c1c52ba1b428bf257` | `AdaptiveNavigationSample/app/src/main/java/com/google/sample/adaptivenavigationsample/MainActivity.kt` | Real `NavigationSuiteScaffold` navigation sample; source-reviewed FF009 negative control. |
| [Adaptive Apps Samples](https://github.com/android/adaptive-apps-samples) | `fd63bdc8ea013a526d8f651c1c52ba1b428bf257` | `CanonicalLayouts/feed-compose/app/src/main/java/com/example/feedcompose/ui/screen/SweetsFeed.kt` | `WindowSizeClass` branches and delegated `GridCells.Adaptive` helper; source-reviewed FF009 negative control. |

The checked-in files retain their upstream Apache-2.0 copyright and license headers. The repository license for each source is Apache-2.0 at the pinned revision.

## Test classifications

- The two I/O Schedule resource pairs and the selected Architecture Components / Sunflower XML files are expected to produce no findings for FF003, FF004, FF005, or FF006 in the selected files.
- The Now in Android Bookmarks screen delegates its adaptive behavior to `BookmarksGrid`, which uses `StaggeredGridCells.Adaptive`. FF009 must not report the screen as lacking adaptive handling.
- The Sunflower PlantListScreen uses `GridCells.Fixed(2)`. The test records an FF009 finding, independently signed off as a true positive (TP) on 2026-12-01. It is one adjudicated finding, not a statistically representative accuracy sample.
- Adaptive Apps Samples adds two FF009 negative controls: a navigation screen using `NavigationSuiteScaffold`, and a feed whose `WindowSizeClass`-aware column helper selects `GridCells.Adaptive` for expanded windows. The regression asserts parser cue recognition and absence of FF009 findings for these declarations. In SweetsFeed, the screen's WindowSizeClass signature is the recognized cue; its expression-bodied helper is retained as source context but is not independently parsed.
- These are source-reviewed negative controls. They do not count as independent reviewer labels or prove the absence of all possible UI defects. The Adaptive Apps Samples addition is a single-review regression expansion, not independent double-review evidence.

## Reproduction

Run the analyzer test suite using the repository's standard Gradle test task. `ExternalProjectCorpusTest` and `AdaptiveAppsExternalCorpusTest` load only the pinned files checked into `src/test/resources/external-corpus`; no network access or mutable upstream branch is required.

## Limitations and next additions

- This is an initial curated corpus, not a complete project scan.
- It currently covers XML Views and Compose, but not every rule or every source file in the pinned projects.
- The source review is not independent double review. A broader corpus should include more projects, explicit TP/FP/FN/Unverified labels, exact source scopes, raw analyzer output, and reconciled counts before calculating precision or recall.


## Second-pass review

See `docs/engineering/M1B_CORPUS_SECOND_PASS_REVIEW.md` for a file-by-file source review, observed rule outcomes, corrected qualifier interpretation, and explicit TP/FP/FN/TN accounting. That review records the model-assisted second pass and the independent human sign-off reported by the project owner on 2026-12-01. The Sunflower PlantListScreen FF009 finding is signed off as a true positive. Reviewer identity was not supplied for this public record; no corpus-wide precision/recall claim is made.
