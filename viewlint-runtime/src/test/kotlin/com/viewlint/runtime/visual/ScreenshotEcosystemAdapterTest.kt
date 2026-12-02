package com.viewlint.runtime.visual

import com.viewlint.runtime.visual.importer.PaparazziScreenshotAdapter
import com.viewlint.runtime.visual.importer.RoborazziScreenshotAdapter
import com.viewlint.runtime.visual.importer.ScreenshotImportDeclaration
import com.viewlint.runtime.visual.importer.ScreenshotImportManifest
import com.viewlint.runtime.visual.importer.ScreenshotImportException
import com.viewlint.runtime.visual.importer.ScreenshotProducer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

class ScreenshotEcosystemAdapterTest {
    @Test fun paparazziImportCreatesCanonicalBaselineAndProvenance() {
        withFixture { _, source, destination ->
            val imported = PaparazziScreenshotAdapter().importBaselines(manifest(ScreenshotProducer.PAPARAZZI), source, destination)
            assertEquals(1, imported.size)
            assertEquals("tablet-landscape", imported.single().scenarioId)
            assertEquals("paparazzi", imported.single().producer.manifestValue)
            assertTrue(File(destination, "tablet-landscape.png").isFile)
            assertEquals("snapshots/home.png", imported.single().sourceRelativePath)
            assertEquals(16, imported.single().width)
            assertEquals(12, imported.single().height)
        }
    }

    @Test fun roborazziUsesSameCanonicalBaselineContract() {
        withFixture { _, source, destination ->
            val imported = RoborazziScreenshotAdapter().importBaselines(manifest(ScreenshotProducer.ROBORAZZI), source, destination)
            assertEquals("roborazzi", imported.single().producer.manifestValue)
            assertTrue(File(destination, "tablet-landscape.png").isFile)
        }
    }

    @Test fun rejectsPathTraversalAndDuplicateScenarioIds() {
        withFixture { _, source, destination ->
            assertImportFailure {
                PaparazziScreenshotAdapter().importBaselines(manifest(ScreenshotProducer.PAPARAZZI, "../outside.png"), source, destination)
            }
            val duplicate = ScreenshotImportManifest(
                1, ScreenshotProducer.PAPARAZZI, "1.0", "debug",
                listOf(
                    ScreenshotImportDeclaration("same", "snapshots/home.png"),
                    ScreenshotImportDeclaration("same", "snapshots/home.png")
                )
            )
            assertImportFailure { PaparazziScreenshotAdapter().importBaselines(duplicate, source, destination) }
            assertTrue("invalid batch must not leave a partial baseline", !File(destination, "same.png").exists())
        }
    }

    @Test fun rejectsProducerMismatchAndBadChecksum() {
        withFixture { _, source, destination ->
            assertImportFailure {
                PaparazziScreenshotAdapter().importBaselines(manifest(ScreenshotProducer.ROBORAZZI), source, destination)
            }
            assertImportFailure {
                PaparazziScreenshotAdapter().importBaselines(manifest(ScreenshotProducer.PAPARAZZI, hash = "0".repeat(64)), source, destination)
            }
        }
    }

    @Test fun rejectsInvalidPngAndSymlinkEscapes() {
        withFixture { root, source, destination ->
            File(source, "snapshots/not-image.png").writeText("not a png")
            assertImportFailure {
                PaparazziScreenshotAdapter().importBaselines(
                    manifest(ScreenshotProducer.PAPARAZZI, "snapshots/not-image.png"), source, destination
                )
            }
            val outside = File(root, "outside.png")
            ImageIO.write(BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB), "png", outside)
            val link = File(source, "snapshots/escape.png")
            Files.createSymbolicLink(link.toPath(), outside.toPath())
            assertImportFailure {
                PaparazziScreenshotAdapter().importBaselines(
                    manifest(ScreenshotProducer.PAPARAZZI, "snapshots/escape.png"), source, destination
                )
            }
            assertTrue(!File(destination, "tablet-landscape.png").exists())
        }
    }

    @Test fun preservesExistingBaselineUnlessOverwriteIsExplicit() {
        withFixture { _, source, destination ->
            val target = File(destination, "tablet-landscape.png")
            target.parentFile.mkdirs()
            target.writeText("existing")
            assertImportFailure {
                PaparazziScreenshotAdapter().importBaselines(manifest(ScreenshotProducer.PAPARAZZI), source, destination)
            }
            assertEquals("existing", target.readText())
            val imported = PaparazziScreenshotAdapter().importBaselines(
                manifest(ScreenshotProducer.PAPARAZZI), source, destination, overwriteExisting = true
            )
            assertTrue(imported.single().destination.length() > 0)
            assertTrue(target.readBytes().size > 8)
        }
    }

    private fun manifest(
        producer: ScreenshotProducer,
        path: String = "snapshots/home.png",
        hash: String? = null
    ) = ScreenshotImportManifest(
        1, producer, "1.0.0", "debug",
        listOf(ScreenshotImportDeclaration("tablet-landscape", path, hash))
    )

    private fun withFixture(block: (File, File, File) -> Unit) {
        val root = Files.createTempDirectory("viewlint-screenshot-import").toFile()
        try {
            val source = File(root, "producer").apply { mkdirs() }
            val snapshots = File(source, "snapshots").apply { mkdirs() }
            val image = BufferedImage(16, 12, BufferedImage.TYPE_INT_ARGB)
            ImageIO.write(image, "png", File(snapshots, "home.png"))
            block(root, source, File(root, "baselines"))
        } finally { root.deleteRecursively() }
    }

    private fun assertImportFailure(block: () -> Unit) {
        try { block(); throw AssertionError("Expected screenshot import failure.") }
        catch (_: ScreenshotImportException) { }
        catch (_: java.nio.file.FileAlreadyExistsException) { }
    }
}
