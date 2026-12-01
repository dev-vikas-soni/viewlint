package com.viewlint.analyzer.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Paths

class SemanticUiModelTest {

    private val file = Paths.get("src/main/res/layout/screen.xml")

    @Test
    fun `represents equivalent source-neutral facts without discarding frontend provenance`() {
        val xml = SemanticUiNode(
            id = "xml:root",
            name = "LinearLayout",
            source = SemanticSource(
                kind = SemanticSourceKind.XML_LAYOUT,
                span = SourceSpan(file, startLine = 4),
                provenance = mapOf("resourceDirectory" to "layout-sw600dp")
            ),
            widthConstraint = DimensionConstraint(
                type = ConstraintType.FLEXIBLE_FILL,
                rawExpression = "match_parent"
            ),
            rawFacts = linkedMapOf("android:orientation" to "vertical")
        )
        val compose = SemanticUiNode(
            id = "compose:root",
            name = "DashboardScreen",
            source = SemanticSource(
                kind = SemanticSourceKind.COMPOSE,
                span = SourceSpan(Paths.get("src/main/kotlin/Dashboard.kt"), startLine = 12)
            ),
            widthConstraint = DimensionConstraint(
                type = ConstraintType.FLEXIBLE_FILL,
                rawExpression = "Modifier.fillMaxWidth()"
            ),
            rawFacts = linkedMapOf("modifier.0" to "fillMaxWidth()")
        )

        assertEquals(xml.widthConstraint.type, compose.widthConstraint.type)
        assertEquals(SemanticSourceKind.XML_LAYOUT, xml.source.kind)
        assertEquals("layout-sw600dp", xml.source.provenance["resourceDirectory"])
        assertEquals("match_parent", xml.widthConstraint.rawExpression)
        assertEquals("fillMaxWidth()", compose.rawFacts["modifier.0"])
    }

    @Test
    fun `keeps unknown constraints distinct from flexible constraints`() {
        val unknown = DimensionConstraint()
        val flexible = DimensionConstraint(ConstraintType.FLEXIBLE_FILL)

        assertEquals(ConstraintType.UNKNOWN, unknown.type)
        assertEquals(ConstraintType.FLEXIBLE_FILL, flexible.type)
        assertFalse(unknown.type == flexible.type)
    }

    @Test
    fun `preserves parent child relationships as stable identifiers`() {
        val parent = SemanticUiNode(
            id = "root",
            name = "Column",
            source = SemanticSource(
                SemanticSourceKind.COMPOSE,
                SourceSpan(file, 1)
            ),
            childIds = listOf("content")
        )
        val child = SemanticUiNode(
            id = "content",
            name = "Text",
            source = SemanticSource(
                SemanticSourceKind.COMPOSE,
                SourceSpan(file, 2)
            ),
            parentId = "root"
        )
        val model = SemanticUiModel(nodes = listOf(parent, child))

        assertEquals("content", model.nodes.first().childIds.single())
        assertEquals("root", model.nodes.last().parentId)
        assertEquals(SemanticUiModel.CURRENT_SCHEMA_VERSION, model.schemaVersion)
    }

    @Test
    fun `retains adaptive evidence provenance and confidence`() {
        val evidence = AdaptiveEvidence(
            kind = AdaptiveEvidenceKind.WINDOW_SIZE_CLASS,
            description = "Branches on expanded window size",
            source = SourceSpan(file, 18, 5),
            confidence = SemanticConfidence.HIGH,
            isInferred = false
        )

        assertEquals(18, evidence.source?.startLine)
        assertEquals(SemanticConfidence.HIGH, evidence.confidence)
        assertFalse(evidence.isInferred)
    }

    @Test
    fun `rejects duplicate node identifiers`() {
        val node = SemanticUiNode(
            id = "same",
            name = "Box",
            source = SemanticSource(SemanticSourceKind.XML_LAYOUT, SourceSpan(file, 1))
        )

        assertThrows(IllegalArgumentException::class.java) {
            SemanticUiModel(nodes = listOf(node, node.copy(name = "FrameLayout")))
        }
    }

    @Test
    fun `validates source spans and dimension ranges`() {
        assertThrows(IllegalArgumentException::class.java) {
            SourceSpan(file, startLine = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            DimensionConstraint(type = ConstraintType.RANGE_DP, minDp = 400.0, maxDp = 200.0)
        }
        assertNull(DimensionConstraint().valueDp)
        assertTrue(DimensionConstraint(type = ConstraintType.REQUIRED_EXACT_DP).isRequired)
    }
}
