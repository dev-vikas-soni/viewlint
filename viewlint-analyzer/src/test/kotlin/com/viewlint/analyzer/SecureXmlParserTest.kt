package com.viewlint.analyzer

import java.io.StringReader
import javax.xml.parsers.ParserConfigurationException
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.xml.sax.InputSource
import org.xml.sax.SAXException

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

    private fun assertRejected(xml: String) {
        try {
            SecureXmlParser.newDocumentBuilder().parse(InputSource(StringReader(xml)))
            fail("Expected secure XML parser to reject a DOCTYPE declaration")
        } catch (_: SAXException) {
            // Expected: DOCTYPE declarations are prohibited.
        }
    }
}
