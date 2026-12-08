package com.viewlint.core.reporting

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.core.reporting.html.HtmlReportWriter
import com.viewlint.core.reporting.insights.ConfigurationEvidence
import com.viewlint.core.reporting.insights.ConfigurationEvidenceState
import com.viewlint.core.reporting.json.JsonReportWriter
import com.viewlint.core.reporting.sarif.SarifReportWriter
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic serialization contract for the report fixture.
 *
 * Schema additions are intentionally additive and validated structurally so
 * report evolution does not require brittle whole-file snapshots.
 */
class ReportSerializationGoldenTest {
    private val finding = ViewlintFinding(
        ruleId = "FF001",
        title = "Activity orientation is restricted",
        message = "The activity declares portrait orientation.\nReview the requirement & supported windows.",
        severity = Severity.WARNING,
        confidence = Confidence.HIGH,
        file = "app/src/main/AndroidManifest.xml",
        evidence = "android:screenOrientation=portrait",
        remediation = "Review the orientation restriction."
    ).withSourceLocation(column = 4)

    private val report = ViewlintReport(
        metadata = ViewlintReportMetadata(
            generatedAt = "2026-12-02T00:00:00Z",
            projectName = "m13-report-fixture"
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
    fun `HTML JSON and SARIF serialization is deterministic and schema aware`() {
        val actualHtml = HtmlReportWriter.write(report)
        val actualJson = JsonReportWriter.write(report)
        val actualSarif = SarifReportWriter.write(report)

        assertEquals(actualHtml, HtmlReportWriter.write(report))
        assertEquals(actualJson, JsonReportWriter.write(report))
        assertEquals(actualSarif, SarifReportWriter.write(report))

        val jsonRoot = JSONObject(actualJson)
        assertTrue(jsonRoot.has("schemaVersion"))
        assertEquals("1.3", jsonRoot.getString("schemaVersion"))
        assertTrue(jsonRoot.has("summary"))
        assertTrue(jsonRoot.has("suppressionSummary"))
        assertTrue(jsonRoot.has("suppressedFindings"))
        assertTrue(jsonRoot.has("suppressionAudit"))
        assertTrue(jsonRoot.has("findings"))

        val sarifRoot = JSONObject(actualSarif)
        assertEquals("2.1.0", sarifRoot.getString("version"))
        val run = sarifRoot.getJSONArray("runs").getJSONObject(0)
        val results = run.getJSONArray("results")
        assertEquals(1, results.length())
        assertEquals(4, results.getJSONObject(0).getJSONObject("locations")
            .getJSONArray("locations").getJSONObject(0).getJSONObject("physicalLocation")
            .getJSONObject("region").getInt("startColumn"))

        assertTrue(actualHtml.contains("Report Intelligence"))
        assertTrue(actualHtml.contains("Tablet landscape"))
    }
}
