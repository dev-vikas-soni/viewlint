package com.viewlint.runtime.visual

import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

data class RuntimeHierarchyNode(
    val index: Int,
    val className: String,
    val resourceId: String?,
    val text: String?,
    val contentDescription: String?,
    val bounds: String?,
    val clickable: Boolean?,
    val scrollable: Boolean?,
    val testTag: String? = null
)

data class RuntimeHierarchy(val nodes: List<RuntimeHierarchyNode>) {
    init { require(nodes.map { it.index }.distinct().size == nodes.size) }
}

class RuntimeHierarchyParser {
    fun parse(file: File): RuntimeHierarchy {
        require(file.isFile) { "Hierarchy XML does not exist: $file" }
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        val document = file.inputStream().use { factory.newDocumentBuilder().parse(it) }
        val nodes = mutableListOf<RuntimeHierarchyNode>()
        fun visit(element: Element) {
            // UIAutomator wraps its actual nodes in a <hierarchy> container.
            // Only <node> elements represent runtime views; recording the wrapper
            // would create a synthetic UNKNOWN node and corrupt node counts/indices.
            if (element.tagName == "node") {
                val index = nodes.size
                fun attr(name: String) = element.getAttribute(name).takeIf { it.isNotBlank() }
                nodes += RuntimeHierarchyNode(
                    index, attr("class") ?: "UNKNOWN", attr("resource-id"), attr("text"),
                    attr("content-desc"), attr("bounds"), attr("clickable")?.toBooleanStrictOrNull(),
                    attr("scrollable")?.toBooleanStrictOrNull(), attr("tag")
                )
            }
            val children = element.childNodes
            for (i in 0 until children.length) {
                if (children.item(i) is Element) visit(children.item(i) as Element)
            }
        }
        visit(document.documentElement)
        return RuntimeHierarchy(nodes)
    }
}
