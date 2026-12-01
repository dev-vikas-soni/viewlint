package com.viewlint.analyzer

import com.viewlint.analyzer.model.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class XmlSemanticModelAdapterTest {
    @Test fun `projects hierarchy spans provenance namespace facts and dimensions`() {
        val dir = Files.createTempDirectory("viewlint-xml-ir").toFile()
        val file = File(dir, "res/layout-sw600dp/dashboard.xml").apply {
            parentFile.mkdirs()
            writeText("""<LinearLayout xmlns:a="http://schemas.android.com/apk/res/android"
 a:layout_width="match_parent" a:layout_height="match_parent">
 <TextView a:layout_width="320.5dp" a:layout_height="wrap_content" />
</LinearLayout>""")
        }
        try {
            val model = XmlSemanticModelAdapter.project(LayoutParser.parse(file))!!
            val root = model.nodes[0]; val child = model.nodes[1]
            assertEquals(2, model.nodes.size)
            assertEquals(SemanticSourceKind.XML_LAYOUT, root.source.kind)
            assertEquals("layout-sw600dp", root.source.provenance["resourceDirectory"])
            assertEquals(1, root.source.span.startLine)
            assertEquals(3, child.source.span.startLine)
            assertEquals(listOf(child.id), root.childIds)
            assertEquals(root.id, child.parentId)
            assertEquals(ConstraintType.EXACT_DP, child.widthConstraint.type)
            assertEquals(320.5, child.widthConstraint.valueDp!!, 0.0)
            assertEquals(ConstraintType.FLEXIBLE_WRAP, child.heightConstraint.type)
            assertEquals("320.5dp", child.rawFacts["android:layout_width"])
            assertEquals(ComponentRole.SCREEN_LAYOUT, root.role)
            assertEquals(ComponentRole.LEAF_CONTROL, child.role)
        } finally { dir.deleteRecursively() }
    }

    @Test fun `keeps zero dp and unresolved resources unknown`() {
        val dir = Files.createTempDirectory("viewlint-xml-ir-unknown").toFile()
        val file = File(dir, "layout.xml").apply { writeText("""<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"><View android:layout_width="0dp" android:layout_height="@dimen/panel" /></LinearLayout>""") }
        try {
            val child = XmlSemanticModelAdapter.project(LayoutParser.parse(file))!!.nodes[1]
            assertEquals(ConstraintType.UNKNOWN, child.widthConstraint.type)
            assertEquals("0dp", child.widthConstraint.rawExpression)
            assertEquals(ConstraintType.UNKNOWN, child.heightConstraint.type)
            assertEquals("@dimen/panel", child.heightConstraint.rawExpression)
        } finally { dir.deleteRecursively() }
    }

    @Test fun `distinguishes self nested and containing scroll contexts`() {
        val dir = Files.createTempDirectory("viewlint-xml-ir-scroll").toFile()
        val file = File(dir, "layout.xml").apply { writeText("""<LinearLayout><ScrollView><LinearLayout><TextView /></LinearLayout></ScrollView><FrameLayout><RecyclerView /></FrameLayout></LinearLayout>""") }
        try {
            val n = XmlSemanticModelAdapter.project(LayoutParser.parse(file))!!.nodes
            assertEquals(ScrollContext.CONTAINS_SCROLLABLE_DESCENDANT, n[0].scrollContext)
            assertEquals(ScrollContext.SELF_SCROLLABLE, n[1].scrollContext)
            assertEquals(ScrollContext.INSIDE_SCROLLABLE, n[2].scrollContext)
            assertEquals(ScrollContext.INSIDE_SCROLLABLE, n[3].scrollContext)
            assertEquals(ScrollContext.CONTAINS_SCROLLABLE_DESCENDANT, n[4].scrollContext)
            assertEquals(ScrollContext.SELF_SCROLLABLE, n[5].scrollContext)
        } finally { dir.deleteRecursively() }
    }

    @Test fun `returns null for failed parse`() {
        assertNull(XmlSemanticModelAdapter.project(ParsedLayout(File("missing.xml"), null, "parse failed")))
    }

    @Test fun `unknown custom root remains explicitly unknown only when not a screen root`() {
        val dir = Files.createTempDirectory("viewlint-xml-ir-custom").toFile()
        val file = File(dir, "layout.xml").apply { writeText("<LinearLayout><com.example.SpecialWidget /></LinearLayout>") }
        try {
            val node = XmlSemanticModelAdapter.project(LayoutParser.parse(file))!!.nodes[1]
            assertEquals(ComponentRole.UNKNOWN, node.role)
        } finally { dir.deleteRecursively() }
    }
}
