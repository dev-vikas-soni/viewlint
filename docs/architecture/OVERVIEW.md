# Architecture overview

ViewLint is a static, source-oriented analyzer for adaptive Android UI risks. Its purpose is to flag source patterns that deserve engineering review—not to claim that a screen is broken or to prove that a screen works on a particular device.

## Inputs

- Source `AndroidManifest.xml` files located under project `src` directories.
- XML files inside directories whose names begin with `layout`.
- Eligible Kotlin `.kt` source files.
- Optional AGP platform metadata resolved by the Gradle adapter.
- Optional third-party rule providers from the `viewlintRules` configuration.

## Outputs

A normalized list of findings is used by the console, JSON, HTML, and SARIF writers, baseline comparison, priority scoring, module attribution, and quality-gate evaluation.

## Non-goals in 1.1.1

No emulator launch, APK installation, runtime screenshot capture, accessibility hierarchy inspection, automatic UI crawling, screenshot diffing, or device-matrix execution is performed by the current plugin.
