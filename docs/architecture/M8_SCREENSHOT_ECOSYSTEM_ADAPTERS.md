# M8 — Screenshot ecosystem adapters

## Implementation status

**Implementation and documentation complete; CI acceptance pending.** The Paparazzi and Roborazzi adapters, manifest validation, safe baseline import, Gradle task, unit tests, TestKit coverage, and usage documentation are implemented on PR #70. The latest JDK 17/21 CI run is validating the change. Keep this milestone marked as implementation-complete but not fully accepted or merged until that run passes.

## Goal

Connect ViewLint's existing visual baseline and comparison pipeline to screenshots produced by Android screenshot-testing tools, beginning with Paparazzi and Roborazzi. ViewLint imports artifacts; it does not replace, launch, or claim to execute the producer's tests.

## Scope

- Define a versioned, tool-neutral import manifest with explicit scenario-to-image mappings.
- Provide Paparazzi and Roborazzi source adapters that preserve producer name/version, variant, scenario ID, source path, and SHA-256.
- Normalize imported PNGs into ViewLint's existing `<scenarioId>.png` baseline convention.
- Expose an explicit Gradle import task. It must not be wired into `check`, `assemble`, or `viewlintRuntime`.
- Keep all imports deterministic and safe: reject path traversal, symlink escapes, duplicate scenario IDs, unsupported image formats, invalid PNGs, and checksum mismatches.
- Never overwrite an existing baseline unless the consumer explicitly opts in. Write to a staging location and atomically move validated files into place.

## Non-goals

- Adding Paparazzi or Roborazzi runtime dependencies to ViewLint.
- Discovering undocumented producer output paths or parsing tool-internal metadata.
- Running screenshot tests or treating a baseline image as proof that its producer test passed.
- Automatic baseline refresh or approval.
- Perceptual image matching, resizing, or environment normalization; M6's deterministic pixel comparator remains authoritative.

## Import manifest v1

The manifest is a JSON object with `schemaVersion: 1`, `producer` (`paparazzi` or `roborazzi`), `producerVersion`, `variant`, and a non-empty `artifacts` array. Each artifact declares `scenarioId`, a root-relative `imagePath`, and optional expected `sha256`. Scenario IDs must satisfy the existing stable ID constraints and be unique within one manifest. Paths are resolved under the configured producer output root; absolute paths, parent traversal, and symlink escapes are rejected.

Example:

```json
{
  "schemaVersion": 1,
  "producer": "paparazzi",
  "producerVersion": "1.0.0",
  "variant": "debug",
  "artifacts": [
    {
      "scenarioId": "tablet-landscape",
      "imagePath": "com.example.HomeScreen/tablet-landscape.png"
    }
  ]
}
```

Roborazzi uses the same schema with `producer: "roborazzi"`. The manifest is intentionally explicit: tool output layouts vary by plugin version and project configuration, so ViewLint does not guess paths.

## Provenance and semantics

Each import result records the producer, producer version, variant, scenario ID, original relative path, imported canonical path, SHA-256, image dimensions, and import timestamp. Imported artifacts are marked as external baselines, not runtime captures. A baseline's existence never implies that a scenario ran or passed.

## Gradle experience

Consumers configure the manifest, producer output root, and baseline destination under `viewlintRuntimeConfig`, then invoke `viewlintImportVisualBaselines` explicitly. Existing files are preserved by default. The task is independent of ADB and may run on hosted CI without an emulator.

```kotlin
viewlintRuntimeConfig {
    visualBaselineImportManifest.set(layout.projectDirectory.file("viewlint-screenshot-import.json"))
    visualBaselineImportSourceDirectory.set(layout.projectDirectory.dir("app/build/outputs/roborazzi"))
    visualBaselineDirectory.set(layout.projectDirectory.dir("viewlint-visual-baselines"))
    visualBaselineImportOverwriteExisting.set(false)
}
```

Run `./gradlew viewlintImportVisualBaselines` only after the producer's screenshot task has completed. The destination contains canonical `<scenarioId>.png` files and `viewlint-imported-baselines.json` with producer/version, variant, source path, SHA-256, and dimensions. Configure the same `visualBaselineDirectory` for runtime comparison. The importer never runs screenshot tests itself and never updates baselines as a side effect of `viewlintRuntime`.

## Acceptance criteria

- Manifest parsing is schema-versioned and rejects malformed or ambiguous entries.
- Both Paparazzi and Roborazzi adapters produce identical canonical baseline semantics for equivalent inputs.
- Path traversal, symlink escape, duplicate IDs, bad checksums, invalid PNGs, and overwrite attempts are covered by tests.
- Import output is deterministic apart from the recorded import timestamp; hashes and canonical filenames are stable.
- TestKit proves the task is opt-in and that static/runtime task graphs do not acquire a dependency on it.
- No Paparazzi/Roborazzi implementation classes or dependencies leak into ViewLint's runtime classpath.
- Documentation clearly distinguishes imported baselines from executed runtime evidence.
