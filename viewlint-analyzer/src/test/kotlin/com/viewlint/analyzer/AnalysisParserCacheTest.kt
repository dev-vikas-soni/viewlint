package com.viewlint.analyzer

import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.core.AnalysisScope
import com.viewlint.core.LayoutResource
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintEngine
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class AnalysisParserCacheTest {

    @Test
    fun `reuses XML layout DOM and Compose parse results inside one analysis scope`() {
        val root = Files.createTempDirectory("viewlint-parser-cache").toFile()
        val layout = File(root, "res/layout/main.xml")
        layout.parentFile.mkdirs()
        layout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent" />
            """.trimIndent()
        )
        val manifest = File(root, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application android:label="Test" />
            </manifest>
            """.trimIndent()
        )
        val kotlin = File(root, "src/main/java/com/example/MainScreen.kt")
        kotlin.parentFile.mkdirs()
        kotlin.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun MainScreen() {
                Text("Hello")
            }
            """.trimIndent()
        )

        try {
            AnalysisScope.withScope {
                assertSame(LayoutParser.parse(layout), LayoutParser.parse(layout))
                assertSame(SecureXmlParser.parse(manifest), SecureXmlParser.parse(manifest))
                assertSame(ComposeSourceParser.parse(kotlin), ComposeSourceParser.parse(kotlin))
            }

            val nextAnalysisLayout = AnalysisScope.withScope { LayoutParser.parse(layout) }
            val nextAnalysisCompose = AnalysisScope.withScope { ComposeSourceParser.parse(kotlin) }
            assertNotSame(LayoutParser.parse(layout), nextAnalysisLayout)
            assertNotSame(ComposeSourceParser.parse(kotlin), nextAnalysisCompose)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `ViewlintEngine shares parsed layout inputs across rules but clears cache after analysis`() {
        val root = Files.createTempDirectory("viewlint-engine-parser-cache").toFile()
        val layout = File(root, "res/layout/main.xml")
        layout.parentFile.mkdirs()
        layout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent" />
            """.trimIndent()
        )
        val context = ViewlintContext(
            projectRoot = root.toPath(),
            manifests = emptyList(),
            layouts = listOf(LayoutResource("main", "layout", layout.toPath()))
        )
        val parsed = mutableListOf<ParsedLayout>()
        val firstRule = parserRule("CACHE_TEST_1", layout, parsed)
        val secondRule = parserRule("CACHE_TEST_2", layout, parsed)
        val engine = ViewlintEngine(listOf(firstRule, secondRule))

        try {
            engine.analyze(context)
            assertEquals(2, parsed.size)
            assertSame(parsed[0], parsed[1])

            engine.analyze(context)
            assertEquals(4, parsed.size)
            assertNotSame(parsed[1], parsed[2])
            assertSame(parsed[2], parsed[3])
        } finally {
            root.deleteRecursively()
        }
    }

    private fun parserRule(
        id: String,
        layout: File,
        parsed: MutableList<ParsedLayout>
    ) = object : ViewlintRule {
        override val id: String = id

        override fun analyze(context: ViewlintContext): List<ViewlintFinding> {
            parsed += LayoutParser.parse(layout)
            return emptyList()
        }
    }
}
