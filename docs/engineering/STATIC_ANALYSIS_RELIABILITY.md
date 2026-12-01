# Static-analysis reliability work (M1)

This document tracks the engineering standard for M1. It is deliberately separate from the historical v0.9 static-analysis audit and historical cross-project validation report; neither historical report should be read as a current production-accuracy claim.

## M1 principle

A finding is a source-backed risk signal, not proof of a runtime defect. A clean result means only that the enabled rules did not match the analyzed inputs. When the analyzer cannot understand an input, that uncertainty must not be silently interpreted as evidence that the UI is safe.

## Current parser boundary

The Compose frontend is a lightweight lexical/source-text analyzer, not a Kotlin compiler frontend, PSI parser, or type-resolved semantic model.

The M1 lexical pre-pass masks line comments, nested block comments, regular string literals, raw triple-quoted strings, and character literals while preserving source newlines and offsets. This prevents declarations and modifier-like text inside those lexical regions from being mistaken for executable composable source.

The parser recognizes `@Composable`, the fully-qualified Compose annotation, and aliases imported directly from `androidx.compose.runtime.Composable`. It requires supported named block-bodied declarations for analysis. Expression-bodied composables and block bodies whose closing brace cannot be established are recorded as incomplete declarations. `ParsedKotlinFile.status` exposes `FAILED`, `PARTIAL`, or `NO_KNOWN_GAPS`; the non-FF INPUT diagnostic emits ERROR for failed inputs and WARNING for detected partial extraction while retaining findings from supported declarations in the same file. `NO_KNOWN_GAPS` means only that the lexical frontend detected no known extraction gap, not that Kotlin parsing is complete.

This is a bounded uncertainty signal, not Kotlin syntax validation. Unsupported constructs that the lexical frontend does not recognize as incomplete can still be missed. String-template interpolation remains masked with its containing string; calls or adaptive logic that exist only inside $... / ${...} interpolation are not analyzed. Type resolution, overload resolution, extension modifiers, custom wrapper/meta-annotations, re-exported annotation aliases, and complete Kotlin grammar remain unsupported or heuristic. String-template interpolation remains masked. Some such constructs cannot be recognized as composables and therefore may not produce INPUT warnings. A successful lexical pass is not proof that every construct was understood. See [Parser Uncertainty Contract](PARSER_UNCERTAINTY_CONTRACT.md).

The XML layout frontend uses namespace-aware SAX traversal and maps elements back to their opening-tag line, including multi-line start tags. Layout and manifest parsing share one XML security utility for both SAX and DOM: mandatory fail-closed protections disable DOCTYPE declarations, external general/parameter entities, external DTD loading, XInclude, and external DTD/schema access. Required features and properties are applied to both parser factories and the SAX reader itself. If the active XML provider cannot apply a required setting, parser construction fails rather than silently weakening protections.

Resource-reference resolution and Android resource qualifier semantics remain incomplete.

## Analysis lifecycle and parser reuse

ViewlintEngine opens an analysis-scoped, thread-local parse cache for each synchronous analyze call. XML layout trees, manifest DOM documents, individual Compose source parses, and resolved multi-file Compose source sets can be reused across rules within that call. The cache is cleared when the call returns, including exceptional exits. Direct analyzer calls outside ViewlintEngine remain uncached. No parsed project data is retained across engine invocations or Gradle tasks.

This cache assumes source inputs remain stable during one analysis call. It is not a cross-build cache.

## Regression corpus requirements

Each built-in rule FF001–FF011 must accumulate fixtures in these categories:

| Category | Expected result | Purpose |
|---|---|---|
| Positive risk | Finding with expected rule, evidence, and location | Prove the intended risk is detected |
| Negative control | No finding for that rule | Protect legitimate responsive patterns |
| Boundary | Explicit behavior at thresholds and syntax boundaries | Prevent accidental threshold drift |
| Adversarial | Similar-looking syntax in comments, strings, unrelated scopes, or unsupported constructs | Catch lexical false positives |
| Uncertain / unsupported | Explicitly documented limitation or diagnostic | Prevent unknown input from being treated as safe |

Fixture outcomes must be reviewed as TP, TN, FP, FN, or unverified. Unverified cases are not silently counted as true positives or true negatives. Synthetic fixture metrics describe only that fixture corpus; they are not estimates of accuracy on arbitrary production repositories.

## Required evidence for a rule change

- Detection contract: what syntax and context the rule recognizes.
- Positive, negative, boundary, and adversarial regression tests.
- Exact evidence string and source location assertions where applicable.
- XML Views and Compose impact review; a source-specific limitation must be stated rather than hidden.
- Known false-positive and false-negative examples.
- Runtime/platform assumptions and confidence rationale.
- Analyzer performance impact for broad scans.

## M1 work log

### Compose lexical masking and declaration boundaries

- Fixed raw triple-quoted string masking, nested block-comment handling, character-literal masking, and source line/offset preservation.
- Added regressions for fake composable declarations in strings/comments and escaped literals.
- Corrected function-body detection so default lambda arguments are not mistaken for the composable body.
- Added an incomplete-declaration signal for expression-bodied or unclosed composable declarations; the INPUT diagnostic warns while retaining supported declarations.
- CI passed on JDK 17 and JDK 21 for the merged slices.

### XML source-location and parser security

- Replaced DOM-only layout tree construction with namespace-aware SAX traversal. The parser maps SAX's post-start-tag cursor back to the opening token so multi-line attributes retain the element's actual first line.
- Preserved Android layout attribute lookup by namespace URI, including documents that use a non-android prefix for the Android namespace.
- Made XML parser security settings fail closed; DOCTYPE declarations and external entity resolution are disabled.
- Added one shared manifest DOM parser for FF001, FF002, FF011, and manifest platform-context resolution.
- Extended the same fail-closed security contract to the SAX reader used by XML layout parsing.
- Added DOM and SAX tests for namespace parsing and rejection of internal/external entity declarations.

### Rule correctness and evidence

- Added an implementation-checked rule contract matrix for FF001–FF011.
- Fixed reported XML namespace, adaptive qualifier, Compose grid, delegated overload, and orientation false-positive/false-negative cases.
- Expanded boundary tests for FF004, FF005, FF006, FF009, and FF011.
- Added the non-FF INPUT diagnostic for malformed XML, unreadable Kotlin sources, and supported classes of incomplete Compose extraction.

### External corpus and performance

- Added a pinned source subset from Google I/O Schedule, Now in Android, Android Architecture Components samples, Sunflower, and Adaptive Apps Samples: 7 XML resources and 4 Kotlin/Compose sources across five upstream projects.
- Added per-analyzer and full-engine benchmark reports with p50/p95 latency and current-thread allocated bytes on JDK 17 and JDK 21.
- Added an analysis-scoped parse cache. On the curated corpus, full-engine p50 latency fell by approximately 63–73% and current-thread allocation by approximately 78%.
- These figures are source-subset measurements, not whole-project, peak-RSS, or production accuracy claims.

### Parser uncertainty contract

- Added explicit `ComposeParseStatus` values: `FAILED`, `PARTIAL`, and `NO_KNOWN_GAPS`. The last is deliberately not named complete/success.
- INPUT now consumes the explicit status: ERROR for failed inputs, WARNING for detected partial extraction, and no finding only when no known gap was detected.
- Recognizes fully-qualified `@androidx.compose.runtime.Composable` and direct import aliases of the canonical Compose annotation.
- Added parser and INPUT tests for alias extraction, partial expression-bodied declarations, and failed/unreadable source status.
- Documented custom wrapper/meta-annotations, re-exported aliases, string-template interpolation, type resolution, and complete Kotlin grammar as outside the lexical guarantee. Absence of INPUT is not proof of safety.

## Remaining M1 investigations

1. Complete the per-rule acceptance matrix with remaining adversarial and cross-file cases, especially FF008 and FF010.
2. Continue expanding the external corpus and independently adjudicate TP/TN/FP/FN/Unverified with reconciled accounting; the Adaptive Apps Samples addition is source-reviewed regression evidence, not independent double-review evidence.
3. M1-D defines `FAILED`/`PARTIAL`/`NO_KNOWN_GAPS`, reports detected extraction gaps, and recognizes direct Compose annotation aliases. Custom wrapper/meta-annotations and compiler-semantic constructs remain explicitly outside the lexical guarantee; evaluate compiler-backed syntax support if broader coverage is required.
4. Completed in CI run #118: 1/10/50-module full-engine scale and sampled aggregate Gradle JVM RSS captured on JDK 17/21. Sampled RSS is accepted for M1; retained-heap and native-allocation profiling remain future work.
5. Keep parser/cache benchmark measurements tied to exact commits, corpus revisions, and runner environments.
