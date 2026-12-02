package com.viewlint.core.reporting.insights

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FindingInsightQualityGateTest {
    private fun finding(rule: String) = ViewlintFinding(
        ruleId = rule, title = "Title", message = "Message", severity = Severity.WARNING,
        confidence = Confidence.MEDIUM, file = "Screen.kt", evidence = "source", remediation = "Review"
    )

    @Test fun `built in insight catalog passes required field quality gate`() {
        val result = FindingInsightQualityGate.validate((1..11).map { finding("FF%03d".format(it)) })
        assertTrue(result.issues.toString(), result.passed)
    }

    @Test fun `unknown rules keep conservative but complete fallback insight`() {
        val result = FindingInsightQualityGate.validate(listOf(finding("CUSTOM001")))
        assertEquals(emptyList<InsightQualityIssue>(), result.issues)
    }

    @Test fun `catalog output remains deterministic for golden root cause fixture`() {
        val insight = FindingInsightEngine.enrich(finding("FF001"))
        assertEquals("The activity declares a fixed screen orientation.", insight.rootCause)
        assertEquals(insight, FindingInsightEngine.enrich(finding("FF001")))
    }
}
