package com.viewlint.analyzer.benchmark

import com.viewlint.analyzer.ViewlintRuleRegistry
import com.viewlint.core.LayoutResource
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintEngine
import java.io.File
import java.lang.management.ManagementFactory
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.math.ceil
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Whole-project scale characterization using deterministic generated Android modules.
 *
 * This is a scale/throughput regression benchmark, not a precision benchmark. Inputs are
 * generated locally, and results must not be presented as production-project accuracy.
 * Process RSS is measured separately by benchmarks/run_scale_memory_benchmark.sh.
 */
class AnalyzerScaleBenchmarkTest {

    private data class ScaleFixture(
        val moduleCount: Int,
        val root: Path,
        val context: ViewlintContext,
        val sourceFileCount: Int
    )

    private data class Measurement(
        val moduleCount: Int,
        val manifestCount: Int,
        val xmlLayoutCount: Int,
        val kotlinSourceCount: Int,
        val sourceFileCount: Int,
        val p50DurationNs: Long,
        val p95DurationNs: Long,
        val p50AllocatedBytes: Long?,
        val p95AllocatedBytes: Long?,
        val p50FindingCount: Int
    )

    @Test
    fun `writes repeatable multi-module analyzer scale baseline`() {
        val moduleCounts = listOf(1, 10, 50)
        val fixtures = moduleCounts.map(::createFixture)
        val engine = ViewlintEngine(ViewlintRuleRegistry.defaultRules())

        val allocationBean = (ManagementFactory.getThreadMXBean() as? com.sun.management.ThreadMXBean)
            ?.takeIf { it.isThreadAllocatedMemorySupported }
        if (allocationBean != null && !allocationBean.isThreadAllocatedMemoryEnabled) {
            runCatching { allocationBean.isThreadAllocatedMemoryEnabled = true }
        }
        val allocationEnabled = allocationBean?.isThreadAllocatedMemoryEnabled == true
        val threadId = Thread.currentThread().id
        val warmupIterations = 2
        val measuredIterations = 5

        try {
            val results = fixtures.map { fixture ->
                repeat(warmupIterations) { engine.analyze(fixture.context) }

                val durations = ArrayList<Long>(measuredIterations)
                val allocations = ArrayList<Long>(measuredIterations)
                val findingCounts = ArrayList<Int>(measuredIterations)

                repeat(measuredIterations) {
                    val beforeAllocation = if (allocationEnabled) {
                        allocationBean!!.getThreadAllocatedBytes(threadId)
                    } else {
                        -1L
                    }
                    val start = System.nanoTime()
                    findingCounts += engine.analyze(fixture.context).size
                    durations += System.nanoTime() - start
                    if (allocationEnabled) {
                        allocations += (
                            allocationBean!!.getThreadAllocatedBytes(threadId) - beforeAllocation
                            ).coerceAtLeast(0L)
                    }
                }

                val sortedDurations = durations.sorted()
                val sortedAllocations = allocations.sorted()
                assertTrue("Scale point must have positive measured latency", sortedDurations.all { it > 0 })
                assertTrue("Finding count should remain deterministic across repeated analyses", findingCounts.distinct().size == 1)

                Measurement(
                    moduleCount = fixture.moduleCount,
                    manifestCount = fixture.context.manifests.size,
                    xmlLayoutCount = fixture.context.layouts.size,
                    kotlinSourceCount = fixture.context.kotlinSources.size,
                    sourceFileCount = fixture.sourceFileCount,
                    p50DurationNs = percentile(sortedDurations, 0.50),
                    p95DurationNs = percentile(sortedDurations, 0.95),
                    p50AllocatedBytes = sortedAllocations.takeIf { it.isNotEmpty() }?.let { percentile(it, 0.50) },
                    p95AllocatedBytes = sortedAllocations.takeIf { it.isNotEmpty() }?.let { percentile(it, 0.95) },
                    p50FindingCount = findingCounts[findingCounts.size / 2]
                )
            }

            assertTrue(results.map { it.sourceFileCount }.zipWithNext().all { (a, b) -> b > a })
            assertTrue(results.last().moduleCount == 50)
            assertTrue(results.last().sourceFileCount == 250)

            val json = buildString {
                appendLine("{")
                appendLine("  \"schemaVersion\": 1,")
                appendLine("  \"benchmark\": \"multi-module-full-engine-scale\",")
                appendLine("  \"commit\": \"${System.getenv("VIEWLINT_BENCHMARK_COMMIT") ?: System.getenv("GITHUB_SHA") ?: "local"}\",")
                appendLine("  \"javaVersion\": \"${System.getProperty("java.version")}\",")
                appendLine("  \"os\": \"${System.getProperty("os.name")}\",")
                appendLine("  \"architecture\": \"${System.getProperty("os.arch")}\",")
                appendLine("  \"availableProcessors\": ${Runtime.getRuntime().availableProcessors()},")
                appendLine("  \"warmupIterations\": $warmupIterations,")
                appendLine("  \"measuredIterations\": $measuredIterations,")
                appendLine("  \"allocationMetric\": \"${if (allocationEnabled) "per-thread allocated bytes" else "unavailable"}\",")
                appendLine("  \"memoryNote\": \"Allocation volume only; process RSS is recorded by the companion CI script.\",")
                appendLine("  \"results\": [")
                results.forEachIndexed { index, result ->
                    appendLine("    {")
                    appendLine("      \"moduleCount\": ${result.moduleCount},")
                    appendLine("      \"manifestCount\": ${result.manifestCount},")
                    appendLine("      \"xmlLayoutCount\": ${result.xmlLayoutCount},")
                    appendLine("      \"kotlinSourceCount\": ${result.kotlinSourceCount},")
                    appendLine("      \"sourceFileCount\": ${result.sourceFileCount},")
                    appendLine("      \"p50DurationNs\": ${result.p50DurationNs},")
                    appendLine("      \"p95DurationNs\": ${result.p95DurationNs},")
                    appendLine("      \"p50AllocatedBytes\": ${result.p50AllocatedBytes ?: "null"},")
                    appendLine("      \"p95AllocatedBytes\": ${result.p95AllocatedBytes ?: "null"},")
                    appendLine("      \"p50FindingCount\": ${result.p50FindingCount}")
                    append("    }")
                    appendLine(if (index == results.lastIndex) "" else ",")
                }
                appendLine("  ]")
                appendLine("}")
            }

            val report = File("build/reports/viewlint/m1-scale-benchmark.json")
            report.parentFile.mkdirs()
            report.writeText(json)
            println("M1_SCALE_BENCHMARK_REPORT=${report.absolutePath}")
            println(json)
        } finally {
            fixtures.forEach { it.root.toFile().deleteRecursively() }
        }
    }

    private fun createFixture(moduleCount: Int): ScaleFixture {
        val root = File("build/tmp/m1-scale-benchmark/modules-$moduleCount").apply {
            deleteRecursively()
            mkdirs()
        }
        val manifests = mutableListOf<Path>()
        val layouts = mutableListOf<LayoutResource>()
        val kotlinSources = mutableListOf<Path>()

        repeat(moduleCount) { moduleIndex ->
            val module = File(root, "module-$moduleIndex")
            val manifest = File(module, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <uses-sdk android:targetSdkVersion="36" />
                    <application android:resizeableActivity="false">
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )
            manifests += manifest.toPath()

            val layoutDirectory = File(module, "src/main/res/layout").apply { mkdirs() }
            repeat(3) { layoutIndex ->
                val layoutName = "module${moduleIndex}_layout${layoutIndex}"
                val layoutFile = File(layoutDirectory, "$layoutName.xml")
                layoutFile.writeText(
                    """
                    <androidx.constraintlayout.widget.ConstraintLayout
                        xmlns:android="http://schemas.android.com/apk/res/android"
                        xmlns:app="http://schemas.android.com/apk/res-auto"
                        android:layout_width="match_parent"
                        android:layout_height="match_parent">
                        <TextView
                            android:id="@+id/title"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:text="Module $moduleIndex layout $layoutIndex"
                            app:layout_constraintStart_toStartOf="parent"
                            app:layout_constraintEnd_toEndOf="parent" />
                        <LinearLayout
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:orientation="vertical">
                            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" />
                            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" />
                            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" />
                        </LinearLayout>
                    </androidx.constraintlayout.widget.ConstraintLayout>
                    """.trimIndent()
                )
                layouts += LayoutResource(
                    name = layoutName,
                    qualifier = "layout",
                    path = layoutFile.toPath()
                )
            }

            val sourceDirectory = File(module, "src/main/java/com/example/module$moduleIndex").apply { mkdirs() }
            val source = File(sourceDirectory, "DashboardScreen$moduleIndex.kt")
            source.writeText(
                """
                package com.example.module$moduleIndex

                import androidx.compose.foundation.lazy.grid.GridCells
                import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp
                import androidx.compose.material3.Text
                import androidx.compose.material3.windowsizeclass.WindowSizeClass
                import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass

                @Composable
                fun DashboardScreen$moduleIndex(windowSizeClass: WindowSizeClass) {
                    val columns = when (windowSizeClass.widthSizeClass) {
                        WindowWidthSizeClass.Compact -> GridCells.Fixed(1)
                        WindowWidthSizeClass.Medium -> GridCells.Fixed(2)
                        else -> GridCells.Adaptive(180.dp)
                    }
                    LazyVerticalGrid(
                        columns = columns,
                        modifier = Modifier
                    ) {
                        items(24) { index ->
                            Text("Module $moduleIndex item ${'
                        }
                    }
                }
                """.trimIndent()
            )
            kotlinSources += source.toPath()
        }

        val context = ViewlintContext(
            projectRoot = root.toPath(),
            manifests = manifests,
            layouts = layouts,
            kotlinSources = kotlinSources
        )
        return ScaleFixture(
            moduleCount = moduleCount,
            root = root.toPath(),
            context = context,
            sourceFileCount = manifests.size + layouts.size + kotlinSources.size
        )
    }

    private fun percentile(sorted: List<Long>, fraction: Double): Long {
        val index = (ceil(sorted.size * fraction).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }
}
}index")
                        }
                    }
                }
                """.trimIndent()
            )
            kotlinSources += source.toPath()
        }

        val context = ViewlintContext(
            projectRoot = root.toPath(),
            manifests = manifests,
            layouts = layouts,
            kotlinSources = kotlinSources
        )
        return ScaleFixture(
            moduleCount = moduleCount,
            root = root.toPath(),
            context = context,
            sourceFileCount = manifests.size + layouts.size + kotlinSources.size
        )
    }

    private fun percentile(sorted: List<Long>, fraction: Double): Long {
        val index = (ceil(sorted.size * fraction).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }
}
