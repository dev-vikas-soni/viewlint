package com.viewlint.api

/**
 * Version information for the ViewLint Public Rule SPI API.
 */
object ViewlintApiVersion {
    /**
     * The current version of the ViewLint Public Rule SPI.
     */
    const val CURRENT = "1.3.0"

    /**
     * The minimum supported SPI version compatible with this runtime.
     */
    const val MIN_SUPPORTED = "1.2.0"

    /**
     * Checks whether the given API version string is compatible with the current runtime.
     */
    fun isCompatible(apiVersion: String): Boolean {
        if (apiVersion.isBlank()) return false
        val (curMajor, curMinor) = parseVersion(CURRENT)
        val (targetMajor, targetMinor) = parseVersion(apiVersion)

        if (targetMajor != curMajor) return false
        return targetMinor <= curMinor
    }

    private fun parseVersion(version: String): Pair<Int, Int> {
        val parts = version.split(".")
        val major = parts.getOrNull(0)?.toIntOrNull() ?: 1
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return Pair(major, minor)
    }
}
