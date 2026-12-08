package com.viewlint.analyzer.compose.rules

import com.viewlint.analyzer.compose.ComponentRole
import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule

class RequiredSizeAnalyzer : ViewlintRule {

    override val id = "FF008"

    override val description =
        "Detects potentially restrictive uses of requiredWidth, requiredHeight, or requiredSize that override parent constraints"

    override fun analyze(context: ViewlintContext): List<ViewlintFinding> {
        if (context.kotlinSources.isEmpty()) return emptyList()

        val parsedFiles = ComposeSourceParser.parseSources(context.kotlinSources.map { it.toFile() })

        return buildList {
            for (parsed in parsedFiles) {
                if (parsed.error != null) continue
                val sourcePath = parsed.file.toPath()

                for (comp in parsed.composables) {
                    for (call in comp.modifierCalls) {
                        if (REQUIRED_SIZE_CALL.containsMatchIn(call)) {
                            val dpValue = parseDpValue(call) ?: 0.0

                            val isContainerOrLarge = comp.role == ComponentRole.SCREEN_OR_CONTAINER || (dpValue > 48.0 && comp.role != ComponentRole.LEAF_OR_SMALL)
                            val severity = if (isContainerOrLarge) Severity.WARNING else Severity.INFO
                            val confidence = if (isContainerOrLarge) Confidence.HIGH else Confidence.LOW

                            val message = if (isContainerOrLarge) {
                                "Composable '${comp.name}' uses required size modifier '$call' on a content container, overriding parent layout constraints and risking clipping across variable window sizes."
                            } else {
                                "Composable '${comp.name}' uses required size modifier '$call' on a small element, overriding incoming constraints."
                            }

                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Composable uses restrictive required size",
                                    message = message,
                                    severity = severity,
                                    confidence = confidence,
                                    file = sourcePath.toString(),
                                    evidence = call,
                                    remediation = "Use standard width, height, or size modifiers instead of required variants unless overriding parent constraints is strictly necessary.",
                                    line = comp.line
                                ).withSourceLocation(
                                    column = comp.startColumn,
                                    endLine = comp.line + comp.text.count { it == '\n' },
                                    endColumn = comp.endColumn
                                )
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun parseDpValue(call: String): Double? {
        val match = Regex("(?:requiredWidth|requiredHeight|requiredSize)\\s*\\(\\s*([0-9]+(?:\\.[0-9]+)?)\\s*\\.\\s*dp").find(call)
            ?: Regex("([0-9]+(?:\\.[0-9]+)?)\\s*\\.\\s*dp").find(call)
        return match?.groupValues?.get(1)?.toDoubleOrNull()
    }

    private companion object {
        val REQUIRED_SIZE_CALL = Regex("""\b(?:requiredWidth|requiredHeight|requiredSize)\s*\(""")
    }
}
