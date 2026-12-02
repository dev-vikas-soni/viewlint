package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildFailure
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AndroidVariantIntegrationTest {

    @Test
    fun `reports variant-specific merged manifests and source manifest provenance`() {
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
                    id("com.android.application") version "8.13.2"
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

            val result = try {
                GradleRunner.create()
                    .withGradleVersion("8.13")
                    .withProjectDir(projectDir)
                    .withPluginClasspath()
                    .withArguments(
                        "viewlintLegacyDebug",
                        "viewlintModernDebug",
                        "--stacktrace"
                    )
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
        } finally {
            projectDir.deleteRecursively()
        }
    }

    private fun writeManifest(projectDir: File, path: String, content: String) {
        val file = File(projectDir, path)
        file.parentFile.mkdirs()
        file.writeText(content)
    }
}
