package com.viewlint.runtime.visual

import java.time.Instant

enum class VisualEvidenceKind { SCREENSHOT, HIERARCHY }
enum class VisualComparisonStatus { MATCHED, DIFFERENT, BASELINE_MISSING, DIMENSION_MISMATCH, CAPTURE_FAILED }

data class EvidenceSource(
    val scenarioId: String,
    val variant: String,
    val emulatorSerial: String,
    val capturedAt: Instant = Instant.now()
) {
    init {
        require(scenarioId.isNotBlank())
        require(variant.isNotBlank())
        require(EMULATOR_SERIAL.matches(emulatorSerial)) { "Visual evidence requires a local emulator serial" }
    }
    companion object { private val EMULATOR_SERIAL = Regex("emulator-[0-9]+") }
}

data class VisualEvidenceArtifact(
    val kind: VisualEvidenceKind,
    val file: java.io.File,
    val sha256: String,
    val source: EvidenceSource
) {
    init { require(file.isFile) { "Evidence artifact does not exist: $file" }; require(sha256.matches(Regex("[a-f0-9]{64}"))) }
}

data class VisualDiffConfig(
    val channelThreshold: Int = 0,
    val allowedChangedPixelRatio: Double = 0.0,
    val includeChangedRegions: Boolean = true
) {
    init {
        require(channelThreshold in 0..255)
        require(allowedChangedPixelRatio.isFinite() && allowedChangedPixelRatio in 0.0..1.0)
    }
}

data class PixelRegion(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    init { require(left >= 0 && top >= 0 && right > left && bottom > top) }
}

data class VisualComparison(
    val status: VisualComparisonStatus,
    val width: Int?,
    val height: Int?,
    val changedPixels: Long,
    val totalPixels: Long,
    val changedPixelRatio: Double,
    val regions: List<PixelRegion> = emptyList(),
    val message: String? = null
) {
    val passed: Boolean get() = status == VisualComparisonStatus.MATCHED
}
