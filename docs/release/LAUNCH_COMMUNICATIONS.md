# ViewLint v1.1.1 Launch Communications Drafts

This document contains pre-drafted launch announcement materials for the v1.1.1 public release of ViewLint.

---

## 1. GitHub Release Notes (v1.1.1)

```markdown
# ViewLint v1.1.1 — Final Version Alignment & Runtime Stability Release 🚀

We are thrilled to announce the official **1.1.1 public release** of ViewLint!

ViewLint is an evidence-backed static analysis engine and Gradle plugin for Android that detects adaptive UI risks across foldables, tablets, split-screen windows, and resizable desktop environments.

### 🌟 What's New in v1.1.1
- **Runtime Stability**: Removed unnecessary `kotlin-compiler-embeddable` dependencies, eliminated unnecessary coupling to Kotlin compiler implementation and build-reporting classes, and addressed the reported Kotlin 2.3.0 `NoSuchMethodError`.
- **Compatibility**: Added Gradle TestKit consumer integration coverage, tested Android applications, Android libraries, multi-module projects, Java-only projects, and custom ViewLint rules. Verified configuration-cache reuse.
- **Regression Protection**: Preserved FF001–FF011, manifest, XML, and Compose analysis, custom Rule SPI, baselines, quality gates, and report generation.
- **Compatibility Documentation**: Verified across exact KGP, AGP, Gradle, and JDK combinations as detailed in [compatibility.md](../engineering/compatibility.md).

### 📦 Quick Start
```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
```

Run `./gradlew viewlint` to audit your project!

Full Documentation: https://github.com/dev-vikas-soni/viewlint
```

---

## 2. Gradle Plugin Portal Description

```text
Evidence-backed adaptive UI diagnostics for Android XML and Jetpack Compose. Audits AndroidManifest.xml, layout XML resources, and Jetpack Compose modifier chains for dimension locks, aspect ratio restrictions, resizability compatibility (API 36/37 platform rules), and responsiveness risks across foldables, tablets, and resizable windows. Supports baseline filtering, quality gates, and SARIF 2.1.0 reporting.
```

---

## 3. LinkedIn Launch Announcement

```text
📱 Exciting news for Android Developers!

As Android devices evolve across foldables, dual-screen foldables, tablets, split-screen multi-windowing, and desktop mode, building responsive UIs is essential.

Today, I'm proud to announce the v1.1.1 release of ViewLint! 🚀

ViewLint is an evidence-backed static analysis tool and Gradle plugin designed to catch adaptive UI risks in Android applications before they hit production.

✨ What's New in v1.1.1:
• Enhanced runtime stability resolving Kotlin 2.3.0 `NoSuchMethodError` by removing compiler embeddable coupling.
• Comprehensive Gradle TestKit consumer integration coverage across apps, libraries, multi-module, and custom rules.
• Verified configuration-cache reuse.
• Full preservation of FF001–FF011 analysis, custom Rule SPI, and quality gates.

Check out the repository and documentation here:
https://github.com/dev-vikas-soni/viewlint

#AndroidDev #Kotlin #JetpackCompose #Android #MobileDevelopment #OpenSource
```

---

## 4. X (Twitter) Announcement (< 280 Characters)

```text
🚀 ViewLint v1.1.1 is live! 

Runtime stability update resolving Kotlin 2.3.0 NoSuchMethodError, TestKit integration coverage, configuration-cache verification, and static analysis for Android adaptive UI & foldables.

Check it out 👇
https://github.com/dev-vikas-soni/viewlint
#AndroidDev #Kotlin
```

---

## 5. Reddit Post (r/androiddev)

**Title**: [ShowDev] ViewLint 1.1.1 — Runtime stability, Kotlin 2.3.0 compatibility & TestKit verification

**Body**:
```markdown
Hey r/androiddev!

We just published **ViewLint 1.1.1** — a patch release focusing on runtime stability, Kotlin 2.3.0 binary compatibility, and Gradle TestKit consumer integration verification.

### What's New in 1.1.1:
- **Runtime Stability**: Removed unnecessary `kotlin-compiler-embeddable` dependency to eliminate internal compiler build-reporting metric coupling and resolve reported Kotlin 2.3.0 `NoSuchMethodError`.
- **TestKit Integration & Configuration Cache**: Verified consumer integration across Android apps, libraries, multi-module setups, Java-only projects, and custom ViewLint rules with full configuration-cache reuse.
- **Regression Protection**: Full preservation of FF001–FF011 rules, manifest/XML/Compose analysis, custom Rule SPI, baselines, and quality gates.

### Quick Setup:
```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
```
Run `./gradlew viewlint` to get your report.

GitHub Repo: https://github.com/dev-vikas-soni/viewlint
Plugin Portal: https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint

Would love to hear your feedback!
```
