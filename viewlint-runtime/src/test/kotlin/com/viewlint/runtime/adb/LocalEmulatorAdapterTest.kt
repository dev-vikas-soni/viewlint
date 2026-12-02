package com.viewlint.runtime.adb

import org.junit.Assert.*
import org.junit.Test

class LocalEmulatorAdapterTest {
    @Test fun discoversOnlyReadyLocalEmulatorsAndSortsSerials() {
        val runner = FakeRunner(mapOf("devices -l" to AdbCommandResult(0, """
            List of devices attached
            emulator-5556 device product:sdk_gphone64_x86_64 model:Pixel_8
            R58M123456 device product:foo model:physical
            emulator-5554 offline
            emulator-5558 unauthorized
        """.trimIndent())))
        val found = LocalEmulatorAdapter(runner).discover()
        assertEquals(listOf("emulator-5556"), found.map { it.serial })
        assertEquals("Pixel_8", found.single().model)
    }
    @Test fun validatesSerialAndRequiresReadyEmulator() {
        val runner = FakeRunner(mapOf("devices -l" to AdbCommandResult(0, "List of devices attached\nemulator-5554 device")))
        val adapter = LocalEmulatorAdapter(runner)
        assertEquals("emulator-5554", adapter.validate("emulator-5554").serial)
        assertInvalid { adapter.validate("emulator-5554;rm") }
        assertInvalid { adapter.validate("emulator-5556") }
    }
    @Test fun probesApiFingerprintAndConvertsDisplayToDp() {
        val runner = FakeRunner(mapOf(
            "devices -l" to AdbCommandResult(0, "List of devices attached\nemulator-5554 device"),
            "-s emulator-5554 shell getprop ro.build.version.sdk" to AdbCommandResult(0, "35\n"),
            "-s emulator-5554 shell getprop ro.build.fingerprint" to AdbCommandResult(0, "google/sdk_gphone64\n"),
            "-s emulator-5554 shell wm size" to AdbCommandResult(0, "Physical size: 1080x2400\n"),
            "-s emulator-5554 shell wm density" to AdbCommandResult(0, "Physical density: 440\n")
        ))
        val target = LocalEmulatorAdapter(runner).inspect("emulator-5554")
        assertEquals(35, target.capabilities.apiLevel)
        assertEquals("google/sdk_gphone64", target.capabilities.buildFingerprint)
        assertEquals(392, target.capabilities.display.widthDp)
        assertEquals(872, target.capabilities.display.heightDp)
        assertEquals(2.75f, target.capabilities.display.density!!)
    }
    @Test fun failedAdbCommandIsNotInterpretedAsMissingCapability() {
        val runner = FakeRunner(mapOf("devices -l" to AdbCommandResult(1, "adb server unavailable")))
        try { LocalEmulatorAdapter(runner).discover(); fail("Expected command failure") }
        catch (e: AdbCommandFailedException) { assertEquals(1, e.exitCode) }
    }
    @Test fun rejectsNonpositiveTimeout() { assertInvalid { LocalEmulatorAdapter(FakeRunner(emptyMap()), 0) } }

    private fun assertInvalid(block: () -> Unit) {
        try { block(); fail("Expected IllegalArgumentException") } catch (_: IllegalArgumentException) { }
    }
    private class FakeRunner(private val responses: Map<String, AdbCommandResult>) : AdbCommandRunner {
        override fun run(arguments: List<String>, timeoutMillis: Long): AdbCommandResult {
            val key = arguments.joinToString(" ")
            return responses[key] ?: error("Unexpected ADB command: $key")
        }
    }
}
