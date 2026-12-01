# M3-A — Variant-scoped platform context contract

## Purpose

Android projects can produce variants with different target SDK values, product flavors, source manifests, and merged manifests. Analysis must therefore carry metadata at the variant boundary instead of selecting the first manifest in the repository or applying one project-wide SDK value to every variant.

## Contract

`AndroidVariantContext` is the immutable API model for one named variant. It carries:

- Variant identity (`variantName`).
- Build type and flavor dimensions, each with resolution metadata.
- A variant-local `PlatformContext` for target SDK and compile SDK.
- The source manifest path and the merged manifest artifact path as separate fields.

Every field remains independently resolvable. An absent merged artifact is represented as unresolved; it must not silently fall back to a source manifest or another variant's artifact.

## Scope of M3-A

This change defines and tests the data contract only. It does **not** claim that the Gradle plugin currently discovers Android variants or supplies merged manifest artifacts. Existing project-wide analysis remains unchanged until the AGP public-API integration milestone.

## Next implementation gates

1. Register variant-aware task inputs through supported AGP public variant/artifact APIs.
2. Feed each task exactly one `AndroidVariantContext`.
3. Parse the matching merged manifest while preserving source-manifest provenance.
4. Add multi-variant fixtures proving that SDK values and manifest artifacts never cross variant boundaries.
5. Test supported AGP/Gradle combinations and keep non-Android Gradle projects working.

## Safety invariant

Unknown variant metadata is unknown—not a reason to choose the first discovered manifest, infer a target SDK, or borrow a neighboring variant's values.
