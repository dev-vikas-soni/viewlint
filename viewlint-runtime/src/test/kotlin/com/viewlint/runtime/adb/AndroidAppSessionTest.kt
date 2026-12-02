package com.viewlint.runtime.adb

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class AndroidAppSessionTest {
    @Test fun installsLaunchesAndForceStopsWithoutUninstallingByDefault() {
        val apk = File.createTempFile("viewlint-test-", ".apk")
        try {
            val runner = RecordingRunner()
            val session = AndroidAppSession(runner, "emulator-5554", AndroidApkArtifact(apk, "debug", "com.example.app"))
            session.install()
            assertEquals(AppSessionState.INSTALLED, session.state)
            session.launch()
            assertEquals(AppSessionState.LAUNCHED, session.state)
            assertTrue(session.cleanup().isEmpty())
            assertEquals(AppSessionState.CLEANED, session.state)
            assertEquals(listOf("install", "launch", "force-stop"), runner.commands.map { command ->
                when { command.contains("install") -> "install"; command.contains("monkey") || command.contains("start") -> "launch"; command.contains("force-stop") -> "force-stop"; else -> "other" }
            })
            assertFalse(runner.commands.any { it.contains("uninstall") })
        } finally { apk.delete() }
    }

    @Test fun usesExplicitComponentWhenProvided() {
        val apk = File.createTempFile("viewlint-test-", ".apk")
        try {
            val runner = RecordingRunner()
            val session = AndroidAppSession(runner, "emulator-5554",
                AndroidApkArtifact(apk, "debug", "com.example.app", "com.example.app/.MainActivity"))
            session.install()
            session.launch()
            assertTrue(runner.commands.last().containsAll(listOf("am", "start", "-n", "com.example.app/.MainActivity")))
        } finally { apk.delete() }
    }

    @Test fun uninstallRequiresExplicitPolicy() {
        val apk = File.createTempFile("viewlint-test-", ".apk")
        try {
            val runner = RecordingRunner()
            val session = AndroidAppSession(runner, "emulator-5554",
                AndroidApkArtifact(apk, "debug", "com.example.app", uninstallAfterRun = true))
            session.install()
            val errors = session.cleanup()
            assertTrue(errors.isEmpty())
            assertTrue(runner.commands.any { it.contains("uninstall") })
        } finally { apk.delete() }
    }

    @Test fun cleanupRetainsDiagnosticsAndIsIdempotent() {
        val apk = File.createTempFile("viewlint-test-", ".apk")
        try {
            val runner = RecordingRunner(failCommand = "force-stop")
            val session = AndroidAppSession(runner, "emulator-5554", AndroidApkArtifact(apk, "debug", "com.example.app"))
            session.install()
            val first = session.cleanup()
            assertEquals(1, first.size)
            assertEquals(first, session.cleanup())
        } finally { apk.delete() }
    }

    @Test fun launchBeforeInstallAndInvalidArtifactAreRejected() {
        val runner = RecordingRunner()
        val missing = File("does-not-exist-viewlint.apk")
        val session = AndroidAppSession(runner, "emulator-5554", AndroidApkArtifact(missing, "debug", "com.example.app"))
        assertInvalid { session.install() }
        assertInvalid { session.launch() }
    }

    private fun assertInvalid(block: () -> Unit) {
        try { block(); fail("Expected validation failure") } catch (_: IllegalArgumentException) { }
        catch (_: IllegalStateException) { }
    }

    private class RecordingRunner(private val failCommand: String? = null) : AdbCommandRunner {
        val commands = mutableListOf<List<String>>()
        override fun run(arguments: List<String>, timeoutMillis: Long): AdbCommandResult {
            commands += arguments
            return if (arguments.contains(failCommand)) AdbCommandResult(1, "simulated cleanup failure")
            else AdbCommandResult(0, "Success")
        }
    }
}
