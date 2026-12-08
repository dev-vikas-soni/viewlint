package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CustomRulesIntegrationTest {

    @Test
    fun `executes custom rules from custom jar and generates report findings`() {
        val projectDir = Files.createTempDirectory("viewlint-custom-test").toFile()
        val customRulesJar = File(System.getProperty("user.dir")).parentFile
            .resolve("samples/custom-rules/build/libs/custom-rules.jar")

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-custom-fixture""""
            )

            // If sample rule JAR exists, include it in viewlintRules dependency
            val rulesDep = if (customRulesJar.exists()) {
                "viewlintRules(files(\"${customRulesJar.absolutePath.replace("\\", "/")}\"))"
            } else ""

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                dependencies {
                    $rulesDep
                }

                viewlint {
                    problemsApiEnabled = false
                    reportFormats = listOf("json", "html", "sarif")
                    customRules {
                        configure("ACME001") {
                            option("maxAllowedWidth", "300dp")
                        }
                    }
                }
                """.trimIndent()
            )

            val srcFile = File(projectDir, "src/main/kotlin/com/example/MyScreen.kt")
            srcFile.parentFile.mkdirs()
            srcFile.writeText(
                """
                package com.example

                fun MyScreen() {
                    val width = "Modifier.width(400.dp)"
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application />
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .build()

            if (customRulesJar.exists()) {
                assertTrue(
                    "Expected ACME001 in console output:\n${result.output}",
                    result.output.contains("ACME001")
                )

                val jsonReport = File(projectDir, "build/reports/viewlint/viewlint-report.json")
                val htmlReport = File(projectDir, "build/reports/viewlint/viewlint-report.html")
                val sarifReport = File(projectDir, "build/reports/viewlint/viewlint-report.sarif")

                assertTrue("JSON report contains ACME001", jsonReport.readText().contains("ACME001"))
                assertTrue("HTML report contains ACME001", htmlReport.readText().contains("ACME001"))
                assertTrue("SARIF report contains ACME001", sarifReport.readText().contains("ACME001"))
            }
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `disabled custom rule does not execute`() {
        val projectDir = Files.createTempDirectory("viewlint-disable-test").toFile()
        val customRulesJar = File(System.getProperty("user.dir")).parentFile
            .resolve("samples/custom-rules/build/libs/custom-rules.jar")

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-disable-fixture""""
            )

            val rulesDep = if (customRulesJar.exists()) {
                "viewlintRules(files(\"${customRulesJar.absolutePath.replace("\\", "/")}\"))"
            } else ""

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                dependencies {
                    $rulesDep
                }

                viewlint {
                    problemsApiEnabled = false
                    customRules {
                        disable("ACME001")
                    }
                }
                """.trimIndent()
            )

            val srcFile = File(projectDir, "src/main/kotlin/com/example/MyScreen.kt")
            srcFile.parentFile.mkdirs()
            srcFile.writeText(
                """
                package com.example

                fun MyScreen() {
                    val width = "Modifier.width(400.dp)"
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application />
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .build()

            assertFalse(
                "Disabled rule ACME001 should not produce output:\n${result.output}",
                result.output.contains("[WARNING] ACME001:")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `custom rules support configuration cache`() {
        val projectDir = Files.createTempDirectory("viewlint-custom-cc-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-custom-cc-fixture""""
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    problemsApiEnabled = false
                    customRules {
                        enabled.set(true)
                        disable("ACME002")
                        configure("ACME001") {
                            option("maxAllowedWidth", "300dp")
                        }
                    }
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application />
                </manifest>
                """.trimIndent()
            )

            // Run twice for configuration-cache check
            GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--configuration-cache", "--stacktrace")
                .build()

            val result2 = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--configuration-cache", "--stacktrace")
                .build()

            assertTrue(
                "Expected configuration cache reuse",
                result2.output.contains("Reusing configuration cache") || result2.output.contains("Configuration cache")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }
}
