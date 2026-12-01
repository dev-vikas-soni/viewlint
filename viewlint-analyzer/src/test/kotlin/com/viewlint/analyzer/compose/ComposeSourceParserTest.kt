package com.viewlint.analyzer.compose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ComposeSourceParserTest {

    @Test
    fun `ignores declarations embedded in raw strings and nested comments`() {
        val directory = Files.createTempDirectory("viewlint-compose-lexer").toFile()
        val sourceFile = File(directory, "RawStringScreen.kt")
        sourceFile.writeText(
            listOf(
                "package com.example",
                "import androidx.compose.runtime.Composable",
                "import androidx.compose.ui.Modifier",
                "import androidx.compose.ui.unit.dp",
                "",
                "val previewTemplate = \"\"\"",
                "@Composable",
                "fun FakeScreen() {",
                "    Column(modifier = Modifier.width(999.dp)) { Text(\"not source\") }",
                "}",
                "\"\"\"",
                "",
                "/* outer comment",
                "   /* nested comment containing @Composable fun NestedFake() {} */",
                "*/",
                "val annotationText = \"@Composable fun StringFake() {}\"",
                "",
                "@Composable",
                "fun RealScreen() {",
                "    Column(modifier = Modifier.width(320.dp)) { Text(\"real source\") }",
                "}"
            ).joinToString("\n")
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)

            assertTrue("Parser should not report an I/O or lexical failure: ${parsed.error}", parsed.error == null)
            assertEquals(listOf("RealScreen"), parsed.composables.map { it.name })
            assertEquals(18, parsed.composables.single().line)
            assertTrue(parsed.composables.single().modifierCalls.any { it.contains("width(320.dp)") })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `preserves source lines while masking escaped strings and character literals`() {
        val directory = Files.createTempDirectory("viewlint-compose-lines").toFile()
        val sourceFile = File(directory, "EscapedLiterals.kt")
        sourceFile.writeText(
            listOf(
                "package com.example",
                "val escaped = \"text with \\\" @Composable fun Fake() {} \"",
                "val quote = '\\''",
                "@Composable",
                "fun ActualScreen() {",
                "    Column(modifier = Modifier.width(300.dp)) { Text(\"content\") }",
                "}"
            ).joinToString("\n")
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)

            assertEquals(listOf("ActualScreen"), parsed.composables.map { it.name })
            assertEquals(4, parsed.composables.single().line)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `resolves adaptive delegation through overloaded composable functions`() {
        val directory = Files.createTempDirectory("viewlint-compose-overloads").toFile()
        val sourceFile = File(directory, "OverloadedScreens.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
            import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
            import androidx.compose.ui.unit.dp

            @Composable
            fun DashboardScreen(state: UiState) {
                BookmarksGrid()
            }

            @Composable
            fun DashboardScreen(viewModel: DashboardViewModel) {
                DashboardScreen(state = viewModel.state)
            }

            @Composable
            fun BookmarksGrid() {
                LazyVerticalStaggeredGrid(columns = StaggeredGridCells.Adaptive(300.dp)) {
                    items(20) { Text("Bookmark") }
                }
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parseSources(listOf(sourceFile))
            val screens = parsed.single().composables.filter { it.name == "DashboardScreen" }

            assertEquals(2, screens.size)
            assertTrue("The screen delegating to the adaptive grid should be recognized", screens.all { it.hasDelegatedAdaptiveCues })
            assertTrue(parsed.single().composables.single { it.name == "BookmarksGrid" }.hasAdaptiveCues)
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun `parses composables with default lambda parameters before the function body`() {
        val directory = Files.createTempDirectory("viewlint-compose-default-lambdas").toFile()
        val sourceFile = File(directory, "DashboardScreen.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
            import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
            import androidx.compose.ui.unit.dp

            @Composable
            fun DashboardScreen(
                onAction: () -> Unit = {},
                onReset: () -> Unit = {},
            ) {
                AdaptiveGrid()
            }

            @Composable
            fun AdaptiveGrid() {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(300.dp),
                ) {}
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parseSources(listOf(sourceFile))
            val composables = parsed.single().composables
            val screen = composables.single { it.name == "DashboardScreen" }

            assertEquals(listOf("DashboardScreen", "AdaptiveGrid"), composables.map { it.name })
            assertTrue("Default lambda arguments must not terminate the composable declaration", screen.text.contains("AdaptiveGrid()"))
            assertTrue("Adaptive child behavior should be propagated to the screen", screen.hasDelegatedAdaptiveCues)
        } finally {
            directory.deleteRecursively()
        }
    }

}
