package com.viewlint.analyzer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files

class ManifestSourceLocatorTest {
    @Test
    fun `locates attributes across multiline manifest tags and ignores comments`() {
        val file = Files.createTempFile("viewlint-manifest-location", ".xml").toFile()
        try {
            file.writeText(
                """
                <manifest>
                    <!-- <activity android:screenOrientation="landscape" /> -->
                    <application>
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                        <activity android:name=".SecondActivity" android:screenOrientation="landscape" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val first = ManifestSourceLocator.locateAttribute(file, "activity", 0, "screenOrientation")
            val second = ManifestSourceLocator.locateAttribute(file, "activity", 1, "screenOrientation")

            assertEquals(6, first?.line)
            assertEquals(13, first?.column)
            assertEquals(7, second?.line)
            assertEquals(60, second?.column)
        } finally {
            file.delete()
        }
    }
}
