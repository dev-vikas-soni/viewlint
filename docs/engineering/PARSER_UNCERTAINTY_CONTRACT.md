# Compose parser uncertainty contract

**Scope:** ViewLint's lexical Kotlin/Compose frontend and the non-FF `INPUT` diagnostic.

This contract defines what the frontend can report about its own extraction state. It is not a Kotlin language specification, compiler diagnostic, or guarantee that every composable declaration in a project was discovered.

## 1. Observable parser states

Every `ParsedKotlinFile` exposes a `status`:

| Status | Meaning | INPUT behavior |
|---|---|---|
| `FAILED` | The source file is missing/unreadable or lexical processing threw an exception. | Emit an ERROR: Compose source analysis incomplete. |
| `PARTIAL` | At least one recognized composable declaration could not be confidently extracted (for example, expression-bodied or unclosed block body). | Emit a WARNING: Compose analysis partially incomplete. Keep successfully extracted declarations and their rule findings. |
| `NO_KNOWN_GAPS` | The lexical pass completed and did not record a failed or incomplete recognized declaration. | No INPUT finding. This is not a claim of full Kotlin syntax coverage. |

The state is intentionally named `NO_KNOWN_GAPS`, not `COMPLETE` or `SUCCESS`: unsupported syntax that the lexical frontend cannot recognize may remain undetected.

## 2. Composable declaration markers

The frontend recognizes these annotation forms:

- `@Composable`
- `@androidx.compose.runtime.Composable`
- A direct import alias of the Compose annotation, for example `import androidx.compose.runtime.Composable as UiComposable` followed by `@UiComposable`.

Comments and literal contents are masked before extraction, preserving source offsets and line numbers. A string/comment lookalike must not create a declaration.

## 3. Partial extraction rules

When a recognized composable annotation is found, the extractor attempts to locate a named function and a balanced block body.

The following are recorded as incomplete declarations and produce an INPUT WARNING:

- An annotated declaration for which no supported named `fun` declaration can be located.
- An expression-bodied composable.
- A block-bodied composable whose matching closing brace cannot be established.

Other successfully extracted composables in the same file remain available to the rule analyzers. One incomplete declaration must not discard the entire file.

## 4. Explicitly unsupported or heuristic behavior

The following are outside the current lexical guarantee:

- Custom wrapper/meta-annotations such as `@ScreenComposable` whose definition is annotated with `@Composable` elsewhere.
- Annotation aliases imported through wrapper libraries or re-exported symbols rather than a direct alias of `androidx.compose.runtime.Composable`.
- Type resolution, overload resolution, imported-symbol identity, extension resolution, and compiler scope.
- Complete Kotlin grammar, malformed-source recovery, and all local/member declaration forms.
- String-template interpolation expressions; the containing string is masked as a whole.
- Modifier variables and aliases are not generally propagated to every use site.

Some of these constructs cannot be identified reliably without semantic/compiler-backed syntax. They may therefore not produce an INPUT warning. Their presence remains outside the analyzer contract and must not be interpreted as safe.

## 5. Severity and user interpretation

- ERROR means an input could not be read or processed.
- WARNING means a recognized composable declaration was only partially extracted.
- No INPUT finding means only that no known extraction gap was detected by this frontend.

A clean report is not proof that every Kotlin declaration was parsed, every modifier alias was resolved, or every UI risk was absent. Rule findings from supported declarations remain valid even when a separate declaration in the same file is incomplete.

## 6. Regression requirements

The contract is enforced by:

- `ComposeSourceParserTest`: lexical masking, default lambda/body boundaries, expression-bodied incompleteness, direct annotation aliases, fully-qualified annotations, and parser status.
- `InputAnalysisDiagnosticsRuleTest`: ERROR for unreadable inputs, WARNING for partial Compose extraction, no warning for supported direct annotation aliases, and no finding for supported source inputs.

Any expansion of recognized syntax must add both a parser-level regression and an INPUT-level behavior test where the uncertainty status changes.
