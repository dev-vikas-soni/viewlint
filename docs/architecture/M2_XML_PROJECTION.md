# M2-B — XML semantic projection

The XML SAX parser and `LayoutNode` tree remain unchanged. `XmlSemanticModelAdapter` is a projection layer; existing rules continue consuming the legacy tree during this gate.

## Projection rules

- Node IDs are deterministic within a parse (normalized absolute path plus preorder index); parent and child links use those IDs.
- Source kind, 1-based source line, element name, and resource-directory provenance are retained.
- Android namespace-normalized attributes are copied into ordered raw facts.
- `match_parent` / `fill_parent` map to flexible fill; `wrap_content` maps to flexible wrap; positive numeric dp values map to exact dp.
- `0dp`, dimensions in other units, and unresolved resource references remain unknown with their original expression. In particular, 0dp is not assumed to mean flexible fill without ConstraintLayout/layout-parameter context.
- Scroll state distinguishes a scrollable node, descendants inside a scrollable ancestor, and ancestors containing scrollable descendants.
- Known roles are conservative; unknown custom widgets remain unknown.

This adapter is additive. No existing rule or finding output is routed through the IR in M2-B.
