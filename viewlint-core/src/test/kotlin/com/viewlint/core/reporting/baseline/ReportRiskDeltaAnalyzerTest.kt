package com.viewlint.core.reporting.baseline

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportRiskDeltaAnalyzerTest {
    private fun finding(severity: Severity, evidence: String) = ViewlintFinding(
        ruleId = "FF001", title = "Title", message = "Message",
        severity = severity, confidence = Confidence.HIGH, file = "Screen.kt",
        evidence = evidence, remediation = "Review"
    )

    @Test fun `reports new resolved and severity changes with deterministic risk delta`() {
        val before = listOf(finding(Severity.WARNING, "same"), finding(Severity.ERROR, "resolved"))
        val after = listOf(finding(Severity.ERROR, "same"), finding(Severity.WARNING, "new"))
        val delta = ReportRiskDeltaAnalyzer.compare(before, after)
        assertEquals(8, delta.beforeRisk)
        assertEquals(8, delta.afterRisk)
        assertEquals(0, delta.riskChange)
        assertEquals(1, delta.newCount)
        assertEquals(1, delta.resolvedCount)
        assertEquals(1, delta.escalatedCount)
    }

    @Test fun `empty baseline treats all current findings as new`() {
        val delta = ReportRiskDeltaAnalyzer.compare(emptyList(), listOf(finding(Severity.WARNING, "new")))
        assertEquals(3, delta.riskChange)
        assertEquals(1, delta.newCount)
    }
}
