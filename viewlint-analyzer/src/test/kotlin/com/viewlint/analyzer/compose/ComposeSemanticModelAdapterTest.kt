package com.viewlint.analyzer.compose

import com.viewlint.analyzer.model.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ComposeSemanticModelAdapterTest {

    @Test fun `projects Compose declarations modifiers roles and source lines`() {
        val dir = Files.createTempDirectory("viewlint-compose-ir").toFile()
        val file = File(dir, "Dashboard.kt").apply { writeText(
            """
            package sample
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun MainDashboardScreen() {
                Column(modifier = Modifier.fillMaxWidth().height(240.dp)) {
                    Text("Dashboard")
                }
            }
            """.trimIndent()
        ) }
        try {
            val parsed = ComposeSourceParser.parse(file)
            val node = ComposeSemanticModelAdapter.project(parsed)!!.nodes.single()
            assertEquals(SemanticSourceKind.COMPOSE, node.source.kind)
            assertEquals(6, node.source.span.startLine)
            assertEquals("MainDashboardScreen", node.source.provenance["declaration"])
            assertEquals(ConstraintType.FLEXIBLE_FILL, node.widthConstraint.type)
            assertEquals(ConstraintType.EXACT_DP, node.heightConstraint.type)
            assertEquals(240.0, node.heightConstraint.valueDp!!, 0.0)
            assertEquals(com.viewlint.analyzer.model.ComponentRole.CONTENT_CONTAINER, node.role)
            assertTrue(node.rawFacts["modifierChain.0.raw"].orEmpty().contains("fillMaxWidth"))
        } finally { dir.deleteRecursively() }
    }

    @Test fun `projects adaptive evidence and flexible grid cues`() {
        val dir = Files.createTempDirectory("viewlint-compose-ir-adaptive").toFile()
        val file = File(dir, "Adaptive.kt").apply { writeText(
            """
            package sample
            import androidx.compose.runtime.Composable
            import androidx.compose.foundation.lazy.grid.GridCells
            import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
            import androidx.compose.ui.Modifier

            @Composable
            fun AdaptiveCatalogScreen() {
                BoxWithConstraints {
                    LazyVerticalGrid(columns = GridCells.Adaptive(180.dp), modifier = Modifier.fillMaxWidth()) {
                        items(10) { Text("item") }
                    }
                }
            }
            """.trimIndent()
        ) }
        try {
            val node = ComposeSemanticModelAdapter.project(ComposeSourceParser.parse(file))!!.nodes.single()
            assertTrue(node.adaptiveEvidence.any { it.kind == AdaptiveEvidenceKind.BOX_WITH_CONSTRAINTS })
            assertTrue(node.adaptiveEvidence.any { it.kind == AdaptiveEvidenceKind.ADAPTIVE_GRID })
            assertTrue(node.adaptiveEvidence.any { it.kind == AdaptiveEvidenceKind.FLEXIBLE_CONSTRAINT })
        } finally { dir.deleteRecursively() }
    }

    @Test fun `maps required fixed dimensions and bounded constraints`() {
        val dir = Files.createTempDirectory("viewlint-compose-ir-constraints").toFile()
        val file = File(dir, "Constraints.kt").apply { writeText(
            """
            package sample
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun RequiredPanel() {
                Box(modifier = Modifier.requiredWidth(360.dp))
            }
            """.trimIndent()
        ) }
        try {
            val node = ComposeSemanticModelAdapter.project(ComposeSourceParser.parse(file))!!.nodes.single()
            assertEquals(ConstraintType.REQUIRED_EXACT_DP, node.widthConstraint.type)
            assertEquals(360.0, node.widthConstraint.valueDp!!, 0.0)
            assertEquals(ConstraintType.UNKNOWN, node.heightConstraint.type)
        } finally { dir.deleteRecursively() }
    }

    @Test fun `projects parent and child composable relationships when unambiguous`() {
        val dir = Files.createTempDirectory("viewlint-compose-ir-tree").toFile()
        val file = File(dir, "Screens.kt").apply { writeText(
            """
            package sample
            import androidx.compose.runtime.Composable

            @Composable
            fun HomeScreen() {
                ProfileContent()
            }

            @Composable
            fun ProfileContent() {
                Column { Text("profile") }
            }
            """.trimIndent()
        ) }
        try {
            val nodes = ComposeSemanticModelAdapter.project(ComposeSourceParser.parseSources(listOf(file)).single())!!.nodes
            assertEquals(2, nodes.size)
            val parent = nodes.single { it.name == "HomeScreen" }
            val child = nodes.single { it.name == "ProfileContent" }
            assertEquals(parent.id, child.parentId)
            assertEquals(listOf(child.id), parent.childIds)
        } finally { dir.deleteRecursively() }
    }

    @Test fun `retains partial parser status and incomplete declaration count`() {
        val dir = Files.createTempDirectory("viewlint-compose-ir-partial").toFile()
        val file = File(dir, "Partial.kt").apply { writeText(
            """
            package sample
            import androidx.compose.runtime.Composable

            @Composable
            fun SupportedScreen() {
                Text("ok")
            }

            @Composable
            fun ExpressionScreen() = Text("not extracted")
            """.trimIndent()
        ) }
        try {
            val parsed = ComposeSourceParser.parse(file)
            val model = ComposeSemanticModelAdapter.project(parsed)!!
            assertEquals(ComposeParseStatus.PARTIAL, parsed.status)
            assertTrue(model.nodes.all { it.rawFacts["parseStatus"] == "PARTIAL" })
            assertTrue(model.nodes.all { it.rawFacts["incompleteDeclarationCount"] == "1" })
        } finally { dir.deleteRecursively() }
    }

    @Test fun \`retains text-content signal required by semantic dimension rules\`() {
        val dir = Files.createTempDirectory("viewlint-compose-ir-text").toFile()
        val file = File(dir, "TextContent.kt").apply { writeText(
            """
            package sample
            import androidx.compose.runtime.Composable

            @Composable
            fun DynamicTextPanel() {
                Text("dynamic content")
            }
            """.trimIndent()
        ) }
        try {
            val node = ComposeSemanticModelAdapter.project(ComposeSourceParser.parse(file))!!.nodes.single()
            assertEquals("true", node.rawFacts["hasTextContent"])
        } finally { dir.deleteRecursively() }
    }

    @Test fun `returns null for failed parser input`() {
        val missing = File("missing-compose-source.kt")
        assertNull(ComposeSemanticModelAdapter.project(ComposeSourceParser.parse(missing)))
    }
}
