package com.viewlint.analyzer.benchmark

import com.viewlint.analyzer.ViewlintRuleRegistry
import com.viewlint.core.LayoutResource
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintEngine
import java.lang.management.ManagementFactory
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Opt-in, in-process benchmark over the checked-in external Android UI corpus.
 *
 * This measures the full ViewlintEngine analysis path for selected XML and Compose inputs.
 * It is not a device/runtime benchmark, a whole-project scan, or a peak-RSS measurement.
 */
class AnalyzerPerformanceBenchmarkTest {

    @Test
    fun `reports analyzer engine latency and current-thread allocation on pinned corpus`() {
        val ioschedRoot = fixturePath("/external-corpus/iosched")
        val architectureRoot = fixturePath("/external-corpus/architecture-components")
        val sunflowerRoot = fixturePath("/external-corpus/sunflower")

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
            fixturePath("/external-corpus/nowinandroid/BookmarksScreen.kt"),
            fixturePath("/external-corpus/sunflower/PlantListScreen.kt")
        )

        val context = ViewlintContext(
            projectRoot = Paths.get(".").toAbsolutePath().normalize(),
            manifests = emptyList(),
            layouts = layouts,
            kotlinSources = kotlinSources
        )
        val rules = ViewlintRuleRegistry.defaultRules()
        val engine = ViewlintEngine(rules)
        val warmupIterations = 25
        val measuredIterations = 100
        val baselineFindings = engine.analyze(context)

        repeat(warmupIterations) {
            assertEquals("Analyzer output changed during warmup", baselineFindings, engine.analyze(context))
        }

        val allocationBean = allocationBean()
        val threadId = Thread.currentThread().id
        val elapsedNanos = LongArray(measuredIterations)
        val allocatedBytes = LongArray(measuredIterations) { -1L }

        repeat(measuredIterations) { index ->
            val allocatedBefore = allocationBean?.getThreadAllocatedBytes(threadId) ?: -1L
            val startedAt = System.nanoTime()
            val findings = engine.analyze(context)
            val duration = System.nanoTime() - startedAt
            val allocatedAfter = allocationBean?.getThreadAllocatedBytes(threadId) ?: -1L

            elapsedNanos[index] = duration
            if (allocatedBefore >= 0 && allocatedAfter >= allocatedBefore) {
                allocatedBytes[index] = allocatedAfter - allocatedBefore
            }
            assertEquals("Analyzer output changed during measurement", baselineFindings, findings)
        }

        val p50Nanos = percentile(elapsedNanos, 0.50)
        val p95Nanos = percentile(elapsedNanos, 0.95)
        val measuredAllocations = allocatedBytes.filter { it >= 0 }.sorted()
        val p50AllocatedBytes = measuredAllocations.takeIf { it.isNotEmpty() }?.let {
            percentile(it.toLongArray(), 0.50)
        }
        val averageAllocatedBytes = measuredAllocations.takeIf { it.isNotEmpty() }?.average()

        println("==============================================================")
        println("VIEWLINT ANALYZER ENGINE BENCHMARK")
        println("==============================================================")
        println("Java: ${System.getProperty("java.version")}")
        println("OS: ${System.getProperty("os.name")} / ${System.getProperty("os.arch")}")
        println("Available processors: ${Runtime.getRuntime().availableProcessors()}")
        println("JVM max heap: ${Runtime.getRuntime().maxMemory()} bytes")
        println("Pinned projects: Google I/O Schedule, Now in Android, Architecture Components, Sunflower")
        println("Inputs: ${layouts.size} XML resources, ${kotlinSources.size} Kotlin sources")
        println("Rules: ${rules.size} registered analyzers (FF001–FF011 + INPUT)")
        println("Warmup iterations: $warmupIterations")
        println("Measured iterations: $measuredIterations")
        println("Findings per analysis: ${baselineFindings.size}")
        println("Latency p50: $p50Nanos ns/op")
        println("Latency p95: $p95Nanos ns/op")
        println("Throughput at p50: ${"%.2f".format(1_000_000_000.0 / p50Nanos)} analyses/sec")
        if (p50AllocatedBytes != null && averageAllocatedBytes != null) {
            println("Current-thread allocated bytes p50: $p50AllocatedBytes bytes/op")
            println("Current-thread allocated bytes mean: ${"%.2f".format(averageAllocatedBytes)} bytes/op")
        } else {
            println("Current-thread allocated bytes: unavailable on this JVM")
        }
        println("Allocation metric excludes native allocations and peak RSS.")
        println("Scope: full ViewlintEngine source analysis for the checked-in corpus; no manifests or runtime UI.")
        println("==============================================================")

        assertTrue("Expected positive p50 latency", p50Nanos > 0)
        assertTrue("Expected positive p95 latency", p95Nanos > 0)
        assertTrue("Expected p95 latency to be at least p50", p95Nanos >= p50Nanos)
    }

    private fun allocationBean(): com.sun.management.ThreadMXBean? = try {
        (ManagementFactory.getThreadMXBean() as? com.sun.management.ThreadMXBean)?.also { bean ->
            if (bean.isThreadAllocatedMemorySupported && !bean.isThreadAllocatedMemoryEnabled) {
                bean.isThreadAllocatedMemoryEnabled = true
            }
        }?.takeIf { it.isThreadAllocatedMemorySupported && it.isThreadAllocatedMemoryEnabled }
    } catch (_: Exception) {
        null
    }

    private fun percentile(values: LongArray, percentile: Double): Long {
        val sorted = values.sorted()
        val index = (ceil(percentile * sorted.size).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }

    private fun fixturePath(resource: String): Path =
        Paths.get(requireNotNull(javaClass.getResource(resource)) { "Missing benchmark resource: $resource" }.toURI())
}
