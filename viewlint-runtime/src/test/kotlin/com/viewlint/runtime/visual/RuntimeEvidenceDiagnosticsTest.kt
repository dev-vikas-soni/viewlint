package com.viewlint.runtime.visual

import org.junit.Assert.*
import org.junit.Test

class RuntimeEvidenceDiagnosticsTest {
    @Test fun reportsMissingBaselineAndEmptyHierarchyAsActionableWarnings() {
        val diagnostics = RuntimeEvidenceDiagnostics.evaluate(0, null, emptyList())
        assertEquals(
            listOf("HIERARCHY_EMPTY", "VISUAL_BASELINE_MISSING"),
            diagnostics.map { it.code }
        )
        assertTrue(diagnostics.all { it.message.isNotBlank() && it.remediation.isNotBlank() })
    }

    @Test fun distinguishesVisualFailureFromCorrelationQuality() {
        val diagnostics = RuntimeEvidenceDiagnostics.evaluate(
            12, VisualComparisonStatus.DIFFERENT,
            listOf("UNMATCHED", "LOW", "MEDIUM", "HIGH")
        )
        assertTrue(diagnostics.any { it.code == "VISUAL_DIFFERENCE_DETECTED" && it.severity == EvidenceDiagnosticSeverity.WARNING })
        assertTrue(diagnostics.any { it.code == "SOURCE_CORRELATION_UNMATCHED" })
        assertTrue(diagnostics.any { it.code == "SOURCE_CORRELATION_AMBIGUOUS" })
        assertTrue(diagnostics.any { it.code == "SOURCE_CORRELATION_MEDIUM_CONFIDENCE" })
    }

    @Test fun matchingEvidenceDoesNotProduceNoise() {
        assertTrue(RuntimeEvidenceDiagnostics.evaluate(
            8, VisualComparisonStatus.MATCHED, listOf("HIGH", "EXACT")
        ).isEmpty())
    }
}
