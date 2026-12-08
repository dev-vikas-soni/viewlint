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
        val existing = currentFindings.filter { ViewlintBaseline.matches(it, baselineSignatures) }
        val newFindings = currentFindings.filterNot { ViewlintBaseline.matches(it, baselineSignatures) }
        val resolved = baselineSignatures.filter { signature ->
            currentFindings.none { finding -> ViewlintBaseline.matches(finding, setOf(signature)) }
        }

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
