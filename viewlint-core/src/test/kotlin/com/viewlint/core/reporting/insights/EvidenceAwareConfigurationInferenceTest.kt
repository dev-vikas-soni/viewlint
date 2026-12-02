package com.viewlint.core.reporting.insights

import org.junit.Assert.assertEquals
import org.junit.Test

class EvidenceAwareConfigurationInferenceTest {
    @Test fun `explicit evidence determines state and preserves scenario provenance`() {
        val result = EvidenceAwareConfigurationInference.infer(
            listOf("large-screen", "foldable"),
            listOf(
                ConfigurationEvidence("scenario-phone", "phone", ConfigurationEvidenceState.SELECTED),
                ConfigurationEvidence("scenario-tablet", "large-screen", ConfigurationEvidenceState.PASSED),
                ConfigurationEvidence("scenario-fold", "foldable", ConfigurationEvidenceState.FAILED)
            )
        ).associateBy { it.configuration }
        assertEquals(ConfigurationEvidenceState.SELECTED, result.getValue("phone").state)
        assertEquals(ConfigurationEvidenceState.PASSED, result.getValue("large-screen").state)
        assertEquals(ConfigurationEvidenceState.FAILED, result.getValue("foldable").state)
        assertEquals(listOf("scenario-tablet"), result.getValue("large-screen").scenarioIds)
    }

    @Test fun `no execution evidence is never represented as passed`() {
        val inferred = EvidenceAwareConfigurationInference.infer(listOf("tablet"), emptyList()).single()
        assertEquals(ConfigurationEvidenceState.POTENTIAL, inferred.state)
        assertEquals(emptyList<String>(), inferred.scenarioIds)
    }
}
