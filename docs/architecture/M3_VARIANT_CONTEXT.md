# M3 — Variant-scoped platform context and AGP integration

## Purpose

Android projects can produce variants with different target SDK values, product flavors, source manifests, and merged manifests. Analysis must therefore carry metadata at the variant boundary instead of selecting the first manifest in the repository or applying one project-wide SDK value to every variant.

## Contract

`AndroidVariantContext` is the immutable API model for one named variant. It carries:

- Variant identity (`variantName`).
- Build type and flavor dimensions, each with resolution metadata.
- A variant-local `PlatformContext` for target SDK and compile SDK.
- The source manifest path and the merged manifest artifact path as separate fields.

Every field remains independently resolvable. An absent merged artifact is represented as unresolved; it must not silently fall back to a source manifest or another variant's artifact.

## Implemented gates

### M3-A — Context contract

The immutable `AndroidVariantContext` model carries variant identity, build type, flavor metadata, platform metadata, and separate source/effective manifest fields. Unresolved values remain explicit.

### M3-B — AGP public-API task integration

The Gradle plugin registers one analysis task per application, library, and dynamic-feature variant using AGP's public variant and artifact APIs. Each task consumes that variant's `SingleArtifact.MERGED_MANIFEST`; compile SDK is read from the typed Android DSL. The project-level tasks aggregate the variant tasks. Java-only projects retain the project-level analysis path.

The task does not silently fall back to scanning arbitrary source manifests when a merged manifest input is configured. A missing declared merged artifact fails analysis rather than borrowing another manifest.

### M3-C — Variant context propagation

Each variant task now constructs an `AndroidVariantContext` and passes it through `ViewlintRuleContext`. JSON report metadata records variant name, build type, product flavors, resolved SDK values and their resolution sources, plus the merged-manifest artifact path. The source-manifest field remains explicitly unresolved until variant-aware source manifest provenance is implemented.

A report serialization regression test verifies variant identity, SDK provenance, flavor data, and the distinction between unresolved source manifest and known merged artifact.

## Remaining implementation gates

1. Add real AGP TestKit fixtures with at least two variants whose merged manifests have deliberately different target SDK and manifest declarations; prove there is no cross-variant leakage.
2. Resolve source-manifest provenance using the public variant/source-set model, without selecting an arbitrary source manifest.
3. Scope layout and Kotlin source/resource discovery to the correct variant/source-set graph, or clearly model shared sources and overlays.
4. Add supported AGP/Gradle compatibility coverage and verify that non-Android plugin application remains independent of AGP runtime classes.
5. Verify baseline, report, and quality-gate aggregate semantics across multiple variants.

## Safety invariant

Unknown variant metadata is unknown—not a reason to choose the first discovered manifest, infer a target SDK, or borrow a neighboring variant's values.
