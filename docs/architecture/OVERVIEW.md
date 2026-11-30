# ViewLint Architecture Overview

ViewLint is an evidence-backed static analysis engine designed specifically for Android adaptive UI.

## Core Objectives
1. **Detect Layout Risks**: Identify hardcoded dimensions, orientation locks, aspect ratio restrictions, non-resizable activities, and rigid modifier combinations before runtime.
2. **Platform Intelligence**: Account for Android 16 (API 36) and Android 17 (API 37) large-screen ($sw \ge 600\text{dp}$) behavior changes where orientation and resizability restrictions are ignored by the OS.
3. **Actionable Evidence**: Provide exact file locations, line numbers, evidence snippets, confidence ratings, and remediation guidance for every finding.
