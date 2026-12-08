package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ViewlintPluginTest {

    @Test
    fun `detects portrait orientation restriction and aspect ratio restriction`() {
        val projectDir = Files.createTempDirectory("viewlint-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-fixture""""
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

            val manifest = File(
                projectDir,
                "src/main/AndroidManifest.xml"
            )

            manifest.parentFile.mkdirs()

            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                        <activity
                            android:name=".DetailActivity"
                            android:maxAspectRatio="2.4" />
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
                "Expected FF001 finding in output:\n${result.output}",
                result.output.contains("FF001")
            )

            assertTrue(
                "Expected FF002 finding in output:\n${result.output}",
                result.output.contains("FF002")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `runs automatically through check task`() {
        val projectDir = Files.createTempDirectory("viewlint-check-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-check-fixture""""
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                """.trimIndent()
            )

            val manifest = File(
                projectDir,
                "src/main/AndroidManifest.xml"
            )

            manifest.parentFile.mkdirs()

            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("check", "--stacktrace")
                .build()

            assertTrue(
                "Expected viewlint task execution during check:\n${result.output}",
                result.output.contains(":viewlint")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `supports configuration cache`() {
        val projectDir = Files.createTempDirectory("viewlint-cc-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-cc-fixture""""
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                """.trimIndent()
            )

            val manifest = File(
                projectDir,
                "src/main/AndroidManifest.xml"
            )

            manifest.parentFile.mkdirs()

            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="unspecified" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            // The first invocation stores the cache; the second must explicitly reuse it.
            val result1 = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("check", "--configuration-cache", "--stacktrace")
                .build()
            assertTrue(
                "Initial configuration-cache build should succeed:\\n${result1.output}",
                result1.output.contains("BUILD SUCCESSFUL")
            )

            val result2 = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("check", "--configuration-cache", "--stacktrace")
                .build()
            assertTrue(
                "Second invocation must reuse the configuration cache:\\n${result2.output}",
                result2.output.contains("Reusing configuration cache")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `generates json and html reports and enforces quality gate`() {
        val projectDir = Files.createTempDirectory("viewlint-report-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-report-fixture""""
            )

            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json", "html", "sarif")
                    failOn = "WARNING"
                }
                """.trimIndent()
            )

            val manifest = File(
                projectDir,
                "src/main/AndroidManifest.xml"
            )

            manifest.parentFile.mkdirs()

            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlint", "--stacktrace")
                .buildAndFail() // Expect failure because failOn = "WARNING" and portrait restriction is WARNING

            assertTrue(
                "Expected quality gate failure message:\n${result.output}",
                result.output.contains("Viewlint aggregate quality gate failed")
            )

            val jsonReport = File(projectDir, "build/reports/viewlint/viewlint-report.json")
            val htmlReport = File(projectDir, "build/reports/viewlint/viewlint-report.html")
            val sarifReport = File(projectDir, "build/reports/viewlint/viewlint-report.sarif")

            assertTrue("JSON report should exist", jsonReport.exists())
            assertTrue("HTML report should exist", htmlReport.exists())
            assertTrue("SARIF report should exist", sarifReport.exists())

            assertTrue("JSON contains FF001", jsonReport.readText().contains("FF001"))
            assertTrue("HTML contains FF001", htmlReport.readText().contains("FF001"))
            assertTrue("SARIF contains FF001", sarifReport.readText().contains("FF001"))
        } finally {
            projectDir.deleteRecursively()
        }
    }
    @Test
    fun `report task does not enforce quality gate but dedicated gate task does`() {
        val projectDir = Files.createTempDirectory("viewlint-task-ownership-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-task-ownership-fixture""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                    failOn = "WARNING"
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

            val reportResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue("Report task should complete without enforcing the gate:\n${reportResult.output}", reportResult.output.contains("BUILD SUCCESSFUL"))
            assertTrue("Authoritative analysis should produce one report", File(projectDir, "build/reports/viewlint/viewlint-report.json").isFile)

            val gateResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintQualityGate", "--stacktrace")
                .buildAndFail()

            assertTrue("Dedicated gate task should enforce the configured policy:\n${gateResult.output}", gateResult.output.contains("Viewlint aggregate quality gate failed"))

            val recoveryResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue("Report generation should recover after a gate failure:\n${recoveryResult.output}", recoveryResult.output.contains("BUILD SUCCESSFUL"))
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `parallel multi module reports are up to date on second invocation`() {
        val projectDir = Files.createTempDirectory("viewlint-parallel-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """
                rootProject.name = "viewlint-parallel-fixture"
                include(":app", ":library")
                """.trimIndent()
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                subprojects {
                    apply(plugin = "io.github.dev-vikas-soni.viewlint")
                }
                """.trimIndent()
            )

            listOf("app", "library").forEach { module ->
                val moduleDir = File(projectDir, module)
                assertTrue("Could not create module directory: $module", moduleDir.mkdirs())
                File(moduleDir, "build.gradle.kts").writeText("")
                val manifest = File(moduleDir, "src/main/AndroidManifest.xml")
                manifest.parentFile.mkdirs()
                manifest.writeText(
                    """
                    <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                        <application />
                    </manifest>
                    """.trimIndent()
                )
            }

            val first = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments(":app:viewlintReport", ":library:viewlintReport", "--parallel", "--stacktrace")
                .build()

            assertTrue("Parallel consumer build should succeed:\n${first.output}", first.output.contains("BUILD SUCCESSFUL"))
            assertTrue("App report missing", File(projectDir, "app/build/reports/viewlint/viewlint-report.json").isFile)
            assertTrue("Library report missing", File(projectDir, "library/build/reports/viewlint/viewlint-report.json").isFile)

            val second = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments(":app:viewlintReport", ":library:viewlintReport", "--parallel", "--stacktrace")
                .build()

            assertTrue("App analysis should be up-to-date:\n${second.output}", second.output.contains(":app:viewlintAnalyze UP-TO-DATE"))
            assertTrue("Library analysis should be up-to-date:\n${second.output}", second.output.contains(":library:viewlintAnalyze UP-TO-DATE"))
        } finally {
            projectDir.deleteRecursively()
        }
    }


    @Test
    fun `quality gate rejects malformed result artifacts instead of passing silently`() {
        val projectDir = Files.createTempDirectory("viewlint-malformed-gate-result").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-malformed-gate-result""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                }

                tasks.register("corruptViewlintGateResult") {
                    dependsOn("viewlintQualityGateProject")
                    doLast {
                        file("build/intermediates/viewlint/quality-gate/project.txt")
                            .also { it.parentFile.mkdirs() }
                            .writeText("project\nnot-a-boolean\n")
                    }
                }

                tasks.named("viewlintAggregateQualityGate") {
                    dependsOn("corruptViewlintGateResult")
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

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintQualityGate", "--stacktrace")
                .buildAndFail()

            assertTrue(
                "Malformed gate artifact must fail with a clear diagnostic:\n" + result.output,
                result.output.contains("Viewlint quality-gate result is malformed")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `viewlintReport succeeds when quality gate policy fails`() {
        val projectDir = Files.createTempDirectory("viewlint-report-only-policy").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-report-only-policy""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                    failOn = "WARNING"
                }
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity android:name=".MainActivity" android:screenOrientation="portrait"/>
                    </application>
                </manifest>
                """.trimIndent()
            )

            val reportResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue(
                "viewlintReport must succeed even when quality gate policy is violated:\n${reportResult.output}",
                reportResult.output.contains("BUILD SUCCESSFUL")
            )
            assertTrue(
                "JSON report should be generated",
                File(projectDir, "build/reports/viewlint/viewlint-report.json").isFile
            )
            assertTrue(
                "Gate input artifact should be generated",
                File(projectDir, "build/intermediates/viewlint/gate-input/project.json").isFile
            )

            val gateResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintQualityGate", "--stacktrace")
                .buildAndFail()

            assertTrue(
                "viewlintQualityGate must fail when quality gate policy is violated:\n${gateResult.output}",
                gateResult.output.contains("Viewlint aggregate quality gate failed")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `quality gate rejects malformed input artifact`() {
        val projectDir = Files.createTempDirectory("viewlint-malformed-gate-input").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-malformed-gate-input""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                }

                tasks.register("corruptGateInput") {
                    dependsOn("viewlintAnalyze")
                    doLast {
                        file("build/intermediates/viewlint/gate-input/project.json")
                            .writeText("corrupt-invalid-json")
                    }
                }

                tasks.named("viewlintQualityGateProject") {
                    dependsOn("corruptGateInput")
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

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintQualityGate", "--stacktrace")
                .buildAndFail()

            assertTrue(
                "Malformed gate input artifact must fail with a clear diagnostic:\n" + result.output,
                result.output.contains("Viewlint quality-gate input is malformed")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `does not discover manifests outside declared source inputs`() {
        val projectDir = Files.createTempDirectory("viewlint-declared-inputs-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-declared-inputs-fixture""""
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

            // This resembles a nested project or an unrelated source tree. It is
            // deliberately outside the root project's declared src/** file tree.
            val undeclaredManifest = File(
                projectDir,
                "nested-module/src/main/AndroidManifest.xml"
            )
            undeclaredManifest.parentFile.mkdirs()
            undeclaredManifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity
                            android:name=".NestedActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue(
                "Undeclared nested manifest must not affect root project analysis:\\n${result.output}",
                !result.output.contains("FF001")
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `baseline is generated only by the explicit baseline task`() {
        val projectDir = Files.createTempDirectory("viewlint-baseline-task-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-baseline-task-fixture""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    baselineFile = "config/viewlint-baseline.txt"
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
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val baseline = File(projectDir, "config/viewlint-baseline.txt")
            val reportResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue(
                "A report-only run must not create or mutate the baseline",
                !baseline.exists()
            )
            val report = File(projectDir, "build/reports/viewlint/viewlint-report.json")
            assertTrue("Expected report to include FF001. Output:\n${reportResult.output}", report.isFile && report.readText().contains("FF001"))

            val baselineResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintBaseline", "--stacktrace")
                .build()

            assertTrue(
                "Expected explicit baseline task to execute:\\n${baselineResult.output}",
                baseline.exists()
            )
            val baselineLines = baseline.readLines().filter { it.isNotBlank() }
            assertTrue("Expected the version 2 baseline header", baselineLines.firstOrNull() == "# viewlint-baseline v2")
            assertTrue("Expected a SHA-256 fingerprint for the FF001 report finding", baselineLines.drop(1).any { it.matches(Regex("[a-f0-9]{64}")) })
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun `legacy scalar DSL remains compatible with managed extension properties`() {
        val projectDir = Files.createTempDirectory("viewlint-managed-dsl-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-managed-dsl-fixture""""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    enabled = true
                    runOnCheck = false
                    reportFormats = listOf("json")
                    outputDir = "custom/reports"
                    failOn = "NEVER"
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
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue("Legacy DSL should configure managed properties:\\n${result.output}", result.output.contains("BUILD SUCCESSFUL"))
            assertTrue("Configured outputDir should be honored", File(projectDir, "custom/reports/viewlint-report.json").isFile)
            assertTrue("Default output directory should remain unused", !File(projectDir, "build/reports/viewlint/viewlint-report.json").exists())
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun outputDirAcceptsProviderBackedBuildDirectory() {
        val projectDir = Files.createTempDirectory("viewlint-provider-output-test").toFile()

        try {
            File(projectDir, "settings.gradle.kts").writeText(
                "rootProject.name = \"viewlint-provider-output-fixture\""
            )
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }

                viewlint {
                    reportFormats = listOf("json")
                    outputDir = layout.buildDirectory.dir("custom/reports")
                }
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue("Provider-valued outputDir should configure successfully:\\n${result.output}", result.output.contains("BUILD SUCCESSFUL"))
            assertTrue(
                "Provider-valued outputDir should be honored",
                File(projectDir, "build/custom/reports/viewlint-report.json").isFile
            )
            assertTrue(
                "Default output directory should remain unused",
                !File(projectDir, "build/reports/viewlint/viewlint-report.json").exists()
            )
        } finally {
            projectDir.deleteRecursively()
        }
    }
    @Test
    fun `analysis artifact is independent of checkout absolute path`() {
        val firstProject = Files.createTempDirectory("viewlint-relocation-one").toFile()
        val secondProject = Files.createTempDirectory("viewlint-relocation-two").toFile()

        fun prepareFixture(projectDir: File) {
            File(projectDir, "settings.gradle.kts").writeText(
                """rootProject.name = "viewlint-relocation-fixture""""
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
                        <activity
                            android:name=".MainActivity"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )
        }

        try {
            prepareFixture(firstProject)
            prepareFixture(secondProject)

            listOf(firstProject, secondProject).forEach { projectDir ->
                val result = GradleRunner.create()
                    .withProjectDir(projectDir)
                    .withPluginClasspath()
                    .withArguments("viewlintAnalyze", "--stacktrace")
                    .build()

                assertTrue("Analysis should succeed in ${projectDir.absolutePath}:\\n${result.output}", result.output.contains("BUILD SUCCESSFUL"))
            }

            val firstArtifact = File(firstProject, "build/intermediates/viewlint/gate-input/project.json").readText()
            val secondArtifact = File(secondProject, "build/intermediates/viewlint/gate-input/project.json").readText()

            assertEquals(
                "Relocating an identical checkout must not introduce machine-specific paths into the analysis artifact",
                firstArtifact,
                secondArtifact
            )
        } finally {
            firstProject.deleteRecursively()
            secondProject.deleteRecursively()
        }
    }

    @Test
    fun `baseline diff and verify tasks detect only new findings`() {
        val projectDir = Files.createTempDirectory("viewlint-baseline-workflow").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "viewlint-baseline-workflow"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    reportFormats = listOf("json", "sarif")
                    baselineFile = "viewlint-baseline.txt"
                }
                """.trimIndent()
            )
            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity android:name=".MainActivity" android:screenOrientation="portrait" android:resizeableActivity="false" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val generated = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintBaseline", "--stacktrace")
                .build()
            assertTrue(generated.output, generated.output.contains("BUILD SUCCESSFUL"))
            assertTrue(File(projectDir, "viewlint-baseline.txt").isFile)

            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application>
                        <activity android:name=".MainActivity"
                            android:screenOrientation="portrait"
                            android:resizeableActivity="false"
                            android:maxAspectRatio="2.4" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val diff = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintBaselineDiff", "--stacktrace")
                .build()
            assertTrue(diff.output, diff.output.contains("NEW FF002"))
            assertTrue(diff.output, diff.output.contains("Existing:"))

            val verify = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintVerifyBaseline", "--stacktrace")
                .buildAndFail()
            assertTrue(verify.output, verify.output.contains("baseline verification failed"))
            assertTrue(verify.output, verify.output.contains("1 new finding"))
        } finally {
            projectDir.deleteRecursively()
        }
    }


    @Test
    fun `publishes structured source linked Gradle problems when reporter API is available`() {
        val projectDir = Files.createTempDirectory("viewlint-problems-api").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "viewlint-problems-api"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    reportFormats = listOf("json")
                    problemsApiEnabled = true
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

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--warning-mode=all", "--stacktrace")
                .build()

            assertTrue(result.output, result.output.contains("BUILD SUCCESSFUL"))
            val problemsReport = File(projectDir, "build/reports/problems/problems-report.html")
            assertTrue("Gradle Problems report should contain the structured ViewLint finding", problemsReport.isFile)
            assertTrue(problemsReport.readText().contains("FF001"))
        } finally {
            projectDir.deleteRecursively()
        }
    }


    @Test
    fun `falls back cleanly when Gradle Problems reporter accessor is unavailable`() {
        val projectDir = Files.createTempDirectory("viewlint-problems-fallback").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "viewlint-problems-fallback"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    reportFormats = listOf("json", "sarif")
                    problemsApiEnabled = true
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

            val result = GradleRunner.create()
                .withGradleVersion("8.9")
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue(result.output, result.output.contains("BUILD SUCCESSFUL"))
            val sarif = File(projectDir, "build/reports/viewlint/viewlint-report.sarif")
            assertTrue(sarif.isFile)
            assertTrue(sarif.readText().contains("FF001"))
        } finally {
            projectDir.deleteRecursively()
        }
    }


    @Test
    fun `XML tools ignore suppresses descendant findings but keeps audit evidence`() {
        val projectDir = Files.createTempDirectory("viewlint-xml-suppression").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "viewlint-xml-suppression"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.dev-vikas-soni.viewlint")
                }
                viewlint {
                    reportFormats = listOf("json", "html", "sarif")
                }
                """.trimIndent()
            )
            val layout = File(projectDir, "src/main/res/layout/screen.xml")
            layout.parentFile.mkdirs()
            layout.writeText(
                """
                <LinearLayout
                    xmlns:android="http://schemas.android.com/apk/res/android"
                    xmlns:tools="http://schemas.android.com/tools"
                    xmlns:viewlint="https://viewlint.dev/schema"
                    tools:ignore="FF004"
                    viewlint:reason="Legacy child's sizing pending redesign"
                    viewlint:expires="2027-03-31"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent">
                    <View
                        android:layout_width="320dp"
                        android:layout_height="320dp" />
                </LinearLayout>
                """.trimIndent()
            )

            val manifest = File(projectDir, "src/main/AndroidManifest.xml")
            manifest.parentFile.mkdirs()
            manifest.writeText(
                """
                <manifest xmlns:android="http://schemas.android.com/apk/res/android"
                    xmlns:tools="http://schemas.android.com/tools"
                    xmlns:viewlint="https://viewlint.dev/schema">
                    <application>
                        <activity
                            android:name=".MainActivity"
                            tools:ignore="FF001"
                            viewlint:reason="Legacy orientation migration"
                            viewlint:expires="2027-03-31"
                            android:screenOrientation="portrait" />
                    </application>
                </manifest>
                """.trimIndent()
            )

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("viewlintReport", "--stacktrace")
                .build()

            assertTrue(result.output, result.output.contains("BUILD SUCCESSFUL"))
            val json = File(projectDir, "build/reports/viewlint/viewlint-report.json").readText()
            val html = File(projectDir, "build/reports/viewlint/viewlint-report.html").readText()
            val sarif = File(projectDir, "build/reports/viewlint/viewlint-report.sarif").readText()
            assertTrue(json, json.contains("\"suppressedCount\": 2"))
            assertTrue(json, json.contains("\"suppressedFindings\""))
            assertTrue(json, json.contains("Legacy child's sizing pending redesign"))
            assertTrue(json, json.contains("Legacy orientation migration"))
            assertTrue(html, html.contains("Suppression audit"))
            assertTrue(sarif, sarif.contains("\"status\": \"accepted\""))
            assertTrue(sarif, sarif.contains("FF004"))
            assertTrue(sarif, sarif.contains("FF001"))
            assertTrue(sarif, sarif.contains("\"startLine\": 10"))
        } finally {
            projectDir.deleteRecursively()
        }
    }

}