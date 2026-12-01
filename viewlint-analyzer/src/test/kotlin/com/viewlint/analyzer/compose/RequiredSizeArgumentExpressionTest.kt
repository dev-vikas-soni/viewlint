package com.viewlint.analyzer.compose

import com.viewlint.analyzer.compose.rules.RequiredSizeAnalyzer
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class RequiredSizeArgumentExpressionTest {

    @Test
    fun `FF008 reports exact required size calls with non-literal arguments conservatively`() {
        val dir = Files.createTempDirectory("viewlint-ff008-expression").toFile()
        try {
            val source = File(dir, "CheckoutScreen.kt")
            source.writeText(
                """
                package com.example
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.Dp

                @Composable
                fun CheckoutScreen(requiredWidth: Dp) {
                    Scaffold(modifier = Modifier.requiredWidth(requiredWidth)) {
                        Text("Checkout")
                    }
                }
                """.trimIndent()
            )

            val findings = RequiredSizeAnalyzer().analyze(
                ViewlintContext(
                    projectRoot = dir.toPath(),
                    manifests = emptyList(),
                    kotlinSources = listOf(source.toPath())
                )
            )
            assertEquals(1, findings.size)
            assertEquals("FF008", findings.single().ruleId)
            assertEquals(Severity.WARNING, findings.single().severity)
            assertTrue(findings.single().evidence.contains("requiredWidth(requiredWidth)"))
        } finally {
            dir.deleteRecursively()
        }
    }
}
