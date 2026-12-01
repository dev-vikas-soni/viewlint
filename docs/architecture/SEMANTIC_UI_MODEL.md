# Semantic UI model contract (M2-A)

Status: internal contract, schema version 1. This document defines the shared facts that XML and Compose frontends may publish. It does not claim that either frontend is already mapped into the model.

## Boundary

- XML and Compose keep independent parsers and source-specific syntax models.
- Each frontend projects its parsed output into `SemanticUiModel`.
- Shared reasoning consumes semantic nodes, not XML attributes or Compose parser classes.
- The IR remains internal; it is not a public custom-rule SPI.
- The model describes static source evidence only. It is not a runtime hierarchy.

## Node contract

Each node has a stable ID within one model, a name, source kind and span, optional parent/child IDs, a semantic role, axis constraints, scroll context, adaptive evidence, raw source facts, and confidence.

### Preserve evidence, not just conclusions

A frontend must retain the original expression or attribute in `rawFacts` / `rawExpression`. Inferred roles and adaptive cues carry confidence and provenance. Rules must not interpret `UNKNOWN` as flexible, safe, or adaptive.

### Dimensions

The shared vocabulary distinguishes exact and required exact dimensions, bounded ranges, fill, wrap, weight, unconstrained, and unknown. A frontend should only emit a precise type when its syntax supports that conclusion. Resource references and unresolved expressions remain unknown until a later resolver can establish their meaning.

### Relationships

Nodes are stored as a flat collection with parent and child IDs. This avoids recursive object duplication and allows frontends to represent incomplete relationships. A model requires unique node IDs; cross-reference validation belongs to the frontend projection tests while incomplete source is represented explicitly.

### Source spans

Spans use 1-based lines and optional 1-based columns. End positions are optional because the current XML SAX and Compose lexical frontends do not provide equivalent end ranges yet.

## M2 implementation gates

1. **M2-A — Contract:** schema, source/provenance, constraints, relationships, uncertainty, and contract tests.
2. **M2-B — XML projection:** map XML nodes and resource-directory provenance into the contract without changing XML rule behavior.
3. **M2-C — Compose projection:** map composables, ordered modifier facts, scroll relationships, and adaptive evidence without changing Compose rule behavior.
4. **M2-D — Shared rule migration:** migrate one low-risk rule at a time; compare old and new findings on the full regression corpus.
5. **M2-E — Parity and closeout:** equivalent XML/Compose fixtures, source-span checks, uncertainty checks, performance checks, and final architecture audit.

No parser is replaced, and no finding behavior is intentionally changed during M2-B or M2-C. Rule migration is gated by parity evidence in M2-D.
