package com.viewlint.core.reporting.insights

enum class ConfigurationEvidenceState { POTENTIAL, PLANNED, SELECTED, EXECUTED, PASSED, FAILED, SKIPPED }

data class ConfigurationEvidence(
    val scenarioId: String,
    val configuration: String,
    val state: ConfigurationEvidenceState
) {
    init {
        require(scenarioId.isNotBlank()) { "Scenario ID cannot be blank" }
        require(configuration.isNotBlank()) { "Configuration cannot be blank" }
    }
}

data class InferredConfiguration(
    val configuration: String,
    val state: ConfigurationEvidenceState,
    val scenarioIds: List<String>
)

/** Explicit scenario evidence only; missing evidence remains POTENTIAL. */
object EvidenceAwareConfigurationInference {
    fun infer(
        potentialConfigurations: List<String>,
        evidence: List<ConfigurationEvidence>
    ): List<InferredConfiguration> {
        val byConfiguration = evidence.groupBy { it.configuration }
        return (potentialConfigurations + byConfiguration.keys).distinct().sorted().map { configuration ->
            val entries = byConfiguration[configuration].orEmpty()
            InferredConfiguration(
                configuration,
                entries.maxByOrNull { rank(it.state) }?.state ?: ConfigurationEvidenceState.POTENTIAL,
                entries.map { it.scenarioId }.distinct().sorted()
            )
        }
    }

    private fun rank(state: ConfigurationEvidenceState): Int = when (state) {
        ConfigurationEvidenceState.POTENTIAL -> 0
        ConfigurationEvidenceState.PLANNED -> 1
        ConfigurationEvidenceState.SELECTED -> 2
        ConfigurationEvidenceState.SKIPPED -> 3
        ConfigurationEvidenceState.EXECUTED -> 4
        ConfigurationEvidenceState.PASSED -> 5
        ConfigurationEvidenceState.FAILED -> 6
    }
}
