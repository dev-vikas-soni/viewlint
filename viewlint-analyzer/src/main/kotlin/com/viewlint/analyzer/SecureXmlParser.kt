package com.viewlint.analyzer

import com.viewlint.core.AnalysisScope

import java.io.File
import org.w3c.dom.Document
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.XMLReader

/**
 * Creates namespace-aware DOM and SAX parsers with mandatory XXE/DTD protections.
 *
 * Parser hardening is intentionally fail-closed: if the active XML provider cannot
 * apply any required setting, parser construction fails rather than silently
 * continuing with weaker security guarantees.
 */
internal object SecureXmlParser {

    private const val DISALLOW_DOCTYPE =
        "http://apache.org/xml/features/disallow-doctype-decl"
    private const val EXTERNAL_GENERAL_ENTITIES =
        "http://xml.org/sax/features/external-general-entities"
    private const val EXTERNAL_PARAMETER_ENTITIES =
        "http://xml.org/sax/features/external-parameter-entities"
    private const val LOAD_EXTERNAL_DTD =
        "http://apache.org/xml/features/nonvalidating/load-external-dtd"

    fun newDocumentBuilder(): DocumentBuilder {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isXIncludeAware = false
            isExpandEntityReferences = false
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature(DISALLOW_DOCTYPE, true)
            setFeature(EXTERNAL_GENERAL_ENTITIES, false)
            setFeature(EXTERNAL_PARAMETER_ENTITIES, false)
            setFeature(LOAD_EXTERNAL_DTD, false)
            setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
            setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
        }
        return factory.newDocumentBuilder()
    }

    fun newSaxXmlReader(): XMLReader {
        val factory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
            isXIncludeAware = false
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature(DISALLOW_DOCTYPE, true)
            setFeature(EXTERNAL_GENERAL_ENTITIES, false)
            setFeature(EXTERNAL_PARAMETER_ENTITIES, false)
            setFeature(LOAD_EXTERNAL_DTD, false)
        }

        return factory.newSAXParser().xmlReader.apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature(DISALLOW_DOCTYPE, true)
            setFeature(EXTERNAL_GENERAL_ENTITIES, false)
            setFeature(EXTERNAL_PARAMETER_ENTITIES, false)
            setFeature(LOAD_EXTERNAL_DTD, false)
            setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "")
            setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
        }
    }

    fun parse(file: File): Document =
        AnalysisScope.getOrCompute("xml-manifest-dom", file.toPath().toAbsolutePath().normalize().toString()) {
            newDocumentBuilder().parse(file)
        }
}
