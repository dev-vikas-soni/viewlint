# Architecture overview

ViewLint combines static adaptive-UI risk analysis with an optional runtime verification path on the repository's main branch. The two paths share scenario and reporting context where appropriate, but static findings and runtime evidence remain separate. Neither path claims universal device coverage or proves accessibility by itself.

## Static inputs

- Android variant merged-manifest artifacts and source-manifest provenance when an AGP variant task is used.
- Source manifests for the project-level path when no variant artifact is supplied.
- XML layout resources from the selected project/variant resource roots.
- Eligible Kotlin source files from the project or selected Android variant source roots.
- Optional AGP platform metadata and custom-rule providers from viewlintRules.

## Static outputs

The engine normalizes findings for console, JSON, HTML, and SARIF reports, baseline comparison, priority scoring, module attribution, and quality-gate evaluation. Android variant reports and baselines are isolated by variant; aggregate tasks summarize variant gate outcomes.

## Scenario planning

M4 produces a deterministic, bounded list of environment scenarios selected from static risk signals. Each selection retains its score and reasons. A selected scenario is a plan only: it is not evidence that a device executed or passed it.

## Optional runtime inputs and outputs on main

Runtime tasks consume an explicitly supplied M4 selected-scenario plan, APK artifact, application ID, local emulator serial, and developer-authored ScenarioDriver providers. The task records execution outcomes and can optionally collect PNG screenshots and UIAutomator hierarchy XML, compare screenshots with configured PNG baselines, and correlate explicit static source anchors with hierarchy nodes.

Runtime tasks are opt-in and are not wired to check or assemble. The consumer is responsible for provisioning a ready local emulator and suitable scenario drivers.

## Important limitations

- Kotlin analysis is source-based and heuristic; it does not compile consumer code or resolve every symbol.
- XML parsing does not reproduce all AAPT2/runtime resource-selection behavior.
- Static findings do not prove that a rendered screen clips or fails.
- Scenario planning does not imply execution.
- Runtime execution does not automatically navigate or crawl arbitrary UI.
- UIAutomator hierarchy is not a complete Compose semantics or accessibility tree.
- Screenshot comparison is deterministic pixel comparison; it does not resize, align, or perceptually normalize images.
- A missing baseline is reported as missing, not as a passing comparison.
- Emulator-backed acceptance remains separate from implementation being merged to main.
- The published 1.1.1 artifact does not automatically include main-branch runtime capabilities; see [the roadmap](../../ROADMAP.md).
