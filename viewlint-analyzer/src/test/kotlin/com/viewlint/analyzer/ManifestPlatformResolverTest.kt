package com.viewlint.analyzer

import com.viewlint.core.ResolutionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ManifestPlatformResolverTest {

    @Test
    fun `resolves targetSdk compileSdk isGame and optOut from manifest`() {
        val directory = Files.createTempDirectory("manifest-resolver-test").toFile()
        val manifest = File(directory, "AndroidManifest.xml")

        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" android:compileSdkVersion="36" />
                <application android:appCategory="game">
                    <property
                        android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                        android:value="true" />
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val context = ManifestPlatformResolver.resolve(manifest)

            assertEquals(36, context.targetSdk.value)
            assertEquals(ResolutionSource.MANIFEST, context.targetSdk.source)

            assertEquals(36, context.compileSdk.value)
            assertEquals(ResolutionSource.MANIFEST, context.compileSdk.source)

            assertEquals(true, context.isGame.value)
            assertEquals(ResolutionSource.MANIFEST, context.isGame.source)

            assertEquals(true, context.compatibilityOptOut.value)
            assertEquals(ResolutionSource.MANIFEST, context.compatibilityOptOut.source)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `returns unresolved values for empty manifest`() {
        val directory = Files.createTempDirectory("manifest-empty-test").toFile()
        val manifest = File(directory, "AndroidManifest.xml")

        manifest.writeText("<manifest></manifest>")

        try {
            val context = ManifestPlatformResolver.resolve(manifest)

            assertNull(context.targetSdk.value)
            assertEquals(ResolutionSource.UNRESOLVED, context.targetSdk.source)

            assertNull(context.compileSdk.value)
            assertEquals(ResolutionSource.UNRESOLVED, context.compileSdk.source)

            assertNull(context.isGame.value)
            assertEquals(ResolutionSource.UNRESOLVED, context.isGame.source)

            assertNull(context.compatibilityOptOut.value)
            assertEquals(ResolutionSource.UNRESOLVED, context.compatibilityOptOut.source)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `parses numeric appCategory game`() {
        val directory = Files.createTempDirectory("manifest-game-test").toFile()
        val manifest = File(directory, "AndroidManifest.xml")

        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application android:appCategory="0" />
            </manifest>
            """.trimIndent()
        )

        try {
            val context = ManifestPlatformResolver.resolve(manifest)
            assertTrue(context.isGame.value == true)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `extracts activity specific property vs application property`() {
        val directory = Files.createTempDirectory("manifest-property-test").toFile()
        val manifest = File(directory, "AndroidManifest.xml")

        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application>
                    <property
                        android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                        android:value="true" />
                    <activity android:name=".OptOutActivity" />
                    <activity android:name=".OptInActivity">
                        <property
                            android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"
                            android:value="false" />
                    </activity>
                </application>
            </manifest>
            """.trimIndent()
        )

        try {
            val db = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
            }.newDocumentBuilder().parse(manifest)

            val appNode = db.getElementsByTagName("application").item(0) as org.w3c.dom.Element
            val activities = db.getElementsByTagName("activity")

            val appOptOut = ManifestPlatformResolver.extractProperty(
                appNode,
                ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
            )
            assertEquals(true, appOptOut)

            val act0 = activities.item(0) as org.w3c.dom.Element
            val act0OptOut = ManifestPlatformResolver.extractProperty(
                act0,
                ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
            )
            assertNull(act0OptOut) // Activity 0 has no override, inherits appOptOut (true)

            val act1 = activities.item(1) as org.w3c.dom.Element
            val act1OptOut = ManifestPlatformResolver.extractProperty(
                act1,
                ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
            )
            assertEquals(false, act1OptOut) // Activity 1 explicitly overrides to false
        } finally {
            directory.deleteRecursively()
        }
    }
}
