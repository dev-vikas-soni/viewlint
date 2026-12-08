package com.viewlint.analyzer

import com.viewlint.core.AnalysisScope
import org.xml.sax.Attributes
import org.xml.sax.Locator
import org.xml.sax.SAXParseException
import org.xml.sax.helpers.DefaultHandler
import java.io.File
import java.io.StringReader
import org.xml.sax.InputSource

data class LayoutNode(
    val tagName: String,
    val width: String?,
    val height: String?,
    val weight: String?,
    val isScrollContainer: Boolean,
    val attributes: Map<String, String>,
    val children: List<LayoutNode>,
    val line: Int = 1,
    val column: Int = 1,
    val offset: Int = -1
)

data class ParsedLayout(
    val file: File,
    val root: LayoutNode?,
    val error: String? = null
)

object LayoutParser {
    private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

    fun parse(file: File): ParsedLayout =
        AnalysisScope.getOrCompute("xml-layout", file.toPath().toAbsolutePath().normalize().toString()) {
            parseUncached(file)
        }

    private fun parseUncached(file: File): ParsedLayout {
        if (!file.exists() || !file.isFile) return ParsedLayout(file, null, "File does not exist or is not a file")
        return try {
            val sourceText = file.readText(Charsets.UTF_8)
            val handler = LayoutHandler(sourceText)
            val reader = SecureXmlParser.newSaxXmlReader().apply {
                contentHandler = handler
                errorHandler = handler
            }
            reader.parse(InputSource(StringReader(sourceText)))
            val root = handler.root ?: return ParsedLayout(file, null, "Empty document element")
            ParsedLayout(file, root)
        } catch (e: SAXParseException) {
            ParsedLayout(file, null, "XML parse error at line ${e.lineNumber}, column ${e.columnNumber}: ${e.message}")
        } catch (e: Exception) {
            ParsedLayout(file, null, e.message ?: "XML parsing exception")
        }
    }

    private class MutableLayoutNode(
        val tagName: String,
        val attributes: Map<String, String>,
        val line: Int,
        val column: Int,
        val offset: Int,
        val children: MutableList<LayoutNode> = mutableListOf()
    ) {
        fun freeze(): LayoutNode {
            val width = attributes["android:layout_width"]
            val height = attributes["android:layout_height"]
            val weight = attributes["android:layout_weight"]
            val scrollContainer = tagName.contains("ScrollView", ignoreCase = true) ||
                tagName.contains("HorizontalScrollView", ignoreCase = true) ||
                tagName.contains("NestedScrollView", ignoreCase = true) ||
                tagName.contains("RecyclerView", ignoreCase = true) ||
                tagName.contains("ViewPager", ignoreCase = true)
            return LayoutNode(
                tagName = tagName,
                width = width,
                height = height,
                weight = weight,
                isScrollContainer = scrollContainer,
                attributes = attributes,
                children = children.toList(),
                line = line,
                column = column,
                offset = offset
            )
        }
    }

    private class LayoutHandler(private val sourceText: String) : DefaultHandler() {
        private val stack = ArrayDeque<MutableLayoutNode>()
        private val lineStartOffsets = buildList {
            add(0)
            sourceText.forEachIndexed { index, character -> if (character == '\n') add(index + 1) }
        }
        var root: LayoutNode? = null
            private set
        private var locator: Locator? = null

        override fun setDocumentLocator(locator: Locator) { this.locator = locator }

        override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
            val tagName = qName.ifEmpty { localName }
            val values = linkedMapOf<String, String>()
            for (index in 0 until attributes.length) {
                val attributeQName = attributes.getQName(index)
                val attributeLocalName = attributes.getLocalName(index)
                val attributeUri = attributes.getURI(index)
                val value = attributes.getValue(index)
                if (attributeQName.isNotEmpty()) values[attributeQName] = value
                if (attributeUri == ANDROID_NAMESPACE && attributeLocalName.isNotEmpty()) {
                    values["android:$attributeLocalName"] = value
                }
            }
            val position = elementStartPosition(tagName)
            stack.addLast(MutableLayoutNode(tagName, values, position.first, position.second, position.third))
        }

        private fun elementStartPosition(tagName: String): Triple<Int, Int, Int> {
            val currentLocator = locator ?: return Triple(1, 1, 0)
            val lineIndex = (currentLocator.lineNumber - 1).coerceIn(0, lineStartOffsets.lastIndex)
            val cursorOffset = (
                lineStartOffsets[lineIndex] + (currentLocator.columnNumber - 1).coerceAtLeast(0)
            ).coerceIn(0, sourceText.length)
            val token = "<$tagName"
            val startOffset = sourceText.lastIndexOf(token, cursorOffset.coerceAtMost(sourceText.length - 1))
            if (startOffset < 0) return Triple(currentLocator.lineNumber.coerceAtLeast(1), currentLocator.columnNumber.coerceAtLeast(1), cursorOffset)
            val boundary = startOffset + token.length
            if (boundary < sourceText.length &&
                !sourceText[boundary].isWhitespace() &&
                sourceText[boundary] != '>' &&
                sourceText[boundary] != '/'
            ) return Triple(currentLocator.lineNumber.coerceAtLeast(1), currentLocator.columnNumber.coerceAtLeast(1), cursorOffset)

            val insertionPoint = lineStartOffsets.binarySearch(startOffset)
            val startLineIndex = if (insertionPoint >= 0) insertionPoint else -insertionPoint - 2
            val lineStart = lineStartOffsets[startLineIndex]
            return Triple((startLineIndex + 1).coerceAtLeast(1), (startOffset - lineStart + 1).coerceAtLeast(1), startOffset)
        }

        override fun endElement(uri: String, localName: String, qName: String) {
            val completed = stack.removeLast().freeze()
            if (stack.isEmpty()) root = completed else stack.last().children.add(completed)
        }
    }
}
