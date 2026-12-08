package com.viewlint.api

/**
 * A single, explicitly reviewed source edit that a rule can safely suggest.
 * End coordinates use the SARIF convention: the end position is exclusive.
 */
data class ViewlintFix(
    val description: String,
    val file: String,
    val startLine: Int,
    val startColumn: Int,
    val endLine: Int,
    val endColumn: Int,
    val replacement: String
)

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
    val line: Int = 1
) {
    /**
     * Optional source coordinates added without changing the public constructor
     * or the custom-rule SPI's binary call shape.
     *
     * These coordinates are presentation metadata, not finding identity. Use
     * [withSourceLocation] when producing a finding from a parser with ranges.
     */
    var column: Int = 1
        private set
    var endLine: Int? = null
        private set
    var endColumn: Int? = null
        private set
    var fix: ViewlintFix? = null
        private set

    private fun copyWithMetadata(): ViewlintFinding = copy().also {
        it.column = column
        it.endLine = endLine
        it.endColumn = endColumn
        it.fix = fix
    }

    fun withFix(fix: ViewlintFix?): ViewlintFinding = copyWithMetadata().also {
        it.fix = fix
    }

    fun withSourceLocation(
        column: Int = 1,
        endLine: Int? = null,
        endColumn: Int? = null
    ): ViewlintFinding = copyWithMetadata().also {
        it.column = column.coerceAtLeast(1)
        it.endLine = endLine?.coerceAtLeast(line)
        it.endColumn = endColumn?.coerceAtLeast(1)
    }

    fun withFileAndSourceLocation(
        file: String,
        column: Int = this.column,
        endLine: Int? = this.endLine,
        endColumn: Int? = this.endColumn
    ): ViewlintFinding = copy(file = file).also {
        it.column = column.coerceAtLeast(1)
        it.endLine = endLine?.coerceAtLeast(line)
        it.endColumn = endColumn?.coerceAtLeast(1)
        it.fix = fix?.let { existing -> if (existing.file == this.file) existing.copy(file = file) else existing }
    }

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
