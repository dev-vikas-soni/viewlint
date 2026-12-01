# M2-C — Compose semantic projection

The Compose lexical extractor remains independent from the XML SAX parser. `ComposeSemanticModelAdapter` projects its existing `ParsedKotlinFile` and `ParsedComposable` structures into the shared semantic model.

## Projection behavior

- Preserves declaration names, source lines, parser status, incomplete declaration counts, layout primitive, modifier-chain order and raw modifier calls.
- Projects roles, dimension constraints, scroll relationships, adaptive evidence and unambiguous parent/child composable relationships.
- Required fixed dimensions remain distinct from ordinary fixed dimensions.
- Multiple competing modifiers for one axis are not collapsed into a guessed result; the semantic constraint remains unknown and the ordered source calls are retained.
- Weight is mapped to the axis implied by a known Row/Column parent only. Otherwise it remains raw source evidence.
- Adaptive cues are emitted with source provenance and confidence; delegated adaptive behavior is marked inferred.
- Failed parse input returns no model. Partial parses retain extracted declarations and carry PARTIAL status in node provenance/raw facts.

This is additive: Compose rules continue to consume their current parser-specific representation. No rule migration occurs in M2-C.
