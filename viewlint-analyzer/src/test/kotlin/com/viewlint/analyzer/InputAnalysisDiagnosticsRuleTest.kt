package com.viewlint.analyzer

import com.viewlint.core.LayoutResource
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InputAnalysisDiagnosticsRuleTest {

    @Test
    fun `reports malformed XML and missing Kotlin inputs as incomplete analysis`() {
        val root = Files.createTempDirectory("viewlint-input-diagnostics").toFile()
        val malformedLayout = File(root, "res/layout/broken.xml")
        malformedLayout.parentFile.mkdirs()
        malformedLayout.writeText("<LinearLayout><View></LinearLayout>")
        val missingKotlin = File(root, "src/main/java/com/example/MissingScreen.kt").toPath()

        try {
            val context = ViewlintContext(
                projectRoot = root.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("broken", "layout", malformedLayout.toPath())),
                kotlinSources = listOf(missingKotlin)
            )

            val findings = InputAnalysisDiagnosticsRule().analyze(context)

            assertEquals(2, findings.size)
            assertTrue(findings.all { it.ruleId == "INPUT" })
            assertTrue(findings.all { it.severity == Severity.ERROR })
            assertTrue(findings.any { it.title == "XML layout analysis incomplete" })
            assertTrue(findings.any { it.title == "Compose source analysis incomplete" })
            assertTrue(findings.all { it.evidence.isNotBlank() })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `does not report successfully parsed source inputs`() {
        val root = Files.createTempDirectory("viewlint-input-diagnostics-valid").toFile()
        val layout = File(root, "res/layout/valid.xml")
        layout.parentFile.mkdirs()
        layout.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent" />
            """.trimIndent()
        )
        val kotlin = File(root, "src/main/java/com/example/ValidScreen.kt")
        kotlin.parentFile.mkdirs()
        kotlin.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun ValidScreen() {
                Text("Hello")
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = root.toPath(),
                manifests = emptyList(),
                layouts = listOf(LayoutResource("valid", "layout", layout.toPath())),
                kotlinSources = listOf(kotlin.toPath())
            )

            assertTrue(InputAnalysisDiagnosticsRule().analyze(context).isEmpty())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `does not report directly imported Compose annotation aliases as uncertain`() {
        val root = Files.createTempDirectory("viewlint-input-compose-alias").toFile()
        val kotlin = File(root, "src/main/java/com/example/AliasedScreen.kt")
        kotlin.parentFile.mkdirs()
        kotlin.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable as UiComposable

            @UiComposable
            fun AliasedScreen() {
                Text("content")
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = root.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(kotlin.toPath())
            )

            assertTrue(InputAnalysisDiagnosticsRule().analyze(context).isEmpty())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `reports unsupported expression-bodied composables as partial analysis warnings`() {
        val root = Files.createTempDirectory("viewlint-input-compose-uncertainty").toFile()
        val kotlin = File(root, "src/main/java/com/example/ExpressionScreen.kt")
        kotlin.parentFile.mkdirs()
        kotlin.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun ExpressionScreen() = Box {
                Text("content")
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = root.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(kotlin.toPath())
            )

            val findings = InputAnalysisDiagnosticsRule().analyze(context)

            assertEquals(1, findings.size)
            assertEquals("INPUT", findings.single().ruleId)
            assertEquals("Compose analysis partially incomplete", findings.single().title)
            assertEquals(Severity.WARNING, findings.single().severity)
            assertTrue(findings.single().line > 0)
            assertTrue(findings.single().evidence.contains("expression-bodied"))
        } finally {
            root.deleteRecursively()
        }
    }

}
