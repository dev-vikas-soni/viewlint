package com.viewlint.analyzer

import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler

class SecureXmlParserTest {

    @Test
    fun `parses ordinary namespace aware Android manifest XML`() {
        val xml = """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
            </manifest>
        """.trimIndent()

        val document = SecureXmlParser.newDocumentBuilder()
            .parse(InputSource(StringReader(xml)))

        assertEquals("manifest", document.documentElement.localName)
        assertEquals(
            "35",
            document.getElementsByTagName("uses-sdk").item(0)
                .attributes.getNamedItemNS(
                    "http://schemas.android.com/apk/res/android",
                    "targetSdkVersion"
                ).nodeValue
        )
    }

    @Test
    fun `rejects documents containing a doctype declaration`() {
        val xml = """
            <!DOCTYPE manifest [<!ENTITY injected "unexpected">]>
            <manifest>&injected;</manifest>
        """.trimIndent()

        assertRejected(xml)
    }

    @Test
    fun `rejects external entity declarations before they can be resolved`() {
        val xml = """
            <!DOCTYPE manifest [
                <!ENTITY external SYSTEM "file:///should-never-be-read">
            ]>
            <manifest>&external;</manifest>
        """.trimIndent()

        assertRejected(xml)
    }


    @Test
    fun `SAX reader is namespace aware for Android attributes`() {
        val xml = """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="35" />
            </manifest>
        """.trimIndent()
        var targetSdk: String? = null
        val reader = SecureXmlParser.newSaxXmlReader().apply {
            contentHandler = object : DefaultHandler() {
                override fun startElement(
                    uri: String,
                    localName: String,
                    qName: String,
                    attributes: org.xml.sax.Attributes
                ) {
                    if (localName == "uses-sdk") {
                        targetSdk = attributes.getValue(
                            "http://schemas.android.com/apk/res/android",
                            "targetSdkVersion"
                        )
                    }
                }
            }
        }

        reader.parse(InputSource(StringReader(xml)))

        assertEquals("35", targetSdk)
    }

    @Test
    fun `SAX reader rejects doctype declarations`() {
        val xml = """
            <!DOCTYPE manifest [<!ENTITY injected "unexpected">]>
            <manifest>&injected;</manifest>
        """.trimIndent()

        try {
            SecureXmlParser.newSaxXmlReader().parse(InputSource(StringReader(xml)))
            fail("Expected secure SAX reader to reject a DOCTYPE declaration")
        } catch (_: SAXException) {
            // Expected: DOCTYPE declarations are prohibited.
        }
    }

    private fun assertRejected(xml: String) {
        try {
            SecureXmlParser.newDocumentBuilder().parse(InputSource(StringReader(xml)))
            fail("Expected secure XML parser to reject a DOCTYPE declaration")
        } catch (_: SAXException) {
            // Expected: DOCTYPE declarations are prohibited.
        }
    }
}
