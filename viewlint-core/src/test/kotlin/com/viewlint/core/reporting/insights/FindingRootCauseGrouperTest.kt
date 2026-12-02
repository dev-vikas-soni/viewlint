package com.viewlint.core.reporting.insights

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Test

class FindingRootCauseGrouperTest {
    private fun finding(rule: String, file: String) = ViewlintFinding(
        ruleId = rule, title = "Finding", message = "Message",
        severity = Severity.WARNING, confidence = Confidence.MEDIUM,
        file = file, evidence = "source", remediation = "Review"
    )

    @Test fun `grouping is deterministic and preserves every finding`() {
        val a = finding("FF001", "b/Screen.kt")
        val b = finding("FF001", "a/Screen.kt")
        val first = FindingRootCauseGrouper.group(listOf(a, b))
        val second = FindingRootCauseGrouper.group(listOf(b, a))
        assertEquals(1, first.size)
        assertEquals(2, first.single().findings.size)
        assertEquals(listOf("a/Screen.kt", "b/Screen.kt"), first.single().affectedFiles)
        assertEquals(first.map { it.id }, second.map { it.id })
    }
}
