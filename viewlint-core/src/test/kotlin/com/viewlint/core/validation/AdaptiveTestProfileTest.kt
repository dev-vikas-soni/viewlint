package com.viewlint.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveTestProfileTest {

    @Test
    fun testDefaultProfilesDeterministicAndValid() {
        val profiles = AdaptiveTestProfiles.defaultProfiles()
        assertTrue(profiles.isNotEmpty())
        val errors = AdaptiveTestProfiles.validateProfiles(profiles)
        assertTrue(errors.isEmpty())

        // Check sorting
        val ids = profiles.map { it.id }
        assertEquals(ids.sorted(), ids)
    }

    @Test
    fun testDuplicateDetection() {
        val p1 = AdaptiveTestProfile("custom-1", "Custom 1", 400, 800, AdaptiveScenario.PHONE, description = "Test")
        val p2 = AdaptiveTestProfile("custom-1", "Custom 2", 500, 900, AdaptiveScenario.TABLET, description = "Test 2")
        val errors = AdaptiveTestProfiles.validateProfiles(listOf(p1, p2))
        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("Duplicate profile ID"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInvalidDimensionsZero() {
        AdaptiveTestProfile("bad", "Bad", 0, 800, AdaptiveScenario.PHONE)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInvalidDimensionsNegative() {
        AdaptiveTestProfile("bad", "Bad", 400, -10, AdaptiveScenario.PHONE)
    }

    @Test
    fun testToJsonExport() {
        val profiles = listOf(AdaptiveTestProfiles.COMPACT_PHONE)
        val json = AdaptiveTestProfiles.toJson(profiles)
        assertTrue(json.contains("compact-phone"))
        assertTrue(json.contains("360"))
        assertTrue(json.contains("800"))
    }
}
