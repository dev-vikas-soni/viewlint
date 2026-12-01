# Compose source analysis

ViewLint inspects Kotlin source text for Compose-related declarations and modifier patterns. It does not compile the consumer project, resolve Kotlin symbols, execute composables, or inspect the Compose runtime layout tree.

## Patterns covered

The built-in Compose rules cover:
- Fixed `width`, `height`, and `size` modifiers (FF007).
- Restrictive `requiredWidth`, `requiredHeight`, and related required-size modifiers (FF008).
- Missing detectable adaptive-layout cues in selected composable structures (FF009).
- Modifier chains that constrain both dimensions (FF010).

The parser extracts composable structure and modifier calls and applies semantic heuristics for component roles, text-bearing content, leaf visuals, input surfaces, and scroll behavior.

## Interpretation

A finding means the source pattern matched a heuristic. It is not proof that the rendered content clips or fails on a large display. A fixed dimension may be intentional, and a missing recognized cue does not prove that the UI is non-adaptive.

## Known limitations

- No Kotlin PSI/FIR or type resolution.
- No interprocedural data flow or call-graph analysis.
- Helper functions and modifier values stored elsewhere may not be followed.
- Custom modifier extensions may not be understood.
- Heuristic role inference can be uncertain; confidence communicates that uncertainty.

Prefer flexible constraints and window-aware layout decisions where appropriate, but validate the actual UI with previews, tests, and representative devices.
