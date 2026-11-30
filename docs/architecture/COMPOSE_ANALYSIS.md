# Compose Analysis Subsystem

`ComposeSourceParser` and associated analyzers (`FixedDimensionAnalyzer`, `OrientationRestrictionAnalyzer`, etc.) inspect Jetpack Compose code (`.kt`) without requiring a full compiler plugin dependency.

## Key Capabilities
- **Modifier Chain Extraction**: Identifies `.width()`, `.height()`, `.size()`, `.requiredWidth()`, `.requiredHeight()`, `.requiredSize()`.
- **Adaptive Cues Detection**: Detects `WindowSizeClass`, `BoxWithConstraints`, and conditional sizing branches to suppress false positives on flexible layouts.
- **Semantic Heuristics**: Recognizes input surfaces (OTP cells, TextFields), touch targets ($\le 48\text{dp}$), and small visual badges ($\le 64\text{dp}$).
