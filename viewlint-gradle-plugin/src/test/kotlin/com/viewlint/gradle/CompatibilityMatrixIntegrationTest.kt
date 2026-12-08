package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CompatibilityMatrixIntegrationTest {

    @Test
    fun `android library project compatibility`() {
        val projectDir = Files.createTempDirectory("viewlint-lib-compat").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "lib-compat-fixture""""
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    problemsApiEnabled.set(false)
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".LibActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .build()

            assertTrue(
                "Expected FF001 in library compatibility test:\n${result.output}",
                result.output.contains("FF001")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `non-kotlin project compatibility`() {
        val projectDir = Files.createTempDirectory("viewlint-nokotlin-compat").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "nokotlin-compat-fixture""""
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    problemsApiEnabled = false
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".JavaActivity"
                            android:maxAspectRatio="2.1" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .build()

            assertTrue(
                "Expected FF002 in non-kotlin project compatibility test:\n${result.output}",
                result.output.contains("FF002")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `multi-module project compatibility`() {
        val rootDir = Files.createTempDirectory("viewlint-multimodule").toFile()

        try {
            File(rootDir, "settings.gradle.kts").writeText(
                """
                rootProject.name = "multimodule-fixture"
                include(":app", ":feature")
                """.trimIndent()
            )

            File(rootDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint") apply false
                }
                """.trimIndent()
            )

            val appDir = File(rootDir, "app")
            appDir.mkdirs()
            File(appDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    problemsApiEnabled = false
                }
                """.trimIndent()
            )
            File(appDir, "src/main/AndroidManifest.xml").apply {
                parentFile.mkdirs()
                writeText(
                    """
                    <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                        <application>
                            <activity android:name=".AppActivity" android:screenOrientation="portrait" />
                        </application>
                    </manifest>
                    """.trimIndent()
                )
            }

            val featureDir = File(rootDir, "feature")
            featureDir.mkdirs()
            File(featureDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    problemsApiEnabled = false
                }
                """.trimIndent()
            )
            File(featureDir, "src/main/AndroidManifest.xml").apply {
                parentFile.mkdirs()
                writeText(
                    """
                    <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                        <application>
                            <activity android:name=".FeatureActivity" android:maxAspectRatio="2.0" />
                        </application>
                    </manifest>
                    """.trimIndent()
                )
            }

            val result = GradleRunner.create()
                .withProjectDir(rootDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .build()

            assertTrue(
                "Expected FF001 in multi-module app:\n${result.output}",
                result.output.contains("FF001")
            )
            assertTrue(
                "Expected FF002 in multi-module feature:\n${result.output}",
                result.output.contains("FF002")
            )
        } finally {
            rootDir.deleteRecursively()
        }
    }

    @Test
    fun `groovy dsl application project compatibility`() {
        val projectDir = Files.createTempDirectory("viewlint-groovy-compat").toFile()

        try {
            File(projectDir, "settings.gradle").writeText(
                """rootProject.name = 'groovy-compat-fixture'"""
            )

            File(projectDir, "build.gradle").writeText(
                """
                plugins {
                    id 'io.github.dev-vikas-soni.viewlint'
                }
                viewlint {
                    problemsApiEnabled.set(false)
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".GroovyActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .build()

            assertTrue(
                "Expected FF001 in Groovy DSL compatibility test:\n${result.output}",
                result.output.contains("FF001")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }
}
