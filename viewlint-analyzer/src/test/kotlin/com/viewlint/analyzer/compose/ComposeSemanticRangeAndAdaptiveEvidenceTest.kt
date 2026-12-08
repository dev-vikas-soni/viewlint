package com.viewlint.analyzer.compose

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeSemanticRangeAndAdaptiveEvidenceTest {
    @Test fun `projects exact declaration offsets and one based columns`() {
        val dir = Files.createTempDirectory("viewlint-compose-source-range").toFile()
        val file = File(dir, "Screen.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable

                @Composable
                fun DetailScreen() {
                    Text("detail")
                }
                """.trimIndent()
            )
        }
        try {
            val parsed = ComposeSourceParser.parse(file)
            val composable = parsed.composables.single()
            val model = ComposeSemanticModelAdapter.project(parsed)!!
            val span = model.nodes.single().source.span
            val source = file.readText()
            assertEquals(4, span.startLine)
            assertEquals(1, span.startColumn)
            assertEquals(source.indexOf("@Composable"), span.startOffset)
            assertEquals(source.indexOf("}", source.indexOf("fun DetailScreen")) + 1, span.endOffset)
            assertEquals("}", source.substring(span.endOffset!! - 1, span.endOffset!!))
            assertEquals(composable.endColumn, span.endColumn)
        } finally { dir.deleteRecursively() }
    }

    @Test fun `recognizes Material adaptive scaffolds panes and configured custom containers`() {
        val dir = Files.createTempDirectory("viewlint-compose-m3-adaptive").toFile()
        val file = File(dir, "Adaptive.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable

                @Composable
                fun AdaptiveDashboard() {
                    ListDetailPaneScaffold()
                    val state = PaneAdaptedValue.Expanded
                    AdaptiveCard()
                }
                """.trimIndent()
            )
        }
        try {
            val parsed = ComposeSourceParser.parse(file)
            val model = ComposeSemanticModelAdapter.project(parsed, setOf("AdaptiveCard"))!!
            val kinds = model.nodes.single().adaptiveEvidence.map { it.kind }.toSet()
            assertTrue(kinds.contains(com.viewlint.analyzer.model.AdaptiveEvidenceKind.ADAPTIVE_SCAFFOLD))
            assertTrue(kinds.contains(com.viewlint.analyzer.model.AdaptiveEvidenceKind.ADAPTIVE_PANE))
            assertTrue(kinds.contains(com.viewlint.analyzer.model.AdaptiveEvidenceKind.CUSTOM_ADAPTIVE_CONTAINER))
        } finally { dir.deleteRecursively() }
    }
}
