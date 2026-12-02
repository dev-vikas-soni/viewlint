# Historical ViewLint 1.1.0 — Reddit Feedback Regression Audit

This is a historical engineering record of the Reddit-feedback review conducted for ViewLint 1.1.0. Its descriptions of implementation behavior and proposed fixes are time-bound to that review; they are not a reliable description of current main-branch behavior. Use the current rule catalog, rule contract matrix, and executable tests for current behavior. The proposed work below is retained as historical context, not as a list of outstanding defects.

---

## Issue 1: FF007 — Arbitrary Dimension Threshold Behavior

### Original Problem
Community concern: FF007 treated hardcoded dimensions (such as 150dp or similar thresholds) as automatically problematic without understanding the component's role, layout context, or parent constraints. Fixed dimensions can be legitimate for OTP input fields, buttons, touch targets, icons, illustrations, compact controls, and decorative components.

### Implementation behavior recorded at the time of the 1.1.0 audit
`HardcodedDimensionAnalyzer` previously used hardcoded numeric thresholds (e.g. `dpValue <= 48.0`, `dpValue <= 64.0`, and confidence levels based on whether `dpValue > 120.0`). While it excluded small visual elements and input surfaces, large fixed dimensions or moderate fixed dimensions (e.g., 150dp) without text content were flagged with MEDIUM/HIGH confidence without deeper semantic context on bounding parent constraints or scroll relationships.

### Root Cause
Static analysis relied heavily on absolute numeric size thresholds (e.g., > 64dp, > 120dp) rather than evaluating layout semantics, bounding parent constraints, axis orientation, and scroll mitigation comprehensively.

### Relevant Source Files
- [HardcodedDimensionAnalyzer.kt](../viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/rules/HardcodedDimensionAnalyzer.kt)
- [ComposeSourceParser.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/ComposeSourceParser.kt)

### Proposed follow-up recorded at the time of the audit
1. Remove reliance on arbitrary universal dimension cutoffs for classifying structural risks.
2. Evaluate semantic context: component role, scroll relationship (e.g., inside LazyColumn/LazyRow or verticalScroll), parent container constraints, and modifier chains (e.g., defaultMinSize, weight, fillMaxWidth).
3. When context is ambiguous or insufficient, assign UNKNOWN/LOW confidence instead of manufacturing high-confidence findings.
4. Ensure legitimate fixed dimensions (buttons, touch targets, icons, compact controls, OTP cells, bounded decorative components) are correctly recognized and not falsely flagged.

### Regression tests requested by the historical audit
- OTP input with intentional fixed dimensions.
- Small icon and button with fixed dimensions.
- Touch-target dimensions.
- Fixed dimensions on large content containers vs bounded parents.
- Flexible dimensions (`fillMaxWidth`, `weight`).
- Fixed-height content inside a vertically scrolling `LazyColumn`.
- Modifier chains containing `defaultMinSize`.
- Dimensions with ambiguous semantic roles (assigned LOW/UNKNOWN confidence).

### Acceptance criteria proposed by the historical audit
- Legitimate fixed geometry is not incorrectly reported as high confidence.
- Genuine adaptive layout risks remain detectable.
- No universal dimension threshold substitutes for semantic analysis.

---

## Issue 2: Legitimate Composables — OTP and Leaf Components

### Original Problem
ViewLint flagged legitimate fixed geometry such as `OtpTextField` or custom leaf controls simply because they contained hardcoded dimensions.

### Current Implementation Behavior
Leaf and input component detection relied primarily on matching naming keywords (`otp`, `textfield`, `input`, `icon`, etc.). Custom leaf controls without explicit naming keywords were sometimes misclassified as layout containers or unknown components.

### Root Cause
Over-reliance on string keyword matching in function names rather than structural syntax analysis (e.g., checking child content lambda, layout primitives, text content, and nesting depth).

### Relevant Source Files
- [ComposeSourceParser.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/ComposeSourceParser.kt)

### Proposed Fix
1. Improve leaf component and input surface detection by analyzing structure (e.g., absence of layout container children, presence of text input primitives like `BasicTextField` or `TextField`, character cells, and pin code fields).
2. Distinguish leaf controls from layout containers without assuming all custom composables are containers or leaves.
3. Preserve UNKNOWN classification when evidence is inconclusive.
4. Avoid special-case name suppression for specific symbols (`OtpTextField`), ensuring robust generic role resolution.

### Required Regression Tests
- `OtpTextField` with fixed dimensions (no false-positive finding).
- Generic custom leaf control with fixed dimensions.
- Custom content container with risky fixed dimensions.
- Button, icon, and input cell components.
- Unknown custom composables with ambiguous roles.

### Acceptance Criteria
- `OtpTextField` and leaf controls are correctly classified without name-based hardcoding.
- Content containers retain appropriate risk analysis.

---

## Issue 3: FF009 — Duplicate Findings

### Original Problem
The NiaApp-like example produced duplicate FF009 findings when the same adaptive evidence or screen container was encountered through multiple analysis paths or parent-child resolution passes.

### Current Implementation Behavior
Findings generated across composable parser invocations or multi-pass relationship resolvers sometimes created duplicate records for the same composable name and location.

### Root Cause
Lack of deduplication in finding generation and signature stabilization across multiple analysis paths or cross-file relationship references.

### Relevant Source Files
- [MissingAdaptiveHandlingAnalyzer.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/rules/MissingAdaptiveHandlingAnalyzer.kt)
- [ComposeSourceParser.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/ComposeSourceParser.kt)

### Proposed Fix
1. Implement robust finding deduplication based on stable signatures (`ruleId`, `file`, `line`, `evidence` / composable identity).
2. Ensure relationship parsing and source discovery do not duplicate composable records during source collection.
3. Preserve distinct findings when representing independent source locations or separate risks.

### Required Regression Tests
- NiaApp-like scenario where parent delegates adaptive handling to child or multi-path analysis occurs.
- Verify exactly one FF009 finding is produced per distinct semantic risk.
- Test independent risks in the same file or across files.

### Acceptance Criteria
- No duplicate FF009 findings for the same composable instance.
- Distinct risks remain fully reported.

---

## Issue 4: Cross-File Composable Relationships

### Original Problem
`rememberNiaAppState` was incorrectly flagged when adaptive behavior was delegated to a child composable. Previous cross-file indexing relied on lexical containment, which does not establish true Compose parent-child semantics.

### Current Implementation Behavior
Parent-child inference checked if a child composable name appeared inside a parent text block without distinguishing between composable declarations, state-holder functions (`rememberNiaAppState`), helper utilities, and UI layout nesting.

### Root Cause
Lexical string containment matching (`Regex("\\b${comp.name}\\s*\\(")`) incorrectly matched state-holder functions and utility calls as layout children.

### Relevant Source Files
- [ComposeSourceParser.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/ComposeSourceParser.kt)

### Proposed Fix
1. Distinguish composable invocations from state-holder functions (e.g., functions starting with `remember` or returning state holders), ordinary utility functions, and modifier helpers.
2. Build a bounded, deterministic relationship model using scoping and layout primitives.
3. Recognize adaptive behavior delegated through child composables when valid invocation relationships are established.
4. Report UNKNOWN or LOW confidence when cross-file semantic relationships cannot be definitively resolved.

### Required Regression Tests
- Multi-file example (`NiaApp.kt`, `NiaAppState.kt`, `AdaptiveContent.kt`).
- Verify `rememberNiaAppState` is not flagged for missing adaptive handling.
- Test ordinary function invocations, nested lambdas, multiple adaptive children, and unresolved references.

### Acceptance Criteria
- State-holder functions (`rememberNiaAppState`) are not falsely flagged.
- Delegated adaptive behavior suppresses parent warnings when verified.

---

## Issue 5: Production, Test and Demo Source Separation

### Original Problem
Production static analysis was contaminated by test, demo, benchmark, or sample source code residing in `src/test`, `src/androidTest`, sample directories, or benchmarks.

### Current Implementation Behavior
Source file discovery walked project directories and filtered out basic build directories, but did not cleanly distinguish production source sets (`src/main`) from test (`src/test`), instrumentation (`src/androidTest`), benchmarks, or samples unless named or placed in specific exclusion patterns.

### Root Cause
Broad file-system tree traversal without respecting Gradle source-set boundaries and variant configuration.

### Relevant Source Files
- [ViewlintPlugin.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-gradle-plugin/src/main/kotlin/com/viewlint/gradle/ViewlintPlugin.kt)
- [ComposeSourceParser.kt](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/compose/ComposeSourceParser.kt)

### Proposed Fix
1. Update source discovery in `ViewlintPlugin` and `ViewlintContext` to strictly default to production source sets (`src/main` and standard production kotlin/java directories), while excluding `src/test`, `src/androidTest`, `benchmarks`, `samples`, and `demo` directories unless explicitly configured.
2. Add a backward-compatible Gradle DSL extension (`viewlint { sourceSets { includeTests.set(false); includeAndroidTests.set(false); includeBenchmarks.set(false); includeSamples.set(false) } }`).

### Required Regression Tests
- Project structure containing production sources, test sources, instrumentation tests, benchmarks, and samples.
- Verify production analysis analyzes production sources only by default.
- Verify enabling test sources via DSL includes them when requested.

### Acceptance Criteria
- Production reports are free of test/demo/benchmark pollution.
- Source sets are correctly filtered by default and configurable via Gradle DSL.


---

## Current status and reading guidance

This audit is retained for historical context. Do not assume that the proposed fixes are still pending, that every described root cause remains present, or that the old acceptance criteria describe current implementation. Current rule behavior is defined by the source code, executable tests, [rule contract matrix](engineering/RULE_CONTRACT_MATRIX.md), and [rule catalog](rules/README.md). The old local-machine file links have been replaced with repository-relative source links.
