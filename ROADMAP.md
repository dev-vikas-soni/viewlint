# ViewLint Roadmap

> Product direction: Android UI Compatibility Verification for XML Views and Jetpack Compose. This roadmap distinguishes completed main-branch work from published release capabilities.

## Product goal

Identify adaptive-UI risks in Android source, explain which environments may be affected, and progressively validate those risks with runtime evidence. XML Views and Compose remain equal targets with independent frontends and shared reasoning where parity is demonstrated.

## Release boundary

The documented published release remains **1.1.1** until a newer version is tagged and published. Main has advanced through M1–M3 after that release. This roadmap describes main; do not assume every merged capability is present in plugin 1.1.1.

ViewLint remains static-only today. It does not launch emulators, install APKs, execute UI scenarios, inspect runtime hierarchies, capture screenshots, or compare rendered output.

## Main-branch milestone status

| Milestone | Focus | Outcome | Status |
|---|---|---|---|
| M0 | Stable static foundation | Plugin, rules, reports, baselines, gates, custom-rule SPI | Complete |
| M1 | Static analysis trust | Rule acceptance matrix, external corpus review, scale/memory evidence, parser uncertainty contract | Complete |
| M2 | Semantic UI model | Versioned internal IR, independent XML/Compose projections, Compose FF007 migration, parity tests | Complete |
| M3 | Platform and variant intelligence | AGP variant tasks, merged-manifest context, variant-scoped source discovery, isolated baselines and aggregate gates | Complete |
| M4 | Scenario planning | Risk-driven adaptive scenarios and preview/screenshot evidence discovery | Next |
| M5 | Runtime verification | Opt-in emulator execution, install/launch, scenario execution, observations | Planned |
| M6 | Visual and semantic comparison | Screenshot/layout evidence, stable diffs, issue-to-source correlation | Planned |
| M7 | CI and ecosystem integration | CI workflows, adapters, reproducible artifacts and extension points | Planned |

Milestones are capability gates, not calendar commitments. Completion requires exit criteria and test evidence.

## M1 — Static analysis trust

**Complete for the documented scope.** M1 closed the rule acceptance matrix, pinned external corpus review, repeatable scale/process-memory characterization, and parser uncertainty contract. The curated corpus does not support production-wide precision/recall claims. See [M1 closeout audit](docs/engineering/M1_CLOSEOUT_AUDIT.md).

## M2 — Shared semantic UI model

**Complete.** M2 introduced internal schema v1 while retaining independent XML and Compose parsers. Both frontends project source spans, provenance, axis constraints, relationships, scroll context, adaptive evidence, raw facts, and explicit uncertainty. Compose FF007 consumes semantic nodes. Parity tests cover equivalent content-container roles and exact dimensions, unknown-dimension preservation, independent provenance, and source locations. The migration did not replace either parser or migrate every rule. See [semantic UI model contract](docs/architecture/SEMANTIC_UI_MODEL.md).

## M3 — Platform and variant intelligence

**Complete (M3-A through M3-I).** M3 introduced public AGP variant/artifact integration, per-variant merged manifests and platform context, source-manifest provenance, variant-scoped Kotlin/resource discovery, aggregate task wiring, compatibility fixtures, isolated variant baselines, and deterministic aggregate quality-gate failures. Java-only/non-Android projects retain their project-level path.

Explicitly tested Android pairs: AGP 8.7.3 + Gradle 8.9, and AGP 8.13.2 + Gradle 8.13. See [M3 variant context](docs/architecture/M3_VARIANT_CONTEXT.md) and [compatibility](docs/engineering/compatibility.md).

## M4 — Plan adaptive scenarios from risk

**Goal:** translate static findings and project configuration into a small, explainable set of environments worth validating.

Environment dimensions include window width/height in dp, orientation, multi-window/resizable state, fold posture/display features, API/target-SDK behavior, density, font scale, locale, layout direction, theme, and relevant system UI conditions.

Work:
- Audit existing adaptive-profile, coverage, Compose Preview, and screenshot-tool discovery groundwork before promoting it to a user-facing contract.
- Define a versioned environment/profile model with explicit known, unknown, and unsupported values.
- Generate scenarios from finding impact, resource qualifiers, and meaningful boundaries—not a full Cartesian product.
- Select compact/medium/expanded windows, orientation, fold posture, split-screen, large font scale, and API-specific cases only when relevant.
- Support explicit user profiles, deterministic selection, and a configurable scenario budget.
- Distinguish configured, discovered, selected, executed, passed, failed, skipped, and unsupported.
- Treat previews and screenshot-test dependencies as discovery evidence only; never count them as executed validation.
- Validate resource-qualifier matching against Android tooling; do not claim a home-grown resolver is AAPT2-equivalent.

Exit criteria:
- Every selected scenario has a traceable reason linked to a finding, platform condition, or explicit profile.
- Selection is deterministic, bounded, and testable.
- Coverage denominators include only eligible, selected scenarios.
- Unknown environment dimensions remain unknown.
- Preview/dependency discovery is separate from execution evidence.
- XML and Compose findings can both contribute to scenario selection.

## M5 — Opt-in runtime verification

Add a separate runtime module/adapter and explicit tasks such as `viewlintRuntime` and `viewlintVerify`; do not silently start emulators from `check` or `assemble`. Support developer-controlled emulator discovery, install/launch, configured scenario drivers, logs/screenshots, timeouts, cleanup, and distinct partial/failure outcomes. Runtime tasks remain opt-in and isolated from static dependencies. Record emulator image, API, resolution, density, window state, app variant, and scenario configuration. Never wipe app data or perform destructive actions without explicit configuration.

## M6 — Visual and semantic verification

Integrate screenshot tools such as Paparazzi/Roborazzi where public contracts permit; add deterministic capture, normalization, alignment, changed-region extraction, thresholds, and environment-specific baselines. Where available, collect accessibility/UI hierarchy evidence. Correlate static finding → affected environment → executed scenario → screenshot/hierarchy evidence. Screenshot diffs alone do not prove accessibility or interaction correctness.

## M7 — CI, reporting, and ecosystem

Unify static findings, scenarios, runtime outcomes, and visual evidence without conflating their semantics. Keep SARIF focused on source-addressable findings; attach runtime artifacts separately. Support bounded static-only, selected-emulator, and full-verification CI modes, reproducible artifacts, and independently testable adapters.

## Architecture principles

1. Static first, runtime opt-in.
2. Views and Compose parity with separate source frontends.
3. Public Gradle/AGP contracts only.
4. Evidence before scores.
5. Unknown is not safe.
6. Risk-driven, bounded scenarios.
7. Reproducibility of tool, variant, environment, and artifacts.
8. Runtime dependencies remain modular.
9. No unsafe automatic UI crawling.
10. Platform behavior is versioned and traceable.

## Non-goals

- Building a hosted device farm as the core product.
- Claiming exhaustive coverage of every device/OEM skin.
- Replacing AndroidX UI tests, Espresso, Compose UI tests, Paparazzi, or Roborazzi.
- Treating screenshots alone as proof of accessibility or interaction correctness.
- Making emulator execution mandatory for every Gradle build.
- Publishing a universal adaptive-UI score without a defensible validation model.

For implementation details, see [target architecture](docs/roadmap/target-architecture.md) and the [documentation hub](docs/README.md).
