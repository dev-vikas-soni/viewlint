package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveScenarioPlanningTest {
    @Test fun exposesCompleteUniqueScenarioMatrix() {
        val scenarios = AdaptiveScenarioPlanning.allScenarios()
        assertEquals(scenarios.size, scenarios.map { it.id }.distinct().size)
        assertTrue(scenarios.any { it.category == AdaptiveScenario.PHONE })
        assertTrue(scenarios.any { it.category == AdaptiveScenario.TABLET })
        assertTrue(scenarios.any { it.category == AdaptiveScenario.FOLDABLE_FOLDED })
        assertTrue(scenarios.any { it.category == AdaptiveScenario.FOLDABLE_UNFOLDED })
        assertTrue(scenarios.any { it.category == AdaptiveScenario.SPLIT_SCREEN })
        assertTrue(scenarios.any { it.category == AdaptiveScenario.RESIZABLE_WINDOW })
        assertTrue(scenarios.any { ScenarioTag.LANDSCAPE in it.tags })
        assertEquals(setOf(1.3f, 1.5f, 2.0f), scenarios.filter { it.fontScale > 1f }.map { it.fontScale }.toSet())
    }

    @Test fun eachRiskAreaHasAtLeastOneCandidate() {
        val scenarios = AdaptiveScenarioPlanning.allScenarios()
        val risks = ScenarioRiskArea.values().mapIndexed { index, area ->
            ScenarioRiskSignal("risk-$index", area, severity = index + 1)
        }
        risks.forEach { risk ->
            val plan = AdaptiveScenarioPlanning.plan(listOf(risk), budget = scenarios.size)
            assertTrue("No candidate selected for ${risk.area}", plan.selected.isNotEmpty())
            assertTrue("Risk not covered: ${risk.area}", plan.unaddressedRiskIds.isEmpty())
        }
    }

    @Test fun defaultPlanIsDeterministicAndWithinBudget() {
        val risks = listOf(
            ScenarioRiskSignal("layout", ScenarioRiskArea.WIDTH_ADAPTATION, 3),
            ScenarioRiskSignal("type", ScenarioRiskArea.TEXT_SCALING, 4),
            ScenarioRiskSignal("window", ScenarioRiskArea.WINDOW_RESIZING, 2)
        )
        val first = AdaptiveScenarioPlanning.plan(risks, budget = 4)
        val second = AdaptiveScenarioPlanning.plan(risks.reversed(), budget = 4)
        assertTrue(first.selected.size <= first.budget)
        assertEquals(first.selected.map { it.scenario.id }, second.selected.map { it.scenario.id })
        assertEquals(first.unaddressedRiskIds, second.unaddressedRiskIds)
    }

    @Test fun zeroBudgetReportsEveryRiskAsUnaddressed() {
        val plan = AdaptiveScenarioPlanning.plan(
            listOf(ScenarioRiskSignal("layout", ScenarioRiskArea.WIDTH_ADAPTATION)), budget = 0
        )
        assertTrue(plan.selected.isEmpty())
        assertEquals(listOf("layout"), plan.unaddressedRiskIds)
    }
}
