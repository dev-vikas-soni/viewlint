# ViewLint v1.1.0 Launch Communications Drafts

This document contains pre-drafted launch announcement materials for the v1.1.0 public release of ViewLint.

---

## 1. GitHub Release Notes (v1.1.0)

```markdown
# ViewLint v1.1.0 — Platform Intelligence, Android 16/17 Support & Adaptive Quality Release 🚀

We are thrilled to announce the official **1.1.0 public release** of ViewLint!

ViewLint is an evidence-backed static analysis engine and Gradle plugin for Android that detects adaptive UI risks across foldables, tablets, split-screen windows, and resizable desktop environments.

### 🌟 What's New in v1.1.0
- **PlatformContext & Evidence-Based Metadata**: Introduced `PlatformContext` with nullable, evidence-backed fields (`targetSdk`, `compileSdk`, `isGame`, `compatibilityOptOut`) and source-resolution tracking.
- **Android 16 (API 36) & Android 17 (API 37) Support**: Modeled platform behavior overrides on displays with smallest width $\ge 600\text{dp}$ (such as orientation, aspect ratio, and resizability platform exemptions).
- **FF011 Resizability Compatibility Rule**: Added new rule `FF011` specifically detecting explicit non-resizable activity declarations (`android:resizeableActivity="false"`).
- **FF007 Semantic Precision & Arbitrary Threshold Removal**: Replaced universal 150dp thresholds with robust semantic component role awareness (excluding touch targets, icons, avatars, and input surfaces like `OtpTextField`).
- **Architectural Deduplication & Cross-File Resolution**: Eliminated duplicate findings in `ViewlintEngine` and improved cross-file state-holder recognition and source-set separation (excluding test/sample code by default).
- **47-Fixture Evidence-Driven Benchmark Suite**: Fully validated accuracy benchmark suite with 100% precision and recall.

### 📦 Quick Start
```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.0"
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

Today, I'm proud to announce the v1.1.0 release of ViewLint! 🚀

ViewLint is an evidence-backed static analysis tool and Gradle plugin designed to catch adaptive UI risks in Android applications before they hit production.

✨ What's New in v1.1.0:
• Android 16 (API 36) & Android 17 (API 37) display intelligence and large-screen compatibility rules.
• New FF011 Resizability Compatibility Rule for non-resizable activities.
• Semantic precision improvements, threshold removal, and dedicated input surface handling (`OtpTextField`).
• Architectural deduplication and strict test/sample source separation.
• Interactive HTML reports, JSON, and SARIF 2.1.0 output.

Check out the repository and documentation here:
https://github.com/dev-vikas-soni/viewlint

#AndroidDev #Kotlin #JetpackCompose #Android #MobileDevelopment #OpenSource
```

---

## 4. X (Twitter) Announcement (< 280 Characters)

```text
🚀 ViewLint v1.1.0 is live! 

Platform intelligence for Android adaptive UI, Android 16/17 display support, new FF011 resizability rule, semantic dimension checks & zero false positives on foldables & tablets.

Check it out 👇
https://github.com/dev-vikas-soni/viewlint
#AndroidDev #Kotlin
```

---

## 5. Reddit Post (r/androiddev)

**Title**: [ShowDev] ViewLint 1.1.0 — Platform intelligence, Android 16/17 support & static analysis for Android adaptive UI

**Body**:
```markdown
Hey r/androiddev!

We just published **ViewLint 1.1.0** — the next public release of our open-source static analysis engine and Gradle plugin for Android adaptive UI and foldable compatibility.

### What's New in 1.1.0:
- **Android 16 (API 36) & Android 17 (API 37) Platform Intelligence**: Modeled platform behavior overrides on displays with smallest width >= 600dp (where orientation and resizability restrictions are bypassed by the OS).
- **New FF011 Resizability Rule**: Automatically detects explicit `android:resizeableActivity="false"` declarations.
- **Semantic Precision & Threshold Removal**: Removed arbitrary 150dp limits in favor of component role awareness, correctly handling `OtpTextField`, touch targets, and icons.
- **Deduplication & Test Separation**: Guaranteed zero duplicate findings and strict default exclusion of test and sample sources.
- **Multi-Format Reports & CI Quality Gates**: Generates interactive HTML reports, JSON, and SARIF 2.1.0 for GitHub Code Scanning.

### Quick Setup:
```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.0"
}
```
Run `./gradlew viewlint` to get your report.

GitHub Repo: https://github.com/dev-vikas-soni/viewlint
Plugin Portal: https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint

Would love to hear your feedback!
```
