package com.viewlint.core.scoring

import com.viewlint.api.Priority
import com.viewlint.api.ViewlintFinding

data class AdaptiveUiScore(
    val overallScore: Int,
    val criticalCount: Int,
    val highCount: Int,
    val mediumCount: Int,
    val lowCount: Int,
    val categoryScores: Map<String, Int>,
    val limitationNotice: String = "Adaptive UI Score is a prioritization metric for static analysis findings and does not measure runtime adaptive UI correctness."
)

object AdaptiveUiScorer {

    private val categoryMap = mapOf(
        "FF001" to "Platform Compatibility",
        "FF011" to "Platform Compatibility",
        "FF007" to "Compose Adaptability",
        "FF008" to "Compose Adaptability",
        "FF009" to "Compose Adaptability",
        "FF010" to "Compose Adaptability",
        "FF002" to "Layout Flexibility",
        "FF003" to "Layout Flexibility",
        "FF004" to "Layout Flexibility",
        "FF005" to "Layout Flexibility",
        "FF006" to "Layout Flexibility"
    )

    fun calculateScore(findings: List<ViewlintFinding>): AdaptiveUiScore {
        val uniqueFindings = findings.distinctBy { "${it.ruleId}:${it.file}:${it.evidence}" }

        val criticalCount = uniqueFindings.count { it.priority == Priority.CRITICAL }
        val highCount = uniqueFindings.count { it.priority == Priority.HIGH }
        val mediumCount = uniqueFindings.count { it.priority == Priority.MEDIUM }
        val lowCount = uniqueFindings.count { it.priority == Priority.LOW }

        val categories = listOf("Platform Compatibility", "Compose Adaptability", "Layout Flexibility", "Manifest Readiness")
        val categoryDeductions = mutableMapOf<String, Int>().withDefault { 0 }

        for (finding in uniqueFindings) {
            val category = categoryMap[finding.ruleId] ?: if (finding.ruleId.startsWith("FF")) "Manifest Readiness" else "Custom Rules"
            val penalty = when (finding.priority) {
                Priority.CRITICAL -> 15
                Priority.HIGH -> 10
                Priority.MEDIUM -> 5
                Priority.LOW -> 2
            }
            categoryDeductions[category] = categoryDeductions.getValue(category) + penalty
        }

        val categoryScores = mutableMapOf<String, Int>()
        for (cat in categories + "Custom Rules") {
            val deductions = categoryDeductions.getValue(cat)
            if (cat == "Custom Rules" && deductions == 0 && categoryDeductions.keys.none { it == "Custom Rules" }) {
                continue
            }
            categoryScores[cat] = maxOf(0, 100 - deductions)
        }

        val activeCategoryScores = categoryScores.values
        val overallScore = if (activeCategoryScores.isNotEmpty()) {
            activeCategoryScores.sum() / activeCategoryScores.size
        } else {
            100
        }

        return AdaptiveUiScore(
            overallScore = overallScore,
            criticalCount = criticalCount,
            highCount = highCount,
            mediumCount = mediumCount,
            lowCount = lowCount,
            categoryScores = categoryScores
        )
    }
}
