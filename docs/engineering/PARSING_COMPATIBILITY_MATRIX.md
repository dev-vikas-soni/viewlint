# Kotlin Parsing Compatibility Matrix & Parser Boundary Specification

This matrix describes the lightweight Kotlin/Compose source frontend used by ViewLint 1.1.1. It is a lexical/source-text analyzer, not Kotlin PSI/FIR and not a type-resolved compiler frontend.

## Supported lexical handling

| Construct | Status | Behavior / limitation |
|---|---|---|
| Standard modifier chains | Supported | Recognizes common dot-call modifier sequences. |
| Named arguments | Supported | Extracts recognized named dimension arguments. |
| Range sizing modifiers | Supported | Recognizes common widthIn / heightIn constraints as bounded or flexible dimensions. |
| Single-line comments | Supported | Masks comments while preserving offsets and line breaks. |
| Nested block comments | Supported | Masks nested block comments while preserving offsets and line breaks. |
| Ordinary quoted strings | Supported | Masks string literals to avoid matching code-like text inside them. |
| Raw triple-quoted strings | Supported | Masks the entire raw string as one literal; embedded quotes do not terminate masking. |
| Character literals and escaped characters | Supported lexically | Masks character literals and escaped characters while preserving source positions. |
| Nested braces / lambdas | Supported heuristically | Uses balanced delimiter tracking; this is not compiler parsing. |
| Nested function calls | Supported heuristically | Tracks parenthesis depth for common call structures. |
| Multiline modifier chains | Supported heuristically | Preserves source offsets and recognizes common line-separated calls. |
| Block-bodied composables with default lambda parameters | Supported | Function-body detection starts after the completed parameter list, so default lambda braces are not mistaken for the body. |
| Overloaded composables | Supported heuristically | Distinct declarations are tracked by source line and calls are matched within function bodies; overload/type resolution is not performed. |
| Adaptive lazy grids | Supported heuristically | GridCells.Adaptive and StaggeredGridCells.Adaptive are recognized; vertical/horizontal regular and staggered lazy grids are treated as scrollable primitives. GridCells.Fixed is not an adaptive cue. |
| Expression-bodied composables | Not extracted | The current extractor requires a block body; composables written as `@Composable fun X() = ...` are not analyzed. |
| Modifier variables and aliases | Limited | A modifier stored in a variable is not generally resolved to every use site. |
| Extension modifiers | Limited | A hardcoded dimension inside an extension can be detected at its declaration, but semantic propagation to call sites is not guaranteed. |
| Local/member composables | Partial | Annotation and declaration scanning is lexical; lexical call relationships are limited to parsed block-bodied functions, and compiler scope/type resolution is unavailable. |
| String-template interpolation | Not analyzed | The containing string literal is masked as a whole, including executable interpolation expressions. |
| Type aliases, overload resolution, imported symbols | Not resolved | The parser does not establish the semantic identity of referenced symbols. |
| Complex Kotlin grammar / malformed source | Not guaranteed | Unsupported syntax may be missed or heuristically misinterpreted; absence of a finding is not proof of safety. |

## Parser reliability contract

- Source offsets and line breaks are preserved during lexical masking so findings can point back to the original source.
- Comments, ordinary strings, raw strings, nested block comments, character literals, and escaped characters must not create phantom modifier or composable matches.
- Regression tests cover fake declarations and modifier calls embedded in comments and literals.
- This parser does not claim compiler-grade syntax correctness, symbol resolution, or complete analysis of interpolation expressions.
- Expression-bodied composables are currently skipped; this is a known false-negative boundary rather than a successful analysis result.

## Fundamental limitations

Even compiler-backed PSI/FIR analysis cannot infer product intent from a fixed dimension alone. ViewLint therefore treats static findings as evidence-based risk signals, not proof of runtime breakage.

For current implementation details and regression requirements, see [Static Analysis Reliability](STATIC_ANALYSIS_RELIABILITY.md).