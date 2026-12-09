# M16 — External consumer acceptance

## Goal

Prove the published ViewLint 2.0.0 Gradle plugin can be resolved and used by a clean,
independent Gradle consumer. M16 closes the gap between repository-local TestKit
coverage and a real plugin-marker / implementation-artifact resolution path.

## Included

- A standalone sample under samples/consumer-smoke that applies the published
  io.github.dev-vikas-soni.viewlint plugin at version 2.0.0.
- No composite build, plugin-under-test classpath, local Maven publication, or
  repository-local module dependency is used by the consumer.
- A fresh temporary Gradle user home by default, so cached plugin artifacts cannot
  silently satisfy plugin resolution.
- Representative AndroidManifest.xml, XML layout, and Kotlin source inputs.
- An executable smoke runner that invokes viewlintReport and validates JSON, HTML,
  and SARIF 2.1.0 outputs.
- A JDK 17 / 21 GitHub Actions matrix with report artifact retention.
- Explicit documentation of what this smoke test does and does not prove.

## Acceptance criteria

- [x] Published plugin marker and implementation resolve from the Gradle Plugin Portal
  using a clean Gradle user home.
- [x] Plugin applies successfully to a standalone non-Android Gradle project.
- [x] viewlintReport completes successfully without an Android SDK or emulator.
- [x] JSON, HTML, and SARIF 2.1.0 reports are non-empty and structurally valid.
- [x] JDK 17 and JDK 21 jobs pass and upload report artifacts.
- [x] Documentation distinguishes this result from AGP variant and emulator acceptance.

## Deliberate boundaries

This is a published-artifact smoke test for the generic Gradle project path. It does
not replace the AGP 8.7.3 / Gradle 8.9 or AGP 8.13.2 / Gradle 8.13 TestKit matrix,
does not build an Android APK, and does not establish runtime, screenshot, hierarchy,
or visual-regression acceptance. Emulator validation remains a separately reported
environment-dependent gate.

M16 does not publish a new plugin version, upload Maven artifacts, or change the 2.0.0
consumer contract.


## Closeout

Merged in PR #92. The published-consumer workflow passed on JDK 17 and JDK 21; both jobs resolved the 2.0.0 plugin from isolated Gradle user homes, ran `viewlintReport`, validated JSON/HTML/SARIF output, and uploaded report artifacts. This closes the M16 generic Gradle consumer acceptance scope only.
