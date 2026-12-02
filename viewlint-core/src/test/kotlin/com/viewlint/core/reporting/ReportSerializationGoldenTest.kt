package com.viewlint.core.reporting

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.reporting.html.HtmlReportWriter
import com.viewlint.core.reporting.insights.ConfigurationEvidence
import com.viewlint.core.reporting.insights.ConfigurationEvidenceState
import com.viewlint.core.reporting.json.JsonReportWriter
import com.viewlint.core.reporting.sarif.SarifReportWriter
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Whole-output golden capture for the deterministic M9 report fixture.
 *
 * The digest is intentionally emitted in CI first; the reviewed values are then
 * checked in as resources so changes anywhere in the serialized files are visible.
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
    )

    private val report = ViewlintReport(
        metadata = ViewlintReportMetadata(
            generatedAt = "2026-12-02T00:00:00Z",
            projectName = "m9-golden-fixture"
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
    fun `full HTML JSON and SARIF outputs are deterministic and structurally valid`() {
        val html = HtmlReportWriter.write(report)
        val json = JsonReportWriter.write(report)
        val sarif = SarifReportWriter.write(report)

        assertEquals(html, HtmlReportWriter.write(report))
        assertEquals(json, JsonReportWriter.write(report))
        assertEquals(sarif, SarifReportWriter.write(report))

        val jsonRoot = JSONObject(json)
        assertTrue(jsonRoot.has("schemaVersion"))
        assertTrue(jsonRoot.has("summary"))
        assertTrue(jsonRoot.has("findings"))
        assertTrue(jsonRoot.has("rootCauseGroups"))
        assertTrue(jsonRoot.has("inferredConfigurations"))
        assertTrue(jsonRoot.has("riskDelta"))
        assertEquals("POTENTIAL", jsonRoot.getJSONArray("inferredConfigurations")
            .getJSONObject(0).getString("state"))

        val sarifRoot = JSONObject(sarif)
        assertEquals("2.1.0", sarifRoot.getString("version"))
        val run = sarifRoot.getJSONArray("runs").getJSONObject(0)
        assertTrue(run.getJSONObject("tool").getJSONObject("driver").has("name"))
        assertTrue(run.getJSONObject("properties").has("rootCauseGroups"))
        assertTrue(run.getJSONObject("properties").has("inferredConfigurations"))
        assertTrue(run.getJSONObject("properties").has("riskDelta"))
        assertEquals(1, run.getJSONArray("results").length())

        assertTrue(html.contains("Report Intelligence"))
        assertTrue(html.contains("Tablet landscape"))
        assertTrue(!html.contains("<script>alert"))
        
        println("M9_GOLDEN_SHA256 html=${sha256(html)}")
        println("M9_GOLDEN_SHA256 json=${sha256(json)}")
        println("M9_GOLDEN_SHA256 sarif=${sha256(sarif)}")
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
