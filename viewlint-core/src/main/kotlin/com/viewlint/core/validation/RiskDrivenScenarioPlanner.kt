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

/**
 * Selects scenarios using deterministic greedy coverage.
 * A risk contributes its severity once, and stops contributing after it is covered.
 */
object RiskDrivenScenarioPlanner {
    fun plan(
        candidates: List<AdaptiveScenarioSpec>,
        risks: List<ScenarioRiskSignal>,
        budget: Int
    ): AdaptiveScenarioPlan {
        require(budget >= 0) { "Scenario budget cannot be negative" }
        require(candidates.map { it.id }.distinct().size == candidates.size) {
            "Scenario IDs must be unique"
        }
        require(risks.map { it.id }.distinct().size == risks.size) {
            "Risk IDs must be unique"
        }

        val remaining = risks.sortedBy { it.id }.toMutableList()
        val available = candidates.toMutableList()
        val selected = mutableListOf<PlannedAdaptiveScenario>()

        while (selected.size < budget && remaining.isNotEmpty() && available.isNotEmpty()) {
            val best = available.map { candidate ->
                val matchedRisks = remaining.filter { matches(candidate, it.area) }
                Triple(candidate, matchedRisks, matchedRisks.sumOf { it.severity })
            }.filter { it.third > 0 }
                .sortedWith(
                    compareByDescending<Triple<AdaptiveScenarioSpec, List<ScenarioRiskSignal>, Int>> { it.third }
                        .thenBy { it.first.id }
                )
                .firstOrNull() ?: break

            val reasons = best.second.sortedWith(
                compareByDescending<ScenarioRiskSignal> { it.severity }.thenBy { it.id }
            ).map { risk ->
                buildString {
                    append("${risk.area} risk ${risk.id} (severity ${risk.severity})")
                    if (risk.explanation.isNotBlank()) append(": ${risk.explanation.trim()}")
                }
            }
            selected += PlannedAdaptiveScenario(best.first, best.third, reasons)
            remaining.removeAll(best.second.toSet())
            available.remove(best.first)
        }

        return AdaptiveScenarioPlan(
            selected = selected,
            consideredCount = candidates.size,
            budget = budget,
            unaddressedRiskIds = remaining.map { it.id }.sorted()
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
            ScenarioRiskArea.TEXT_SCALING -> scenario.fontScale > 1f &&
                ScenarioTag.LARGE_FONT in scenario.tags
            ScenarioRiskArea.ORIENTATION -> ScenarioTag.LANDSCAPE in scenario.tags ||
                scenario.category == AdaptiveScenario.LANDSCAPE
        }
}
