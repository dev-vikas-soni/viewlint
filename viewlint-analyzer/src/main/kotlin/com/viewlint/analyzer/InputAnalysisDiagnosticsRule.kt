package com.viewlint.analyzer

import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule

/**
 * Reports source files that could not be parsed or were only partially extracted by the analyzers.
 *
 * This is an input-completeness diagnostic, not a Kotlin or Android resource compiler.
 * A successful lexical parse does not prove that every construct was understood.
 */
class InputAnalysisDiagnosticsRule : ViewlintRule {

    override val id = "INPUT"

    override val description =
        "Reports source inputs that could not be parsed or were only partially extracted during static analysis"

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
            when (parsed.status) {
                com.viewlint.analyzer.compose.ComposeParseStatus.FAILED -> {
                    val reason = parsed.error ?: "Unknown Kotlin source processing failure"
                    add(
                        ViewlintFinding(
                            ruleId = id,
                            title = "Compose source analysis incomplete",
                            message = "ViewLint could not read or lexically process Kotlin source ${source.fileName}; Compose rules may have skipped this file. Reason: $reason",
                            severity = Severity.ERROR,
                            confidence = Confidence.HIGH,
                            file = source.toString(),
                            evidence = reason,
                            remediation = "Ensure the Kotlin source is present and readable, then rerun ViewLint."
                        )
                    )
                }

                com.viewlint.analyzer.compose.ComposeParseStatus.PARTIAL -> {
                    val incomplete = parsed.incompleteDeclarations
                    val first = incomplete.first()
                    val evidence = incomplete.take(3).joinToString("; ") { "line ${it.line}: ${it.reason}" }
                    add(
                        ViewlintFinding(
                            ruleId = id,
                            title = "Compose analysis partially incomplete",
                            message = "ViewLint could not confidently extract ${incomplete.size} @Composable declaration(s) in ${source.fileName}. Findings from supported declarations are retained, but this file may contain unreported UI risks.",
                            severity = Severity.WARNING,
                            confidence = Confidence.MEDIUM,
                            file = source.toString(),
                            line = first.line,
                            evidence = evidence,
                            remediation = "Rewrite the reported declarations using supported block-bodied forms or review them manually. Custom meta-annotations, wrapper annotations, and unresolved Kotlin symbols remain outside the lexical parser contract."
                        )
                    )
                }

                com.viewlint.analyzer.compose.ComposeParseStatus.NO_KNOWN_GAPS -> Unit
            }
        }
    }
}
