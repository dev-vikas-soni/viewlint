package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildFailure
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AndroidVariantIntegrationTest {

    @Test
    fun `supports AGP 8_13_2 with Gradle 8_13`() {
        verifyVariantIsolation(agpVersion = "8.13.2", gradleVersion = "8.13")
    }

    @Test
    fun `supports AGP 8_7_3 with Gradle 8_9`() {
        verifyVariantIsolation(agpVersion = "8.7.3", gradleVersion = "8.9")
    }


    @Test
    fun `supports Android library flavors and build types with variant isolated reports`() {
        val projectDir = Files.createTempDirectory("viewlint-android-library").toFile()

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
                rootProject.name = "viewlint-android-library"
                """.trimIndent()
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("com.android.library") version "8.13.2"
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    baselineFile = file("config/viewlint-baseline.txt")
                }

                android {
                    namespace = "com.example.viewlintlibrary"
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
            manifest.writeText("""<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application /></manifest>""")

            val result = GradleRunner.create()
                .withGradleVersion("8.13")
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            listOf("freeDebug", "freeRelease", "paidDebug", "paidRelease").forEach { variant ->
                val report = File(projectDir, "build/reports/viewlint/$variant/viewlint-report.json")
                assertTrue("Missing $variant report. Output:\n${result.output}", report.isFile)
                assertTrue("Report should identify $variant", report.readText().contains("\"name\": \"$variant\""))
            }

            val baseline = GradleRunner.create()
                .withGradleVersion("8.13")
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintBaseline", "--stacktrace")
                .build()
            assertTrue(baseline.output, baseline.output.contains("BUILD SUCCESSFUL"))
            listOf("freeDebug", "freeRelease", "paidDebug", "paidRelease").forEach { variant ->
                val file = File(projectDir, "config/viewlint-baseline-$variant.txt")
                assertTrue("Missing variant baseline $variant. Output:\n${baseline.output}", file.isFile)
            }

            val freeManifest = File(projectDir, "src/free/AndroidManifest.xml")
            freeManifest.parentFile.mkdirs()
            freeManifest.writeText(
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application><activity android:name=".FreeActivity" android:screenOrientation="portrait" /></application></manifest>"""
            )
            val diff = GradleRunner.create()
                .withGradleVersion("8.13")
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintBaselineDiff", "--stacktrace")
                .build()
            assertTrue(diff.output, diff.output.contains("baseline diff [freeDebug]"))
            assertTrue(diff.output, diff.output.contains("NEW FF001"))
            assertTrue(diff.output, diff.output.contains("baseline diff [paidDebug]"))

            val verify = GradleRunner.create()
                .withGradleVersion("8.13")
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintVerifyBaseline", "--stacktrace")
                .buildAndFail()
            assertTrue(verify.output, verify.output.contains("baseline verification failed"))
        } finally {
            projectDir.deleteRecursively()
        }
    }

    private fun verifyVariantIsolation(agpVersion: String, gradleVersion: String) {
        val projectDir = Files.createTempDirectory("viewlint-android-variants").toFile()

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
                rootProject.name = "viewlint-android-variants"
                """.trimIndent()
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("com.android.application") version "$agpVersion"
                    id("io.github.dev-vikas-soni.viewlint")
                }

                android {
                    namespace = "com.example.variantfixture"
                    compileSdk = 35

                    flavorDimensions += "api"
                    productFlavors {
                        create("legacy") {
                            dimension = "api"
                            targetSdk = 28
                        }
                        create("modern") {
                            dimension = "api"
                            targetSdk = 35
                        }
                    }
                }
                """.trimIndent()
            )

            writeManifest(
                projectDir,
                "src/main/AndroidManifest.xml",
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application /></manifest>"""
            )
            writeManifest(
                projectDir,
                "src/legacy/AndroidManifest.xml",
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application><activity android:name=".LegacyActivity" android:screenOrientation="portrait" /></application></manifest>"""
            )
            writeManifest(
                projectDir,
                "src/modern/AndroidManifest.xml",
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application><activity android:name=".ModernActivity" android:maxAspectRatio="2.4" android:resizeableActivity="false" /></application></manifest>"""
            )
            writeManifest(
                projectDir,
                "src/legacy/res/layout/legacy_screen.xml",
                """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="600dp" android:layout_height="match_parent" />"""
            )
            writeManifest(
                projectDir,
                "src/modern/res/layout/modern_screen.xml",
                """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="700dp" android:layout_height="match_parent" />"""
            )
            writeSource(
                projectDir,
                "src/legacy/java/com/example/LegacyScreen.kt",
                """package com.example\nimport androidx.compose.foundation.layout.Box\nimport androidx.compose.foundation.layout.width\nimport androidx.compose.foundation.layout.height\nimport androidx.compose.ui.Modifier\nimport androidx.compose.ui.unit.dp\n@Composable fun LegacyScreen() { Box(Modifier.width(600.dp).height(600.dp)) }"""
            )
            writeSource(
                projectDir,
                "src/modern/java/com/example/ModernScreen.kt",
                """package com.example\nimport androidx.compose.foundation.layout.Box\nimport androidx.compose.foundation.layout.width\nimport androidx.compose.foundation.layout.height\nimport androidx.compose.ui.Modifier\nimport androidx.compose.ui.unit.dp\n@Composable fun ModernScreen() { Box(Modifier.width(700.dp).height(700.dp)) }"""
            )

            val result = try {
                GradleRunner.create()
                    .withGradleVersion(gradleVersion)
                    .withProjectDir(projectDir)
                    .withPluginClasspath()
                    // Exercise the public aggregate task, not only individual variant tasks.
                    // It must schedule every variant and preserve each variant's isolated report.
                    .withArguments("viewlint", "--stacktrace")
                    .build()
            } catch (failure: UnexpectedBuildFailure) {
                throw AssertionError(
                    "Android variant fixture build failed. Full nested Gradle output:\n${failure.buildResult.output}",
                    failure
                )
            }

            val legacyReport = File(
                projectDir,
                "build/reports/viewlint/legacyDebug/viewlint-report.json"
            )
            val modernReport = File(
                projectDir,
                "build/reports/viewlint/modernDebug/viewlint-report.json"
            )

            assertTrue("Legacy report missing. Output:\n${result.output}", legacyReport.isFile)
            assertTrue("Modern report missing. Output:\n${result.output}", modernReport.isFile)

            val legacyJson = legacyReport.readText()
            val modernJson = modernReport.readText()

            assertTrue(legacyJson.contains(""""name": "legacyDebug""""))
            assertTrue(modernJson.contains(""""name": "modernDebug""""))
            assertTrue(legacyJson.contains(""""targetSdk": 28"""))
            assertTrue(modernJson.contains(""""targetSdk": 35"""))
            assertTrue(legacyJson.contains("src/main/AndroidManifest.xml"))
            assertTrue(legacyJson.contains("src/legacy/AndroidManifest.xml"))
            assertTrue(modernJson.contains("src/main/AndroidManifest.xml"))
            assertTrue(modernJson.contains("src/modern/AndroidManifest.xml"))
            assertTrue(legacyJson.contains("FF001"))
            assertTrue(!legacyJson.contains("FF002"))
            assertTrue(modernJson.contains("FF002"))
            assertTrue(!modernJson.contains("FF001"))
            assertTrue("Legacy report should include its own fixed-width layout", legacyJson.contains("legacy_screen.xml"))
            assertTrue("Legacy report must not include the modern layout", !legacyJson.contains("modern_screen.xml"))
            assertTrue("Modern report should include its own layout", modernJson.contains("modern_screen.xml"))
            assertTrue("Modern report must not include the legacy layout", !modernJson.contains("legacy_screen.xml"))
            assertTrue("Legacy report should include only its own Kotlin source", legacyJson.contains("LegacyScreen.kt"))
            assertTrue("Legacy report must not include modern Kotlin source", !legacyJson.contains("ModernScreen.kt"))
            assertTrue("Modern report should include only its own Kotlin source", modernJson.contains("ModernScreen.kt"))
            assertTrue("Modern report must not include legacy Kotlin source", !modernJson.contains("LegacyScreen.kt"))
        } finally {
            projectDir.deleteRecursively()
        }
    }

    private fun writeManifest(projectDir: File, path: String, content: String) {
        val file = File(projectDir, path)
        file.parentFile.mkdirs()
        file.writeText(content)
    }

    private fun writeSource(projectDir: File, path: String, content: String) {
        val file = File(projectDir, path)
        file.parentFile.mkdirs()
        file.writeText(content)
    }
}
