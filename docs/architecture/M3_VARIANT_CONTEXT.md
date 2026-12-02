# M3 — Variant-scoped platform context and AGP integration

## Purpose

Android projects can produce variants with different target SDK values, product flavors, source manifests, and merged manifests. Analysis must therefore carry metadata at the variant boundary instead of selecting the first manifest in the repository or applying one project-wide SDK value to every variant.

## Contract

`AndroidVariantContext` is the immutable API model for one named variant. It carries:

- Variant identity (`variantName`).
- Build type and flavor dimensions, each with resolution metadata.
- A variant-local `PlatformContext` for target SDK and compile SDK.
- The main source manifest, the full ordered source-manifest collection, and the merged manifest artifact as distinct fields.

Every field remains independently resolvable. An absent merged artifact is represented as unresolved; it must not silently fall back to a source manifest or another variant's artifact.

## Implemented gates

### M3-A — Context contract

The immutable `AndroidVariantContext` model carries variant identity, build type, flavor metadata, platform metadata, and separate source/effective manifest fields. Unresolved values remain explicit.

### M3-B — AGP public-API task integration

The Gradle plugin registers one analysis task per application, library, and dynamic-feature variant using AGP's public variant and artifact APIs. Each task consumes that variant's `SingleArtifact.MERGED_MANIFEST`; compile SDK is read from the typed Android DSL. The project-level tasks aggregate the variant tasks. Java-only projects retain the project-level analysis path.

The task does not silently fall back to scanning arbitrary source manifests when a merged manifest input is configured. A missing declared merged artifact fails analysis rather than borrowing another manifest.

### M3-C — Variant context propagation

Each variant task constructs an `AndroidVariantContext` and passes it through `ViewlintRuleContext`. JSON report metadata records variant name, build type, product flavors, resolved SDK values and their resolution sources, plus the merged-manifest artifact path.

### M3-D — Android SDK CI provisioning

CI installs Android platform-tools, Android 35, and build-tools 35.0.0 so TestKit fixtures can execute AGP-backed builds.

### M3-E — Source manifest provenance and multi-variant integration

The main source manifest and the complete ordered source-manifest collection are obtained from AGP's public `variant.sources.manifests` API. Reports retain both the convenient main-manifest path and all source manifest paths, separately from the merged manifest artifact.

An end-to-end application fixture uses two flavors with different target SDKs and distinct source-manifest declarations. It asserts per-variant reports and verifies that merged-manifest findings do not leak between variants.

## Remaining implementation gates

1. Scope layout resources and Kotlin/Java source discovery to the correct variant source-set graph, preserving shared sources and overlays.
2. Add supported AGP/Gradle compatibility coverage and verify that non-Android plugin application remains independent of AGP runtime classes.
3. Verify baseline, report, and quality-gate aggregate semantics across multiple variants.

## Safety invariant

Unknown variant metadata is unknown—not a reason to choose the first discovered manifest, infer a target SDK, or borrow a neighboring variant's values.
