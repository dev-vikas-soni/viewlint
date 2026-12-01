package com.viewlint.core

class ViewlintEngine @JvmOverloads constructor(
    private val rules: List<ViewlintRule>,
    private val initialFindings: List<ViewlintFinding> = emptyList(),
    private val ruleOptionsMap: Map<String, Map<String, String>> = emptyMap()
) {

    fun analyze(context: ViewlintContext): List<ViewlintFinding> = AnalysisScope.withScope {
        val findings = mutableListOf<ViewlintFinding>()
        findings.addAll(initialFindings)

        for (rule in rules) {
            val specificOptions = ruleOptionsMap[rule.id] ?: context.options
            val ruleContext = if (specificOptions != context.options) {
                context.copy(options = specificOptions)
            } else {
                context
            }

            try {
                findings.addAll(rule.analyze(ruleContext))
            } catch (e: Exception) {
                findings.add(
                    ViewlintFinding(
                        ruleId = "SYSTEM",
                        title = "Rule execution failed: ${rule.id}",
                        message = "Rule ${rule.id} (${rule.javaClass.simpleName}) threw an exception: ${e.message}",
                        severity = Severity.ERROR,
                        confidence = Confidence.HIGH,
                        file = context.projectRoot.toString(),
                        evidence = e.stackTraceToString().take(500),
                        remediation = "Inspect stack trace and fix rule analysis logic or malformed input."
                    )
                )
            }
        }
        val uniqueFindings = findings.distinctBy { finding ->
            listOf(finding.ruleId, finding.file, finding.line.toString(), finding.evidence, finding.message.take(60))
        }

        return uniqueFindings.sortedWith(
            compareBy(
                { it.ruleId },
                { it.file }
            )
        )
    }
}
