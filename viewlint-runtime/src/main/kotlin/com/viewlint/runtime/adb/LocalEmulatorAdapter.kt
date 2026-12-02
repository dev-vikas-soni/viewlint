package com.viewlint.runtime.adb

import com.viewlint.core.runtime.Capability
import com.viewlint.core.runtime.CapabilitySupport
import com.viewlint.core.runtime.RuntimeDisplay
import com.viewlint.core.runtime.RuntimeOrientation
import com.viewlint.core.runtime.RuntimeTargetCapabilities
import java.io.File
import java.util.concurrent.TimeUnit

data class AdbCommandResult(val exitCode: Int, val output: String)
fun interface AdbCommandRunner { fun run(arguments: List<String>, timeoutMillis: Long): AdbCommandResult }

class ProcessAdbCommandRunner(private val executable: String = "adb") : AdbCommandRunner {
    override fun run(arguments: List<String>, timeoutMillis: Long): AdbCommandResult {
        require(executable.isNotBlank()) { "ADB executable cannot be blank" }
        require(timeoutMillis > 0) { "ADB command timeout must be positive" }
        require(arguments.none { it.isBlank() }) { "ADB arguments cannot be blank" }
        val output = File.createTempFile("viewlint-adb-", ".log")
        try {
            val process = ProcessBuilder(listOf(executable) + arguments)
                .redirectErrorStream(true).redirectOutput(output).start()
            if (!process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
                process.destroy()
                if (!process.waitFor(250, TimeUnit.MILLISECONDS)) process.destroyForcibly()
                throw AdbCommandTimeoutException(arguments, timeoutMillis)
            }
            return AdbCommandResult(process.exitValue(), output.readText())
        } finally { output.delete() }
    }
}
class AdbCommandTimeoutException(arguments: List<String>, timeoutMillis: Long) :
    RuntimeException("ADB command '${arguments.joinToString(" ")}' exceeded ${timeoutMillis}ms")
class AdbCommandFailedException(val arguments: List<String>, val exitCode: Int, output: String) :
    RuntimeException("ADB command failed (exit=$exitCode): ${output.take(2_000)}")

data class LocalEmulator(val serial: String, val state: String, val model: String? = null, val product: String? = null)
data class EmulatorTarget(val emulator: LocalEmulator, val capabilities: RuntimeTargetCapabilities)

class LocalEmulatorAdapter(private val runner: AdbCommandRunner, private val commandTimeoutMillis: Long = 5_000) {
    init { require(commandTimeoutMillis > 0) { "Command timeout must be positive" } }

    fun discover(): List<LocalEmulator> =
        checked(listOf("devices", "-l")).lineSequence().drop(1).mapNotNull(::parseDeviceLine)
            .filter { it.serial.startsWith("emulator-") && it.state == "device" }.sortedBy { it.serial }.toList()

    fun validate(serial: String): LocalEmulator {
        require(SERIAL.matches(serial)) { "Invalid ADB serial: $serial" }
        return discover().firstOrNull { it.serial == serial }
            ?: throw IllegalArgumentException("No ready local emulator found for serial '$serial'")
    }

    fun inspect(serial: String): EmulatorTarget {
        val emulator = validate(serial)
        val api = shell(serial, "getprop", "ro.build.version.sdk").trim().toIntOrNull()
        val fingerprint = shell(serial, "getprop", "ro.build.fingerprint").trim().takeIf { it.isNotBlank() }
        val size = SIZE.find(shell(serial, "wm", "size"))?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() }
        val densityDpi = DENSITY.find(shell(serial, "wm", "density"))?.groupValues?.get(1)?.toIntOrNull()
        val density = densityDpi?.let { it / 160f }
        val display = RuntimeDisplay(
            widthDp = if (size != null && density != null) (size.first / density).toInt().coerceAtLeast(1) else null,
            heightDp = if (size != null && density != null) (size.second / density).toInt().coerceAtLeast(1) else null,
            density = density
        )
        return EmulatorTarget(emulator, RuntimeTargetCapabilities(
            apiLevel = api, buildFingerprint = fingerprint, display = display,
            orientation = RuntimeOrientation.UNKNOWN,
            fontScaleOverride = Capability(CapabilitySupport.UNKNOWN),
            multiWindow = Capability(CapabilitySupport.UNKNOWN),
            resizableWindow = Capability(CapabilitySupport.UNKNOWN),
            displayFeatures = Capability(CapabilitySupport.UNKNOWN)
        ))
    }

    private fun shell(serial: String, vararg command: String): String = checked(listOf("-s", serial, "shell") + command)
    private fun checked(arguments: List<String>): String {
        val result = runner.run(arguments, commandTimeoutMillis)
        if (result.exitCode != 0) throw AdbCommandFailedException(arguments, result.exitCode, result.output)
        return result.output
    }
    private fun parseDeviceLine(line: String): LocalEmulator? {
        val parts = line.trim().split(WHITESPACE, limit = 3)
        if (parts.size < 2 || !SERIAL.matches(parts[0])) return null
        val attributes = parts.getOrNull(2).orEmpty().split(WHITESPACE).mapNotNull { token ->
            val pair = token.split(':', limit = 2)
            if (pair.size == 2) pair[0] to pair[1] else null
        }.toMap()
        return LocalEmulator(parts[0], parts[1], attributes["model"], attributes["product"])
    }
    companion object {
        private val SERIAL = Regex("[A-Za-z0-9._:-]+")
        private val WHITESPACE = Regex("\\s+")
        private val SIZE = Regex("(?:Physical|Override) size:\\s*(\\d+)x(\\d+)")
        private val DENSITY = Regex("(?:Physical|Override) density:\\s*(\\d+)")
    }
}
