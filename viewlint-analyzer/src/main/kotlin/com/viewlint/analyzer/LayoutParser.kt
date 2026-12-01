package com.viewlint.analyzer

import org.xml.sax.Attributes
import org.xml.sax.Locator
import org.xml.sax.SAXParseException
import org.xml.sax.helpers.DefaultHandler
import java.io.File
import java.io.StringReader
import javax.xml.XMLConstants
import org.xml.sax.InputSource
import javax.xml.parsers.SAXParserFactory

data class LayoutNode(
    val tagName: String,
    val width: String?,
    val height: String?,
    val weight: String?,
    val isScrollContainer: Boolean,
    val attributes: Map<String, String>,
    val children: List<LayoutNode>,
    val line: Int = 1
)

data class ParsedLayout(
    val file: File,
    val root: LayoutNode?,
    val error: String? = null
)

object LayoutParser {

    private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

    fun parse(file: File): ParsedLayout {
        if (!file.exists() || !file.isFile) {
            return ParsedLayout(file, null, "File does not exist or is not a file")
        }

        return try {
            val factory = SAXParserFactory.newInstance().apply {
                isNamespaceAware = true
                isXIncludeAware = false
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            }

            val sourceText = file.readText(Charsets.UTF_8)
            val handler = LayoutHandler(sourceText)
            val reader = factory.newSAXParser().xmlReader.apply {
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "")
                setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
                contentHandler = handler
                errorHandler = handler
            }
            reader.parse(InputSource(StringReader(sourceText)))

            val root = handler.root
                ?: return ParsedLayout(file, null, "Empty document element")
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
                line = line
            )
        }
    }

    private class LayoutHandler(private val sourceText: String) : DefaultHandler() {
        private val stack = ArrayDeque<MutableLayoutNode>()
        private val lineStartOffsets = buildList {
            add(0)
            sourceText.forEachIndexed { index, character ->
                if (character == '\n') add(index + 1)
            }
        }
        var root: LayoutNode? = null
            private set
        private var locator: Locator? = null

        override fun setDocumentLocator(locator: Locator) {
            this.locator = locator
        }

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

            stack.addLast(
                MutableLayoutNode(
                    tagName = tagName,
                    attributes = values,
                    line = elementStartLine(tagName)
                )
            )
        }

        private fun elementStartLine(tagName: String): Int {
            val currentLocator = locator ?: return 1
            val lineIndex = (currentLocator.lineNumber - 1).coerceIn(0, lineStartOffsets.lastIndex)
            val cursorOffset = (
                lineStartOffsets[lineIndex] + (currentLocator.columnNumber - 1).coerceAtLeast(0)
            ).coerceIn(0, sourceText.length)

            // SAX reports the cursor after the start tag has been consumed. Walk back to
            // the opening token so multi-line attributes still point at the element's first line.
            val token = "<$tagName"
            val startOffset = sourceText.lastIndexOf(token, cursorOffset.coerceAtMost(sourceText.length - 1))
            if (startOffset < 0) return currentLocator.lineNumber.coerceAtLeast(1)

            val boundary = startOffset + token.length
            if (boundary < sourceText.length &&
                !sourceText[boundary].isWhitespace() &&
                sourceText[boundary] != '>' &&
                sourceText[boundary] != '/'
            ) {
                return currentLocator.lineNumber.coerceAtLeast(1)
            }

            val insertionPoint = lineStartOffsets.binarySearch(startOffset)
            val startLineIndex = if (insertionPoint >= 0) insertionPoint else -insertionPoint - 2
            return (startLineIndex + 1).coerceAtLeast(1)
        }

        override fun endElement(uri: String, localName: String, qName: String) {
            val completed = stack.removeLast().freeze()
            if (stack.isEmpty()) {
                root = completed
            } else {
                stack.last().children.add(completed)
            }
        }
    }
}
