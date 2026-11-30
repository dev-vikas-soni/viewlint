package com.viewlint.core.validation

import java.io.File

data class PreviewAnalysisResult(
    val composableName: String,
    val file: String,
    val line: Int,
    val hasPreview: Boolean,
    val previewCount: Int,
    val hasCompactAndExpanded: Boolean,
    val hasLandscape: Boolean,
    val unresolvedCustomAnnotations: List<String>
)

object ComposePreviewIntelligence {

    fun analyzeSources(kotlinFiles: List<File>): List<PreviewAnalysisResult> {
        val results = mutableListOf<PreviewAnalysisResult>()

        for (file in kotlinFiles) {
            try {
                if (!file.exists()) continue
                val text = file.readText()
                val lines = text.lines()

                for (i in lines.indices) {
                    val line = lines[i]
                    if (line.contains("fun ")) {
                        val precedingLines = lines.subList(maxOf(0, i - 15), i + 1)
                        val isComposable = precedingLines.any { it.contains("@Composable") }
                        if (isComposable) {
                            val previewCount = precedingLines.count { it.contains("@Preview") || it.contains("@PreviewScreenSizes") || it.contains("@PreviewFontScales") }
                            val hasPreview = previewCount > 0
                            val hasCompactAndExpanded = precedingLines.any { it.contains("widthDp") }
                            val hasLandscape = precedingLines.any { it.contains("landscape") || it.contains("widthDp") }

                            val funMatch = Regex("fun\\s+([a-zA-Z0-9_]+)").find(line)
                            val compName = funMatch?.groupValues?.get(1) ?: "UnknownComposable"

                            results.add(
                                PreviewAnalysisResult(
                                    composableName = compName,
                                    file = file.absolutePath,
                                    line = i + 1,
                                    hasPreview = hasPreview,
                                    previewCount = previewCount,
                                    hasCompactAndExpanded = hasCompactAndExpanded,
                                    hasLandscape = hasLandscape,
                                    unresolvedCustomAnnotations = emptyList()
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        return results
    }

    fun generateEvidence(analysisResults: List<PreviewAnalysisResult>): List<ValidationEvidence> {
        val evidences = mutableListOf<ValidationEvidence>()
        for (res in analysisResults) {
            val status = if (res.hasPreview) ValidationEvidenceStatus.DECLARED else ValidationEvidenceStatus.UNKNOWN
            evidences.add(
                ValidationEvidence(
                    targetName = res.composableName,
                    profileId = "compact-phone",
                    sourceType = ValidationSourceType.COMPOSE_PREVIEW,
                    status = status,
                    details = "Preview count: ${res.previewCount}",
                    sourceFile = res.file
                )
            )
        }
        return evidences
    }
}
