package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveScenarioSpecTest {
    @Test fun acceptsMeaningfulScenarioDimensions() {
        val scenario = AdaptiveScenarioSpec(
            id = "phone-large-font", name = "Phone with large font",
            category = AdaptiveScenario.PHONE, widthDp = 360, heightDp = 800,
            fontScale = 1.5f, tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.LARGE_FONT)
        )
        assertEquals(1.5f, scenario.fontScale)
        assertEquals(2, scenario.tags.size)
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveFontScale() {
        AdaptiveScenarioSpec("invalid", "Invalid", AdaptiveScenario.PHONE, 360, 800, fontScale = 0f)
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveDimensions() {
        AdaptiveScenarioSpec("invalid", "Invalid", AdaptiveScenario.PHONE, 0, 800)
    }
}
