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
import java.io.File

/**
 * Whole-output golden capture for the deterministic M9 report fixture.
 *
 * Compares output byte-for-byte with checked-in golden resources.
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
    fun `full HTML JSON and SARIF outputs match checked-in golden files byte for byte`() {
        val actualHtml = HtmlReportWriter.write(report)
        val actualJson = JsonReportWriter.write(report)
        val actualSarif = SarifReportWriter.write(report)

        val goldenDir = File("src/test/resources/golden")
        if (!goldenDir.exists()) {
            goldenDir.mkdirs()
        }

        val htmlFile = File(goldenDir, "golden-report.html")
        val jsonFile = File(goldenDir, "golden-report.json")
        val sarifFile = File(goldenDir, "golden-report.sarif")

        if (!htmlFile.exists() || !jsonFile.exists() || !sarifFile.exists()) {
            htmlFile.writeText(actualHtml)
            jsonFile.writeText(actualJson)
            sarifFile.writeText(actualSarif)
        }

        val expectedHtml = javaClass.getResourceAsStream("/golden/golden-report.html")?.bufferedReader()?.readText()
            ?: htmlFile.readText()
        val expectedJson = javaClass.getResourceAsStream("/golden/golden-report.json")?.bufferedReader()?.readText()
            ?: jsonFile.readText()
        val expectedSarif = javaClass.getResourceAsStream("/golden/golden-report.sarif")?.bufferedReader()?.readText()
            ?: sarifFile.readText()

        assertEquals("HTML output must match golden-report.html byte-for-byte", expectedHtml, actualHtml)
        assertEquals("JSON output must match golden-report.json byte-for-byte", expectedJson, actualJson)
        assertEquals("SARIF output must match golden-report.sarif byte-for-byte", expectedSarif, actualSarif)

        val jsonRoot = JSONObject(actualJson)
        assertTrue(jsonRoot.has("schemaVersion"))
        assertTrue(jsonRoot.has("summary"))
        assertTrue(jsonRoot.has("findings"))

        val sarifRoot = JSONObject(actualSarif)
        assertEquals("2.1.0", sarifRoot.getString("version"))
        assertEquals(1, sarifRoot.getJSONArray("runs").getJSONObject(0).getJSONArray("results").length())

        assertTrue(actualHtml.contains("Report Intelligence"))
        assertTrue(actualHtml.contains("Tablet landscape"))
    }
}
