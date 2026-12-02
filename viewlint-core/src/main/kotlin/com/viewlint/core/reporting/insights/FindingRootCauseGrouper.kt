package com.viewlint.core.reporting.insights

import com.viewlint.api.ViewlintFinding

/** Groups related findings without suppressing or mutating their individual evidence. */
data class FindingRootCauseGroup(
    val id: String,
    val rootCause: String,
    val findings: List<ViewlintFinding>,
    val affectedFiles: List<String>,
    val ruleIds: List<String>
)

object FindingRootCauseGrouper {
    fun group(findings: List<ViewlintFinding>): List<FindingRootCauseGroup> =
        findings.groupBy { FindingInsightEngine.enrich(it).rootCause.trim() }
            .toSortedMap()
            .map { (rootCause, members) ->
                val ordered = members.sortedWith(compareBy({ it.file }, { it.ruleId }, { it.evidence }))
                FindingRootCauseGroup(
                    id = stableId(rootCause),
                    rootCause = rootCause,
                    findings = ordered,
                    affectedFiles = ordered.map { it.file }.distinct().sorted(),
                    ruleIds = ordered.map { it.ruleId }.distinct().sorted()
                )
            }
            .sortedWith(compareByDescending<FindingRootCauseGroup> { it.findings.size }.thenBy { it.id })

    private fun stableId(value: String): String {
        val hash = value.toByteArray(Charsets.UTF_8).fold(0x811c9dc5.toInt()) { acc, byte ->
            (acc xor (byte.toInt() and 0xff)) * 0x01000193
        }
        return "rc-%08x".format(hash)
    }
}
