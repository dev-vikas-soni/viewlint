package com.viewlint.analyzer

import com.viewlint.analyzer.compose.ComposeSemanticModelAdapter
import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.analyzer.model.ComponentRole
import com.viewlint.analyzer.model.ConstraintType
import com.viewlint.analyzer.model.SemanticSourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Cross-frontend contract tests. These intentionally compare only facts both frontends can
 * establish; source-specific provenance and parser implementations remain independent.
 */
class SemanticUiModelParityTest {

    @Test
    fun `equivalent XML and Compose screens project the same shared semantics`() {
        val dir = Files.createTempDirectory("viewlint-semantic-parity").toFile()
        val xmlFile = File(dir, "res/layout/dashboard.xml").apply {
            parentFile.mkdirs()
            writeText(
                """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="360dp"
                    android:layout_height="240dp" />"""
            )
        }
        val composeFile = File(dir, "DashboardScreen.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable
                import androidx.compose.foundation.layout.Box
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp

                @Composable
                fun DashboardScreen() {
                    Box(modifier = Modifier.width(360.dp).height(240.dp))
                }
                """.trimIndent()
            )
        }

        try {
            val xml = XmlSemanticModelAdapter.project(LayoutParser.parse(xmlFile))!!
                .nodes.single()
            val compose = ComposeSemanticModelAdapter.project(ComposeSourceParser.parse(composeFile))!!
                .nodes.single()

            assertEquals(ComponentRole.SCREEN_LAYOUT, xml.role)
            assertEquals(xml.role, compose.role)
            assertEquals(ConstraintType.EXACT_DP, xml.widthConstraint.type)
            assertEquals(xml.widthConstraint.type, compose.widthConstraint.type)
            assertEquals(360.0, xml.widthConstraint.valueDp!!, 0.0)
            assertEquals(xml.widthConstraint.valueDp, compose.widthConstraint.valueDp)
            assertEquals(ConstraintType.EXACT_DP, xml.heightConstraint.type)
            assertEquals(xml.heightConstraint.type, compose.heightConstraint.type)
            assertEquals(240.0, xml.heightConstraint.valueDp!!, 0.0)
            assertEquals(xml.heightConstraint.valueDp, compose.heightConstraint.valueDp)

            // Parity must not erase the fact that the frontends and their source provenance differ.
            assertEquals(SemanticSourceKind.XML_LAYOUT, xml.source.kind)
            assertEquals(SemanticSourceKind.COMPOSE, compose.source.kind)
            assertNotEquals(xml.source.span.file, compose.source.span.file)
            assertTrue(xml.source.span.startLine >= 1)
            assertTrue(compose.source.span.startLine >= 1)
            assertEquals("layout", xml.source.provenance["resourceDirectory"])
            assertEquals("DashboardScreen", compose.source.provenance["declaration"])
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `both frontends preserve unresolved dimensions as unknown rather than guessing`() {
        val dir = Files.createTempDirectory("viewlint-semantic-parity-unknown").toFile()
        val xmlFile = File(dir, "res/layout/panel.xml").apply {
            parentFile.mkdirs()
            writeText(
                """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="@dimen/panel_width"
                    android:layout_height="0dp" />"""
            )
        }
        val composeFile = File(dir, "Panel.kt").apply {
            writeText(
                """
                package sample
                import androidx.compose.runtime.Composable
                import androidx.compose.foundation.layout.Box
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp

                @Composable
                fun Panel() {
                    Box(modifier = Modifier.width(120.dp).width(240.dp))
                }
                """.trimIndent()
            )
        }

        try {
            val xml = XmlSemanticModelAdapter.project(LayoutParser.parse(xmlFile))!!
                .nodes.single()
            val compose = ComposeSemanticModelAdapter.project(ComposeSourceParser.parse(composeFile))!!
                .nodes.single()

            assertEquals(ConstraintType.UNKNOWN, xml.widthConstraint.type)
            assertEquals(xml.widthConstraint.type, compose.widthConstraint.type)
            assertEquals(ConstraintType.UNKNOWN, xml.heightConstraint.type)
            assertEquals("@dimen/panel_width", xml.widthConstraint.rawExpression)
            assertEquals("0dp", xml.heightConstraint.rawExpression)
            assertTrue(compose.widthConstraint.rawExpression.orEmpty().isNotBlank())
        } finally {
            dir.deleteRecursively()
        }
    }
}
