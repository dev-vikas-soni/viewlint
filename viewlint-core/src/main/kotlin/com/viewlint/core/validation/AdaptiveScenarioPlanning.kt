package com.viewlint.core.validation

/**
 * Entry point for constructing the stable M4 scenario matrix and selecting
 * a bounded, explainable subset for the supplied project risks.
 */
object AdaptiveScenarioPlanning {
    fun allScenarios(): List<AdaptiveScenarioSpec> {
        val combined = AdaptiveScenarioCatalog.deviceScenarios() +
            AdaptiveScenarioCatalogExtensions.windowAndFontScenarios()
        val duplicateIds = combined.groupBy { it.id }
            .filterValues { it.size > 1 }
            .keys
        require(duplicateIds.isEmpty()) {
            "Scenario catalog contains duplicate IDs: ${duplicateIds.sorted().joinToString()}"
        }
        return combined.sortedBy { it.id }
    }

    fun plan(
        risks: List<ScenarioRiskSignal>,
        budget: Int = 6
    ): AdaptiveScenarioPlan = RiskDrivenScenarioPlanner.plan(
        candidates = allScenarios(),
        risks = risks,
        budget = budget
    )
}
