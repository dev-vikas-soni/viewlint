# M12 — Syntax-aware and resource-aware analysis

**Status: implementation PR in review.** This document records implemented behavior and remaining acceptance boundaries. It does not claim compiler-grade Kotlin semantic analysis.

## Scope delivered in this PR

### Kotlin source boundaries

- The existing Kotlin lexical frontend remains the production parser. No Kotlin compiler artifact is added to the plugin runtime graph.
- Supported block-body composable declarations now retain 1-based start line/column, end line/column, and zero-based end-exclusive character offsets.
- The lexer continues masking comments and string/character literal contents while preserving source offsets and newlines.
- Regression coverage includes nested lambdas, braces inside strings, malformed/incomplete declarations, escaped literals, raw strings, nested comments, and expression-bodied composables.

The offsets describe the lexical declaration boundary recognized by this frontend. They are not PSI node ranges and do not imply complete Kotlin grammar coverage. Expression-bodied and unsupported declarations remain explicitly partial.

### XML source boundaries and security

- XML layout nodes now retain 1-based element line/column and zero-based element-start offsets.
- The SAX parser continues using the fail-closed SecureXmlParser configuration: DOCTYPE declarations and external entities are disabled; unsupported security features fail parser construction.
- Existing XXE/DOCTYPE rejection tests remain part of the analyzer suite.

### Dimension resource index

DimensionResourceIndex is built from an explicit collection of resource XML files. It does not walk project directories; Gradle integration must pass declared resource inputs.

Supported resolution:
- @dimen/name references and alias chains.
- Numeric dp and dip values.
- Default values/, values-sw<N>dp/, values-w<N>dp/, values-h<N>dp/, and port / land qualifier matching.
- Most-specific compatible width/height qualifier selection.

Missing resources, cycles, unsupported values, ambiguous candidates, and unsupported qualifier directories are not guessed. XML semantic projection keeps the original resource expression and records a viewlint:layout_*_resource_status fact. If no index is supplied, the dimension remains unknown with INDEX_UNAVAILABLE.

This index intentionally does not yet implement the complete Android resource-qualifier precedence matrix (locale, density, night mode, API level, and every qualifier combination). Those directories are excluded rather than treated as defaults.

### Material 3 Adaptive evidence

The Compose semantic projection recognizes:
- Material adaptive pane scaffolds.
- Adaptive pane values/directives.
- Existing window adaptive info, adaptive grids, flow layouts, fold/display features, and adaptive navigation cues.
- Caller-configured custom adaptive container names through the adapter argument.

These are source evidence cues with provenance, not proof that every runtime window size is handled correctly.

## Validation added

- Resource value and alias resolution.
- sw<N>dp qualifier selection.
- Missing, unsupported, and cyclic resource references.
- XML resource-aware semantic projection and exact source coordinates.
- Kotlin declaration offsets and nested-lambda/string-brace adversarial cases.
- Material adaptive scaffold/pane/custom-container evidence.

## Explicit remaining gates

The following are not claimed complete by this PR:
- A measured PSI vs LightTree vs existing-parser accuracy/startup/throughput/heap comparison. The production parser remains dependency-light until that experiment justifies compiler integration.
- Full Android resource qualifier precedence and configuration selection across locale, density, night mode, API level, and combined qualifiers.
- Project-wide resource-index wiring from every Android variant's declared Gradle resource inputs.
- Full Now in Android, NewPipe, Mihon, and representative Views regression-corpus acceptance on the current M12 implementation.
- FF008–FF010 migration to shared semantic facts.

These are tracked as remaining M12 acceptance work rather than silently represented as shipped. No public plugin DSL, task name, rule ID, or report schema is changed by this PR.
