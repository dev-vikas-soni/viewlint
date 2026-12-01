package com.viewlint.analyzer

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ResizabilityCompatibilityAnalyzerTest {

    private val analyzer = ResizabilityCompatibilityAnalyzer()

    @Test
    fun `detects explicit activity level resizeableActivity false on SDK 35`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-35").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
                <application>
                    <activity android:name=".MainActivity" android:resizeableActivity="false" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF011", findings.first().ruleId)
            assertEquals(Severity.WARNING, findings.first().severity)
            assertEquals(Confidence.HIGH, findings.first().confidence)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `detects explicit application level resizeableActivity false on SDK 35`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-app").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
                <application android:resizeableActivity="false">
                    <activity android:name=".MainActivity" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF011", findings.first().ruleId)
            assertEquals(Severity.WARNING, findings.first().severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `reports INFO finding on SDK 36 without opt-out`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-36").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <activity android:name=".MainActivity" android:resizeableActivity="false" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF011", findings.first().ruleId)
            assertEquals(Severity.INFO, findings.first().severity)
            assertEquals(Confidence.HIGH, findings.first().confidence)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `reports WARNING finding on SDK 36 with opt-out property`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-36-opt").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <property
                        android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                        android:value="true" />
                    <activity android:name=".MainActivity" android:resizeableActivity="false" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertEquals("FF011", findings.first().ruleId)
            assertEquals(Severity.WARNING, findings.first().severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `does not report finding when resizeableActivity is true`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-true").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
                <application>
                    <activity android:name=".MainActivity" android:resizeableActivity="true" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)
            assertTrue(findings.isEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `activity level opt out affects only that activity on SDK 36`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-activity-opt-out").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <activity android:name=".OptedOutActivity" android:resizeableActivity="false">
                        <property
                            android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                            android:value="true" />
                    </activity>
                    <activity android:name=".DefaultActivity" android:resizeableActivity="false" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(2, findings.size)
            assertEquals(
                Severity.WARNING,
                findings.single { it.message.contains(".OptedOutActivity") }.severity
            )
            assertEquals(
                Severity.INFO,
                findings.single { it.message.contains(".DefaultActivity") }.severity
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `activity true overrides application level resizeability false`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-activity-override").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
                <application android:resizeableActivity="false">
                    <activity android:name=".ResizableActivity" android:resizeableActivity="true" />
                    <activity android:name=".InheritedActivity" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val findings = analyzer.analyze(manifest)

            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains(".InheritedActivity"))
            assertEquals(Severity.WARNING, findings.single().severity)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `does not report when neither activity nor application explicitly disables resizeability`() {
        val directory = Files.createTempDirectory("viewlint-test-ff011-no-explicit-false").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
                <application>
                    <activity android:name=".MainActivity" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            assertTrue(analyzer.analyze(manifest).isEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }

}
