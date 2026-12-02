package com.viewlint.gradle

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

class VisualBaselineImportTaskTest {
    @Test fun explicitImportTaskImportsPaparazziBaseline() {
        withProject { project ->
            val producer = File(project, "producer/snapshots").apply { mkdirs() }
            ImageIO.write(BufferedImage(20, 10, BufferedImage.TYPE_INT_ARGB), "png", File(producer, "home.png"))
            File(project, "manifest.json").writeText(
                """{"schemaVersion":1,"producer":"paparazzi","producerVersion":"1.0.0","variant":"debug","artifacts":[{"scenarioId":"tablet-landscape","imagePath":"snapshots/home.png"}]}"""
            )
            configureImport(project)
            val result = runner(project, "viewlintImportVisualBaselines").build()
            assertTrue(result.output.contains("Imported 1 paparazzi screenshot baseline"))
            assertTrue(File(project, "baselines/tablet-landscape.png").isFile)
            assertTrue(File(project, "baselines/viewlint-imported-baselines.json").isFile)
        }
    }

    @Test fun importTaskIsNotWiredIntoStaticCheck() {
        withProject { project ->
            val result = runner(project, "check", "--dry-run").build()
            assertFalse(result.output.contains("viewlintImportVisualBaselines"))
        }
    }

    @Test fun taskRegistrationDoesNotRequireImportConfiguration() {
        withProject { project ->
            val result = runner(project, "tasks", "--all").build()
            assertTrue(result.output.contains("viewlintImportVisualBaselines"))
        }
    }

    private fun configureImport(project: File) {
        File(project, "build.gradle").appendText(
            """
            viewlintRuntimeConfig {
                visualBaselineImportManifest.set(layout.projectDirectory.file("manifest.json"))
                visualBaselineImportSourceDirectory.set(layout.projectDirectory.dir("producer"))
                visualBaselineDirectory.set(layout.projectDirectory.dir("baselines"))
            }
            """.trimIndent()
        )
    }

    private fun runner(project: File, vararg args: String): GradleRunner =
        GradleRunner.create().withProjectDir(project).withPluginClasspath().withArguments(*args)

    private fun withProject(block: (File) -> Unit) {
        val project = Files.createTempDirectory("viewlint-baseline-import-test").toFile()
        try {
            File(project, "settings.gradle").writeText("rootProject.name = 'viewlint-baseline-import-test'")
            File(project, "build.gradle").writeText(
                """
                // Apply the plugin implementation from TestKit's plugin-under-test classpath.
                // This avoids depending on generated plugin marker metadata in the fixture.
                apply plugin: com.viewlint.gradle.ViewlintPlugin
                """.trimIndent()
            )
            block(project)
        } finally {
            project.deleteRecursively()
        }
    }
}
