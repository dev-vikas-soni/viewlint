# Semantic UI model contract (M2)

**Status: internal schema v1 — M2 complete.**

## Purpose and boundary

The semantic UI model is a source-neutral internal contract for facts that can be reasoned about across XML layouts and Jetpack Compose.

- XML and Compose retain independent parsers and source-specific syntax models.
- Each frontend projects parsed output into `SemanticUiModel`.
- Shared reasoning consumes semantic nodes rather than XML attributes or Compose parser classes.
- The IR remains internal; it is not part of the public custom-rule SPI.
- The model describes static source evidence only. It is not a runtime hierarchy or proof of rendered behavior.

## Node contract

The schema-v1 model is a flat collection of nodes. Each node carries a unique ID and name, source kind/span, source provenance, parent/child IDs, semantic role and confidence, width/height constraints, scroll context, adaptive evidence, ordered raw source facts, and confidence.

Unknown values are explicit. Rules must not interpret `UNKNOWN` as flexible, safe, or adaptive.

## Dimension vocabulary

The model distinguishes `EXACT_DP`, `REQUIRED_EXACT_DP`, `RANGE_DP`, `FLEXIBLE_FILL`, `FLEXIBLE_WRAP`, `WEIGHT`, `UNCONSTRAINED`, and `UNKNOWN`. A frontend emits a precise type only when source syntax supports that conclusion. Unresolved resource references and expressions remain unknown.

## Relationships and source spans

Nodes are stored flat and refer to parents/children by ID. IDs must be unique within a model. Source spans use 1-based lines and optional 1-based columns; end positions are optional because frontends do not necessarily provide equivalent ranges.

## Frontend projections

- **XML:** projects parsed layout hierarchy, source locations, resource-directory/qualifier provenance, dimensions, relationships, scroll information, and source attributes.
- **Compose:** projects composable declarations, source locations, ordered modifier/source facts, dimensions, relationships, scroll context, adaptive evidence, and parser uncertainty.

Source-specific facts remain in `rawFacts` and provenance rather than being flattened away.

## Rule migration status

M2 migrated Compose FF007 to consume semantic nodes. The migration preserves established provenance, thresholds, exclusions, duplicate suppression, and finding locations. Not every FF rule consumes the IR.

## M2 implementation gates

| Gate | Scope | Outcome |
|---|---|---|
| M2-A | Schema contract, provenance, constraints, relationships, uncertainty, contract tests | Complete |
| M2-B | XML projection into schema v1 without changing XML rule behavior | Complete |
| M2-C | Compose projection into schema v1 without changing Compose rule behavior | Complete |
| M2-D | First shared-rule migration: Compose FF007 | Complete |
| M2-E | Cross-format parity, source-span, unknown-dimension, and provenance tests | Complete |

Parity tests cover equivalent content-container roles and exact dimensions, preservation of unknown dimensions, independent XML/Compose provenance, and source locations.

## Non-goals

- Replacing either parser with a common parser.
- Claiming compiler-grade Kotlin type or symbol resolution.
- Treating missing evidence as evidence of adaptability.
- Exposing the internal model as a public extension contract.
- Treating static semantic nodes as runtime view/composition nodes.
