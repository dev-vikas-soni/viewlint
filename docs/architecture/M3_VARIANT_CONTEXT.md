# M3 — Variant-scoped platform context and AGP integration

**Status: M3-A through M3-I complete.**

## Purpose

Android projects can produce variants with different target SDK values, product flavors, source manifests, merged manifests, and source roots. Analysis carries metadata and inputs at the variant boundary rather than selecting the first manifest or applying one project-wide SDK value to every variant.

## Contract

`AndroidVariantContext` is the immutable model for one named variant. It carries variant identity, build type and flavor metadata, variant-local `PlatformContext` for target/compile SDK, the main source manifest, the ordered source-manifest collection, and the merged-manifest artifact as a separate effective-manifest input.

An absent or unresolved field remains unknown. It must not silently fall back to a source manifest or another variant's artifact.

## Implemented gates

- **M3-A — Context contract:** immutable variant identity, build type, flavor metadata, platform metadata, and separate source/effective manifest fields. Unresolved values remain explicit.
- **M3-B — AGP public-API task integration:** tasks for application, library, and dynamic-feature variants consume that variant's merged manifest through public AGP APIs. Compile SDK is read from the typed Android DSL. Project-level tasks aggregate variants; Java-only/non-Android projects retain the project-level path.
- **M3-C — Context propagation:** variant context reaches `ViewlintRuleContext`; JSON metadata records variant, build type, flavors, SDK values/resolution sources, and merged-manifest path.
- **M3-D — Android SDK CI:** CI provisions platform-tools, Android platform 35, and build-tools 35.0.0 for AGP TestKit fixtures.
- **M3-E — Manifest provenance:** main and ordered source manifests come from AGP's public source-manifest API and remain separate from the merged artifact. A two-flavor fixture checks isolation.
- **M3-F — Variant-scoped sources:** lazy AGP Java/resource source providers scope Kotlin/layout discovery to each variant. Empty provider results do not fall back to project-wide discovery.
- **M3-G — Aggregate task:** the multi-flavor fixture invokes public `viewlint` and verifies both variants are scheduled with isolated reports.
- **M3-H — Compatibility matrix:** the fixture runs with AGP 8.7.3 + Gradle 8.9 and AGP 8.13.2 + Gradle 8.13.
- **M3-I — Variant baselines and aggregate gates:** Android variants use variant-suffixed baseline paths. Every variant produces its report and gate outcome before aggregate failure is evaluated; failing variants are listed in stable variant-name order. Non-Android projects retain direct task-level gate failure behavior.

## Verification

M3-H and M3-I CI passed on JDK 17 and JDK 21. M3-I merged as PR #64 (squash commit `2c8b4f625fc6e0db80bc2d9382f63fb223938e47`).

## Safety invariants

- Unknown variant metadata is unknown—not a reason to infer a target SDK or borrow another variant's values.
- A missing merged-manifest artifact is not replaced with a source manifest.
- Empty AGP source providers do not trigger project-wide discovery.
- Variant reports and baselines do not share state.
- Aggregate failure must not prevent variant reports from being generated.
