# Built-in Rule Contract Matrix (M1)

**Scope:** ViewLint 1.1.1 built-in rules, FF001–FF011. The registry also includes a non-FF `INPUT` diagnostic for files that cannot be parsed/read; it is not part of the built-in FF rule series. This document describes the implementation's actual static detection boundaries; it is not a promise of complete Android UI correctness.

**Analysis model:** findings are source-level risk signals. ViewLint does not inflate XML layouts, execute Compose measurement, resolve all Android resources, inspect final merged manifests, or observe live window bounds.

## Rule summary

| Rule | Source domain | Emits when | Key exclusions / suppressions | Default interpretation |
|---|---|---|---|---|
| FF001 | AndroidManifest.xml | An `<activity>` has a restricted `screenOrientation` value. | Flexible/unspecified modes are not in the restricted set; platform compatibility behavior can downgrade large-screen findings to INFO. | WARNING, or INFO when API 36+ large-screen behavior ignores the restriction. |
| FF002 | AndroidManifest.xml | An effectively non-resizable `<activity>` inherits or declares `maxAspectRatio` / `minAspectRatio`. | Effective `resizeableActivity=true` suppresses aspect-ratio findings; platform compatibility behavior can downgrade them to INFO. | WARNING, or INFO for ignored large-screen restrictions. |
| FF003 | XML resources | The default `layout/` resource has a literal fixed dp width on its root and no distinct width-qualified counterpart. | Non-default qualifiers are not baseline candidates; a distinct `w600dp`, `sw600dp`, `w720dp`, or `sw720dp` resource suppresses the finding. | WARNING. |
| FF004 | XML resources | A non-scroll node has both literal width and height in dp, each at least 300dp. | Requires both dimensions; resource references, px/sp, match_parent, wrap_content, and scroll-container nodes do not match. | INFO. |
| FF005 | XML resources | A default layout has more than 15 XML nodes and no distinct width-qualified counterpart. | Only the default `layout/` resource is the baseline; orientation-only `layout-land` does not count as width-adaptive support. | INFO, LOW confidence. |
| FF006 | XML resources | A layout uses the `AbsoluteLayout` tag or an Android-namespace `layout_x` / `layout_y` attribute. | Custom app/tools namespace attributes with the same local name are ignored. | WARNING. |
| FF007 | Compose source | A recognized composable modifier chain contains a fixed dp width/height/size that crosses the analyzer's size thresholds. | State holders, detected/delegated adaptive cues, input surfaces, small leaf graphics without text, directly scrollable chains/containers, required modifiers, bounded modifiers, and dual-axis cases owned by FF010 are suppressed. | WARNING; confidence depends on inferred component role and dimension. |
| FF008 | Compose source | A modifier call contains `requiredWidth`, `requiredHeight`, or `requiredSize`. | No adaptive-cue suppression; severity is based on inferred container role and parsed dp size. | WARNING for screen/container or non-leaf dimensions above 48dp; otherwise INFO. |
| FF009 | Compose source | A selected screen-level composable lacks recognized adaptive cues and delegated adaptive cues, and has at least two modifier calls or a body longer than 250 characters. | Leaf/input/state-holder composables and composables with recognized adaptive/delegated cues are skipped. | INFO, LOW confidence. |
| FF010 | Compose source | A modifier chain combines fixed width + fixed height, or a fixed `size(...)`, on the same composable. | Adaptive-cue composables, input surfaces, leaf graphics without text, chains with scroll modifiers, and inherently scrollable lazy primitives are skipped. | WARNING; confidence depends on inferred component role. |
| FF011 | AndroidManifest.xml | An activity explicitly declares `resizeableActivity=false`, or inherits explicit false from the application. | Activity-level true overrides application false; omitted values alone are not reported. Platform compatibility behavior can downgrade large-screen findings to INFO. | WARNING, or INFO when ignored on large displays. |

## Per-rule detection details

### FF001 — Activity orientation restriction

**Recognized values:** `portrait`, `landscape`, `reversePortrait`, `reverseLandscape`, `sensorPortrait`, `sensorLandscape`, `userPortrait`, `userLandscape`, and `locked`.

- Reads activity-level Android namespace attributes and activity/application compatibility opt-out properties.
- Uses target SDK and game category to interpret Android 16+ large-display behavior. Target API 36 with an effective opt-out remains WARNING; target API 37+ follows the current platform model in which the temporary opt-out no longer applies.
- Does not currently inspect `activity-alias` declarations.
- Does not know the live display width, user rotation setting, runtime orientation request, or final merged manifest.

### FF002 — Activity aspect-ratio restriction

- Reads `maxAspectRatio` and `minAspectRatio` from activity declarations, falling back to application-level values.
- Evaluates the effective resizability from activity override, application default, or the platform default derived from target SDK (API 24+ defaults to resizable).
- If effective resizability is true, aspect-ratio attributes are ignored by this analyzer.
- Uses the same target-SDK/game/compatibility opt-out model as FF001 for large-display severity.
- Does not inspect `activity-alias`, final merged manifests, or actual rendered aspect ratios.

### FF003 — Fixed root width

- Analyzes only resources whose qualifier is exactly `layout`; qualified resources are alternatives, not baselines.
- Requires a literal positive numeric dp width on the root element. Resource references, px, match_parent, and wrap_content are not resolved as fixed dp.
- A distinct same-name resource in one of the width buckets `w600dp`, `sw600dp`, `w720dp`, or `sw720dp` suppresses the finding.
- A landscape-only resource does not count as evidence of width-adaptive support.
- A fixed root width may still be intentional for a bounded content surface; the rule does not infer design intent.

### FF004 — Fixed large inner dimensions

- Traverses parsed XML nodes and reports a node only when both width and height parse as dp and each is at least 300dp.
- The current implementation recognizes literal dp values only. It does not resolve `@dimen`, theme attributes, px, sp, or computed constraints.
- The current scroll exclusion is node-local: a node recognized as a scroll container is excluded, but ancestor scrolling is not modeled as a general relationship.
- This is a coarse heuristic; the rule does not know whether a fixed child is intentionally bounded or whether content can overflow.

### FF005 — Complex layout without width variants

- Evaluates only the default `layout/` resource for each resource name.
- Counts XML elements in the parsed tree and reports when the count is strictly greater than 15.
- Suppression requires a distinct same-name resource with one of the supported width buckets used by FF003.
- `layout-land` and other orientation-only variants do not establish large-window width handling.
- Node count is a complexity proxy, not proof that the layout needs a second resource. A flexible default layout can be valid.

### FF006 — Absolute positioning

- Reports the exact `AbsoluteLayout` tag name, case-insensitively.
- Reports only normalized Android namespace attributes `android:layout_x` or `android:layout_y`. Prefix aliases bound to the Android namespace are normalized by the XML parser.
- Does not report similarly named attributes from app, tools, or unrelated namespaces.
- Does not inspect custom drawing code or runtime coordinates.

### FF007 — Hardcoded Compose dimensions

- Operates on recognized modifier chains in the lexical Compose source parser; it is not PSI/FIR or type-resolved analysis.
- Only fixed `width(...)`, `height(...)`, and `size(...)` calls with dp values are candidates.
- Values at or below 48dp are excluded. Values at or below 64dp are also excluded for components without detected text content. For dual-axis fixed constraints, FF007 defers to FF010 to avoid duplicate reporting.
- Skips state holders, detected adaptive/delegated adaptive cues, input surfaces, leaf graphics without text, and chains with direct scroll mitigation.
- Modifier aliases, extension functions, imported symbol identity, and complex scope relationships are not fully resolved.

### FF008 — Required Compose size

- Detects `requiredWidth`, `requiredHeight`, and `requiredSize` calls in extracted modifier calls.
- WARNING/HIGH confidence applies to screen/container roles or non-leaf elements with parsed values above 48dp; other cases are INFO/LOW confidence.
- The analyzer does not evaluate actual parent constraints. A required size can be intentional for a fixed design surface, preview, or specialized component.
- Unlike FF007, this rule does not suppress a finding merely because adaptive cues are present.

### FF009 — Missing adaptive Compose handling

- Targets names containing screen/dashboard/page, or composables whose body contains Scaffold/NavHost cues.
- Requires at least two extracted modifier calls or a body longer than 250 characters before reporting.
- Recognized cues include WindowSizeClass, BoxWithConstraints, `currentWindowAdaptiveInfo()` / WindowAdaptiveInfo, configuration/window APIs, fold/display features, adaptive navigation/pane scaffolds, GridCells.Adaptive, FlowRow/FlowColumn, used adaptive-intent Boolean parameters (for example, `showTwoPanes`), and delegated adaptive composables.
- GridCells.Fixed is not considered an adaptive cue. Adaptive cues are heuristic source matches. Boolean parameters count only when their names carry adaptive intent and they are referenced in the composable body; the analyzer does not validate the caller's argument value or prove that it originated from a window-aware decision.
- This rule cannot prove a screen is non-adaptive. Its INFO/LOW finding is a review prompt, not a failure.

### FF010 — Restrictive Compose modifier chain

- Reports a fixed `width(...)` plus fixed `height(...)` in one chain, or a fixed `size(...)`, when both axes are constrained.
- Skips chains with direct scroll modifiers or targets recognized as LazyColumn/LazyRow/LazyVerticalGrid/LazyHorizontalGrid and staggered-grid variants.
- Skips composables with direct adaptive cues, input surfaces, and leaf graphics without text.
- It does not currently suppress solely on delegated adaptive cues. The rule focuses on the local fixed two-axis chain; a parent may still constrain delegated content.
- It does not run Compose measurement or establish whether the parent can relax constraints.

### FF011 — Activity resizability disabled

- Reports explicit activity `resizeableActivity=false`, or an activity that inherits application-level false when it has no activity override.
- Activity-level `true` suppresses the inherited application-level false for that activity.
- Omitted resizability is not an FF011 explicit-declaration finding; the platform default is used by FF002 when evaluating aspect-ratio restrictions.
- Uses target SDK, game category, and activity/application opt-out metadata to interpret large-display behavior.
- Does not inspect `activity-alias`, merged manifests, or actual multi-window execution.

## Cross-cutting parser and evidence limitations

- Manifest rules analyze source manifests before AGP manifest merging. Library manifest contributions, merger priority, placeholders, and tools:node overrides are not reconstructed here.
- XML layout parsing is namespace-aware and secure, with source-line mapping, but resource references and Android resource selection are not fully evaluated.
- Compose parsing masks comments and literals while preserving offsets, but does not implement Kotlin grammar, compiler symbol resolution, overload/type resolution, or complete string-template interpolation analysis.
- The non-FF `INPUT` diagnostic reports XML layouts that fail secure parsing, Kotlin sources that cannot be read, and recognized Compose declarations that the lexical extractor cannot confidently recognize (including expression-bodied or unclosed block bodies). Direct aliases of `androidx.compose.runtime.Composable` and the fully-qualified annotation are recognized. Partial findings from supported declarations in the same file are retained. Custom wrapper/meta-annotations and unresolved symbols remain outside the lexical guarantee; see `PARSER_UNCERTAINTY_CONTRACT.md`.
- Kotlin source parsing is heuristic. A missing finding means “no recognized pattern was found,” not “the source is proven adaptive.”

## Test inventory and links

- Synthetic accuracy fixtures: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt`.
- XML rule tests: `LayoutAnalyzersTest.kt`, `AspectRatioAnalyzerTest.kt`, `OrientationRestrictionAnalyzerTest.kt`, `ResizabilityCompatibilityAnalyzerTest.kt`.
- Compose rule tests: `ComposeAnalyzersTest.kt`, `ComposeSourceParserTest.kt`.
- Parser security and manifest scope tests: `SecureXmlParserTest.kt`, `ManifestParserIntegrationTest.kt`, `ManifestOptOutScopeTest.kt`.
- Input completeness and unsupported Compose declaration diagnostics: `InputAnalysisDiagnosticsRuleTest.kt`, `ComposeSourceParserTest.kt`, `ViewlintRuleRegistryTest.kt`.
- External source regression corpus: `viewlint-analyzer/src/test/resources/external-corpus/README.md` and `ExternalProjectCorpusTest.kt`.

This matrix is an implementation contract snapshot. When a rule changes, update its tests and this matrix together. Do not use it as a substitute for the external corpus, independent review, or measured performance evidence.
