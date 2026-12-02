# Semantic UI model — implementation note

> This file replaces the original M2 proposal draft. The normative contract is [docs/architecture/SEMANTIC_UI_MODEL.md](../architecture/SEMANTIC_UI_MODEL.md).

## Status

M2-A through M2-E are complete on main. The internal schema-v1 model is implemented, and both XML and Compose frontends project supported source facts into it while retaining independent parsers.

## Implemented contract

The implementation in `viewlint-analyzer/.../model/SemanticUiModel.kt` includes:
- `SemanticUiModel` with schema version 1 and unique node IDs.
- `SemanticUiNode` with source identity, parent/child IDs, role/confidence, width/height constraints, scroll context, adaptive evidence, and raw facts.
- `SemanticSource` and `SourceSpan` for source kind, provenance, and 1-based source locations.
- Explicit unknown constraint/confidence states; unknown does not mean flexible or safe.
- Separate XML and Compose projection adapters.

Compose FF007 is the first migrated rule. It consumes semantic nodes while preserving established finding behavior. Other rules have not all migrated.

## Parity and limitations

M2 parity tests cover equivalent content-container roles and exact dimensions, unknown-dimension preservation, independent frontend provenance, and source locations. The IR is static source evidence, not runtime UI state. It is internal and is not part of the public custom-rule SPI. Kotlin parsing is not compiler-grade symbol/type resolution.

For the normative schema and milestone gate record, see the [architecture contract](../architecture/SEMANTIC_UI_MODEL.md).
