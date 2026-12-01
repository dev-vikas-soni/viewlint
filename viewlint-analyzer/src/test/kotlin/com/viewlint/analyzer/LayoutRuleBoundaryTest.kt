package com.viewlint.analyzer

import com.viewlint.core.LayoutResource
import com.viewlint.core.ViewlintContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LayoutRuleBoundaryTest {

    @Test
    fun `FF003 recognizes each documented width-adaptive qualifier bucket`() {
        val supportedBuckets = listOf("w600dp", "sw600dp", "w720dp", "sw720dp")

        supportedBuckets.forEach { bucket ->
            val dir = Files.createTempDirectory("viewlint-ff003-$bucket").toFile()
            try {
                val base = File(dir, "res/layout/main.xml")
                val variant = File(dir, "res/layout-$bucket/main.xml")
                base.parentFile.mkdirs()
                variant.parentFile.mkdirs()
                base.writeText(fixedRootXml("400dp"))
                variant.writeText(fixedRootXml("match_parent"))

                val context = ViewlintContext(
                    projectRoot = dir.toPath(),
                    manifests = emptyList(),
                    layouts = listOf(
                        LayoutResource("main", "layout", base.toPath()),
                        LayoutResource("main", "layout-$bucket", variant.toPath())
                    )
                )
                assertTrue("Expected $bucket to pair with the base resource", FixedRootWidthAnalyzer().analyze(context).isEmpty())
            } finally {
                dir.deleteRecursively()
            }
        }
    }

    @Test
    fun `FF003 does not treat an unsupported w500dp qualifier as an adaptive bucket`() {
        val dir = Files.createTempDirectory("viewlint-ff003-unsupported-bucket").toFile()
        try {
            val base = File(dir, "res/layout/main.xml")
            val variant = File(dir, "res/layout-w500dp/main.xml")
            base.parentFile.mkdirs()
            variant.parentFile.mkdirs()
            base.writeText(fixedRootXml("400dp"))
            variant.writeText(fixedRootXml("match_parent"))

            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(
                    LayoutResource("main", "layout", base.toPath()),
                    LayoutResource("main", "layout-w500dp", variant.toPath())
                )
            )
            val findings = FixedRootWidthAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF003", findings.single().ruleId)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF003 does not pair a width-qualified resource with a different resource name`() {
        val dir = Files.createTempDirectory("viewlint-ff003-name-pairing").toFile()
        try {
            val base = File(dir, "res/layout/main.xml")
            val unrelated = File(dir, "res/layout-sw600dp/other.xml")
            base.parentFile.mkdirs()
            unrelated.parentFile.mkdirs()
            base.writeText(fixedRootXml("400dp"))
            unrelated.writeText(fixedRootXml("match_parent"))

            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(
                    LayoutResource("main", "layout", base.toPath()),
                    LayoutResource("other", "layout-sw600dp", unrelated.toPath())
                )
            )
            val findings = FixedRootWidthAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF003", findings.single().ruleId)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF004 suppresses fixed dimensions on a scroll container node`() {
        val dir = Files.createTempDirectory("viewlint-ff004-scroll-container").toFile()
        try {
            val layout = File(dir, "res/layout/main.xml")
            layout.parentFile.mkdirs()
            layout.writeText(
                """
                <ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="400dp"
                    android:layout_height="500dp" />
                """.trimIndent()
            )
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("main", "layout", layout.toPath()))
            )
            assertTrue(FixedDimensionAnalyzer().analyze(context).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF004 ignores px sp and resource-reference dimensions`() {
        val dir = Files.createTempDirectory("viewlint-ff004-non-dp").toFile()
        try {
            val layout = File(dir, "res/layout/main.xml")
            layout.parentFile.mkdirs()
            layout.writeText(
                """
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent">
                    <View android:layout_width="500px" android:layout_height="500px" />
                    <View android:layout_width="500sp" android:layout_height="500sp" />
                    <View android:layout_width="@dimen/large" android:layout_height="@dimen/large" />
                    <View android:layout_width="299.9dp" android:layout_height="600dp" />
                </LinearLayout>
                """.trimIndent()
            )
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("main", "layout", layout.toPath()))
            )
            assertTrue(FixedDimensionAnalyzer().analyze(context).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun fixedRootXml(width: String) =
        """
        <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
            android:layout_width="$width"
            android:layout_height="match_parent" />
        """.trimIndent()
}
