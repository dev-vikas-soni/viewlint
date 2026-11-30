package com.viewlint.core.reporting.baseline

import com.viewlint.api.ViewlintFinding

data class BaselineComparisonResult(
    val existingFindings: List<ViewlintFinding>,
    val newFindings: List<ViewlintFinding>,
    val resolvedFindings: List<String>,
    val unchangedCount: Int,
    val newCount: Int,
    val resolvedCount: Int
)

object RegressionAnalyzer {

    fun compare(currentFindings: List<ViewlintFinding>, baselineSignatures: Set<String>): BaselineComparisonResult {
        val currentSignaturesMap = currentFindings.associateBy { ViewlintBaseline.computeSignature(it) }

        val existing = currentFindings.filter { ViewlintBaseline.computeSignature(it) in baselineSignatures }
        val newFindings = currentFindings.filter { ViewlintBaseline.computeSignature(it) !in baselineSignatures }
        val resolved = baselineSignatures.filter { it !in currentSignaturesMap.keys }

        return BaselineComparisonResult(
            existingFindings = existing,
            newFindings = newFindings,
            resolvedFindings = resolved,
            unchangedCount = existing.size,
            newCount = newFindings.size,
            resolvedCount = resolved.size
        )
    }
}
