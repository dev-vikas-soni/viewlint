package com.viewlint.core.reporting

import com.viewlint.api.AndroidVariantContext
import com.viewlint.api.ViewlintFinding
import com.viewlint.core.scoring.AdaptiveUiScore
import com.viewlint.core.qualitygate.QualityGateResult
import com.viewlint.core.reporting.baseline.BaselineComparisonResult
import com.viewlint.core.module.ModuleSummary
import com.viewlint.core.validation.ValidationCoverageReport

enum class ReportFormat {
    CONSOLE,
    JSON,
    HTML,
    SARIF
}

enum class QualityGateLevel {
    NEVER,
    ERROR,
    WARNING,
    NEW
}

data class ViewlintReportMetadata(
    val schemaVersion: String = "1.3",
    val toolName: String = "Viewlint",
    val toolVersion: String = VIEWLINT_VERSION,
    val generatedAt: String,
    val projectName: String,
    val variantContext: AndroidVariantContext? = null
) {
    companion object {
        const val VIEWLINT_VERSION = "2.0.0"
    }
}

data class ViewlintSummary(
    val totalFindings: Int,
    val errorCount: Int,
    val warningCount: Int,
    val infoCount: Int,
    val byRule: Map<String, Int>
)

data class ViewlintReport(
    val metadata: ViewlintReportMetadata,
    val summary: ViewlintSummary,
    val findings: List<ViewlintFinding>,
    val score: AdaptiveUiScore? = null,
    val qualityGateResult: QualityGateResult? = null,
    val baselineComparison: BaselineComparisonResult? = null,
    val modules: Map<String, ModuleSummary>? = null,
    val validationCoverage: ValidationCoverageReport? = null,
    val configurationEvidence: List<com.viewlint.core.reporting.insights.ConfigurationEvidence> = emptyList(),
    val potentialConfigurations: List<String> = emptyList(),
    val baselineFindings: List<ViewlintFinding>? = null,
    val suppressedFindings: List<ViewlintFinding> = emptyList(),
    val suppressionAudit: List<String> = emptyList()
)
