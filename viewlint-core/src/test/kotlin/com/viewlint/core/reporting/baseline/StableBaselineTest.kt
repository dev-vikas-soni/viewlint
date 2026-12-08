package com.viewlint.core.reporting.baseline

import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintFinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StableBaselineTest {
    private fun finding(file: String, evidence: String, line: Int) = ViewlintFinding(
        ruleId = "FF001",
        title = "Orientation restriction",
        message = "Review orientation",
        severity = Severity.WARNING,
        confidence = Confidence.HIGH,
        file = file,
        evidence = evidence,
        remediation = "Remove restriction",
        line = line
    )

    @Test
    fun `fingerprint is stable across line shifts and whitespace changes`() {
        val first = finding("src/main/AndroidManifest.xml", "android:screenOrientation = \"portrait\"", 12)
        val moved = finding("./src/main/AndroidManifest.xml", "android:screenOrientation   = \"portrait\"", 48)
        assertEquals(ViewlintBaseline.computeSignature(first), ViewlintBaseline.computeSignature(moved))
    }

    @Test
    fun `fingerprint changes when rule file or semantic evidence changes`() {
        val first = finding("src/main/AndroidManifest.xml", "screenOrientation=portrait", 12)
        assertNotEquals(ViewlintBaseline.computeSignature(first), ViewlintBaseline.computeSignature(first.copy(file = "src/debug/AndroidManifest.xml")))
        assertNotEquals(ViewlintBaseline.computeSignature(first), ViewlintBaseline.computeSignature(first.copy(evidence = "screenOrientation=landscape")))
    }

    @Test
    fun `versioned baseline round trips and keeps legacy signatures readable`() {
        val directory = Files.createTempDirectory("viewlint-baseline").toFile()
        val file = File(directory, "baseline.txt")
        try {
            val current = finding("src/main/AndroidManifest.xml", "screenOrientation=portrait", 10)
            ViewlintBaseline.saveBaseline(file, listOf(current))
            assertTrue(file.readText().startsWith("# viewlint-baseline v2"))
            val loaded = ViewlintBaseline.loadBaseline(file)
            assertTrue(ViewlintBaseline.matches(current.copy(line = 100), loaded))

            val legacy = ViewlintBaseline.legacySignature(current)
            file.writeText(legacy + "\n")
            assertTrue(ViewlintBaseline.matches(current, ViewlintBaseline.loadBaseline(file)))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `legacy absolute checkout paths remain compatible after relocation`() {
        val current = finding("src/main/AndroidManifest.xml", "screenOrientation=portrait", 10)
        val legacy = "FF001:/old/agent/workspace/project/src/main/AndroidManifest.xml:screenOrientation=portrait"
        assertTrue(ViewlintBaseline.matches(current, setOf(legacy)))
        val windowsLegacy = """FF001:C:\old\agent\workspace\project\src\main\AndroidManifest.xml:screenOrientation=portrait"""
        assertTrue(ViewlintBaseline.matches(current, setOf(windowsLegacy)))
    }

}
