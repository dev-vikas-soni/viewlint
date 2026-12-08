package com.viewlint.core.reporting

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.reporting.html.HtmlReportWriter
import com.viewlint.core.reporting.json.JsonReportWriter
import com.viewlint.core.reporting.sarif.SarifReportWriter
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

class SuppressionReportingTest {
    @Test
    fun `suppressed findings remain visible in JSON HTML and SARIF`() {
        val suppressed = ViewlintFinding(
            ruleId = "FF009",
            title = "Adaptive signal not detected",
            message = "The source does not expose a recognized adaptive signal.",
            severity = Severity.WARNING,
            confidence = Confidence.MEDIUM,
            file = "src/main/kotlin/Screen.kt",
            evidence = "fun Screen()",
            remediation = "Review the adaptive layout.",
            line = 24
        ).withSourceLocation(column = 5)
        val report = ViewlintReport(
            metadata = ViewlintReportMetadata(
                generatedAt = "2026-12-08T00:00:00Z",
                projectName = "suppression-fixture"
            ),
            summary = ViewlintSummary(0, 0, 0, 0, emptyMap()),
            findings = emptyList(),
            suppressedFindings = listOf(suppressed),
            suppressionAudit = listOf("src/main/kotlin/Screen.kt:22 FF009 APPLIED — Existing migration exception")
        )

        val json = JsonReportWriter.write(report)
        assertTrue(json.contains("\"suppressedCount\": 1"))
        assertTrue(json.contains("\"suppressedFindings\""))
        assertTrue(json.contains("Screen.kt"))
        assertTrue(json.contains("Existing migration exception"))

        val html = HtmlReportWriter.write(report)
        assertTrue(html.contains("Suppression audit"))
        assertTrue(html.contains("FF009"))
        assertTrue(html.contains("Existing migration exception"))

        val sarif = SarifReportWriter.write(report)
        assertTrue(sarif.contains("\"suppressions\""))
        assertTrue(sarif.contains("\"status\": \"accepted\""))
        assertTrue(sarif.contains("\"suppressedFindingCount\": 1"))
        assertTrue(sarif.contains("Existing migration exception"))
        assertTrue(sarif.contains("\"startLine\": 24"))
        assertTrue(sarif.contains("\"startColumn\": 5"))
        val sarifRoot = JSONObject(sarif)
        val results = sarifRoot.getJSONArray("runs").getJSONObject(0).getJSONArray("results")
        assertTrue(results.length() == 1)
        assertTrue(results.getJSONObject(0).getJSONArray("suppressions").getJSONObject(0).getString("kind") == "inSource")
    }
}
