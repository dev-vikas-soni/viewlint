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

### M3-F — Variant-scoped source discovery

Each Android variant task consumes the lazy AGP `Sources.java.all` and `Sources.res.all` providers. Layout and Kotlin source discovery is restricted to those variant roots; shared roots included by AGP remain available to each applicable variant. An empty provider result remains empty and never falls back to a repository-wide scan. The multi-flavor TestKit fixture asserts that each report contains its own layout and Kotlin source and excludes the other flavor's files.

### M3-G — Aggregate task integration

The multi-flavor TestKit fixture invokes the public `viewlint` aggregate task rather than invoking individual variant tasks directly. It verifies that the aggregate schedules both variants and writes both isolated reports with the correct metadata and findings. This protects the user-facing task path, not just the lower-level variant task registrations.

### M3-H — AGP and Gradle compatibility matrix

The Android variant TestKit fixture runs against two documented AGP/Gradle pairs: AGP 8.7.3 with Gradle 8.9, and AGP 8.13.2 with Gradle 8.13. Both exercise the same multi-flavor source/manifest isolation assertions and the public aggregate task. The existing Java-only and non-Kotlin TestKit fixtures continue to validate plugin application without applying AGP.

## Remaining implementation gates

1. Verify baseline and quality-gate failure semantics across multiple variants, including deterministic aggregate failure reporting.

## Safety invariant

Unknown variant metadata is unknown—not a reason to choose the first discovered manifest, infer a target SDK, or borrow a neighboring variant's values.
