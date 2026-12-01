package com.viewlint.analyzer.compose

import com.viewlint.analyzer.compose.rules.HardcodedDimensionAnalyzer
import com.viewlint.analyzer.compose.rules.MissingAdaptiveHandlingAnalyzer
import com.viewlint.analyzer.compose.rules.RequiredSizeAnalyzer
import com.viewlint.analyzer.compose.rules.RestrictiveModifierChainsAnalyzer
import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ComposeAnalyzersTest {

    @Test
    fun `tests threshold boundaries 48dp 64dp 65dp 120dp 121dp in FF007`() {
        val dir = Files.createTempDirectory("viewlint-threshold-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/ThresholdTest.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun TouchTarget48() {
                Box(modifier = Modifier.size(48.dp))
            }

            @Composable
            fun Avatar64() {
                Box(modifier = Modifier.size(64.dp))
            }

            @Composable
            fun Component65() {
                Box(modifier = Modifier.height(65.dp))
            }

            @Composable
            fun Component120() {
                Box(modifier = Modifier.height(120.dp))
            }

            @Composable
            fun BannerAdminCard121() {
                Box(modifier = Modifier.height(121.dp))
            }

            @Composable
            fun MinBoundFlexible() {
                Box(modifier = Modifier.widthIn(min = 48.dp))
            }

            @Composable
            fun MaxBoundFlexibleAdaptive() {
                Box(modifier = Modifier.widthIn(max = 400.dp))
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)

            assertTrue(findings.none { it.message.contains("TouchTarget48") })
            assertTrue(findings.none { it.message.contains("MinBoundFlexible") })
            assertTrue(findings.none { it.message.contains("MaxBoundFlexibleAdaptive") })

            val finding65 = findings.firstOrNull { it.message.contains("Component65") }
            assertTrue(finding65 != null)
            assertEquals(Confidence.MEDIUM, finding65!!.confidence)

            val finding120 = findings.firstOrNull { it.message.contains("Component120") }
            assertTrue(finding120 != null)
            assertEquals(Confidence.MEDIUM, finding120!!.confidence)

            val finding121 = findings.firstOrNull { it.message.contains("BannerAdminCard121") }
            assertTrue(finding121 != null)
            assertEquals(Confidence.HIGH, finding121!!.confidence)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `ignores standard small component dimensions like icons avatars spacers progress and chips`() {
        val dir = Files.createTempDirectory("viewlint-compose-small-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/SmallComponents.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun UserAvatarIcon() {
                Icon(modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Chip(modifier = Modifier.height(48.dp))
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                Switch(modifier = Modifier.size(24.dp))
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertTrue("Expected no FF007 findings for standard small icon, avatar, spacer, or switch dimensions", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF008 requiredSize assigns severity and confidence based on component role`() {
        val dir = Files.createTempDirectory("viewlint-required-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/RequiredComponent.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun SmallIconRequired() {
                Icon(modifier = Modifier.requiredSize(24.dp))
            }

            @Composable
            fun MainDashboardScreen() {
                Column(modifier = Modifier.requiredWidth(300.dp)) {
                    Text("Content")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = RequiredSizeAnalyzer().analyze(context)
            assertEquals(2, findings.size)

            val smallFinding = findings.first { it.message.contains("SmallIconRequired") }
            assertEquals(Severity.INFO, smallFinding.severity)
            assertEquals(Confidence.LOW, smallFinding.confidence)

            val largeFinding = findings.first { it.message.contains("MainDashboardScreen") }
            assertEquals(Severity.WARNING, largeFinding.severity)
            assertEquals(Confidence.HIGH, largeFinding.confidence)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF009 ignores non-composable utility functions and leaf controls`() {
        val dir = Files.createTempDirectory("viewlint-ff009-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/UtilsAndLeafs.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            fun calculatePrice(base: Double): Double {
                val factor = 1.2
                return base * factor
            }

            @Composable
            fun QuantitySelectorChip() {
                Box(modifier = Modifier.width(100.dp).height(40.dp))
            }

            @Composable
            fun DashboardMainScreen() {
                Column(modifier = Modifier.width(400.dp).height(800.dp)) {
                    Text("Dashboard Content")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF009", findings.first().ruleId)
            assertTrue(findings.first().message.contains("DashboardMainScreen"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF010 ignores small visual components with fixed size and flags fixed content containers`() {
        val dir = Files.createTempDirectory("viewlint-ff010-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/ChainsTest.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun ActionButtonIcon() {
                Icon(modifier = Modifier.width(24.dp).height(24.dp))
            }

            @Composable
            fun LockedContentContainer() {
                Column(modifier = Modifier.width(400.dp).height(600.dp)) {
                    Text("Locked panel")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = RestrictiveModifierChainsAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertEquals("FF010", findings.first().ruleId)
            assertTrue(findings.first().message.contains("LockedContentContainer"))
            assertTrue(findings.none { it.message.contains("ActionButtonIcon") })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF010 ignores OtpTextField leaf input controls`() {
        val dir = Files.createTempDirectory("viewlint-otp-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/OtpTextField.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun OtpTextField() {
                Row {
                    Box(modifier = Modifier.width(16.dp).height(52.dp))
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = RestrictiveModifierChainsAnalyzer().analyze(context)
            assertTrue("Expected no FF010 findings for OtpTextField character cell", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF007 flags fixed-height child cards inside scrollable ancestors per Phase 2 Rule 1`() {
        val dir = Files.createTempDirectory("viewlint-scroll-item-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/BannerAdminCard.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun BannerAdminListScreen() {
                LazyColumn {
                    items(10) {
                        Card(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            Text("Banner Item")
                        }
                    }
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertEquals("Scrollable ancestor LazyColumn does not make unscrollable fixed-height child Card safe", 1, findings.size)
            assertEquals("FF007", findings.first().ruleId)
            assertTrue(findings.first().evidence.contains("height(150.dp)"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF009 recognizes GridCells Adaptive as valid adaptive cues`() {
        val dir = Files.createTempDirectory("viewlint-grid-adaptive-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/ProductGridScreen.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun ProductGridScreen() {
                LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 160.dp)) {
                    items(20) {
                        Text("Product Item")
                    }
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
            assertTrue("Expected no FF009 findings for screen using GridCells.Adaptive", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF007 suppresses duplicate report when FF010 triggers on dual-axis container`() {
        val dir = Files.createTempDirectory("viewlint-dedup-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/DualAxisCard.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun DualAxisContentCard() {
                Column(modifier = Modifier.width(300.dp).height(400.dp)) {
                    Text("Dual Axis Card")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val ff007Findings = HardcodedDimensionAnalyzer().analyze(context)
            val ff010Findings = RestrictiveModifierChainsAnalyzer().analyze(context)

            assertEquals(1, ff010Findings.size)
            assertEquals("FF010", ff010Findings.first().ruleId)
            assertTrue("FF007 should be suppressed in favor of FF010 for dual-axis locked container", ff007Findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF007 ignores bounded flexible modifiers fillMaxWidth weight and widthIn max`() {
        val dir = Files.createTempDirectory("viewlint-flexible-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/FlexibleModifiers.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun FlexiblePanelScreen() {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.widthIn(max = 400.dp))
                    Box(modifier = Modifier.weight(1f))
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertTrue("Expected no FF007 findings for fillMaxWidth, widthIn max, or weight", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF007 respects internal scroll mitigation on child container`() {
        val dir = Files.createTempDirectory("viewlint-internal-scroll-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/InternalScrollContainer.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp
            import androidx.compose.foundation.verticalScroll
            import androidx.compose.foundation.rememberScrollState

            @Composable
            fun ScrollableSheetPanel() {
                val scrollState = rememberScrollState()
                Column(modifier = Modifier.height(300.dp).verticalScroll(scrollState)) {
                    Text("Long Scrollable Sheet Text Content")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertTrue("Expected no FF007 findings when internal verticalScroll modifier is present on container", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `correctly distinguishes actual layout children from non-composable utility function calls`() {
        val dir = Files.createTempDirectory("viewlint-layout-child-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/LayoutChildTest.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            fun logScreenState(state: String) {
                println("State: " + state)
            }

            @Composable
            fun ProductScreen() {
                val state = "active"
                logScreenState(state)

                Column(modifier = Modifier.width(350.dp)) {
                    Text("Product Content")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue("Finding should report ProductScreen width constraint", findings.first().message.contains("ProductScreen"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `modifier order evaluation distinguishes bounded widthIn max from fixed width`() {
        val dir = Files.createTempDirectory("viewlint-modifier-order-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/ModifierOrderTest.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun BoundedChainCard() {
                Column(modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth()) {
                    Text("Bounded flexible width")
                }
            }

            @Composable
            fun FixedWidthChainCard() {
                Column(modifier = Modifier.width(300.dp).widthIn(max = 400.dp)) {
                    Text("Fixed width with max constraint")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue("Expected finding only for FixedWidthChainCard", findings.first().message.contains("FixedWidthChainCard"))
            assertTrue(findings.none { it.message.contains("BoundedChainCard") })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `OtpTextField and leaf components are not falsely flagged by FF007`() {
        val dir = Files.createTempDirectory("viewlint-otp-test").toFile()
        val ktFile = File(dir, "src/main/java/com/example/OtpTest.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun OtpTextField(value: String) {
                Box(modifier = Modifier.size(56.dp)) {
                    Text(value)
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = HardcodedDimensionAnalyzer().analyze(context)
            assertTrue("Expected no FF007 findings for OtpTextField input surface", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `NiaApp state holder rememberNiaAppState and delegated adaptive content avoid false positives and duplicates`() {
        val dir = Files.createTempDirectory("viewlint-nia-test").toFile()
        val srcDir = File(dir, "src/main/java/com/example")
        srcDir.mkdirs()

        File(srcDir, "NiaApp.kt").writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun NiaApp() {
                val appState = rememberNiaAppState()
                AdaptiveContent()
            }
            """.trimIndent()
        )

        File(srcDir, "NiaAppState.kt").writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun rememberNiaAppState(): String {
                return "state"
            }
            """.trimIndent()
        )

        File(srcDir, "AdaptiveContent.kt").writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun AdaptiveContent() {
                Box(modifier = Modifier.fillMaxSize()) {
                    Text("Adaptive Layout")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(
                    File(srcDir, "NiaApp.kt").toPath(),
                    File(srcDir, "NiaAppState.kt").toPath(),
                    File(srcDir, "AdaptiveContent.kt").toPath()
                )
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
            assertTrue("Expected no missing adaptive handling findings when adaptive behavior is present or delegated", findings.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF009 treats adaptive grids as adaptive but fixed column grids as non-adaptive`() {
        val dir = Files.createTempDirectory("viewlint-ff009-grid-semantics").toFile()
        val ktFile = File(dir, "src/main/java/com/example/GridSemantics.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp
            import androidx.compose.foundation.lazy.grid.GridCells
            import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
            import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
            import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid

            @Composable
            fun FixedColumnGridScreen() {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                ) {
                    items(20) { Text("Fixed column content") }
                }
            }

            @Composable
            fun BookmarksScreen() {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    BookmarksGrid()
                }
            }

            @Composable
            fun BookmarksGrid() {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(300.dp),
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                ) {
                    items(20) { Text("Adaptive bookmark content") }
                }
            }
            """.trimIndent()
        )

        try {
            val parsed = ComposeSourceParser.parse(ktFile)
            val adaptive = parsed.composables.single { it.name == "BookmarksGrid" }
            assertTrue(adaptive.hasAdaptiveCues)
            assertTrue(adaptive.hasInternalScroll)

            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains("FixedColumnGridScreen"))
        } finally {
            dir.deleteRecursively()
        }
    }


    @Test
    fun `FF009 requires multiple modifiers or a substantial screen body`() {
        val dir = Files.createTempDirectory("viewlint-ff009-trigger-boundaries").toFile()
        val ktFile = File(dir, "src/main/java/com/example/ScreenThresholds.kt")
        ktFile.parentFile.mkdirs()
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            @Composable
            fun CompactScreen() {
                Box(modifier = Modifier.fillMaxSize()) {
                    Text("One modifier only")
                }
            }

            @Composable
            fun ModifierRichScreen() {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Two modifier calls")
                }
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains("ModifierRichScreen"))
            assertTrue(findings.none { it.message.contains("CompactScreen") })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `FF009 reports substantial screen bodies even without modifier calls`() {
        val dir = Files.createTempDirectory("viewlint-ff009-substantial-body").toFile()
        val ktFile = File(dir, "src/main/java/com/example/LongContentScreen.kt")
        ktFile.parentFile.mkdirs()
        val content = (1..24).joinToString("\\n") { """    Text("Content section $it")""" }
        ktFile.writeText(
            """
            package com.example
            import androidx.compose.runtime.Composable

            @Composable
            fun LongContentScreen() {
            $content
            }
            """.trimIndent()
        )

        try {
            val context = ViewlintContext(
                projectRoot = dir.toPath(),
                manifests = emptyList(),
                kotlinSources = listOf(ktFile.toPath())
            )

            val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
            assertEquals(1, findings.size)
            assertTrue(findings.single().message.contains("LongContentScreen"))
            assertTrue(findings.single().evidence.contains("0 modifiers"))
        } finally {
            dir.deleteRecursively()
        }
    }

}
