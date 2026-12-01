package com.viewlint.analyzer

import com.viewlint.core.ViewlintContext
import com.viewlint.core.LayoutResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LayoutAnalyzersTest {

    @Test
    fun `FixedRootWidthAnalyzer detects fixed root width when no alternative variant exists`() {
        val dir = Files.createTempDirectory("viewlint-layout-test").toFile()
        val layoutFile = File(dir, "res/layout/activity_main.xml")
        layoutFile.parentFile.mkdirs()
        layoutFile.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="400dp"
                android:layout_height="match_parent">
            </LinearLayout>
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("activity_main", "layout", layoutFile.toPath()))
            )

            val findings = FixedRootWidthAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF003", findings.first().ruleId)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FixedRootWidthAnalyzer ignores fixed root width when adaptive variant exists`() {
        val dir = Files.createTempDirectory("viewlint-layout-test").toFile()
        val baseLayout = File(dir, "res/layout/activity_main.xml")
        baseLayout.parentFile.mkdirs()
        baseLayout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="400dp"
                android:layout_height="match_parent">
            </LinearLayout>
            """.trimIndent()
        )

        val swLayout = File(dir, "res/layout-sw600dp/activity_main.xml")
        swLayout.parentFile.mkdirs()
        swLayout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
            </LinearLayout>
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(
                    LayoutResource("activity_main", "layout", baseLayout.toPath()),
                    LayoutResource("activity_main", "layout-sw600dp", swLayout.toPath())
                )
            )

            val findings = FixedRootWidthAnalyzer().analyze(context)
            assertTrue(findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FixedDimensionAnalyzer detects fixed large inner dimensions`() {
        val dir = Files.createTempDirectory("viewlint-layout-test").toFile()
        val layoutFile = File(dir, "res/layout/activity_main.xml")
        layoutFile.parentFile.mkdirs()
        layoutFile.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
                <View
                    android:layout_width="400dp"
                    android:layout_height="500dp" />
            </LinearLayout>
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("activity_main", "layout", layoutFile.toPath()))
            )

            val findings = FixedDimensionAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF004", findings.first().ruleId)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `LayoutPositioningAnalyzer detects AbsoluteLayout`() {
        val dir = Files.createTempDirectory("viewlint-layout-test").toFile()
        val layoutFile = File(dir, "res/layout/activity_main.xml")
        layoutFile.parentFile.mkdirs()
        layoutFile.writeText(
            """
            <AbsoluteLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
            </AbsoluteLayout>
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("activity_main", "layout", layoutFile.toPath()))
            )

            val findings = LayoutPositioningAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF006", findings.first().ruleId)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `LayoutParser preserves XML element lines and resolves Android namespace aliases`() {
        val dir = Files.createTempDirectory("viewlint-xml-lines").toFile()
        val layoutFile = File(dir, "activity_main.xml")
        layoutFile.writeText(
            listOf(
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>",
                "<LinearLayout xmlns:app=\"http://schemas.android.com/apk/res/android\"",
                "    app:layout_width=\"match_parent\"",
                "    app:layout_height=\"match_parent\">",
                "    <View",
                "        app:layout_width=\"400dp\"",
                "        app:layout_height=\"500dp\" />",
                "</LinearLayout>"
            ).joinToString("\n")
        )

        try {
            val parsed = LayoutParser.parse(layoutFile)
            assertEquals(null, parsed.error)
            assertEquals(2, parsed.root?.line)
            assertEquals("match_parent", parsed.root?.width)
            assertEquals(5, parsed.root?.children?.single()?.line)

            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("activity_main", "layout", layoutFile.toPath()))
            )
            val finding = FixedDimensionAnalyzer().analyze(context).single()
            assertEquals(5, finding.line)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `LayoutParser rejects documents with a DOCTYPE declaration`() {
        val dir = Files.createTempDirectory("viewlint-xml-doctype").toFile()
        val layoutFile = File(dir, "unsafe.xml")
        layoutFile.writeText(
            """
            <!DOCTYPE layout [
                <!ENTITY external SYSTEM "file:///etc/passwd">
            ]>
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">&external;</LinearLayout>
            """.trimIndent()
        )

        try {
            val parsed = LayoutParser.parse(layoutFile)
            assertTrue(parsed.error != null)
            assertEquals(null, parsed.root)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `LayoutPositioningAnalyzer ignores coordinate attributes outside Android namespace`() {
        val dir = Files.createTempDirectory("viewlint-layout-positioning-namespace").toFile()
        val layoutFile = File(dir, "res/layout/activity_main.xml")
        layoutFile.parentFile.mkdirs()
        layoutFile.writeText(
            """
            <FrameLayout
                xmlns:android="http://schemas.android.com/apk/res/android"
                xmlns:app="http://schemas.android.com/apk/res-auto"
                xmlns:tools="http://schemas.android.com/tools"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
                <View
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    app:layout_x="12dp"
                    tools:layout_y="24dp" />
            </FrameLayout>
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("activity_main", "layout", layoutFile.toPath()))
            )

            assertTrue(LayoutPositioningAnalyzer().analyze(context).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `LayoutPositioningAnalyzer recognizes Android coordinate attributes with aliased namespace prefix`() {
        val dir = Files.createTempDirectory("viewlint-layout-positioning-android-alias").toFile()
        val layoutFile = File(dir, "res/layout/activity_main.xml")
        layoutFile.parentFile.mkdirs()
        layoutFile.writeText(
            """
            <FrameLayout
                xmlns:a="http://schemas.android.com/apk/res/android"
                a:layout_width="match_parent"
                a:layout_height="match_parent">
                <View
                    a:layout_width="wrap_content"
                    a:layout_height="wrap_content"
                    a:layout_x="12dp" />
            </FrameLayout>
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("activity_main", "layout", layoutFile.toPath()))
            )

            val findings = LayoutPositioningAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF006", findings.single().ruleId)
            assertTrue(findings.single().evidence.contains("layout_x"))
        } finally {
            dir.deleteRecursively()
        }
    }

}
