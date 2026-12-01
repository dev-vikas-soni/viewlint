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
                    LayoutResource("activity_main", "layout-sw600dp", swLayout.toPath()),
                    LayoutResource("activity_main", "layout", baseLayout.toPath())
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


    @Test
    fun `FixedDimensionAnalyzer respects the 300dp boundary and requires both axes to be fixed large dp values`() {
        val dir = Files.createTempDirectory("viewlint-ff004-boundaries").toFile()
        val layoutFile = File(dir, "res/layout/activity_main.xml")
        layoutFile.parentFile.mkdirs()
        layoutFile.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
                <View android:layout_width="299.9dp" android:layout_height="600dp" />
                <View android:layout_width="300dp" android:layout_height="300dp" />
                <View android:layout_width="600dp" android:layout_height="299dp" />
                <View android:layout_width="300.5dp" android:layout_height="301dp" />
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
            assertEquals(2, findings.size)
            assertTrue(findings.all { it.ruleId == "FF004" })
            assertTrue(findings.all { it.evidence.contains("layout_width") && it.evidence.contains("layout_height") })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `MissingAdaptiveVariantsAnalyzer uses a strict greater than 15 node threshold`() {
        val dir = Files.createTempDirectory("viewlint-ff005-threshold").toFile()
        val atLimit = File(dir, "res/layout/at_limit.xml")
        val overLimit = File(dir, "res/layout/over_limit.xml")
        atLimit.parentFile.mkdirs()
        val rootStart = """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="match_parent" android:layout_height="match_parent">"""
        val child = """<View android:layout_width="match_parent" android:layout_height="wrap_content" />"""
        atLimit.writeText(rootStart + child.repeat(14) + "</LinearLayout>")
        overLimit.writeText(rootStart + child.repeat(15) + "</LinearLayout>")

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(
                    LayoutResource("at_limit", "layout", atLimit.toPath()),
                    LayoutResource("over_limit", "layout", overLimit.toPath())
                )
            )

            val findings = MissingAdaptiveVariantsAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains("'over_limit'"))
            assertTrue(findings.single().evidence.contains("16"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `MissingAdaptiveVariantsAnalyzer accepts a distinct adaptive resource variant`() {
        val dir = Files.createTempDirectory("viewlint-ff005-variant").toFile()
        val baseLayout = File(dir, "res/layout/activity_main.xml")
        val adaptiveLayout = File(dir, "res/layout-sw600dp/activity_main.xml")
        baseLayout.parentFile.mkdirs()
        adaptiveLayout.parentFile.mkdirs()
        val rootStart = """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="match_parent" android:layout_height="match_parent">"""
        val child = """<View android:layout_width="match_parent" android:layout_height="wrap_content" />"""
        baseLayout.writeText(rootStart + child.repeat(16) + "</LinearLayout>")
        adaptiveLayout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent" />
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(
                    LayoutResource("activity_main", "layout-sw600dp", adaptiveLayout.toPath()),
                    LayoutResource("activity_main", "layout", baseLayout.toPath())
                )
            )

            assertTrue(MissingAdaptiveVariantsAnalyzer().analyze(context).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }


    @Test
    fun `landscape-only resources do not count as width-adaptive variants`() {
        val dir = Files.createTempDirectory("viewlint-xml-landscape-only").toFile()
        val baseLayout = File(dir, "res/layout/activity_main.xml")
        val landscapeLayout = File(dir, "res/layout-land/activity_main.xml")
        baseLayout.parentFile.mkdirs()
        landscapeLayout.parentFile.mkdirs()

        val rootStart = """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="360dp" android:layout_height="match_parent">"""
        val child = """<View android:layout_width="match_parent" android:layout_height="wrap_content" />"""
        baseLayout.writeText(rootStart + child.repeat(15) + "</LinearLayout>")
        landscapeLayout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent" />
            """.trimIndent()
        )

        try {
            // Deliberately put the qualified resource first to verify that analysis is order-independent.
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                layouts = listOf(
                    LayoutResource("activity_main", "layout-land", landscapeLayout.toPath()),
                    LayoutResource("activity_main", "layout", baseLayout.toPath())
                )
            )

            val rootWidthFindings = FixedRootWidthAnalyzer().analyze(context)
            assertEquals(1, rootWidthFindings.size)
            assertEquals("FF003", rootWidthFindings.single().ruleId)
            assertTrue(rootWidthFindings.single().message.contains("360dp"))

            val variantFindings = MissingAdaptiveVariantsAnalyzer().analyze(context)
            assertEquals(1, variantFindings.size)
            assertEquals("FF005", variantFindings.single().ruleId)
            assertTrue(variantFindings.single().message.contains("16 nodes"))
        } finally {
            dir.deleteRecursively()
        }
    }

}
