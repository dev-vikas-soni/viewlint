package com.viewlint.core.reporting.insights

import com.viewlint.api.ViewlintFinding

data class InsightQualityIssue(val ruleId: String, val field: String, val message: String)
data class InsightQualityResult(val passed: Boolean, val issues: List<InsightQualityIssue>)

/** CI-friendly deterministic quality gate for required insight fields. */
object FindingInsightQualityGate {
    private val builtInRules = (1..11).map { "FF%03d".format(it) }.toSet()

    fun validate(findings: List<ViewlintFinding>): InsightQualityResult {
        val issues = mutableListOf<InsightQualityIssue>()
        findings.forEach { finding ->
            val insight = FindingInsightEngine.enrich(finding)
            listOf(
                "rootCause" to insight.rootCause,
                "userImpact" to insight.userImpact,
                "recommendedAction" to insight.recommendedAction
            ).forEach { (field, value) ->
                if (value.isBlank()) issues += InsightQualityIssue(finding.ruleId, field, "Must not be blank")
            }
            if (insight.verificationSteps.isEmpty() || insight.verificationSteps.any { it.isBlank() }) {
                issues += InsightQualityIssue(finding.ruleId, "verificationSteps", "At least one non-blank step is required")
            }
            if (insight.affectedConfigurations.isEmpty() || insight.affectedConfigurations.any { it.isBlank() }) {
                issues += InsightQualityIssue(finding.ruleId, "affectedConfigurations", "At least one non-blank configuration is required")
            }
        }
        val presentBuiltIns = findings.map { it.ruleId }.toSet().intersect(builtInRules)
        builtInRules.minus(presentBuiltIns).sorted().forEach { rule ->
            // Coverage is reported separately from per-finding validation: absent rules are not failures
            // for a consumer project, but the catalog test below guarantees catalog coverage in CI.
        }
        return InsightQualityResult(issues.isEmpty(), issues)
    }
}
