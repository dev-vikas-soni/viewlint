package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Opt-in integration benchmark for Gradle's existing project/task parallelism.
 *
 * It deliberately does not introduce Worker API code: the benchmark first measures
 * the task-level parallelism Gradle already provides across independent modules.
 */
class GradleTaskScaleBenchmarkTest {

    @Test
    fun `benchmarks 100 module analysis with task parallelism enabled and disabled`() {
        assumeTrue(
            "Set VIEWLINT_GRADLE_SCALE_BENCHMARK=1 to run the opt-in 100-module benchmark",
            System.getenv("VIEWLINT_GRADLE_SCALE_BENCHMARK") == "1"
        )

        val moduleCount = 100
        val projectDir = Files.createTempDirectory("viewlint-gradle-scale").toFile()

        try {
            val moduleNames = (1..moduleCount).map { "module" + it.toString().padStart(3, '0') }
            File(projectDir, "settings.gradle.kts").writeText(
                buildString {
                    appendLine("pluginManagement {")
                    appendLine("    repositories {")
                    appendLine("        gradlePluginPortal()")
                    appendLine("        google()")
                    appendLine("        mavenCentral()")
                    appendLine("    }")
                    appendLine("}")
                    appendLine("rootProject.name = \"viewlint-gradle-scale-fixture\"")
                    appendLine("include(" + moduleNames.joinToString(", ") { "\":$it\"" } + ")")
                }
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                subprojects {
                    apply(plugin = "io.github.dev-vikas-soni.viewlint")
                }

                tasks.register("viewlintAll") {
                    dependsOn(subprojects.map { it.tasks.named("viewlint") })
                }
                """.trimIndent()
            )

            moduleNames.forEach { moduleName ->
                val moduleDir = File(projectDir, moduleName)
                File(moduleDir, "src/main/AndroidManifest.xml").apply {
                    parentFile.mkdirs()
                    writeText(
                        """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application /></manifest>"""
                    )
                }
            }

            fun measure(parallel: Boolean): Pair<Long, Int> {
                val arguments = mutableListOf("viewlintAll", "--rerun-tasks", "--stacktrace")
                if (parallel) arguments += "--parallel"
                val start = System.nanoTime()
                val result = GradleRunner.create()
                    .withGradleVersion("8.13")
                    .withProjectDir(projectDir)
                    .withPluginClasspath()
                    .withArguments(arguments)
                    .build()
                val elapsedMillis = (System.nanoTime() - start) / 1_000_000
                assertEquals(
                    "Every module should execute one ViewLint task. Output:\n${result.output}",
                    moduleCount,
                    result.tasks.count { task -> task.path.count { it == ':' } > 1 && task.path.endsWith(":viewlint") }
                )
                return elapsedMillis to result.tasks.size
            }

            val serial = measure(parallel = false)
            val parallel = measure(parallel = true)

            val report = File(
                System.getProperty("user.dir"),
                "build/reports/viewlint/m11-gradle-task-scale.json"
            )
            report.parentFile.mkdirs()
            report.writeText(
                """
                {
                  "schemaVersion": 1,
                  "benchmark": "gradle-task-level-parallelism",
                  "moduleCount": $moduleCount,
                  "gradleVersion": "8.13",
                  "serial": {
                    "wallTimeMs": ${serial.first},
                    "taskCount": ${serial.second}
                  },
                  "parallel": {
                    "wallTimeMs": ${parallel.first},
                    "taskCount": ${parallel.second}
                  },
                  "measurement": "Two forced-execution TestKit builds over the same synthetic 100-module project; first without --parallel, then with --parallel. Wall time includes GradleRunner invocation and build startup.",
                  "workerApiDecision": "No Worker API prototype is enabled by this benchmark. Compare task-level parallelism first; only prototype intra-task workers if profiling identifies a single-task bottleneck."
                }
                """.trimIndent()
            )
            println("M11_GRADLE_TASK_SCALE_REPORT=${report.absolutePath}")
            println(report.readText())
        } finally {
            projectDir.deleteRecursively()
        }
    }
}
