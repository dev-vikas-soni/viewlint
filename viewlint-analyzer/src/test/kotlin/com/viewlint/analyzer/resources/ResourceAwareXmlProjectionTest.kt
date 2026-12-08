package com.viewlint.analyzer.resources

import com.viewlint.analyzer.LayoutParser
import com.viewlint.analyzer.XmlSemanticModelAdapter
import com.viewlint.analyzer.model.ConstraintType
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResourceAwareXmlProjectionTest {
    @Test fun `projects resolved resource dimensions and preserves source expression`() {
        val root = Files.createTempDirectory("viewlint-resource-aware-xml").toFile()
        try {
            val values = File(root, "res/values/dimens.xml").apply {
                parentFile.mkdirs()
                writeText("""<resources><dimen name="panel_width">420dp</dimen></resources>""")
            }
            val layout = File(root, "res/layout/panel.xml").apply {
                parentFile.mkdirs()
                writeText(
                    """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android">
    <FrameLayout android:layout_width="@dimen/panel_width" android:layout_height="wrap_content" />
</LinearLayout>"""
                )
            }
            val index = DimensionResourceIndex.fromFiles(listOf(values))
            val node = XmlSemanticModelAdapter.project(LayoutParser.parse(layout), index)!!.nodes[1]
            assertEquals(ConstraintType.EXACT_DP, node.widthConstraint.type)
            assertEquals(420.0, node.widthConstraint.valueDp!!, 0.0)
            assertEquals("@dimen/panel_width", node.widthConstraint.rawExpression)
            assertEquals("RESOLVED", node.rawFacts["viewlint:layout_width_resource_status"])
            assertEquals(2, node.source.span.startLine)
            assertEquals(5, node.source.span.startColumn)
            assertEquals(layout.readText().indexOf("<FrameLayout"), node.source.span.startOffset)
            assertEquals(ConstraintType.FLEXIBLE_WRAP, node.heightConstraint.type)
        } finally { root.deleteRecursively() }
    }

    @Test fun `unresolved resource dimensions remain unknown with diagnostic status`() {
        val root = Files.createTempDirectory("viewlint-resource-unresolved").toFile()
        try {
            val layout = File(root, "res/layout/panel.xml").apply {
                parentFile.mkdirs()
                writeText("""<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"><View android:layout_width="@dimen/missing" /></LinearLayout>""")
            }
            val index = DimensionResourceIndex.fromFiles(emptyList())
            val node = XmlSemanticModelAdapter.project(LayoutParser.parse(layout), index)!!.nodes[1]
            assertEquals(ConstraintType.UNKNOWN, node.widthConstraint.type)
            assertNull(node.widthConstraint.valueDp)
            assertEquals("NOT_FOUND", node.rawFacts["viewlint:layout_width_resource_status"])
        } finally { root.deleteRecursively() }
    }
}
