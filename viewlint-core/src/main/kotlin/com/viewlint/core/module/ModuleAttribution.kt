package com.viewlint.core.module

import com.viewlint.api.ViewlintFinding
import com.viewlint.core.scoring.AdaptiveUiScorer

data class ModuleSummary(
    val moduleName: String,
    val score: Int,
    val totalFindings: Int,
    val errorCount: Int,
    val warningCount: Int,
    val findings: List<ViewlintFinding>
)

object ModuleAttribution {

    fun attribute(findings: List<ViewlintFinding>, projectName: String): Map<String, ModuleSummary> {
        val grouped = findings.groupBy { finding ->
            extractModuleName(finding.file, projectName)
        }

        val result = mutableMapOf<String, ModuleSummary>()
        for ((moduleName, moduleFindings) in grouped) {
            val scoreObj = AdaptiveUiScorer.calculateScore(moduleFindings)
            val errorCount = moduleFindings.count { it.severity.name == "ERROR" }
            val warningCount = moduleFindings.count { it.severity.name == "WARNING" }
            result[moduleName] = ModuleSummary(
                moduleName = moduleName,
                score = scoreObj.overallScore,
                totalFindings = moduleFindings.size,
                errorCount = errorCount,
                warningCount = warningCount,
                findings = moduleFindings
            )
        }
        return result
    }

    private fun extractModuleName(filePath: String, projectName: String): String {
        val normalized = filePath.replace("\\", "/")
        val segments = normalized.split("/").filter { it.isNotEmpty() }
        if (segments.size > 1) {
            val first = segments[0]
            if (first != "src" && first != "." && first != "build") {
                return first
            }
        }
        return projectName.ifBlank { "app" }
    }
}
