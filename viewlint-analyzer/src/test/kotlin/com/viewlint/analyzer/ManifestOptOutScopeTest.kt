package com.viewlint.analyzer

import com.viewlint.core.Severity
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ManifestOptOutScopeTest {

    @Test
    fun `activity opt out does not leak into manifest wide platform context or sibling activities`() {
        val directory = Files.createTempDirectory("viewlint-activity-opt-out-scope").toFile()
        val manifest = File(directory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <activity android:name=".OptedOutActivity" android:screenOrientation="portrait">
                        <property
                            android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                            android:value="true" />
                    </activity>
                    <activity android:name=".DefaultActivity" android:screenOrientation="portrait" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val resolved = ManifestPlatformResolver.resolve(manifest)
            assertNull(resolved.compatibilityOptOut.value)

            val findings = OrientationRestrictionAnalyzer().analyze(manifest)
            assertEquals(2, findings.size)

            val optedOut = findings.single { it.message.contains("OptedOutActivity") }
            val default = findings.single { it.message.contains("DefaultActivity") }

            assertEquals(Severity.WARNING, optedOut.severity)
            assertEquals(Severity.INFO, default.severity)
        } finally {
            directory.deleteRecursively()
        }
    }
}
