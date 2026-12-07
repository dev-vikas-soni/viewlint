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
    fun `does not mistake default lambda arguments for the composable body`() {
        val directory = Files.createTempDirectory("viewlint-compose-default-lambdas").toFile()
        val sourceFile = File(directory, "BookmarksScreen.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
            import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
            import androidx.compose.ui.unit.dp

            @Composable
            fun BookmarksScreen(
                undoBookmarkRemoval: () -> Unit = {},
                clearUndoState: () -> Unit = {},
            ) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(300.dp),
                ) {
                    items(20) { Text("Bookmark") }
                }
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)

            assertTrue("Parser should not report an I/O or lexical failure: ${parsed.error}", parsed.error == null)
            assertEquals(listOf("BookmarksScreen"), parsed.composables.map { it.name })
            assertTrue(parsed.composables.single().text.contains("LazyVerticalStaggeredGrid"))
            assertTrue(parsed.composables.single().hasAdaptiveCues)
            assertTrue(parsed.composables.single().hasInternalScroll)
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun `classifies unreadable sources as failed rather than no known gaps`() {
        val directory = Files.createTempDirectory("viewlint-compose-missing-source").toFile()
        val missingFile = File(directory, "MissingScreen.kt")

        try {
            val parsed = ComposeSourceParser.parse(missingFile)

            assertEquals(ComposeParseStatus.FAILED, parsed.status)
            assertTrue(parsed.error?.contains("does not exist") == true)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `recognizes fully qualified and directly imported composable annotation aliases`() {
        val directory = Files.createTempDirectory("viewlint-compose-annotation-alias").toFile()
        val sourceFile = File(directory, "AliasedAnnotations.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable as UiComposable

            @UiComposable
            fun AliasedScreen() {
                Text("aliased")
            }

            @androidx.compose.runtime.Composable
            fun FullyQualifiedScreen() {
                Text("qualified")
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)

            assertEquals(listOf("AliasedScreen", "FullyQualifiedScreen"), parsed.composables.map { it.name })
            assertTrue(parsed.incompleteDeclarations.isEmpty())
            assertEquals(ComposeParseStatus.NO_KNOWN_GAPS, parsed.status)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `reports expression-bodied composables as incomplete without parsing their lambda as a function body`() {
        val directory = Files.createTempDirectory("viewlint-compose-expression-body").toFile()
        val sourceFile = File(directory, "ExpressionScreen.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier

            @Composable
            fun SupportedScreen() {
                Box(modifier = Modifier.fillMaxSize()) { Text("supported") }
            }

            @Composable
            fun ExpressionScreen() = Box(modifier = Modifier.fillMaxSize()) {
                Text("expression body")
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)

            assertEquals(listOf("SupportedScreen"), parsed.composables.map { it.name })
            assertEquals(1, parsed.incompleteDeclarations.size)
            assertEquals(ComposeParseStatus.PARTIAL, parsed.status)
            assertTrue(parsed.incompleteDeclarations.single().reason.contains("expression-bodied"))
            assertTrue(parsed.incompleteDeclarations.single().line > 0)
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun `recognizes Material 3 current window adaptive info as an adaptive cue`() {
        val directory = Files.createTempDirectory("viewlint-compose-window-adaptive-info").toFile()
        val sourceFile = File(directory, "AdaptiveInfoScreen.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo

            @Composable
            fun AdaptiveInfoScreen() {
                val adaptiveInfo = currentWindowAdaptiveInfo()
                Text(adaptiveInfo.toString())
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)

            assertEquals(listOf("AdaptiveInfoScreen"), parsed.composables.map { it.name })
            assertTrue(
                "currentWindowAdaptiveInfo() should be recognized without requiring a derived variable name",
                parsed.composables.single().hasAdaptiveCues
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `recognizes used adaptive Boolean parameters but not unrelated flags`() {
        val directory = Files.createTempDirectory("viewlint-compose-adaptive-boolean").toFile()
        val sourceFile = File(directory, "DelegatedPaneState.kt")
        sourceFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun TwoPaneDashboard(showTwoPanes: Boolean) {
                if (showTwoPanes) {
                    Row { Text("List"); Text("Detail") }
                } else {
                    Column { Text("List") }
                }
            }

            @Composable
            fun LoadingDashboard(showLoading: Boolean) {
                if (showLoading) CircularProgressIndicator()
            }

            @Composable
            fun UnusedPaneFlagDashboard(showTwoPanes: Boolean) {
                Text("Content")
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parse(sourceFile)
            val composables = parsed.composables.associateBy { it.name }

            assertTrue(
                "A used showTwoPanes Boolean should represent delegated adaptive state",
                composables.getValue("TwoPaneDashboard").hasAdaptiveCues
            )
            assertTrue(
                "An unrelated loading flag must not suppress adaptive analysis",
                !composables.getValue("LoadingDashboard").hasAdaptiveCues
            )
            assertTrue(
                "An adaptive-looking parameter that is not used must not suppress analysis",
                !composables.getValue("UnusedPaneFlagDashboard").hasAdaptiveCues
            )
        } finally {
            directory.deleteRecursively()
        }
    }

}
