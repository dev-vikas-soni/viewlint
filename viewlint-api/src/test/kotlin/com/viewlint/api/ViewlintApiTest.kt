package com.viewlint.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Paths

class ViewlintApiTest {

    @Test
    fun `ViewlintApiVersion checks version compatibility correctly`() {
        assertTrue(ViewlintApiVersion.isCompatible("1.3.0"))
        assertTrue(ViewlintApiVersion.isCompatible("1.2.0"))
        assertTrue(ViewlintApiVersion.isCompatible("1.0.0"))
        assertTrue(ViewlintApiVersion.isCompatible("1.1"))
        assertFalse(ViewlintApiVersion.isCompatible("1.4.0"))
        assertFalse(ViewlintApiVersion.isCompatible("2.0.0"))
        assertFalse(ViewlintApiVersion.isCompatible(""))
    }

    @Test
    fun `ViewlintRuleMetadata validates input fields`() {
        val metadata = ViewlintRuleMetadata(
            id = "ACME001",
            name = "No Fixed Width",
            description = "Detects hardcoded width",
            category = "Design System",
            defaultSeverity = Severity.WARNING
        )

        assertEquals("ACME001", metadata.id)
        assertEquals("No Fixed Width", metadata.name)
        assertEquals("Detects hardcoded width", metadata.description)
        assertEquals("Design System", metadata.category)
        assertEquals(Severity.WARNING, metadata.defaultSeverity)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `ViewlintRuleMetadata rejects blank rule ID`() {
        ViewlintRuleMetadata(
            id = "  ",
            name = "Rule",
            description = "Desc"
        )
    }

    @Test
    fun `ViewlintRule default metadata implementation works`() {
        val rule = object : ViewlintRule {
            override val id: String = "ACME002"
            override fun analyze(context: ViewlintRuleContext): List<ViewlintFinding> = emptyList()
        }

        assertNotNull(rule.metadata)
        assertEquals("ACME002", rule.metadata.id)
        assertEquals("ACME002", rule.metadata.name)
        assertEquals("Rule ACME002", rule.description)
    }

    @Test
    fun `ViewlintFinding calculates priority based on severity and confidence`() {
        val criticalFinding = ViewlintFinding(
            ruleId = "ACME001",
            title = "Title",
            message = "Message",
            severity = Severity.ERROR,
            confidence = Confidence.HIGH,
            file = "src/File.kt",
            evidence = "evidence",
            remediation = "remediation"
        )
        assertEquals(Priority.CRITICAL, criticalFinding.priority)

        val warningFinding = ViewlintFinding(
            ruleId = "ACME001",
            title = "Title",
            message = "Message",
            severity = Severity.WARNING,
            confidence = Confidence.HIGH,
            file = "src/File.kt",
            evidence = "evidence",
            remediation = "remediation"
        )
        assertEquals(Priority.HIGH, warningFinding.priority)
    }

    @Test
    fun `ViewlintRuleContext exposes immutable context elements`() {
        val root = Paths.get("/tmp")
        val context = ViewlintRuleContext(
            projectRoot = root,
            options = mapOf("maxAllowedWidth" to "300dp")
        )

        assertEquals(root, context.projectRoot)
        assertEquals("300dp", context.options["maxAllowedWidth"])
    }

    @Test
    fun `source coordinates are additive and preserve the original finding constructor`() {
        val constructor = ViewlintFinding::class.java.getConstructor(
            String::class.java,
            String::class.java,
            String::class.java,
            Severity::class.java,
            Confidence::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            Priority::class.java,
            Int::class.javaPrimitiveType!!
        )
        assertNotNull(constructor)

        val original = ViewlintFinding(
            ruleId = "ACME003",
            title = "Title",
            message = "Message",
            severity = Severity.WARNING,
            confidence = Confidence.HIGH,
            file = "src/File.kt",
            evidence = "evidence",
            remediation = "remediation"
        )
        val located = original.withSourceLocation(column = 8, endLine = 14, endColumn = 32)

        assertEquals(1, original.column)
        assertEquals(8, located.column)
        assertEquals(14, located.endLine)
        assertEquals(32, located.endColumn)
        assertEquals("src/File.kt", located.file)
    }

}
