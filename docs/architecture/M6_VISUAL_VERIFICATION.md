> **Status on main:** M6 implementation is merged. Developer-controlled emulator validation of real screenshot/hierarchy capture and baseline comparison remains an acceptance gate. A passing JVM/TestKit suite alone does not satisfy that gate.

# M6 — Visual and semantic verification

## Execution model

M6 extends the opt-in M5 scenario engine. When `viewlintRuntimeConfig.captureVisualEvidence` is enabled, the runtime task captures evidence in the scenario-completion callback, before app-session cleanup. Capture is disabled by default and is not attached to `check` or `assemble`.

Each executed scenario produces a PNG screenshot and UIAutomator hierarchy XML, plus a SHA-256 screenshot digest and scenario/variant/device provenance. Non-executed outcomes (unsupported, skipped, cancelled, or timed out before execution) are explicitly recorded without capturing a misleading screen. Artifacts are written to `build/reports/viewlint/runtime/<variant>/visual/<scenarioId>.png` and `<scenarioId>.xml`.

## Baselines and deterministic comparison

Configure the extension:

```kotlin
viewlintRuntimeConfig {
    captureVisualEvidence.set(true)
    visualBaselineDirectory.set(layout.projectDirectory.dir("viewlint-visual-baselines"))
    visualDiffAllowedChangedPixelRatio.set(0.0)
    sourceAnchorsFile.set(layout.projectDirectory.file("viewlint-source-anchors.json"))
}
```

A baseline is named `<scenarioId>.png`. The comparator requires identical dimensions, compares ARGB channels using an explicit per-channel threshold, computes changed-pixel count/ratio, and extracts four-neighbour connected regions. It never resizes or aligns images. The task currently uses a zero per-channel threshold and passes only when the changed-pixel ratio is within the configured allowance.

A missing baseline is reported as `BASELINE_MISSING`; it is not silently treated as a passing comparison. With no baseline directory configured, capture still occurs and comparison is not run. A dimension mismatch or image decode failure is not a pass.

## Runtime hierarchy and source correlation

The hierarchy parser disables DTD and external entity processing. It records class, resource ID, text, content description, bounds, clickable and scrollable attributes when present. Missing attributes remain null. UIAutomator hierarchy is not a complete Compose semantics tree and is not proof of accessibility quality.

Optional source anchors are a JSON array. Each item requires `findingId` and `sourcePath`; optional fields are `startLine`, `resourceId`, `composeTestTag`, and `accessibleLabel`. Unique resource IDs and Compose test tags are high-confidence matches; unique accessible labels are medium-confidence. Ambiguous matches are low-confidence and unmatched anchors remain explicit. Correlation output includes its matching method and warns that correlation is not proof of causal ownership.

## Safety and limits

- Capture runs only on an explicitly selected local emulator (`emulator-N`).
- No automatic UI crawling, interaction inference, app-data clearing, or baseline update occurs.
- Screenshot comparison is deterministic pixel comparison, not perceptual similarity or layout normalization.
- Emulator/OEM rendering, font rasterization, animations, clocks and dynamic content can create legitimate diffs. Stabilize app state and use narrowly justified thresholds.
- Screenshots and hierarchy dumps may contain user data. Apply the consuming project's artifact retention/access controls.
- Static analysis remains independent of runtime visual evidence. A planned scenario is not a captured scenario, and a captured screenshot is not an accessibility assertion.

## Acceptance gates

M6 release acceptance is exercised by the `hosted-runtime-acceptance` job in `.github/workflows/viewlint.yml`. It provisions an Android API 35 Google APIs x86_64 emulator, runs the checked-in runtime smoke consumer, and verifies a passing scenario, PNG dimensions and SHA-256, hierarchy contents, source/runtime correlation, and empty cleanup diagnostics. The evidence artifact is retained per workflow run. This is a controlled integration smoke test, not broad device coverage; additional API levels, physical devices, foldables, and OEM-specific behavior remain outside this gate. A skipped or cancelled emulator job is not a pass.
