package com.viewlint.core

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.api.ViewlintRule
import com.viewlint.api.ViewlintRuleContext
import com.viewlint.api.ViewlintRuleMetadata
import com.viewlint.api.ViewlintRuleProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Paths

class CustomRuleLoaderTest {

    private class TestProvider : ViewlintRuleProvider {
        override fun createRules(): List<ViewlintRule> = listOf(
            object : ViewlintRule {
                override val id: String = "ACME001"
                override val metadata: ViewlintRuleMetadata = ViewlintRuleMetadata(
                    id = "ACME001",
                    name = "Test Custom Rule",
                    description = "Description of custom rule"
                )
                override fun analyze(context: ViewlintRuleContext): List<ViewlintFinding> {
                    val maxVal = context.options["maxVal"] ?: "100"
                    return listOf(
                        ViewlintFinding(
                            ruleId = "ACME001",
                            title = "Custom Finding",
                            message = "Max val is $maxVal",
                            severity = Severity.WARNING,
                            confidence = Confidence.HIGH,
                            file = "src/Test.kt",
                            evidence = "evidence",
                            remediation = "fix"
                        )
                    )
                }
            }
        )
    }

    @Test
    fun `ViewlintEngine executes custom rules with rule-specific options`() {
        val rule = TestProvider().createRules().first()
        val engine = ViewlintEngine(
            rules = listOf(rule),
            ruleOptionsMap = mapOf("ACME001" to mapOf("maxVal" to "500"))
        )

        val context = ViewlintRuleContext(projectRoot = Paths.get("/tmp"))
        val findings = engine.analyze(context)

        assertEquals(1, findings.size)
        assertEquals("ACME001", findings.first().ruleId)
        assertEquals("Max val is 500", findings.first().message)
    }

    @Test
    fun `ViewlintEngine captures rule exception as system finding`() {
        val failingRule = object : ViewlintRule {
            override val id: String = "ACME002"
            override fun analyze(context: ViewlintRuleContext): List<ViewlintFinding> {
                throw RuntimeException("Unexpected parsing error")
            }
        }

        val engine = ViewlintEngine(rules = listOf(failingRule))
        val context = ViewlintRuleContext(projectRoot = Paths.get("/tmp"))
        val findings = engine.analyze(context)

        assertEquals(1, findings.size)
        assertEquals("SYSTEM", findings.first().ruleId)
        assertTrue(findings.first().title.contains("ACME002"))
        assertTrue(findings.first().message.contains("Unexpected parsing error"))
    }
}
