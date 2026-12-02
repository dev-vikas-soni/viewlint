package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveScenarioCatalogExtensionsTest {
    @Test fun includesSplitScreenAndFontScaleVariants() {
        val scenarios = AdaptiveScenarioCatalogExtensions.windowAndFontScenarios()
        assertEquals(2, scenarios.count { it.category == AdaptiveScenario.SPLIT_SCREEN })
        assertTrue(scenarios.any { it.fontScale == 1.3f })
        assertTrue(scenarios.any { it.fontScale == 1.5f })
        assertTrue(scenarios.any { it.fontScale == 2.0f })
        assertTrue(scenarios.filter { it.fontScale > 1f }.all { ScenarioTag.LARGE_FONT in it.tags })
    }

    @Test fun scenarioIdsDoNotCollideWithDeviceCatalog() {
        val ids = AdaptiveScenarioCatalog.deviceScenarios().map { it.id } +
            AdaptiveScenarioCatalogExtensions.windowAndFontScenarios().map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }
}
