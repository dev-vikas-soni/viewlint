package com.viewlint.core.qualitygate

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.core.scoring.AdaptiveUiScorer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityGateEvaluatorTest {

    @Test
    fun `quality gate passes when within limits`() {
        val finding = ViewlintFinding(
            ruleId = "FF007",
            title = "Fixed dimension",
            message = "Fixed",
            severity = Severity.WARNING,
            confidence = Confidence.MEDIUM,
            file = "ui/MainScreen.kt",
            evidence = "width(200.dp)",
            remediation = "Use fillMaxWidth"
        )
        val score = AdaptiveUiScorer.calculateScore(listOf(finding))
        val config = QualityGateConfig(
            enabled = true,
            maxHighFindings = 5,
            minimumScore = 50
        )
        val result = QualityGateEvaluator.evaluate(listOf(finding), score, config)
        assertTrue(result.passed)
    }

    @Test
    fun `quality gate fails when high findings exceed max`() {
        val finding = ViewlintFinding(
            ruleId = "FF001",
            title = "Orientation restricted",
            message = "Restricted",
            severity = Severity.WARNING,
            confidence = Confidence.HIGH,
            file = "AndroidManifest.xml",
            evidence = "portrait",
            remediation = "Unrestricted"
        )
        val score = AdaptiveUiScorer.calculateScore(listOf(finding))
        val config = QualityGateConfig(
            enabled = true,
            maxHighFindings = 0
        )
        val result = QualityGateEvaluator.evaluate(listOf(finding), score, config)
        assertFalse(result.passed)
        assertTrue(result.failedReasons.isNotEmpty())
    }
}
