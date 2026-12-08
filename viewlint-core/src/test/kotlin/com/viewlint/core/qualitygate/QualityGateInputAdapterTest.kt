package com.viewlint.core.qualitygate

import com.viewlint.api.Confidence
import com.viewlint.api.Priority
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.core.reporting.baseline.BaselineComparisonResult
import com.viewlint.core.scoring.AdaptiveUiScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityGateInputAdapterTest {

    private val finding = ViewlintFinding(
        ruleId = "FF001",
        title = "Orientation restricted",
        message = "Activity orientation restricted to portrait.",
        severity = Severity.WARNING,
        confidence = Confidence.HIGH,
        file = "app/src/main/AndroidManifest.xml",
        evidence = "android:screenOrientation=\"portrait\"",
        remediation = "Remove orientation restriction.",
        priority = Priority.HIGH,
        line = 12
    ).withSourceLocation(column = 7, endLine = 12, endColumn = 42)

    private val score = AdaptiveUiScore(
        overallScore = 85,
        criticalCount = 0,
        highCount = 1,
        mediumCount = 0,
        lowCount = 0,
        categoryScores = mapOf("Orientation" to 85),
        limitationNotice = "Sample score"
    )

    private val config = QualityGateConfig(
        enabled = true,
        maxHighFindings = 0,
        minimumScore = 90,
        failOnSeverity = "WARNING",
        rulePolicies = mapOf("FF001" to 0)
    )

    @Test
    fun `roundtrip serialization and deserialization succeeds`() {
        val input = QualityGateInput(
            variantName = "debug",
            findings = listOf(finding),
            score = score,
            config = config,
            baselineComparison = BaselineComparisonResult(
                existingFindings = emptyList(),
                newFindings = listOf(finding),
                resolvedFindings = listOf("FF002"),
                unchangedCount = 0,
                newCount = 1,
                resolvedCount = 1
            )
        )

        val json = QualityGateInputAdapter.toJson(input)
        val deserialized = QualityGateInputAdapter.fromJson(json)

        assertEquals("1.1", deserialized.schemaVersion)
        assertEquals("debug", deserialized.variantName)
        assertEquals(1, deserialized.findings.size)
        assertEquals("FF001", deserialized.findings[0].ruleId)
        assertEquals(12, deserialized.findings[0].line)
        assertEquals(7, deserialized.findings[0].column)
        assertEquals(12, deserialized.findings[0].endLine)
        assertEquals(42, deserialized.findings[0].endColumn)
        assertEquals(85, deserialized.score.overallScore)
        assertTrue(deserialized.config.enabled)
        assertEquals(0, deserialized.config.maxHighFindings)
        assertEquals(90, deserialized.config.minimumScore)
        assertEquals("WARNING", deserialized.config.failOnSeverity)
        assertEquals(0, deserialized.config.rulePolicies["FF001"])

        assertNotNull(deserialized.baselineComparison)
        assertEquals(1, deserialized.baselineComparison!!.newCount)
        assertEquals(1, deserialized.baselineComparison!!.resolvedCount)
        assertEquals("FF002", deserialized.baselineComparison!!.resolvedFindings[0])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson rejects empty input`() {
        QualityGateInputAdapter.fromJson("")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson rejects malformed json`() {
        QualityGateInputAdapter.fromJson("not-json")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson rejects missing schema version`() {
        QualityGateInputAdapter.fromJson("""{"variantName":"debug","findings":[],"score":{},"config":{}}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson rejects missing variant name`() {
        QualityGateInputAdapter.fromJson("""{"schemaVersion":"1.0","findings":[],"score":{},"config":{}}""")
    }

    @Test
    fun `fromJson continues to accept legacy 1_0 gate artifacts`() {
        val legacyJson = QualityGateInputAdapter.toJson(
            QualityGateInput(variantName = "debug", findings = listOf(finding), score = score, config = config).copy(schemaVersion = "1.0")
        ).replace(Regex(",\\s*\\"column\\":\\s*\\d+"), "")
            .replace(Regex(",\\s*\\"endLine\\":\\s*\\d+"), "")
            .replace(Regex(",\\s*\\"endColumn\\":\\s*\\d+"), "")
        val parsed = QualityGateInputAdapter.fromJson(legacyJson)
        assertEquals("1.0", parsed.schemaVersion)
        assertEquals(1, parsed.findings.first().column)
        assertEquals(null, parsed.findings.first().endLine)
    }

}
