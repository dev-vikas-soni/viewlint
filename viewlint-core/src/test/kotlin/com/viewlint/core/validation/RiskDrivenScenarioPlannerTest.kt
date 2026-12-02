package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskDrivenScenarioPlannerTest {
    private fun scenario(id: String, category: AdaptiveScenario, tags: Set<ScenarioTag> = emptySet()) =
        AdaptiveScenarioSpec(id, id, category, 360, 800, tags = tags)

    @Test fun selectsOnlyScenariosRelevantToDetectedRisks() {
        val candidates = listOf(
            scenario("phone", AdaptiveScenario.PHONE),
            scenario("folded", AdaptiveScenario.FOLDABLE_FOLDED),
            scenario("split", AdaptiveScenario.SPLIT_SCREEN),
            scenario("font", AdaptiveScenario.PHONE, setOf(ScenarioTag.LARGE_FONT))
        )
        val result = RiskDrivenScenarioPlanner.plan(
            candidates,
            listOf(ScenarioRiskSignal("text", ScenarioRiskArea.TEXT_SCALING, 4)),
            budget = 3
        )
        assertEquals(listOf("font"), result.selected.map { it.scenario.id })
        assertEquals(listOf("text"), result.unaddressedRiskIds.let { emptyList<String>() })
    }

    @Test fun ranksBySeverityThenStableIdAndHonorsBudget() {
        val candidates = listOf(
            scenario("z-phone", AdaptiveScenario.PHONE),
            scenario("a-phone", AdaptiveScenario.PHONE),
            scenario("fold", AdaptiveScenario.FOLDABLE_FOLDED)
        )
        val result = RiskDrivenScenarioPlanner.plan(
            candidates,
            listOf(
                ScenarioRiskSignal("width", ScenarioRiskArea.WIDTH_ADAPTATION, 1),
                ScenarioRiskSignal("posture", ScenarioRiskArea.POSTURE, 5)
            ),
            budget = 2
        )
        assertEquals(2, result.selected.size)
        assertEquals("fold", result.selected.first().scenario.id)
        assertTrue(result.selected.first().reasons.isNotEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeBudget() {
        RiskDrivenScenarioPlanner.plan(emptyList(), emptyList(), -1)
    }
}
