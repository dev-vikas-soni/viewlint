package com.viewlint.core.validation

import com.viewlint.core.qualitygate.QualityGateConfig
import com.viewlint.core.qualitygate.QualityGateEvaluator
import com.viewlint.core.scoring.AdaptiveUiScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AdaptiveValidationTest {

    @Test
    fun testProfilesAndJsonExport() {
        val profiles = AdaptiveTestProfiles.defaultProfiles()
        assertTrue(profiles.isNotEmpty())
        val json = AdaptiveTestProfiles.toJson(profiles)
        assertTrue(json.contains("compact-phone"))
        assertTrue(json.contains("expanded-tablet"))
    }

    @Test
    fun testComposePreviewIntelligenceWithMockFiles() {
        val tmpDir = Files.createTempDirectory("preview-test").toFile()
        try {
            val ktFile = File(tmpDir, "MyScreen.kt")
            ktFile.writeText("""
                package com.example
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.tooling.preview.Preview

                @Preview(widthDp = 360, heightDp = 800)
                @Preview(widthDp = 840, heightDp = 1100)
                @Composable
                fun MyScreen() {}
            """.trimIndent())

            val results = ComposePreviewIntelligence.analyzeSources(listOf(ktFile))
            assertEquals(1, results.size)
            assertTrue(results[0].hasPreview)
            assertEquals(2, results[0].previewCount)

            val evidences = ComposePreviewIntelligence.generateEvidence(results)
            assertEquals(1, evidences.size)
            assertEquals(ValidationEvidenceStatus.DECLARED, evidences[0].status)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun testScreenshotIntegrationDetectorMock() {
        val tmpDir = Files.createTempDirectory("screenshot-test").toFile()
        try {
            val buildFile = File(tmpDir, "build.gradle.kts")
            buildFile.writeText("plugins { id(\"app.cash.paparazzi\") }")

            val status = ScreenshotIntegrationDetector.detect(tmpDir)
            assertTrue(status.paparazziDetected)
            assertFalse(status.roborazziDetected)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun testCoverageEngineEvaluation() {
        val profiles = AdaptiveTestProfiles.defaultProfiles().take(2)
        val evidences = listOf(
            ValidationEvidence(
                targetName = "MyScreen",
                profileId = profiles[0].id,
                sourceType = ValidationSourceType.COMPOSE_PREVIEW,
                status = ValidationEvidenceStatus.PASSED
            )
        )

        val report = AdaptiveValidationCoverageEngine.evaluateCoverage(profiles, evidences, emptyList())
        assertEquals(2, report.totalProfiles)
        assertEquals(1, report.coveredProfiles)
        assertEquals(50, report.overallCoveragePercentage)
    }

    @Test
    fun testQualityGateValidationEnforcement() {
        val config = QualityGateConfig(
            enabled = true,
            validationEnabled = true,
            minimumValidationCoverage = 80
        )

        val report = ValidationCoverageReport(
            overallCoveragePercentage = 50,
            profileSummaries = emptyList(),
            unknownEvidenceCount = 0,
            totalProfiles = 9,
            coveredProfiles = 4
        )

        val score = AdaptiveUiScore(100, 0, 0, 0, 0, emptyMap())
        val result = QualityGateEvaluator.evaluate(emptyList(), score, config, validationReport = report)
        assertFalse(result.passed)
        assertTrue(result.failedReasons.any { it.contains("Adaptive validation coverage") })
    }
}
