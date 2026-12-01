package com.viewlint.analyzer.compose

import com.viewlint.analyzer.compose.rules.RequiredSizeAnalyzer
import com.viewlint.analyzer.compose.rules.RestrictiveModifierChainsAnalyzer
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ComposeRuleBoundaryTest {

    @Test
    fun `FF008 uses an explicit 48dp and 49dp role boundary for content containers`() {
        withComposeSource(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun ContentPanelAt48() {
                Column(modifier = Modifier.requiredWidth(48.dp)) { Text("At threshold") }
            }

            @Composable
            fun ContentPanelAt49() {
                Column(modifier = Modifier.requiredWidth(49.dp)) { Text("Above threshold") }
            }
            """
        ) { context ->
            val findings = RequiredSizeAnalyzer().analyze(context)
            assertEquals(2, findings.size)
            assertEquals(Severity.INFO, findings.single { it.message.contains("ContentPanelAt48") }.severity)
            assertEquals(Severity.WARNING, findings.single { it.message.contains("ContentPanelAt49") }.severity)
            assertTrue(findings.all { it.ruleId == "FF008" })
        }
    }

    @Test
    fun `FF010 detects fixed width and height regardless of modifier order and ignores mixed constraints`() {
        withComposeSource(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun WidthThenHeightPanel() {
                Column(modifier = Modifier.width(300.dp).height(500.dp)) { Text("Fixed") }
            }

            @Composable
            fun HeightThenWidthPanel() {
                Column(modifier = Modifier.height(500.dp).width(300.dp)) { Text("Fixed") }
            }

            @Composable
            fun RequiredAndBoundedPanel() {
                Column(modifier = Modifier.requiredWidth(300.dp).heightIn(max = 500.dp)) { Text("Flexible") }
            }

            @Composable
            fun BoundedAndFixedPanel() {
                Column(modifier = Modifier.widthIn(max = 300.dp).height(500.dp)) { Text("Flexible") }
            }
            """
        ) { context ->
            val findings = RestrictiveModifierChainsAnalyzer().analyze(context)
            assertEquals(2, findings.size)
            assertTrue(findings.all { it.ruleId == "FF010" })
            assertTrue(findings.any { it.message.contains("WidthThenHeightPanel") })
            assertTrue(findings.any { it.message.contains("HeightThenWidthPanel") })
            assertTrue(findings.none { it.message.contains("RequiredAndBoundedPanel") })
            assertTrue(findings.none { it.message.contains("BoundedAndFixedPanel") })
        }
    }

    private fun withComposeSource(source: String, block: (ViewlintContext) -> Unit) {
        val dir = Files.createTempDirectory("viewlint-compose-boundaries").toFile()
        val ktFile = File(dir, "src/main/java/com/example/ComposeRuleBoundaryTest.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(source.trimIndent())

        try {
            block(
                ViewlintContext(
                    projectRoot = dir.toPath(),
                    manifests = emptyList(),
                    kotlinSources = listOf(ktFile.toPath())
                )
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
