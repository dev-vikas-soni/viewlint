package com.viewlint.core.validation

/** A concrete, deterministic scenario candidate for adaptive UI planning. */
data class AdaptiveScenarioSpec(
    val id: String, val name: String, val category: AdaptiveScenario,
    val widthDp: Int, val heightDp: Int,
    val posture: DevicePosture = DevicePosture.UNKNOWN,
    val fontScale: Float = 1.0f,
    val tags: Set<ScenarioTag> = emptySet(),
    val description: String = ""
) {
    init {
        require(id.isNotBlank()) { "Scenario ID cannot be blank" }
        require(name.isNotBlank()) { "Scenario name cannot be blank" }
        require(widthDp > 0 && heightDp > 0) { "Scenario dimensions must be positive" }
        require(fontScale > 0f && fontScale.isFinite()) { "Font scale must be finite and positive" }
    }
}
enum class ScenarioTag {
    COMPACT_WIDTH, MEDIUM_WIDTH, EXPANDED_WIDTH, LANDSCAPE,
    FOLDABLE, SPLIT_SCREEN, LARGE_FONT, DEFAULT_FONT
}
/** Planning output deliberately does not imply provisioning or execution. */
data class PlannedAdaptiveScenario(val scenario: AdaptiveScenarioSpec, val score: Int, val reasons: List<String>)
data class AdaptiveScenarioPlan(
    val selected: List<PlannedAdaptiveScenario>,
    val consideredCount: Int,
    val budget: Int,
    val unaddressedRiskIds: List<String>
)
