package com.viewlint.core.validation

import java.io.File

data class ScreenshotFrameworkStatus(
    val paparazziDetected: Boolean,
    val roborazziDetected: Boolean,
    val discoveredTestsCount: Int,
    val details: List<String>
)

object ScreenshotIntegrationDetector {

    fun detect(projectRoot: File): ScreenshotFrameworkStatus {
        var paparazziFound = false
        var roborazziFound = false
        val details = mutableListOf<String>()
        val testFiles = mutableListOf<File>()

        // Search build files and source files
        val buildFiles = projectRoot.walkTopDown().filter { it.name.endsWith(".gradle.kts") || it.name.endsWith(".gradle") }.toList()
        for (bf in buildFiles) {
            try {
                val content = bf.readText()
                if (content.contains("app.cash.paparazzi") || content.contains("paparazzi")) {
                    paparazziFound = true
                    details.add("Paparazzi plugin/dependency detected in ${bf.relativeToOrSelf(projectRoot)}")
                }
                if (content.contains("roborazzi") || content.contains("io.github.takahirom.roborazzi")) {
                    roborazziFound = true
                    details.add("Roborazzi plugin/dependency detected in ${bf.relativeToOrSelf(projectRoot)}")
                }
            } catch (_: Exception) {
            }
        }

        val srcDir = File(projectRoot, "src/test")
        if (srcDir.exists() && srcDir.isDirectory) {
            testFiles.addAll(srcDir.walkTopDown().filter { it.extension == "kt" || it.extension == "java" }.toList())
        }

        // Also search subprojects if any
        projectRoot.listFiles()?.forEach { sub ->
            if (sub.isDirectory && File(sub, "src/test").exists()) {
                testFiles.addAll(File(sub, "src/test").walkTopDown().filter { it.extension == "kt" || it.extension == "java" }.toList())
            }
        }

        var discoveredTests = 0
        for (tf in testFiles) {
            try {
                val text = tf.readText()
                if (text.contains("@PaparazziTest") || text.contains("Paparazzi(") || text.contains("@Roborazzi") || text.contains("captureRoboImage")) {
                    discoveredTests++
                }
            } catch (_: Exception) {
            }
        }

        if (paparazziFound) details.add("Discovered $discoveredTests test files referencing Paparazzi.")
        if (roborazziFound) details.add("Discovered $discoveredTests test files referencing Roborazzi.")

        return ScreenshotFrameworkStatus(
            paparazziDetected = paparazziFound,
            roborazziDetected = roborazziFound,
            discoveredTestsCount = discoveredTests,
            details = details
        )
    }

    private fun File.relativeToOrSelf(base: File): File {
        return try {
            this.relativeTo(base)
        } catch (_: Exception) {
            this
        }
    }
}
