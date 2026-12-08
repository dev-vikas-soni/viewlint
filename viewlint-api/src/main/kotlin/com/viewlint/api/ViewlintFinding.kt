package com.viewlint.api

data class ViewlintFinding(
    val ruleId: String,
    val title: String,
    val message: String,
    val severity: Severity,
    val confidence: Confidence,
    val file: String,
    val evidence: String,
    val remediation: String,
    val priority: Priority = calculatePriority(severity, confidence),
    val line: Int = 1,
    val column: Int = 1,
    val endLine: Int? = null,
    val endColumn: Int? = null
) {
    companion object {
        fun calculatePriority(severity: Severity, confidence: Confidence): Priority {
            return when {
                severity == Severity.ERROR && confidence == Confidence.HIGH -> Priority.CRITICAL
                severity == Severity.ERROR -> Priority.HIGH
                severity == Severity.WARNING && confidence == Confidence.HIGH -> Priority.HIGH
                severity == Severity.WARNING && confidence == Confidence.MEDIUM -> Priority.MEDIUM
                severity == Severity.WARNING -> Priority.LOW
                else -> Priority.LOW
            }
        }
    }
}
