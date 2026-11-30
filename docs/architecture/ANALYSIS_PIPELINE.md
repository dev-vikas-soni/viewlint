# Analysis Pipeline Execution Flow

1. **Source Discovery**: The Gradle plugin traverses project source roots (`src/main/AndroidManifest.xml`, `res/layout*`, and `.kt` source files), excluding build directories.
2. **Platform Resolution**: `AgpPlatformResolverAdapter` and `ManifestPlatformResolver` resolve targetSdk, compileSdk, game category, and resizability override flags into a unified `PlatformContext`.
3. **Parsing**:
   - Manifests are parsed for orientation, aspect ratio, and resizability declarations.
   - XML layouts are parsed into DOM trees by `LayoutParser`.
   - Kotlin source files are parsed by `ComposeSourceParser` to extract `@Composable` functions and modifier chains.
4. **Rule Execution**: `ViewlintEngine` executes built-in and custom rules against discovered sources, capturing runtime rule exceptions as `SYSTEM` findings.
5. **Deduplication & Baseline Filtering**: Findings are deduplicated, filtered against baselines, and sorted deterministically.
6. **Reporting & Quality Gates**: Reports are written in Console, JSON, HTML, and SARIF formats. Quality gate thresholds (`failOn`) evaluate findings and fail the build if violated.
