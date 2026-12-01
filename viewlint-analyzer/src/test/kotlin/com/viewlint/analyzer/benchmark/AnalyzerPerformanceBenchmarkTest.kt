package com.viewlint.analyzer.benchmark

import com.viewlint.analyzer.AspectRatioAnalyzer
import com.viewlint.analyzer.FixedDimensionAnalyzer
import com.viewlint.analyzer.FixedRootWidthAnalyzer
import com.viewlint.analyzer.InputAnalysisDiagnosticsRule
import com.viewlint.analyzer.LayoutPositioningAnalyzer
import com.viewlint.analyzer.MissingAdaptiveVariantsAnalyzer
import com.viewlint.analyzer.OrientationRestrictionAnalyzer
import com.viewlint.analyzer.ResizabilityCompatibilityAnalyzer
import com.viewlint.analyzer.compose.rules.HardcodedDimensionAnalyzer
import com.viewlint.analyzer.compose.rules.MissingAdaptiveHandlingAnalyzer
import com.viewlint.analyzer.compose.rules.RequiredSizeAnalyzer
import com.viewlint.analyzer.compose.rules.RestrictiveModifierChainsAnalyzer
import com.viewlint.core.LayoutResource
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintEngine
import com.viewlint.analyzer.ViewlintRuleRegistry
import java.io.File
import java.lang.management.ManagementFactory
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.math.ceil
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reproducible analyzer-level benchmark over the pinned external source corpus.
 *
 * Measures end-to-end analyzer invocation time (including source parsing and file I/O)
 * and per-thread allocated bytes. It does not measure retained heap or process peak RSS.
 */
class AnalyzerPerformanceBenchmarkTest {

    private data class AnalyzerCase(
        val id: String,
        val fileCount: Int,
        val analyze: () -> Int
    )

    private data class Measurement(
        val id: String,
        val fileCount: Int,
        val p50DurationNs: Long,
        val p95DurationNs: Long,
        val p50AllocatedBytes: Long?,
        val p95AllocatedBytes: Long?,
        val filesPerSecondAtP50: Double
    )

    @Test
    fun `writes repeatable analyzer throughput and allocation baseline`() {
        val ioschedRoot = fixturePath("/external-corpus/iosched")
        val architectureRoot = fixturePath("/external-corpus/architecture-components")
        val sunflowerRoot = fixturePath("/external-corpus/sunflower")
        val nowInAndroidRoot = fixturePath("/external-corpus/nowinandroid")

        val layouts = listOf(
            LayoutResource("activity_main", "layout", ioschedRoot.resolve("res/layout/activity_main.xml")),
            LayoutResource("activity_main", "layout-w720dp", ioschedRoot.resolve("res/layout-w720dp/activity_main.xml")),
            LayoutResource("event_card_content", "layout", ioschedRoot.resolve("res/layout/event_card_content.xml")),
            LayoutResource("event_card_content", "layout-w500dp", ioschedRoot.resolve("res/layout-w500dp/event_card_content.xml")),
            LayoutResource("contributor_item", "layout", architectureRoot.resolve("res/layout/contributor_item.xml")),
            LayoutResource("repo_item", "layout", architectureRoot.resolve("res/layout/repo_item.xml")),
            LayoutResource("item_plant_description", "layout", sunflowerRoot.resolve("res/layout/item_plant_description.xml"))
        )
        val kotlinSources = listOf(
            nowInAndroidRoot.resolve("BookmarksScreen.kt"),
            sunflowerRoot.resolve("PlantListScreen.kt")
        )

        val manifestDirectory = File("build/tmp/m1-analyzer-benchmark").apply { mkdirs() }
        val manifest = File(manifestDirectory, "AndroidManifest.xml")
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <uses-sdk android:targetSdkVersion="36" />
                <application
                    android:resizeableActivity="false"
                    android:maxAspectRatio="1.86">
                    <activity
                        android:name=".MainActivity"
                        android:screenOrientation="portrait"
                        android:maxAspectRatio="1.86" />
                    <activity
                        android:name=".DetailsActivity"
                        android:screenOrientation="userLandscape"
                        android:resizeableActivity="true" />
                </application>
            </manifest>
            """.trimIndent()
        )

        val manifestContext = ViewlintContext(
            projectRoot = manifestDirectory.toPath(),
            manifests = listOf(manifest.toPath())
        )
        val xmlContext = ViewlintContext(
            projectRoot = ioschedRoot,
            manifests = emptyList(),
            layouts = layouts
        )
        val composeContext = ViewlintContext(
            projectRoot = nowInAndroidRoot,
            manifests = emptyList(),
            kotlinSources = kotlinSources
        )
        val allSourceContext = ViewlintContext(
            projectRoot = ioschedRoot,
            manifests = listOf(manifest.toPath()),
            layouts = layouts,
            kotlinSources = kotlinSources
        )
        val engine = ViewlintEngine(ViewlintRuleRegistry.defaultRules())

        val cases = listOf(
            AnalyzerCase("FF001", 1) { OrientationRestrictionAnalyzer().analyze(manifestContext).size },
            AnalyzerCase("FF002", 1) { AspectRatioAnalyzer().analyze(manifestContext).size },
            AnalyzerCase("FF011", 1) { ResizabilityCompatibilityAnalyzer().analyze(manifestContext).size },
            AnalyzerCase("FF003", layouts.size) { FixedRootWidthAnalyzer().analyze(xmlContext).size },
            AnalyzerCase("FF004", layouts.size) { FixedDimensionAnalyzer().analyze(xmlContext).size },
            AnalyzerCase("FF005", layouts.size) { MissingAdaptiveVariantsAnalyzer().analyze(xmlContext).size },
            AnalyzerCase("FF006", layouts.size) { LayoutPositioningAnalyzer().analyze(xmlContext).size },
            AnalyzerCase("FF007", kotlinSources.size) { HardcodedDimensionAnalyzer().analyze(composeContext).size },
            AnalyzerCase("FF008", kotlinSources.size) { RequiredSizeAnalyzer().analyze(composeContext).size },
            AnalyzerCase("FF009", kotlinSources.size) { MissingAdaptiveHandlingAnalyzer().analyze(composeContext).size },
            AnalyzerCase("FF010", kotlinSources.size) { RestrictiveModifierChainsAnalyzer().analyze(composeContext).size },
            AnalyzerCase("INPUT", layouts.size + kotlinSources.size) { InputAnalysisDiagnosticsRule().analyze(allSourceContext).size },
            AnalyzerCase("ENGINE", 1 + layouts.size + kotlinSources.size) { engine.analyze(allSourceContext).size }
        )

        val allocationBean = (ManagementFactory.getThreadMXBean() as? com.sun.management.ThreadMXBean)
            ?.takeIf { it.isThreadAllocatedMemorySupported }
        if (allocationBean != null && !allocationBean.isThreadAllocatedMemoryEnabled) {
            runCatching { allocationBean.isThreadAllocatedMemoryEnabled = true }
        }
        val allocationEnabled = allocationBean?.isThreadAllocatedMemoryEnabled == true
        val threadId = Thread.currentThread().id

        val warmupIterations = 8
        val measuredIterations = 30
        val results = cases.map { analyzer ->
            repeat(warmupIterations) { analyzer.analyze() }

            val durations = ArrayList<Long>(measuredIterations)
            val allocations = ArrayList<Long>(measuredIterations)
            repeat(measuredIterations) {
                val beforeAllocation = if (allocationEnabled) allocationBean!!.getThreadAllocatedBytes(threadId) else -1L
                val start = System.nanoTime()
                analyzer.analyze()
                durations += System.nanoTime() - start
                if (allocationEnabled) {
                    allocations += (allocationBean!!.getThreadAllocatedBytes(threadId) - beforeAllocation).coerceAtLeast(0L)
                }
            }

            val sortedDurations = durations.sorted()
            val p50Duration = percentile(sortedDurations, 0.50)
            val p95Duration = percentile(sortedDurations, 0.95)
            val sortedAllocations = allocations.sorted()
            val p50Allocation = sortedAllocations.takeIf { it.isNotEmpty() }?.let { percentile(it, 0.50) }
            val p95Allocation = sortedAllocations.takeIf { it.isNotEmpty() }?.let { percentile(it, 0.95) }

            Measurement(
                id = analyzer.id,
                fileCount = analyzer.fileCount,
                p50DurationNs = p50Duration,
                p95DurationNs = p95Duration,
                p50AllocatedBytes = p50Allocation,
                p95AllocatedBytes = p95Allocation,
                filesPerSecondAtP50 = analyzer.fileCount.toDouble() * 1_000_000_000.0 / p50Duration.toDouble()
            )
        }

        assertTrue(results.all { it.p50DurationNs > 0 && it.p95DurationNs >= it.p50DurationNs })
        assertTrue(results.all { it.fileCount > 0 })

        val json = buildString {
            appendLine("{")
            appendLine("  \"schemaVersion\": 1,")
            appendLine("  \"commit\": \"${System.getenv("VIEWLINT_BENCHMARK_COMMIT") ?: System.getenv("GITHUB_SHA") ?: "local"}\",")
            appendLine("  \"javaVersion\": \"${System.getProperty("java.version")}\",")
            appendLine("  \"os\": \"${System.getProperty("os.name")}\",")
            appendLine("  \"architecture\": \"${System.getProperty("os.arch")}\",")
            appendLine("  \"availableProcessors\": ${Runtime.getRuntime().availableProcessors()},")
            appendLine("  \"warmupIterations\": $warmupIterations,")
            appendLine("  \"measuredIterations\": $measuredIterations,")
            appendLine("  \"allocationMetric\": \"${if (allocationEnabled) "per-thread allocated bytes" else "unavailable"}\",")
            appendLine("  \"memoryNote\": \"Allocation volume only; not retained heap or peak RSS.\",")
            appendLine("  \"results\": [")
            results.forEachIndexed { index, result ->
                appendLine("    {")
                appendLine("      \"analyzer\": \"${result.id}\",")
                appendLine("      \"fileCount\": ${result.fileCount},")
                appendLine("      \"p50DurationNs\": ${result.p50DurationNs},")
                appendLine("      \"p95DurationNs\": ${result.p95DurationNs},")
                appendLine("      \"p50AllocatedBytes\": ${result.p50AllocatedBytes ?: "null"},")
                appendLine("      \"p95AllocatedBytes\": ${result.p95AllocatedBytes ?: "null"},")
                appendLine("      \"filesPerSecondAtP50\": ${"%.2f".format(java.util.Locale.US, result.filesPerSecondAtP50)}")
                append("    }")
                appendLine(if (index == results.lastIndex) "" else ",")
            }
            appendLine("  ]")
            appendLine("}")
        }

        val report = File("build/reports/viewlint/m1-analyzer-benchmark.json")
        report.parentFile.mkdirs()
        report.writeText(json)
        println("M1_ANALYZER_BENCHMARK_REPORT=${report.absolutePath}")
        println(json)

        manifest.delete()
    }

    private fun percentile(sorted: List<Long>, fraction: Double): Long {
        val index = (ceil(sorted.size * fraction).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }

    private fun fixturePath(resource: String): Path =
        Paths.get(requireNotNull(javaClass.getResource(resource)) { "Missing benchmark corpus resource: $resource" }.toURI())
}
