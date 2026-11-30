package com.viewlint.core.validation

enum class ValidationEvidenceStatus {
    DECLARED,
    DISCOVERED,
    EXECUTED,
    PASSED,
    FAILED,
    UNKNOWN
}

enum class ValidationSourceType {
    COMPOSE_PREVIEW,
    PAPARAZZI,
    ROBORAZZI,
    GENERIC_SCREENSHOT,
    MANUAL,
    UNKNOWN
}

data class ValidationEvidence(
    val targetName: String,
    val profileId: String,
    val sourceType: ValidationSourceType,
    val status: ValidationEvidenceStatus,
    val details: String = "",
    val sourceFile: String = ""
)

data class ProfileCoverageSummary(
    val profileId: String,
    val profileName: String,
    val scenario: AdaptiveScenario,
    val status: ValidationEvidenceStatus,
    val evidenceCount: Int,
    val description: String
)

data class ValidationCoverageReport(
    val overallCoveragePercentage: Int,
    val profileSummaries: List<ProfileCoverageSummary>,
    val unknownEvidenceCount: Int,
    val totalProfiles: Int,
    val coveredProfiles: Int
)
