package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveScenarioCatalogTest {
    @Test fun includesPhoneTabletAndBothFoldablePostures() {
        val scenarios = AdaptiveScenarioCatalog.deviceScenarios()
        assertTrue(scenarios.any { it.category == AdaptiveScenario.PHONE })
        assertTrue(scenarios.any { it.category == AdaptiveScenario.TABLET })
        assertTrue(scenarios.any { it.posture == DevicePosture.FOLDED })
        assertTrue(scenarios.any { it.posture == DevicePosture.FLAT && ScenarioTag.FOLDABLE in it.tags })
        assertEquals(scenarios.size, scenarios.map { it.id }.distinct().size)
    }

    @Test fun catalogOrderIsStable() {
        assertEquals(
            AdaptiveScenarioCatalog.deviceScenarios().map { it.id },
            AdaptiveScenarioCatalog.deviceScenarios().map { it.id }
        )
    }
}
