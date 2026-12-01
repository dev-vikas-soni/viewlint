package com.viewlint.analyzer

import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule

/**
 * Reports source files that could not be parsed and therefore were skipped by the analyzers.
 *
 * This is an input-completeness diagnostic, not a Kotlin or Android resource compiler.
 * A successful lexical parse does not prove that every construct was understood.
 */
class InputAnalysisDiagnosticsRule : ViewlintRule {

    override val id = "INPUT"

    override val description =
        "Reports source inputs that could not be parsed and were skipped during static analysis"

    override fun analyze(context: ViewlintContext): List<ViewlintFinding> = buildList {
        context.layouts.distinctBy { it.path }.forEach { layout ->
            val parsed = LayoutParser.parse(layout.path.toFile())
            if (parsed.error != null || parsed.root == null) {
                val reason = parsed.error ?: "XML document has no root element"
                add(
                    ViewlintFinding(
                        ruleId = id,
                        title = "XML layout analysis incomplete",
                        message = "ViewLint could not parse layout ${layout.path.fileName}; XML layout rules may have skipped this file. Reason: $reason",
                        severity = Severity.ERROR,
                        confidence = Confidence.HIGH,
                        file = layout.path.toString(),
                        evidence = reason,
                        remediation = "Fix the XML parse error and rerun ViewLint so layout rules can analyze this resource."
                    )
                )
            }
        }

        context.kotlinSources.distinct().forEach { source ->
            val parsed = ComposeSourceParser.parse(source.toFile())
            if (parsed.error != null) {
                add(
                    ViewlintFinding(
                        ruleId = id,
                        title = "Compose source analysis incomplete",
                        message = "ViewLint could not read or lexically process Kotlin source ${source.fileName}; Compose rules may have skipped this file. Reason: ${parsed.error}",
                        severity = Severity.ERROR,
                        confidence = Confidence.HIGH,
                        file = source.toString(),
                        evidence = parsed.error,
                        remediation = "Ensure the Kotlin source is present and readable, then rerun ViewLint."
                    )
                )
            }

            parsed.warnings.forEach { warning ->
                add(
                    ViewlintFinding(
                        ruleId = id,
                        title = "Compose source analysis partially incomplete",
                        message = "ViewLint skipped one or more composables in ${source.fileName}: $warning",
                        severity = Severity.WARNING,
                        confidence = Confidence.LOW,
                        file = source.toString(),
                        evidence = warning,
                        remediation = "Convert the expression-bodied composable to a block body for current analyzer coverage, or treat findings for this source as incomplete."
                    )
                )
            }
        }
    }
}
