package com.viewlint.core.validation

import com.viewlint.api.ViewlintFinding

object AdaptiveValidationCoverageEngine {

    fun evaluateCoverage(
        profiles: List<AdaptiveTestProfile>,
        evidences: List<ValidationEvidence>,
        findings: List<ViewlintFinding>
    ): ValidationCoverageReport {
        if (profiles.isEmpty()) {
            return ValidationCoverageReport(
                overallCoveragePercentage = 0,
                profileSummaries = emptyList(),
                unknownEvidenceCount = evidences.count { it.status == ValidationEvidenceStatus.UNKNOWN },
                totalProfiles = 0,
                coveredProfiles = 0
            )
        }

        val summaries = mutableListOf<ProfileCoverageSummary>()
        var coveredCount = 0

        for (profile in profiles) {
            val profileEvidences = evidences.filter { it.profileId == profile.id }
            val hasPassingOrExecuted = profileEvidences.any {
                it.status == ValidationEvidenceStatus.PASSED ||
                    it.status == ValidationEvidenceStatus.EXECUTED ||
                    it.status == ValidationEvidenceStatus.DECLARED
            }
            val hasDiscovered = profileEvidences.any { it.status == ValidationEvidenceStatus.DISCOVERED }
            val hasFailed = profileEvidences.any { it.status == ValidationEvidenceStatus.FAILED }

            val status = when {
                hasFailed -> ValidationEvidenceStatus.FAILED
                hasPassingOrExecuted -> ValidationEvidenceStatus.PASSED
                hasDiscovered -> ValidationEvidenceStatus.DISCOVERED
                profileEvidences.isNotEmpty() -> ValidationEvidenceStatus.DECLARED
                else -> ValidationEvidenceStatus.UNKNOWN
            }

            if (status == ValidationEvidenceStatus.PASSED || status == ValidationEvidenceStatus.EXECUTED || status == ValidationEvidenceStatus.DECLARED) {
                coveredCount++
            }

            summaries.add(
                ProfileCoverageSummary(
                    profileId = profile.id,
                    profileName = profile.name,
                    scenario = profile.scenario,
                    status = status,
                    evidenceCount = profileEvidences.size,
                    description = profile.description
                )
            )
        }

        val percentage = if (profiles.isNotEmpty()) {
            (coveredCount * 100) / profiles.size
        } else {
            0
        }

        val unknownCount = evidences.count { it.status == ValidationEvidenceStatus.UNKNOWN }

        return ValidationCoverageReport(
            overallCoveragePercentage = percentage,
            profileSummaries = summaries,
            unknownEvidenceCount = unknownCount,
            totalProfiles = profiles.size,
            coveredProfiles = coveredCount
        )
    }
}
