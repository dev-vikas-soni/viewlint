package com.viewlint.runtime.visual

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

class DeterministicScreenshotComparator {
    fun compare(baseline: File, actual: File, config: VisualDiffConfig = VisualDiffConfig()): VisualComparison {
        if (!baseline.isFile || !actual.isFile) return VisualComparison(
            VisualComparisonStatus.BASELINE_MISSING, null, null, 0, 0, 0.0, message = "Baseline or actual screenshot is missing"
        )
        val expected = ImageIO.read(baseline) ?: return VisualComparison(
            VisualComparisonStatus.CAPTURE_FAILED, null, null, 0, 0, 0.0, message = "Baseline is not a readable image"
        )
        val observed = ImageIO.read(actual) ?: return VisualComparison(
            VisualComparisonStatus.CAPTURE_FAILED, null, null, 0, 0, 0.0, message = "Actual screenshot is not a readable image"
        )
        if (expected.width != observed.width || expected.height != observed.height) return VisualComparison(
            VisualComparisonStatus.DIMENSION_MISMATCH, observed.width, observed.height, 0,
            expected.width.toLong() * expected.height, 1.0,
            message = "Image dimensions differ: ${expected.width}x${expected.height} vs ${observed.width}x${observed.height}"
        )
        val width = expected.width
        val height = expected.height
        val changed = BooleanArray(width * height)
        var changedCount = 0L
        for (y in 0 until height) for (x in 0 until width) {
            val a = expected.getRGB(x, y)
            val b = observed.getRGB(x, y)
            val delta = maxOf(
                abs(((a ushr 16) and 0xff) - ((b ushr 16) and 0xff)),
                abs(((a ushr 8) and 0xff) - ((b ushr 8) and 0xff)),
                abs((a and 0xff) - (b and 0xff)),
                abs(((a ushr 24) and 0xff) - ((b ushr 24) and 0xff))
            )
            if (delta > config.channelThreshold) { changed[y * width + x] = true; changedCount++ }
        }
        val total = width.toLong() * height
        val ratio = changedCount.toDouble() / total
        val regions = if (config.includeChangedRegions) connectedRegions(changed, width, height) else emptyList()
        return VisualComparison(
            if (ratio <= config.allowedChangedPixelRatio) VisualComparisonStatus.MATCHED else VisualComparisonStatus.DIFFERENT,
            width, height, changedCount, total, ratio, regions,
            if (ratio <= config.allowedChangedPixelRatio) "Changed-pixel ratio is within the configured threshold"
            else "Changed-pixel ratio exceeds the configured threshold"
        )
    }

    private fun connectedRegions(mask: BooleanArray, width: Int, height: Int): List<PixelRegion> {
        val visited = BooleanArray(mask.size)
        val result = mutableListOf<PixelRegion>()
        for (index in mask.indices) {
            if (!mask[index] || visited[index]) continue
            val queue = java.util.ArrayDeque<Int>()
            queue.add(index); visited[index] = true
            var minX = index % width; var maxX = minX
            var minY = index / width; var maxY = minY
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                val x = current % width; val y = current / width
                minX = minOf(minX, x); maxX = maxOf(maxX, x)
                minY = minOf(minY, y); maxY = maxOf(maxY, y)
                val neighbors = intArrayOf(
                    if (x > 0) current - 1 else -1,
                    if (x + 1 < width) current + 1 else -1,
                    if (y > 0) current - width else -1,
                    if (y + 1 < height) current + width else -1
                )
                neighbors.forEach { next -> if (next >= 0 && mask[next] && !visited[next]) { visited[next] = true; queue.add(next) } }
            }
            result += PixelRegion(minX, minY, maxX + 1, maxY + 1)
        }
        return result
    }
}
