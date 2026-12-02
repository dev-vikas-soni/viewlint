package com.viewlint.core.reporting.insights

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FindingInsightEngineTest {
    private fun finding(ruleId: String) = ViewlintFinding(
        ruleId = ruleId, title = "Example finding", message = "Matched source pattern",
        severity = Severity.WARNING, confidence = Confidence.MEDIUM,
        file = "src/main/kotlin/Example.kt", evidence = "source evidence", remediation = "Review the source."
    )

    @Test fun `known rules provide actionable and verifiable guidance`() {
        val insight = FindingInsightEngine.enrich(finding("FF007"))
        assertTrue(insight.rootCause.isNotBlank())
        assertTrue(insight.userImpact.isNotBlank())
        assertTrue(insight.recommendedAction.contains("widthIn"))
        assertTrue(insight.verificationSteps.size >= 3)
        assertTrue(insight.affectedConfigurations.isNotEmpty())
    }

    @Test fun `all built in rule identifiers have specific guidance`() {
        (1..11).forEach { index ->
            val id = "FF%03d".format(index)
            val insight = FindingInsightEngine.enrich(finding(id))
            assertFalse(id + " should not use fallback guidance", insight.rootCause.startsWith("ViewLint matched"))
        }
    }

    @Test fun `unknown rules retain provider remediation without invented impact`() {
        val custom = finding("ACME001")
        val insight = FindingInsightEngine.enrich(custom)
        assertEquals(custom.remediation, insight.recommendedAction)
        assertTrue(insight.userImpact.contains("cannot be inferred"))
        assertTrue(insight.verificationSteps.isNotEmpty())
    }
}
