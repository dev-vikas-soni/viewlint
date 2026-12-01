package com.viewlint.analyzer

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class OrientationRestrictionAnalyzerTest {

    private val analyzer = OrientationRestrictionAnalyzer()

    @Test
    fun `detects portrait restriction`() {
        val manifest = createManifest(listOf("portrait"))

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF001", findings.first().ruleId)
            assertEquals(Severity.WARNING, findings.first().severity)
        } finally {
            manifest.parentFile.deleteRecursively()
        }
    }

    @Test
    fun `detects multiple restricted activities`() {
        val manifest = createManifest(listOf("portrait", "landscape", "unspecified"))

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(2, findings.size)
            assertTrue(findings.all { it.ruleId == "FF001" })
        } finally {
            manifest.parentFile.deleteRecursively()
        }
    }

    @Test
    fun `reports INFO finding when targeting API 36 without opt-out`() {
        val directory = Files.createTempDirectory("viewlint-test-api36").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <activity android:name=".MainActivity" android:screenOrientation="portrait" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF001", findings.first().ruleId)
            assertEquals(Severity.INFO, findings.first().severity)
            assertEquals(Confidence.HIGH, findings.first().confidence)
            assertTrue(findings.first().title.contains("ignored on large displays"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `reports WARNING finding when targeting API 36 with opt-out`() {
        val directory = Files.createTempDirectory("viewlint-test-api36-optout").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <property
                        android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                        android:value="true" />
                    <activity android:name=".MainActivity" android:screenOrientation="portrait" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF001", findings.first().ruleId)
            assertEquals(Severity.WARNING, findings.first().severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `reports INFO finding when targeting API 37 even if opt-out property exists`() {
        val directory = Files.createTempDirectory("viewlint-test-api37").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="37" />
                <application>
                    <property
                        android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                        android:value="true" />
                    <activity android:name=".MainActivity" android:screenOrientation="portrait" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF001", findings.first().ruleId)
            assertEquals(Severity.INFO, findings.first().severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `does not report unspecified orientation`() {
        val manifest = createManifest(listOf("unspecified"))

        try {
            assertTrue(analyzer.analyze(manifest).isEmpty())
        } finally {
            manifest.parentFile.deleteRecursively()
        }
    }

    @Test
    fun `does not report activity without orientation attribute`() {
        val manifest = createManifest(emptyList())

        try {
            assertTrue(analyzer.analyze(manifest).isEmpty())
        } finally {
            manifest.parentFile.deleteRecursively()
        }
    }

    @Test
    fun `returns no findings for missing manifest`() {
        val missing = File(
            Files.createTempDirectory("viewlint-missing").toFile(),
            "AndroidManifest.xml"
        )

        try {
            assertTrue(analyzer.analyze(missing).isEmpty())
        } finally {
            missing.parentFile.deleteRecursively()
        }
    }

    @Test
    fun `reports error finding for malformed xml`() {
        val directory = Files.createTempDirectory("viewlint-malformed").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText("<manifest><unclosed></manifest>")

        try {
            val findings = analyzer.analyze(manifest)
            assertEquals(1, findings.size)
            assertEquals(Severity.ERROR, findings.first().severity)
            assertEquals("FF001", findings.first().ruleId)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `handles activity level opt out override independently on API 36`() {
        val directory = Files.createTempDirectory("viewlint-test-act-opt").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <property
                        android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                        android:value="true" />
                    <activity android:name=".OptOutActivity" android:screenOrientation="portrait" />
                    <activity android:name=".NoOptOutActivity" android:screenOrientation="portrait">
                        <property
                            android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                            android:value="false" />
                    </activity>
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)
            assertEquals(2, findings.size)

            val optOutFinding = findings.first { it.message.contains("OptOutActivity") }
            val noOptOutFinding = findings.first { it.message.contains("NoOptOutActivity") }

            // OptOutActivity inherits global opt-out true -> WARNING
            assertEquals(Severity.WARNING, optOutFinding.severity)
            // NoOptOutActivity explicitly overrides opt-out false -> INFO
            assertEquals(Severity.INFO, noOptOutFinding.severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `reports WARNING for games on API 36`() {
        val directory = Files.createTempDirectory("viewlint-test-game").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application android:appCategory="game">
                    <activity android:name=".GameActivity" android:screenOrientation="landscape" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)
            assertEquals(1, findings.size)
            assertEquals(Severity.WARNING, findings.first().severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun createManifest(orientations: List<String?>): File {
        val directory = Files.createTempDirectory("viewlint-test").toFile()
        val manifest = File(directory, "AndroidManifest.xml")

        val activitiesXml = orientations.mapIndexed { index, orientation ->
            val attr = orientation?.let { """android:screenOrientation="$it"""" } ?: ""
            """<activity android:name=".Activity$index" $attr />"""
        }.joinToString("\n")

        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application>
                    $activitiesXml
                </application>
            </manifest>
            """.trimIndent()
        )

        return manifest
    }

    @Test
    fun `detects user constrained portrait and landscape orientations`() {
        val manifest = createManifest(listOf("userPortrait", "userLandscape"))

        try {
            val findings = analyzer.analyze(manifest)
            assertEquals(2, findings.size)
            assertTrue(findings.all { it.ruleId == "FF001" })
            assertTrue(findings.any { it.evidence.contains("userPortrait") })
            assertTrue(findings.any { it.evidence.contains("userLandscape") })
        } finally {
            manifest.parentFile.deleteRecursively()
        }
    }

    @Test
    fun `does not report orientation modes that allow sensor or user-selected rotation`() {
        val manifest = createManifest(listOf("unspecified", "user", "fullUser", "sensor", "fullSensor", "behind"))

        try {
            assertTrue(analyzer.analyze(manifest).isEmpty())
        } finally {
            manifest.parentFile.deleteRecursively()
        }
    }

}
