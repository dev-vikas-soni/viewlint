# M2-D — Shared rule reasoning

M2-D migrates Compose FF007 (hardcoded dimensions) to consume the shared `SemanticUiModel`.

- Compose parsing remains in `ComposeSourceParser`; no parser unification is attempted.
- `ComposeSemanticModelAdapter` projects source-neutral role, source span, dimension constraints and adaptive evidence, while retaining ordered modifier-chain calls as raw provenance.
- `SemanticHardcodedDimensionEvaluator` makes rule decisions from semantic nodes and retained facts. It does not depend on `ParsedComposable` or Compose parser enums.
- The adapter retains `hasTextContent`, because FF007's small-leaf exception depends on that signal.
- Existing FF007 thresholds, scroll-chain mitigation, adaptive/state-holder suppression, dual-axis FF010 deduplication, finding text, severity, confidence and source line are preserved.

The existing FF007 analyzer test suite is the compatibility gate. The migration is intentionally limited to one rule; no other rule is moved in this milestone slice.
