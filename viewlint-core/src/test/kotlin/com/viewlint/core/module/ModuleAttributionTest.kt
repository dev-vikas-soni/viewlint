package com.viewlint.core.module

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Test

class ModuleAttributionTest {

    @Test
    fun `attributes findings to correct modules`() {
        val f1 = ViewlintFinding(
            ruleId = "FF001",
            title = "Test",
            message = "Msg",
            severity = Severity.WARNING,
            confidence = Confidence.HIGH,
            file = "app/src/main/AndroidManifest.xml",
            evidence = "evidence",
            remediation = "rem"
        )
        val f2 = ViewlintFinding(
            ruleId = "FF007",
            title = "Test",
            message = "Msg",
            severity = Severity.WARNING,
            confidence = Confidence.HIGH,
            file = "feature-home/src/main/kotlin/Home.kt",
            evidence = "evidence",
            remediation = "rem"
        )

        val attributed = ModuleAttribution.attribute(listOf(f1, f2), "viewlint")
        assertEquals(2, attributed.size)
        org.junit.Assert.assertTrue(attributed.containsKey("app"))
        org.junit.Assert.assertTrue(attributed.containsKey("feature-home"))
    }
}
