package com.viewlint.runtime.visual

/**
 * Actionable, machine-readable diagnostics for evidence completeness and interpretation.
 * These diagnostics never convert a scenario execution result into a pass or failure.
 */
enum class EvidenceDiagnosticSeverity { INFO, WARNING, ERROR }

data class EvidenceDiagnostic(
    val code: String,
    val severity: EvidenceDiagnosticSeverity,
    val message: String,
    val remediation: String
) {
    init {
        require(code.matches(Regex("[A-Z][A-Z0-9_]+")))
        require(message.isNotBlank() && remediation.isNotBlank())
    }
}

object RuntimeEvidenceDiagnostics {
    fun evaluate(
        hierarchyNodeCount: Int,
        comparisonStatus: VisualComparisonStatus?,
        correlationConfidences: List<String>
    ): List<EvidenceDiagnostic> {
        require(hierarchyNodeCount >= 0) { "Hierarchy node count cannot be negative" }
        val diagnostics = mutableListOf<EvidenceDiagnostic>()
        if (hierarchyNodeCount == 0) diagnostics += EvidenceDiagnostic(
            "HIERARCHY_EMPTY", EvidenceDiagnosticSeverity.WARNING,
            "The captured UI hierarchy contains no view nodes.",
            "Confirm the app reached the expected screen and that UIAutomator hierarchy capture is supported on this target."
        )
        when (comparisonStatus) {
            null, VisualComparisonStatus.BASELINE_MISSING -> diagnostics += EvidenceDiagnostic(
                "VISUAL_BASELINE_MISSING", EvidenceDiagnosticSeverity.INFO,
                "Screenshot evidence was captured but no comparison baseline was available.",
                "Add a reviewed baseline for this scenario if pixel comparison is part of the verification contract."
            )
            VisualComparisonStatus.DIMENSION_MISMATCH -> diagnostics += EvidenceDiagnostic(
                "VISUAL_DIMENSION_MISMATCH", EvidenceDiagnosticSeverity.ERROR,
                "The baseline and captured screenshot have different dimensions.",
                "Capture the baseline on the same configured display size and density; ViewLint does not resize or align images."
            )
            VisualComparisonStatus.CAPTURE_FAILED -> diagnostics += EvidenceDiagnostic(
                "VISUAL_CAPTURE_FAILED", EvidenceDiagnosticSeverity.ERROR,
                "Visual evidence capture or decoding failed.",
                "Inspect the ADB capture command and target state, then rerun on a ready local emulator."
            )
            VisualComparisonStatus.DIFFERENT -> diagnostics += EvidenceDiagnostic(
                "VISUAL_DIFFERENCE_DETECTED", EvidenceDiagnosticSeverity.WARNING,
                "The screenshot differs from its baseline beyond the configured pixel threshold.",
                "Review the actual screenshot and changed-pixel regions before updating the baseline."
            )
            VisualComparisonStatus.MATCHED -> Unit
        }
        val unmatched = correlationConfidences.count { it == CorrelationConfidence.UNMATCHED.name }
        val ambiguous = correlationConfidences.count { it == CorrelationConfidence.LOW.name }
        val medium = correlationConfidences.count { it == CorrelationConfidence.MEDIUM.name }
        if (unmatched > 0) diagnostics += EvidenceDiagnostic(
            "SOURCE_CORRELATION_UNMATCHED", EvidenceDiagnosticSeverity.WARNING,
            "$unmatched source anchor(s) did not match a runtime hierarchy node.",
            "Add stable resource IDs or Compose test tags to the relevant UI elements; accessible-label matching is less reliable."
        )
        if (ambiguous > 0) diagnostics += EvidenceDiagnostic(
            "SOURCE_CORRELATION_AMBIGUOUS", EvidenceDiagnosticSeverity.WARNING,
            "$ambiguous source anchor(s) matched multiple runtime nodes.",
            "Make the runtime identifier unique within the rendered hierarchy before relying on the correlation."
        )
        if (medium > 0) diagnostics += EvidenceDiagnostic(
            "SOURCE_CORRELATION_MEDIUM_CONFIDENCE", EvidenceDiagnosticSeverity.INFO,
            "$medium source anchor(s) matched using accessible labels rather than stable identifiers.",
            "Prefer a unique resource ID or Compose test tag when a stronger correlation is needed."
        )
        return diagnostics
    }
}
