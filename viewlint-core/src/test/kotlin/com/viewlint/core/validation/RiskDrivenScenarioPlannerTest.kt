package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskDrivenScenarioPlannerTest {
    private fun scenario(
        id: String,
        category: AdaptiveScenario,
        tags: Set<ScenarioTag> = emptySet(),
        width: Int = 360,
        height: Int = 800,
        fontScale: Float = 1f
    ) = AdaptiveScenarioSpec(id, id, category, width, height, fontScale = fontScale, tags = tags)

    @Test fun selectsOnlyScenariosRelevantToDetectedRisks() {
        val candidates = listOf(
            scenario("phone", AdaptiveScenario.PHONE),
            scenario("folded", AdaptiveScenario.FOLDABLE_FOLDED),
            scenario("split", AdaptiveScenario.SPLIT_SCREEN),
            scenario("font", AdaptiveScenario.PHONE, setOf(ScenarioTag.LARGE_FONT), fontScale = 1.5f)
        )
        val result = RiskDrivenScenarioPlanner.plan(
            candidates, listOf(ScenarioRiskSignal("text", ScenarioRiskArea.TEXT_SCALING, 4)), 3
        )
        assertEquals(listOf("font"), result.selected.map { it.scenario.id })
        assertTrue(result.unaddressedRiskIds.isEmpty())
    }

    @Test fun greedilyPrioritizesCombinedHighSeverityCoverage() {
        val candidates = listOf(
            scenario("a-phone", AdaptiveScenario.PHONE),
            scenario("z-folded", AdaptiveScenario.FOLDABLE_FOLDED)
        )
        val result = RiskDrivenScenarioPlanner.plan(
            candidates,
            listOf(
                ScenarioRiskSignal("width", ScenarioRiskArea.WIDTH_ADAPTATION, 2),
                ScenarioRiskSignal("posture", ScenarioRiskArea.POSTURE, 5)
            ),
            budget = 2
        )
        assertEquals("z-folded", result.selected.first().scenario.id)
        assertEquals(7, result.selected.first().score)
        assertTrue(result.unaddressedRiskIds.isEmpty())
        assertEquals(listOf("posture", "width"), result.selected.first().reasons.map {
            it.substringAfter("risk ").substringBefore(" ")
        })
    }

    @Test fun selectionIsIndependentOfInputOrderingAndUsesIdForTies() {
        val candidates = listOf(
            scenario("z-phone", AdaptiveScenario.PHONE),
            scenario("a-phone", AdaptiveScenario.PHONE)
        )
        val risks = listOf(ScenarioRiskSignal("width", ScenarioRiskArea.WIDTH_ADAPTATION, 3))
        val first = RiskDrivenScenarioPlanner.plan(candidates, risks, 1)
        val second = RiskDrivenScenarioPlanner.plan(candidates.reversed(), risks.reversed(), 1)
        assertEquals(listOf("a-phone"), first.selected.map { it.scenario.id })
        assertEquals(first, second)
    }

    @Test fun returnsUncoveredRiskIdsWhenBudgetIsInsufficient() {
        val result = RiskDrivenScenarioPlanner.plan(
            listOf(scenario("font", AdaptiveScenario.PHONE, setOf(ScenarioTag.LARGE_FONT), fontScale = 1.5f)),
            listOf(
                ScenarioRiskSignal("text", ScenarioRiskArea.TEXT_SCALING, 4),
                ScenarioRiskSignal("posture", ScenarioRiskArea.POSTURE, 5)
            ),
            budget = 1
        )
        assertEquals(listOf("posture"), result.unaddressedRiskIds)
    }

    @Test fun zeroBudgetAndNoRisksReturnEmptySelection() {
        val candidate = scenario("phone", AdaptiveScenario.PHONE)
        assertTrue(RiskDrivenScenarioPlanner.plan(listOf(candidate), emptyList(), 5).selected.isEmpty())
        assertEquals(listOf("width"), RiskDrivenScenarioPlanner.plan(
            listOf(candidate), listOf(ScenarioRiskSignal("width", ScenarioRiskArea.WIDTH_ADAPTATION)), 0
        ).unaddressedRiskIds)
    }

    @Test fun includesRiskExplanationInAuditReasons() {
        val result = RiskDrivenScenarioPlanner.plan(
            listOf(scenario("phone", AdaptiveScenario.PHONE)),
            listOf(ScenarioRiskSignal("width", ScenarioRiskArea.WIDTH_ADAPTATION, explanation = "narrow layouts")),
            1
        )
        assertTrue(result.selected.single().reasons.single().contains("narrow layouts"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeBudget() { RiskDrivenScenarioPlanner.plan(emptyList(), emptyList(), -1) }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateScenarioIds() {
        val item = scenario("same", AdaptiveScenario.PHONE)
        RiskDrivenScenarioPlanner.plan(listOf(item, item.copy(name = "other")), emptyList(), 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateRiskIds() {
        RiskDrivenScenarioPlanner.plan(
            listOf(scenario("phone", AdaptiveScenario.PHONE)),
            listOf(
                ScenarioRiskSignal("same", ScenarioRiskArea.WIDTH_ADAPTATION),
                ScenarioRiskSignal("same", ScenarioRiskArea.POSTURE)
            ), 1
        )
    }
}
