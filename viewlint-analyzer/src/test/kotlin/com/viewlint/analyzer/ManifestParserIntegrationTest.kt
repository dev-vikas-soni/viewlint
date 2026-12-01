package com.viewlint.analyzer

import com.viewlint.core.Severity
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestParserIntegrationTest {

    @Test
    fun `manifest rules report parse errors for prohibited doctype declarations`() {
        val directory = Files.createTempDirectory("viewlint-manifest-doctype").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <!DOCTYPE manifest [<!ENTITY injected "unexpected">]>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application>
                    <activity android:name=".MainActivity"
                        android:screenOrientation="portrait"
                        android:resizeableActivity="false"
                        android:maxAspectRatio="2.1" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = listOf(
                OrientationRestrictionAnalyzer().analyze(manifest),
                AspectRatioAnalyzer().analyze(manifest),
                ResizabilityCompatibilityAnalyzer().analyze(manifest)
            ).flatten()

            assertEquals(setOf("FF001", "FF002", "FF011"), findings.map { it.ruleId }.toSet())
            assertEquals(3, findings.size)
            assertTrue(findings.all { it.severity == Severity.ERROR })
            assertNull(ManifestPlatformResolver.resolve(manifest).targetSdk.value)
        } finally {
            directory.deleteRecursively()
        }
    }
}
