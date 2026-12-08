package com.viewlint.core.reporting.baseline

import com.viewlint.core.ViewlintFinding
import java.io.File
import java.security.MessageDigest

/**
 * Stable, checkout-independent baseline fingerprints.
 *
 * Version 2 deliberately excludes line/column coordinates so moving a finding
 * within the same file does not make it a new regression. The loader continues
 * accepting the legacy v1 text format and matching its original signatures.
 */
object ViewlintBaseline {
    private const val HEADER = "# viewlint-baseline v2"

    fun computeSignature(finding: ViewlintFinding): String {
        val canonical = listOf(
            finding.ruleId.trim().uppercase(),
            normalizePath(finding.file),
            normalizeEvidence(finding.evidence)
        ).joinToString("\n")
        return MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun legacySignature(finding: ViewlintFinding): String =
        "${finding.ruleId}:${finding.file}:${finding.evidence}"

    fun matches(finding: ViewlintFinding, baselineSignatures: Set<String>): Boolean {
        if (computeSignature(finding) in baselineSignatures || legacySignature(finding) in baselineSignatures) return true

        // Pre-M11 baselines could contain absolute checkout paths. Match their
        // normalized suffix so the same source file survives checkout relocation.
        val normalizedPath = normalizePath(finding.file)
        val legacySuffixes = listOf(
            ":$normalizedPath:" + finding.evidence,
            "/$normalizedPath:" + finding.evidence
        )
        return baselineSignatures.any { signature ->
            val normalizedSignature = signature.replace('\\', '/')
            legacySuffixes.any { suffix -> normalizedSignature.endsWith(suffix) }
        }
    }

    fun saveBaseline(baselineFile: File, findings: List<ViewlintFinding>) {
        val signatures = findings.map { computeSignature(it) }.sorted().distinct()
        baselineFile.parentFile?.mkdirs()
        baselineFile.writeText((listOf(HEADER) + signatures).joinToString("\n", postfix = "\n"))
    }

    fun loadBaseline(baselineFile: File): Set<String> {
        if (!baselineFile.exists() || !baselineFile.isFile) return emptySet()
        return baselineFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != HEADER }
            .toSet()
    }

    fun filterNewFindings(findings: List<ViewlintFinding>, baselineSignatures: Set<String>): List<ViewlintFinding> =
        findings.filterNot { matches(it, baselineSignatures) }

    private fun normalizePath(path: String): String =
        path.replace('\\', '/').removePrefix("./").trimStart('/')

    private fun normalizeEvidence(evidence: String): String =
        evidence.trim().replace(Regex("\\s+"), " ")
}
