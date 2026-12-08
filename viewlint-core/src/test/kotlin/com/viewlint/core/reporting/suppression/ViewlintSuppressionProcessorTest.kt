package com.viewlint.core.reporting.suppression

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.LocalDate

class ViewlintSuppressionProcessorTest {

    private fun finding(file: String, line: Int, ruleId: String = "FF001") = ViewlintFinding(
        ruleId = ruleId,
        title = "Test finding",
        message = "A test finding",
        severity = Severity.WARNING,
        confidence = Confidence.HIGH,
        file = file,
        evidence = "test evidence",
        remediation = "Fix the test issue",
        line = line
    )

    @Test
    fun `Kotlin file level suppression is applied and retained for audit`() {
        val root = Files.createTempDirectory("viewlint-suppression")
        try {
            Files.writeString(root.resolve("Screen.kt"), """
                @file:Suppress("FF001")
                package sample

                fun Screen() {
                    // finding
                }
            """.trimIndent())
            val result = ViewlintSuppressionProcessor.apply(
                listOf(finding("Screen.kt", 5)),
                root,
                setOf("FF001"),
                today = LocalDate.of(2026, 12, 8)
            )
            assertEquals(0, result.activeFindings.size)
            assertEquals(1, result.suppressedFindings.size)
            assertEquals(ViewlintSuppressionProcessor.Status.MISSING_REASON, result.audit.first().status)
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun `Kotlin declaration suppression honours reason and expiry metadata`() {
        val root = Files.createTempDirectory("viewlint-suppression")
        try {
            Files.writeString(root.resolve("Screen.kt"), """
                // viewlint: reason="Legacy layout pending redesign" expires=2027-01-31
                @Suppress("FF001")
                fun Screen() {
                    val content = "safe"
                    println(content)
                }
            """.trimIndent())
            val result = ViewlintSuppressionProcessor.apply(
                listOf(finding("Screen.kt", 4)),
                root,
                setOf("FF001"),
                today = LocalDate.of(2026, 12, 8)
            )
            assertTrue(result.activeFindings.isEmpty())
            assertEquals(1, result.suppressedFindings.size)
            assertEquals(ViewlintSuppressionProcessor.Status.APPLIED, result.audit.first().status)
            assertEquals("2027-01-31", result.audit.first().expiresOn)
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun `XML tools ignore applies to descendants and expired suppression is not honoured`() {
        val root = Files.createTempDirectory("viewlint-suppression")
        try {
            Files.writeString(root.resolve("screen.xml"), """
                <LinearLayout xmlns:tools="http://schemas.android.com/tools"
                    xmlns:viewlint="https://viewlint.dev/schema"
                    tools:ignore="FF001"
                    viewlint:reason="Legacy container"
                    viewlint:expires="2026-01-01">
                    <TextView />
                </LinearLayout>
            """.trimIndent())
            val result = ViewlintSuppressionProcessor.apply(
                listOf(finding("screen.xml", 5)),
                root,
                setOf("FF001"),
                today = LocalDate.of(2026, 12, 8)
            )
            assertEquals(1, result.activeFindings.size)
            assertTrue(result.suppressedFindings.isEmpty())
            assertEquals(ViewlintSuppressionProcessor.Status.EXPIRED, result.audit.first().status)
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun `unknown suppression rule ids are surfaced and do not suppress findings`() {
        val root = Files.createTempDirectory("viewlint-suppression")
        try {
            Files.writeString(root.resolve("Screen.kt"), """
                @file:Suppress("FF999")
                package sample
                fun Screen() {}
            """.trimIndent())
            val result = ViewlintSuppressionProcessor.apply(
                listOf(finding("Screen.kt", 3)),
                root,
                setOf("FF001"),
                today = LocalDate.of(2026, 12, 8)
            )
            assertEquals(1, result.activeFindings.size)
            assertTrue(result.suppressedFindings.isEmpty())
            assertTrue(result.audit.any { it.ruleId == "FF999" && it.status == ViewlintSuppressionProcessor.Status.UNKNOWN_RULE })
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun `stale suppressions are reported even when the file has no findings`() {
        val root = Files.createTempDirectory("viewlint-suppression")
        try {
            val source = root.resolve("Screen.kt")
            Files.writeString(source, """
                @Suppress("FF001")
                fun Screen() {}
            """.trimIndent())
            val result = ViewlintSuppressionProcessor.apply(
                findings = emptyList(),
                projectRoot = root,
                knownRuleIds = setOf("FF001"),
                sourceFiles = listOf(source),
                today = LocalDate.of(2026, 12, 8)
            )
            assertTrue(result.activeFindings.isEmpty())
            assertTrue(result.suppressedFindings.isEmpty())
            assertTrue(result.audit.any { it.ruleId == "FF001" && it.status == ViewlintSuppressionProcessor.Status.STALE })
        } finally {
            root.toFile().deleteRecursively()
        }
    }


    @Test
    fun `Kotlin declaration suppression ignores braces inside strings and comments`() {
        val root = Files.createTempDirectory("viewlint-suppression")
        try {
            Files.writeString(root.resolve("Screen.kt"), """
                @Suppress("FF001")
                fun Screen() {
                    val closingBrace = "}"
                    val raw = """ + "\"\"\"" + """
                        } still inside a raw string
                    """ + "\"\"\"" + """
                    /* } nested /* { */ comment */
                    println(closingBrace)
                }
            """.trimIndent())
            val result = ViewlintSuppressionProcessor.apply(
                listOf(finding("Screen.kt", 8)),
                root,
                setOf("FF001"),
                today = LocalDate.of(2026, 12, 8)
            )
            assertTrue(result.activeFindings.isEmpty())
            assertEquals(1, result.suppressedFindings.size)
        } finally {
            root.toFile().deleteRecursively()
        }
    }

}
