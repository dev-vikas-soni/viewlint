package com.viewlint.core.reporting.baseline

import com.viewlint.api.ViewlintFinding

enum class FindingChange { NEW, RESOLVED, UNCHANGED, ESCALATED, DEESCALATED }

data class FindingDelta(
    val signature: String,
    val change: FindingChange,
    val beforeSeverity: String?,
    val afterSeverity: String?,
    val riskChange: Int
)

data class ReportRiskDelta(
    val beforeRisk: Int,
    val afterRisk: Int,
    val riskChange: Int,
    val newCount: Int,
    val resolvedCount: Int,
    val escalatedCount: Int,
    val deescalatedCount: Int,
    val findings: List<FindingDelta>
)

/** Deterministic before/after comparison; unchanged source signatures are severity-compared. */
object ReportRiskDeltaAnalyzer {
    fun compare(before: List<ViewlintFinding>, after: List<ViewlintFinding>): ReportRiskDelta {
        val old = before.associateBy { ViewlintBaseline.computeSignature(it) }
        val current = after.associateBy { ViewlintBaseline.computeSignature(it) }
        val signatures = (old.keys + current.keys).toSortedSet()
        val deltas = signatures.map { signature ->
            val previous = old[signature]
            val next = current[signature]
            val change = when {
                previous == null -> FindingChange.NEW
                next == null -> FindingChange.RESOLVED
                risk(next) > risk(previous) -> FindingChange.ESCALATED
                risk(next) < risk(previous) -> FindingChange.DEESCALATED
                else -> FindingChange.UNCHANGED
            }
            FindingDelta(signature, change, previous?.severity?.name, next?.severity?.name,
                (next?.let(::risk) ?: 0) - (previous?.let(::risk) ?: 0))
        }
        val beforeRisk = before.sumOf(::risk)
        val afterRisk = after.sumOf(::risk)
        return ReportRiskDelta(
            beforeRisk, afterRisk, afterRisk - beforeRisk,
            deltas.count { it.change == FindingChange.NEW },
            deltas.count { it.change == FindingChange.RESOLVED },
            deltas.count { it.change == FindingChange.ESCALATED },
            deltas.count { it.change == FindingChange.DEESCALATED },
            deltas
        )
    }

    private fun risk(finding: ViewlintFinding): Int = when (finding.severity.name) {
        "ERROR" -> 5
        "WARNING" -> 3
        else -> 1
    }
}
