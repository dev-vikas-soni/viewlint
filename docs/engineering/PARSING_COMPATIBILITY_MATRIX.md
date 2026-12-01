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
| Block-bodied composable declarations | Supported heuristically | Locates the function parameter list, skips default lambda braces, and requires a balanced function body. |
| Fully-qualified Compose annotation | Supported heuristically | Recognizes `@androidx.compose.runtime.Composable`. |
| Direct Compose annotation import alias | Supported heuristically | Recognizes `import androidx.compose.runtime.Composable as Alias` when used as `@Alias`; wrapper/meta-annotations are not resolved. |
| Expression-bodied composables | Limited / reported | Not analyzed as composables; the non-FF INPUT diagnostic emits a partial-analysis WARNING. |
| Parser coverage status | Explicit / bounded | `FAILED`, `PARTIAL`, and `NO_KNOWN_GAPS`; the last means no known lexical extraction gap, not complete Kotlin parsing. |
| Unclosed or unsupported composable block body | Limited / reported | When the extractor cannot establish a matching body close, INPUT emits a partial-analysis WARNING and retains other successfully extracted declarations.
| Multiline modifier chains | Supported heuristically | Preserves source offsets and recognizes common line-separated calls. |
| Modifier variables and aliases | Limited | A modifier stored in a variable is not generally resolved to every use site. |
| Extension modifiers | Limited | A hardcoded dimension inside an extension can be detected at its declaration, but semantic propagation to call sites is not guaranteed. |
| Local/member composables | Partial | Annotation and declaration scanning is lexical; compiler scope and overload resolution are not available. |
| String-template interpolation | Not analyzed | The containing string literal is masked as a whole, including executable interpolation expressions. |
| Type aliases, overload resolution, imported symbols | Not resolved | The parser does not establish the semantic identity of referenced symbols. |
| Complex Kotlin grammar / malformed source | Not guaranteed | Some incomplete composable declarations are surfaced by INPUT, but unsupported syntax may still be missed or heuristically misinterpreted; absence of a finding is not proof of safety. |

## Parser reliability contract

- Source offsets and line breaks are preserved during lexical masking so findings can point back to the original source.
- Comments, ordinary strings, raw strings, nested block comments, character literals, and escaped characters must not create phantom modifier or composable matches.
- Regression tests cover fake declarations and modifier calls embedded in comments and literals, default lambda parameters, and expression-bodied declarations that must not be mistaken for block bodies.
- Direct import aliases and fully-qualified Compose annotations are recognized. Custom wrapper/meta-annotations and re-exported annotation aliases are not resolved.
- `ParsedKotlinFile.status` distinguishes `FAILED`, `PARTIAL`, and `NO_KNOWN_GAPS`. INPUT emits ERROR for failed inputs and WARNING for detected partial extraction while retaining supported declarations.
- `NO_KNOWN_GAPS` is not a complete-parse claim. This parser does not provide compiler-grade syntax correctness, symbol resolution, or complete analysis of interpolation expressions.
- See [Parser Uncertainty Contract](PARSER_UNCERTAINTY_CONTRACT.md) for the exact guarantee and out-of-scope cases.

## Fundamental limitations

Even compiler-backed PSI/FIR analysis cannot infer product intent from a fixed dimension alone. ViewLint therefore treats static findings as evidence-based risk signals, not proof of runtime breakage.

For current implementation details and regression requirements, see [Static Analysis Reliability](STATIC_ANALYSIS_RELIABILITY.md).