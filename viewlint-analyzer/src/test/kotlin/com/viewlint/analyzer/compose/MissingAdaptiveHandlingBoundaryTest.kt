package com.viewlint.analyzer.compose

import com.viewlint.analyzer.compose.rules.MissingAdaptiveHandlingAnalyzer
import com.viewlint.core.ViewlintContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MissingAdaptiveHandlingBoundaryTest {

    @Test
    fun `FF009 body length threshold is strictly greater than 250 characters`() {
        val dir = Files.createTempDirectory("viewlint-ff009-body-boundary").toFile()
        try {
            val atBoundary = writeComposable(dir, "AtBoundary.kt", "AtBoundaryScreen", 250)
            val aboveBoundary = writeComposable(dir, "AboveBoundary.kt", "AboveBoundaryScreen", 251)

            val parsed = ComposeSourceParser.parseSources(listOf(atBoundary, aboveBoundary))
            assertEquals(250, parsed.single { it.file.name == "AtBoundary.kt" }.composables.single().text.length)
            assertEquals(251, parsed.single { it.file.name == "AboveBoundary.kt" }.composables.single().text.length)

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(
                ViewlintContext(
                    projectRoot = dir.toPath(),
                    manifests = emptyList(),
                    kotlinSources = listOf(atBoundary.toPath(), aboveBoundary.toPath())
                )
            )
            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains("AboveBoundaryScreen"))
            assertTrue(findings.single().evidence.contains("251 chars"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF009 recognizes adaptive delegation within the same source file`() {
        val dir = Files.createTempDirectory("viewlint-ff009-same-file-delegation").toFile()
        try {
            val source = File(dir, "SameFile.kt")
            source.writeText(
                """
                package com.example
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp
                import androidx.compose.foundation.lazy.grid.GridCells
                import androidx.compose.foundation.lazy.grid.LazyVerticalGrid

                @Composable
                fun AdaptiveDashboardScreen() {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        AdaptiveContent()
                    }
                }

                @Composable
                fun AdaptiveContent() {
                    LazyVerticalGrid(columns = GridCells.Adaptive(240.dp)) {
                        items(20) { Text("Adaptive content") }
                    }
                }
                """.trimIndent()
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(
                ViewlintContext(dir.toPath(), emptyList(), kotlinSources = listOf(source.toPath()))
            )
            assertTrue(findings.none { it.message.contains("AdaptiveDashboardScreen") })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF009 recognizes adaptive delegation across source files in one analysis scope`() {
        val dir = Files.createTempDirectory("viewlint-ff009-cross-file-delegation").toFile()
        try {
            val screen = File(dir, "DashboardScreen.kt")
            val content = File(dir, "AdaptiveContent.kt")
            screen.writeText(
                """
                package com.example
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier

                @Composable
                fun AdaptiveDashboardScreen() {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        AdaptiveContent()
                    }
                }
                """.trimIndent()
            )
            content.writeText(
                """
                package com.example
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.unit.dp
                import androidx.compose.foundation.lazy.grid.GridCells
                import androidx.compose.foundation.lazy.grid.LazyVerticalGrid

                @Composable
                fun AdaptiveContent() {
                    LazyVerticalGrid(columns = GridCells.Adaptive(240.dp)) {
                        items(20) { Text("Adaptive content") }
                    }
                }
                """.trimIndent()
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(
                ViewlintContext(
                    projectRoot = dir.toPath(),
                    manifests = emptyList(),
                    kotlinSources = listOf(screen.toPath(), content.toPath())
                )
            )
            assertTrue(findings.none { it.message.contains("AdaptiveDashboardScreen") })
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun writeComposable(dir: File, fileName: String, functionName: String, targetLength: Int): File {
        val prefix = "@Composable\nfun $functionName() {\n"
        val suffix = "\n}\n"
        var paddingLength = targetLength - prefix.length - suffix.length
        require(paddingLength >= 0)

        // Calibrate against the lexical parser's actual captured span, then write the
        // final fixture at a fresh path so the parser cache cannot return the probe.
        val probe = File(dir, "probe-$fileName")
        probe.writeText(
            "package com.example\nimport androidx.compose.runtime.Composable\n" +
                prefix + " ".repeat(paddingLength) + suffix
        )
        val measuredLength = ComposeSourceParser.parse(probe).composables.single().text.length
        paddingLength += targetLength - measuredLength
        require(paddingLength >= 0)

        val file = File(dir, fileName)
        file.writeText(
            "package com.example\nimport androidx.compose.runtime.Composable\n" +
                prefix + " ".repeat(paddingLength) + suffix
        )
        return file
    }
}
