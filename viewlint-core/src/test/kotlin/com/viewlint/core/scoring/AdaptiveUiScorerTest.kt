package com.viewlint.core.scoring

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveUiScorerTest {

    @Test
    fun `score calculation with no findings is 100`() {
        val score = AdaptiveUiScorer.calculateScore(emptyList())
        assertEquals(100, score.overallScore)
        assertEquals(0, score.criticalCount)
        assertEquals(0, score.highCount)
    }

    @Test
    fun `score calculation penalizes findings deterministically`() {
        val finding = ViewlintFinding(
            ruleId = "FF001",
            title = "Orientation restricted",
            message = "Restricted",
            severity = Severity.WARNING,
            confidence = Confidence.HIGH,
            file = "AndroidManifest.xml",
            evidence = "screenOrientation=\"portrait\"",
            remediation = "Fix"
        )
        val score = AdaptiveUiScorer.calculateScore(listOf(finding))
        assertEquals(90, score.categoryScores["Platform Compatibility"])
    }
}
