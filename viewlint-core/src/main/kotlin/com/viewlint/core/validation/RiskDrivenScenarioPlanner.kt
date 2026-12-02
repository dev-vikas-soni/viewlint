package com.viewlint.core.validation

enum class ScenarioRiskArea { WIDTH_ADAPTATION, POSTURE, WINDOW_RESIZING, TEXT_SCALING, ORIENTATION }

data class ScenarioRiskSignal(
    val id: String,
    val area: ScenarioRiskArea,
    val severity: Int = 1,
    val explanation: String = ""
) {
    init {
        require(id.isNotBlank()) { "Risk ID cannot be blank" }
        require(severity in 1..5) { "Risk severity must be between 1 and 5" }
    }
}

object RiskDrivenScenarioPlanner {
    fun plan(
        candidates: List<AdaptiveScenarioSpec>,
        risks: List<ScenarioRiskSignal>,
        budget: Int
    ): AdaptiveScenarioPlan {
        require(budget >= 0) { "Scenario budget cannot be negative" }
        require(candidates.map { it.id }.distinct().size == candidates.size) { "Scenario IDs must be unique" }

        val scored = candidates.map { candidate ->
            val matches = risks.filter { risk -> matches(candidate, risk.area) }
            val score = matches.sumOf { it.severity * 10 }
            val reasons = matches.sortedWith(compareByDescending<ScenarioRiskSignal> { it.severity }.thenBy { it.id })
                .map { risk -> "${risk.area} risk ${risk.id} (severity ${risk.severity})" }
            PlannedAdaptiveScenario(candidate, score, reasons)
        }.sortedWith(
            compareByDescending<PlannedAdaptiveScenario> { it.score }
                .thenBy { it.scenario.id }
        )

        val selected = scored.filter { it.score > 0 }.take(budget)
        val addressed = selected.flatMap { planned ->
            risks.filter { matches(planned.scenario, it.area) }.map { it.id }
        }.toSet()
        return AdaptiveScenarioPlan(
            selected = selected,
            consideredCount = candidates.size,
            budget = budget,
            unaddressedRiskIds = risks.map { it.id }.distinct().filterNot { it in addressed }.sorted()
        )
    }

    private fun matches(scenario: AdaptiveScenarioSpec, area: ScenarioRiskArea): Boolean =
        when (area) {
            ScenarioRiskArea.WIDTH_ADAPTATION -> scenario.category in setOf(
                AdaptiveScenario.PHONE, AdaptiveScenario.TABLET,
                AdaptiveScenario.FOLDABLE_FOLDED, AdaptiveScenario.FOLDABLE_UNFOLDED
            )
            ScenarioRiskArea.POSTURE -> scenario.category in setOf(
                AdaptiveScenario.FOLDABLE_FOLDED, AdaptiveScenario.FOLDABLE_UNFOLDED
            )
            ScenarioRiskArea.WINDOW_RESIZING -> scenario.category in setOf(
                AdaptiveScenario.SPLIT_SCREEN, AdaptiveScenario.RESIZABLE_WINDOW
            )
            ScenarioRiskArea.TEXT_SCALING -> ScenarioTag.LARGE_FONT in scenario.tags
            ScenarioRiskArea.ORIENTATION -> scenario.category == AdaptiveScenario.LANDSCAPE
        }
}
