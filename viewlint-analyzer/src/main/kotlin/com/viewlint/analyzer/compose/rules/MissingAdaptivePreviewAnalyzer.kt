package com.viewlint.analyzer.compose.rules

import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule

class MissingAdaptivePreviewAnalyzer : ViewlintRule {

    override val id = "FF012"

    override val description =
        "Identifies screen-level composables or major content containers that lack Compose preview annotations or adaptive size configurations"

    override fun analyze(context: ViewlintContext): List<ViewlintFinding> {
        if (context.kotlinSources.isEmpty()) return emptyList()

        val parsedFiles = ComposeSourceParser.parseSources(context.kotlinSources.map { toFile(it) })

        return buildList {
            for (parsed in parsedFiles) {
                if (parsed.error != null) continue
                val sourcePath = parsed.file.toPath()

                for (comp in parsed.composables) {
                    if (comp.isLeafOrSmallComponent) continue

                    val nameLower = comp.name.lowercase()
                    val isGenuineScreen = nameLower.contains("screen") ||
                        nameLower.contains("dashboard") ||
                        nameLower.contains("page") ||
                        nameLower.contains("navhost")

                    if (!isGenuineScreen) continue

                    // Check if preview annotation is present in composable text or preceding block
                    val hasPreview = comp.text.contains("@Preview") ||
                        comp.text.contains("@PreviewScreenSizes") ||
                        comp.text.contains("@PreviewFontScales") ||
                        comp.text.contains("@PreviewLightDark") ||
                        comp.text.contains("@PreviewDynamicColors")

                    if (!hasPreview) {
                        add(
                            ViewlintFinding(
                                ruleId = id,
                                title = "Missing adaptive preview coverage",
                                message = "Screen composable '${comp.name}' does not declare any Compose @Preview annotations or multi-size preview variants.",
                                severity = Severity.INFO,
                                confidence = Confidence.MEDIUM,
                                file = sourcePath.toString(),
                                evidence = "Composable: ${comp.name} lacks @Preview annotations",
                                remediation = "Add @Preview annotations covering compact, expanded, and landscape window dimensions (or @PreviewScreenSizes) to validate adaptive UI behavior.",
                                line = comp.line
                            ).withSourceLocation(
                                column = comp.startColumn,
                                endLine = comp.line + comp.text.count { it == '\n' },
                                endColumn = comp.endColumn
                            )
                            )
                        )
                    }
                }
            }
        }
    }

    private fun toFile(path: java.nio.file.Path): java.io.File = path.toFile()
}
