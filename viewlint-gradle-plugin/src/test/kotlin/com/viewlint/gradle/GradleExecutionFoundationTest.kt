package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Integration coverage for the Gradle execution contract.
 *
 * These tests intentionally exercise real Gradle/AGP plugins through TestKit rather
 * than relying only on the adapter's fake model objects.
 */
class GradleExecutionFoundationTest {

    @Test
    fun `android library variants reuse configuration cache`() {
        val projectDir = Files.createTempDirectory("viewlint-android-cc").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """
                pluginManagement {
                    repositories {
                        google()
                        mavenCentral()
                        gradlePluginPortal()
                    }
                }
                dependencyResolutionManagement {
                    repositories {
                        google()
                        mavenCentral()
                    }
                }
                rootProject.name = "viewlint-android-cc-fixture"
                """.trimIndent()
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("com.android.library") version "8.13.2"
                    id("io.github.dev-vikas-soni.viewlint")
                }

                android {
                    namespace = "com.example.viewlintcc"
                    compileSdk = 35

                    flavorDimensions += "tier"
                    productFlavors {
                        create("free") { dimension = "tier" }
                        create("paid") { dimension = "tier" }
                    }
                    buildTypes {
                        getByName("debug")
                        getByName("release")
                    }
                }
                """.trimIndent()
            )
            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application /></manifest>"""
            )

            val first = runAndroidReport(projectDir)
            assertTrue(
                "First Android variant analysis should succeed:\n${first.output}",
                first.output.contains("BUILD SUCCESSFUL")
            )
            listOf("freeDebug", "freeRelease", "paidDebug", "paidRelease").forEach { variant ->
                assertTrue(
                    "Expected report for $variant after first run",
                    File(projectDir, "build/reports/viewlint/$variant/viewlint-report.json").isFile
                )
            }

            val second = runAndroidReport(projectDir)
            assertTrue(
                "Second Android variant analysis should succeed:\n${second.output}",
                second.output.contains("BUILD SUCCESSFUL")
            )
            assertTrue(
                "Expected Gradle to reuse the Android configuration cache. Output:\n${second.output}",
                second.output.contains("Reusing configuration cache")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `quality gate analysis artifact is deterministic across forced executions`() {
        val projectDir = Files.createTempDirectory("viewlint-deterministic-gate").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-deterministic-fixture""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                }
                """.trimIndent()
            )
            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity android:name=".MainActivity" android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            fun analyze(force: Boolean): String {
                val arguments = mutableListOf("viewlintAnalyze", "--configuration-cache", "--stacktrace")
                if (force) arguments += "--rerun-tasks"
                val result = GradleRunner.create()
                    .withProjectDir(projectDir)
                    .withPluginClasspath()
                    .withArguments(arguments)
                    .build()
                assertTrue(
                    "Analysis should succeed:\n${result.output}",
                    result.output.contains("BUILD SUCCESSFUL")
                )
                val artifact = File(projectDir, "build/intermediates/viewlint/gate-input/project.json")
                assertTrue("Expected versioned quality-gate input artifact", artifact.isFile)
                return artifact.readText()
            }

            val first = analyze(force = true)
            val second = analyze(force = true)

            assertEquals(
                "The semantic quality-gate artifact must not include timestamps or checkout-specific paths",
                first,
                second
            )
            assertTrue(
                "The quality-gate artifact must not leak the temporary checkout path",
                !first.contains(projectDir.absolutePath)
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `groovy dsl analysis reuses configuration cache`() {
        val projectDir = Files.createTempDirectory("viewlint-groovy-cc").toFile()

        try {
            File(projectDir, "settings.gradle").writeText(
                "rootProject.name = 'viewlint-groovy-cc-fixture'"
            )
            File(projectDir, "build.gradle").writeText(
                """
                plugins {
                    id 'io.github.dev-vikas-soni.viewlint'
                }

                viewlint {
                    reportFormats = ['json']
                    runOnCheck = false
                }
                """.trimIndent()
            )
            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application /></manifest>"""
            )

            fun runReport() = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--configuration-cache", "--stacktrace")
                .build()

            val first = runReport()
            assertTrue("Initial Groovy DSL build should succeed:\n${first.output}", first.output.contains("BUILD SUCCESSFUL"))
            val second = runReport()
            assertTrue("Groovy DSL build should succeed with configuration cache:\n${second.output}", second.output.contains("BUILD SUCCESSFUL"))
            assertTrue(
                "Expected configuration-cache reuse for Groovy DSL. Output:\n${second.output}",
                second.output.contains("Reusing configuration cache")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `quality gate task restores from build cache across relocated checkouts`() {
        val firstProject = Files.createTempDirectory("viewlint-cache-checkout-a").toFile()
        val secondProject = Files.createTempDirectory("viewlint-cache-checkout-b").toFile()
        val cacheDirectory = Files.createTempDirectory("viewlint-shared-build-cache").toFile()

        fun prepare(projectDir: File) {
            val cachePath = cacheDirectory.absolutePath.replace("\\", "\\\\")
            File(projectDir, "settings.gradle.kts").writeText(
                """
                buildCache {
                    local {
                        directory = file("$cachePath")
                    }
                }
                rootProject.name = "viewlint-build-cache-fixture"
                """.trimIndent()
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                }
                """.trimIndent()
            )
            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity android:name=".MainActivity" android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )
        }

        try {
            prepare(firstProject)
            prepare(secondProject)

            val first = GradleRunner.create()
                .withGradleVersion("8.13")
                .withProjectDir(firstProject)
                .withPluginClasspath()
                .withArguments("viewlintQualityGateProject", "--build-cache", "--stacktrace")
                .build()
            assertTrue("First build should execute the quality gate:\\n${first.output}", first.output.contains("BUILD SUCCESSFUL"))
            assertTrue(
                "First build should not be restored from an empty cache",
                !first.output.contains(":viewlintQualityGateProject FROM-CACHE")
            )
            val firstResult = File(firstProject, "build/intermediates/viewlint/quality-gate/project.txt")
            assertTrue("First quality-gate result should exist", firstResult.isFile)
            val expectedResult = firstResult.readText()

            val second = GradleRunner.create()
                .withGradleVersion("8.13")
                .withProjectDir(secondProject)
                .withPluginClasspath()
                .withArguments("viewlintQualityGateProject", "--build-cache", "--stacktrace")
                .build()
            assertTrue("Second build should succeed:\\n${second.output}", second.output.contains("BUILD SUCCESSFUL"))
            assertTrue(
                "Quality-gate evaluation should be restored from the shared local build cache. Output:\\n${second.output}",
                second.output.contains(":viewlintQualityGateProject FROM-CACHE")
            )

            val secondResult = File(secondProject, "build/intermediates/viewlint/quality-gate/project.txt")
            assertTrue("Restored quality-gate result should exist", secondResult.isFile)
            assertEquals("Restored quality-gate result must be byte-identical", expectedResult, secondResult.readText())
        } finally {
            firstProject.deleteRecursively()
            secondProject.deleteRecursively()
            cacheDirectory.deleteRecursively()
        }
    }

    private fun runAndroidReport(projectDir: File) = GradleRunner.create()
        .withGradleVersion("8.13")
        .withProjectDir(projectDir)
        .withPluginClasspath()
        .withArguments("viewlintReport", "--configuration-cache", "--stacktrace")
        .build()
}
