package com.viewlint.runtime.adb

import java.io.File

data class AndroidApkArtifact(
    val file: File,
    val variant: String,
    val applicationId: String,
    val launchComponent: String? = null,
    val uninstallAfterRun: Boolean = false
) {
    init {
        require(variant.isNotBlank()) { "Variant must not be blank" }
        require(PACKAGE_NAME.matches(applicationId)) { "Invalid Android application ID: $applicationId" }
        require(launchComponent == null || COMPONENT.matches(launchComponent)) { "Invalid launch component" }
    }
    fun validatedFile(): File {
        val canonical = file.canonicalFile
        require(canonical.isFile && canonical.extension.equals("apk", ignoreCase = true)) {
            "Resolved APK does not exist or is not an APK: $canonical"
        }
        return canonical
    }
    companion object {
        private val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
        private val COMPONENT = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)*/\\.?[A-Za-z][A-Za-z0-9_$.]*")
    }
}

enum class AppSessionState { NEW, INSTALLED, LAUNCHED, CLEANED, FAILED }

data class CleanupDiagnostic(val command: String, val message: String)

class AndroidAppSession(
    private val runner: AdbCommandRunner,
    private val serial: String,
    private val artifact: AndroidApkArtifact,
    private val commandTimeoutMillis: Long = 60_000
) {
    var state: AppSessionState = AppSessionState.NEW
        private set
    private var installedSuccessfully = false
    private var completedCleanupDiagnostics: List<CleanupDiagnostic>? = null

    init {
        require(serial.startsWith("emulator-") && SERIAL.matches(serial)) { "Only validated local emulator serials are supported" }
        require(commandTimeoutMillis > 0) { "Command timeout must be positive" }
    }

    fun install() {
        check(state == AppSessionState.NEW) { "Install is only valid for a new app session" }
        val apk = artifact.validatedFile()
        execute(listOf("-s", serial, "install", "-r", apk.absolutePath))
        installedSuccessfully = true
        state = AppSessionState.INSTALLED
    }

    fun launch() {
        check(state == AppSessionState.INSTALLED) { "Launch requires a successfully installed app" }
        val args = if (artifact.launchComponent != null) {
            listOf("-s", serial, "shell", "am", "start", "-n", artifact.launchComponent)
        } else {
            listOf("-s", serial, "shell", "monkey", "-p", artifact.applicationId, "1")
        }
        execute(args)
        state = AppSessionState.LAUNCHED
    }

    /** Force-stop is always attempted. Uninstall is opt-in and never clears app data implicitly. */
    fun cleanup(): List<CleanupDiagnostic> {
        if (state == AppSessionState.CLEANED) return completedCleanupDiagnostics.orEmpty()
        val diagnostics = mutableListOf<CleanupDiagnostic>()
        attempt(listOf("-s", serial, "shell", "am", "force-stop", artifact.applicationId), diagnostics)
        if (artifact.uninstallAfterRun && installedSuccessfully) {
            attempt(listOf("-s", serial, "uninstall", artifact.applicationId), diagnostics)
        }
        state = AppSessionState.CLEANED
        completedCleanupDiagnostics = diagnostics.toList()
        return completedCleanupDiagnostics.orEmpty()
    }

    private fun execute(args: List<String>) {
        val result = runner.run(args, commandTimeoutMillis)
        if (result.exitCode != 0) {
            state = AppSessionState.FAILED
            throw AdbCommandFailedException(args, result.exitCode, result.output)
        }
    }

    private fun attempt(args: List<String>, diagnostics: MutableList<CleanupDiagnostic>) {
        try {
            val result = runner.run(args, commandTimeoutMillis)
            if (result.exitCode != 0) diagnostics += CleanupDiagnostic(args.joinToString(" "), "exit=${result.exitCode}: ${result.output.take(1_000)}")
        } catch (failure: Exception) {
            diagnostics += CleanupDiagnostic(args.joinToString(" "), failure.message ?: failure.javaClass.simpleName)
        }
    }

    companion object { private val SERIAL = Regex("emulator-[0-9]+") }
}
