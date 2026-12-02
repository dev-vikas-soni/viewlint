package com.viewlint.core.reporting

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.reporting.html.HtmlReportWriter
import com.viewlint.core.reporting.insights.ConfigurationEvidence
import com.viewlint.core.reporting.insights.ConfigurationEvidenceState
import com.viewlint.core.reporting.json.JsonReportWriter
import com.viewlint.core.reporting.sarif.SarifReportWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportIntelligenceIntegrationTest {
    private val finding = ViewlintFinding(
        ruleId = "FF001",
        title = "Activity orientation is restricted",
        message = "The activity declares portrait orientation.",
        severity = Severity.WARNING,
        confidence = Confidence.HIGH,
        file = "app/src/main/AndroidManifest.xml",
        evidence = "android:screenOrientation=portrait",
        remediation = "Review the orientation restriction."
    )

    private val report = ViewlintReport(
        metadata = ViewlintReportMetadata(
            generatedAt = "2026-12-02T00:00:00Z",
            projectName = "m9-fixture"
        ),
        summary = ViewlintSummary(1, 0, 1, 0, mapOf("FF001" to 1)),
        findings = listOf(finding),
        potentialConfigurations = listOf("Compact phone"),
        configurationEvidence = listOf(
            ConfigurationEvidence(
                scenarioId = "tablet-landscape",
                configuration = "Tablet landscape",
                state = ConfigurationEvidenceState.PASSED
            )
        ),
        baselineFindings = emptyList()
    )

    @Test
    fun `report intelligence combines groups configuration evidence and baseline deltas`() {
        val intelligence = ReportIntelligenceBuilder.build(report)

        assertEquals(1, intelligence.rootCauseGroups.size)
        assertEquals(1, intelligence.rootCauseGroups.single().findings.size)
        assertEquals("Compact phone", intelligence.inferredConfigurations.first().configuration)
        assertEquals(ConfigurationEvidenceState.POTENTIAL, intelligence.inferredConfigurations.first().state)
        assertEquals(ConfigurationEvidenceState.PASSED, intelligence.inferredConfigurations.single { it.configuration == "Tablet landscape" }.state)
        assertEquals(1, intelligence.riskDelta?.newCount)
        assertEquals(3, intelligence.riskDelta?.afterRisk)
    }

    @Test
    fun `html json and sarif expose deterministic report level intelligence`() {
        val html = HtmlReportWriter.write(report)
        val json = JsonReportWriter.write(report)
        val sarif = SarifReportWriter.write(report)

        assertTrue(html.contains("Report Intelligence"))
        assertTrue(html.contains("Root-cause groups"))
        assertTrue(html.contains("Tablet landscape"))
        assertTrue(json.contains("\"rootCauseGroups\""))
        assertTrue(json.contains("\"inferredConfigurations\""))
        assertTrue(json.contains("\"state\": \"PASSED\""))
        assertTrue(json.contains("\"riskDelta\""))
        assertTrue(sarif.contains("\"properties\""))
        assertTrue(sarif.contains("\"rootCauseGroups\""))
        assertTrue(sarif.contains("\"riskDelta\""))

        assertEquals(html, HtmlReportWriter.write(report))
        assertEquals(json, JsonReportWriter.write(report))
        assertEquals(sarif, SarifReportWriter.write(report))
    }
}
