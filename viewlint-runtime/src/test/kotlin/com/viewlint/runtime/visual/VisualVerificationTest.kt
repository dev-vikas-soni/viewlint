package com.viewlint.runtime.visual

import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import org.junit.Assert.*
import org.junit.Test

class VisualVerificationTest {
    @Test fun `identical screenshots pass with zero threshold`() {
        val directory = Files.createTempDirectory("viewlint-visual-test").toFile()
        try {
            val baseline = File(directory, "baseline.png"); val actual = File(directory, "actual.png")
            val image = BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB)
            ImageIO.write(image, "png", baseline); ImageIO.write(image, "png", actual)
            val result = DeterministicScreenshotComparator().compare(baseline, actual)
            assertEquals(VisualComparisonStatus.MATCHED, result.status); assertEquals(0L, result.changedPixels)
        } finally { directory.deleteRecursively() }
    }
    @Test fun `changed pixels are counted deterministically`() {
        val directory = Files.createTempDirectory("viewlint-visual-diff").toFile()
        try {
            val baseline = File(directory, "baseline.png"); val actual = File(directory, "actual.png")
            ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB), "png", baseline)
            val changed = BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB).apply { setRGB(1, 1, 0xffffffff.toInt()) }
            ImageIO.write(changed, "png", actual)
            val result = DeterministicScreenshotComparator().compare(baseline, actual)
            assertEquals(1L, result.changedPixels); assertEquals(0.25, result.changedPixelRatio, 0.0)
            assertEquals(VisualComparisonStatus.DIFFERENT, result.status)
        } finally { directory.deleteRecursively() }
    }
    @Test fun `hierarchy parser preserves runtime identifiers`() {
        val file = Files.createTempFile("viewlint-hierarchy", ".xml").toFile()
        try {
            file.writeText("""<hierarchy><node class="android.widget.Button" resource-id="app:id/save" text="Save" clickable="true" bounds="[0,0][20,20]" /></hierarchy>""")
            val node = RuntimeHierarchyParser().parse(file).nodes.single()
            assertEquals("app:id/save", node.resourceId); assertEquals("Save", node.text); assertEquals(true, node.clickable)
        } finally { file.delete() }
    }
    @Test fun `source anchors require unique runtime matches`() {
        val hierarchy = RuntimeHierarchy(listOf(RuntimeHierarchyNode(0, "android.widget.Button", "app:id/submit", "Submit", null, "[0,0][10,10]", true, false)))
        val result = SourceRuntimeCorrelator().correlate(
            listOf(StaticSourceAnchor("FF001", "src/main/res/layout/main.xml", 12, resourceId = "app:id/submit")), hierarchy
        ).single()
        assertEquals(CorrelationConfidence.HIGH, result.confidence); assertEquals(0, result.runtimeNodeIndex)
    }
}
