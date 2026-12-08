package com.viewlint.analyzer.compose

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeAdversarialCorpusTest {
    @Test fun `nested lambdas and braces in escaped and interpolated strings do not truncate declarations`() {
        val dir = Files.createTempDirectory("viewlint-compose-adversarial").toFile()
        val file = File(dir, "Nested.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable

                val template = "escaped quote: \\" and brace: }"
ackage com.viewlint.analyzer.compose

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeAdversarialCorpusTest {
    @Test fun `nested lambdas and braces in escaped and interpolated strings do not truncate declarations`() {
        val dir = Files.createTempDirectory("viewlint-compose-adversarial").toFile()
        val file = File(dir, "Nested.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable

                val template = "escaped quote: \\" and brace: }"
                val rawTemplate = """ + """"" + """
                    @Composable fun NotAComposable() { }
                    nested { braces }
                """ + """"" + """

                @Composable
                fun NestedLambdaScreen(items: List<String>) {
                    val label = "${'$'}{items.joinToString { value -> value + \"}\"}}"
                    items.forEach { item ->
                        key(item.hashCode()) {
                            Text(label)
                        }
                    }
                    Text(template)
                }
                """.trimIndent()
            )
        }
        try {
            val parsed = ComposeSourceParser.parse(file)
            assertEquals(listOf("NestedLambdaScreen"), parsed.composables.map { it.name })
            assertEquals(ComposeParseStatus.NO_KNOWN_GAPS, parsed.status)
            val declaration = parsed.composables.single()
            assertTrue(declaration.endOffset > declaration.startOffset)
            assertEquals('}', file.readText()[declaration.endOffset - 1])
        } finally { dir.deleteRecursively() }
    }

    @Test fun `malformed nested declarations are marked partial rather than treated as complete`() {
        val dir = Files.createTempDirectory("viewlint-compose-malformed").toFile()
        val file = File(dir, "Incomplete.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable

                @Composable
                fun IncompleteScreen() {
                    Column {
                        items.forEach { Text(it) }
                """.trimIndent()
            )
        }
        try {
            val parsed = ComposeSourceParser.parse(file)
            assertEquals(ComposeParseStatus.PARTIAL, parsed.status)
            assertEquals(1, parsed.incompleteDeclarations.size)
            assertTrue(parsed.incompleteDeclarations.single().line > 0)
        } finally { dir.deleteRecursively() }
    }
}
