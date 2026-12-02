package com.viewlint.runtime.visual

import com.viewlint.runtime.adb.AdbCommandRunner
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class CapturedVisualEvidence(val screenshot: VisualEvidenceArtifact, val hierarchyFile: File)

class AdbVisualEvidenceCollector(
    private val runner: AdbCommandRunner,
    private val serial: String,
    private val commandTimeoutMillis: Long = 30_000
) {
    init {
        require(Regex("emulator-[0-9]+").matches(serial)) { "Only local emulator serials are supported" }
        require(commandTimeoutMillis > 0)
    }

    fun capture(source: EvidenceSource, outputDirectory: File): CapturedVisualEvidence {
        require(source.emulatorSerial == serial)
        require(outputDirectory.mkdirs() || outputDirectory.isDirectory)
        val token = UUID.randomUUID().toString()
        val remotePng = "/sdcard/viewlint-$token.png"
        val remoteXml = "/sdcard/viewlint-$token.xml"
        val screenshot = File(outputDirectory, "${safe(source.scenarioId)}.png")
        val hierarchy = File(outputDirectory, "${safe(source.scenarioId)}.xml")
        try {
            checked(listOf("-s", serial, "shell", "screencap", "-p", remotePng))
            checked(listOf("-s", serial, "pull", remotePng, screenshot.absolutePath))
            checked(listOf("-s", serial, "shell", "uiautomator", "dump", remoteXml))
            checked(listOf("-s", serial, "pull", remoteXml, hierarchy.absolutePath))
            require(screenshot.isFile && screenshot.length() > 8) { "ADB did not produce a valid screenshot" }
            require(hierarchy.isFile && hierarchy.length() > 0) { "ADB did not produce hierarchy evidence" }
            return CapturedVisualEvidence(
                VisualEvidenceArtifact(VisualEvidenceKind.SCREENSHOT, screenshot, sha256(screenshot), source),
                hierarchy
            )
        } finally {
            runCatching { runner.run(listOf("-s", serial, "shell", "rm", "-f", remotePng, remoteXml), commandTimeoutMillis) }
        }
    }

    private fun checked(args: List<String>) {
        val result = runner.run(args, commandTimeoutMillis)
        check(result.exitCode == 0) { "ADB visual evidence command failed (exit=${result.exitCode}): ${result.output.take(1000)}" }
    }

    private fun safe(value: String): String = value.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100)
    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) { val count = input.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
