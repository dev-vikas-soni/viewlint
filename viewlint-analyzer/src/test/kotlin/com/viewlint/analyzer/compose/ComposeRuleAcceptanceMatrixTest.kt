package com.viewlint.analyzer.compose

import com.viewlint.analyzer.compose.rules.RequiredSizeAnalyzer
import com.viewlint.analyzer.compose.rules.RestrictiveModifierChainsAnalyzer
import com.viewlint.core.ViewlintContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ComposeRuleAcceptanceMatrixTest {

    @Test
    fun `FF008 matches only exact required size modifier calls`() {
        withComposeSource(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun DashboardScreen() {
                Column(
                    modifier = Modifier
                        .requiredWidth(320.dp)
                        .requiredHeight(600.dp)
                        .requiredSize(480.dp)
                ) {
                    Text("Content")
                }
            }

            @Composable
            fun FlexibleDashboardScreen() {
                Column(
                    modifier = Modifier
                        .requiredWidthIn(max = 600.dp)
                        .requiredHeightIn(max = 800.dp)
                        .requiredSizeIn(maxWidth = 600.dp, maxHeight = 800.dp)
                ) {
                    Text("Flexible content")
                }
            }
            """
        ) { context ->
            val findings = RequiredSizeAnalyzer().analyze(context)
            assertEquals(
                "FF008 should report the three exact required-size modifiers, not their *In variants",
                3,
                findings.size
            )
            assertTrue(findings.all { it.message.contains("Composable 'DashboardScreen'") })
            assertTrue(findings.none { it.message.contains("Composable 'FlexibleDashboardScreen'") })
            assertTrue(findings.all { it.evidence.matches(Regex("required(?:Width|Height|Size)\\s*\\(.*")) })
        }
    }

    @Test
    fun `FF008 ignores required size lookalikes inside comments and string literals`() {
        withComposeSource(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier

            @Composable
            fun DashboardScreen() {
                // Modifier.requiredWidth(500.dp).requiredHeight(700.dp)
                val sample = "Modifier.requiredSize(900.dp)"
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(sample)
                }
            }
            """
        ) { context ->
            assertTrue(
                "Masked comments and string contents must not create FF008 findings",
                RequiredSizeAnalyzer().analyze(context).isEmpty()
            )
        }
    }

    @Test
    fun `FF010 detects fixed size and ignores bounded size modifiers and lexical lookalikes`() {
        withComposeSource(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun FixedDashboardScreen() {
                Column(modifier = Modifier.size(420.dp)) {
                    Text("Fixed content")
                }
            }

            @Composable
            fun FlexibleDashboardScreen() {
                // Modifier.width(500.dp).height(700.dp)
                val sample = "Modifier.size(900.dp)"
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .heightIn(max = 800.dp)
                        .sizeIn(maxWidth = 600.dp, maxHeight = 800.dp)
                ) {
                    Text(sample)
                }
            }
            """
        ) { context ->
            val findings = RestrictiveModifierChainsAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains("FixedDashboardScreen"))
            assertTrue(findings.single().evidence.contains("size(420.dp)"))
        }
    }

    private fun withComposeSource(source: String, block: (ViewlintContext) -> Unit) {
        val dir = Files.createTempDirectory("viewlint-compose-acceptance").toFile()
        val ktFile = File(dir, "src/main/java/com/example/Acceptance.kt")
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
