package com.viewlint.core.qualitygate

import com.viewlint.api.Priority
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.core.reporting.baseline.BaselineComparisonResult
import com.viewlint.core.scoring.AdaptiveUiScore
import com.viewlint.core.validation.ValidationCoverageReport

data class QualityGateConfig(
    val enabled: Boolean = false,
    val maxCriticalFindings: Int = Int.MAX_VALUE,
    val maxHighFindings: Int = Int.MAX_VALUE,
    val maxMediumFindings: Int = Int.MAX_VALUE,
    val maxLowFindings: Int = Int.MAX_VALUE,
    val minimumScore: Int = 0,
    val failOnNewFindings: Boolean = false,
    val failOnSeverity: String = "NEVER",
    val rulePolicies: Map<String, Int> = emptyMap(),
    val validationEnabled: Boolean = false,
    val minimumValidationCoverage: Int = 0
)

data class QualityGateResult(
    val passed: Boolean,
    val failedReasons: List<String>,
    val score: AdaptiveUiScore,
    val baselineComparison: BaselineComparisonResult?
)

object QualityGateEvaluator {

    fun evaluate(
        findings: List<ViewlintFinding>,
        score: AdaptiveUiScore,
        config: QualityGateConfig,
        baselineComparison: BaselineComparisonResult? = null,
        validationReport: ValidationCoverageReport? = null
    ): QualityGateResult {
        if (!config.enabled) {
            return QualityGateResult(passed = true, failedReasons = emptyList(), score = score, baselineComparison = baselineComparison)
        }

        val reasons = mutableListOf<String>()

        val evaluatedFindings = if (config.failOnNewFindings && baselineComparison != null) {
            baselineComparison.newFindings
        } else {
            findings
        }

        val evaluatedCritical = evaluatedFindings.count { it.priority == Priority.CRITICAL }
        val evaluatedHigh = evaluatedFindings.count { it.priority == Priority.HIGH }
        val evaluatedMedium = evaluatedFindings.count { it.priority == Priority.MEDIUM }
        val evaluatedLow = evaluatedFindings.count { it.priority == Priority.LOW }

        if (evaluatedCritical > config.maxCriticalFindings) {
            reasons.add("Critical findings count ($evaluatedCritical) exceeds maximum allowed (${config.maxCriticalFindings})")
        }
        if (evaluatedHigh > config.maxHighFindings) {
            reasons.add("High findings count ($evaluatedHigh) exceeds maximum allowed (${config.maxHighFindings})")
        }
        if (evaluatedMedium > config.maxMediumFindings) {
            reasons.add("Medium findings count ($evaluatedMedium) exceeds maximum allowed (${config.maxMediumFindings})")
        }
        if (evaluatedLow > config.maxLowFindings) {
            reasons.add("Low findings count ($evaluatedLow) exceeds maximum allowed (${config.maxLowFindings})")
        }

        if (score.overallScore < config.minimumScore) {
            reasons.add("Overall Adaptive UI Score (${score.overallScore}/100) is below required minimum (${config.minimumScore})")
        }

        if (config.validationEnabled && validationReport != null) {
            if (validationReport.overallCoveragePercentage < config.minimumValidationCoverage) {
                reasons.add("Adaptive validation coverage (${validationReport.overallCoveragePercentage}%) is below required minimum (${config.minimumValidationCoverage}%)")
            }
        }

        if (config.failOnNewFindings && baselineComparison != null && baselineComparison.newCount > 0) {
            reasons.add("New findings detected (${baselineComparison.newCount}), but policy forbids new findings.")
            baselineComparison.newFindings.forEach { finding ->
                reasons.add(" - ${finding.ruleId}: ${finding.title} in ${finding.file}")
            }
        }

        val failSev = config.failOnSeverity.uppercase()
        when (failSev) {
            "ERROR" -> {
                if (evaluatedFindings.any { it.severity == Severity.ERROR }) {
                    reasons.add("Severity threshold 'ERROR' was exceeded.")
                }
            }
            "WARNING" -> {
                if (evaluatedFindings.any { it.severity == Severity.WARNING || it.severity == Severity.ERROR }) {
                    reasons.add("Severity threshold 'WARNING' was exceeded.")
                }
            }
            "HIGH" -> {
                if (evaluatedFindings.any { it.priority == Priority.CRITICAL || it.priority == Priority.HIGH }) {
                    reasons.add("Severity priority threshold 'HIGH/CRITICAL' was exceeded.")
                }
            }
        }

        for ((ruleId, maxAllowed) in config.rulePolicies) {
            val count = evaluatedFindings.count { it.ruleId.equals(ruleId, ignoreCase = true) }
            if (count > maxAllowed) {
                reasons.add("Rule '$ruleId' findings count ($count) exceeds rule-specific maximum allowed ($maxAllowed)")
            }
        }

        return QualityGateResult(
            passed = reasons.isEmpty(),
            failedReasons = reasons,
            score = score,
            baselineComparison = baselineComparison
        )
    }
}
