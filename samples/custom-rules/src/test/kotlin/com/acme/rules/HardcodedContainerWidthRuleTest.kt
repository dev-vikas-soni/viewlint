package com.acme.rules

import com.viewlint.api.LayoutResource
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintRuleContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HardcodedContainerWidthRuleTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `detects hardcoded compose width exceeding threshold`() {
        val srcFile = tempFolder.newFile("MyScreen.kt")
        srcFile.writeText(
            """
            package com.example
            
            @Composable
            fun MyScreen() {
                Box(modifier = Modifier.width(400.dp))
            }
            """.trimIndent()
        )

        val context = ViewlintRuleContext(
            projectRoot = tempFolder.root.toPath(),
            kotlinSources = listOf(srcFile.toPath()),
            options = mapOf("maxAllowedWidth" to "300dp")
        )

        val rule = HardcodedContainerWidthRule()
        val findings = rule.analyze(context)

        assertEquals(1, findings.size)
        val finding = findings.first()
        assertEquals("ACME001", finding.ruleId)
        assertEquals(Severity.WARNING, finding.severity)
        assertTrue(finding.message.contains("400dp"))
    }

    @Test
    fun `detects hardcoded XML width exceeding threshold`() {
        val layoutFile = tempFolder.newFile("activity_main.xml")
        layoutFile.writeText(
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="500dp"
                android:layout_height="match_parent" />
            """.trimIndent()
        )

        val context = ViewlintRuleContext(
            projectRoot = tempFolder.root.toPath(),
            layouts = listOf(
                LayoutResource(
                    name = "activity_main",
                    qualifier = "layout",
                    path = layoutFile.toPath()
                )
            )
        )

        val rule = HardcodedContainerWidthRule()
        val findings = rule.analyze(context)

        assertEquals(1, findings.size)
        val finding = findings.first()
        assertEquals("ACME001", finding.ruleId)
        assertTrue(finding.message.contains("500dp"))
    }

    @Test
    fun `AcmeRuleProvider returns ACME001 rule`() {
        val provider = AcmeRuleProvider()
        val rules = provider.createRules()
        assertEquals(1, rules.size)
        assertEquals("ACME001", rules.first().id)
    }
}
