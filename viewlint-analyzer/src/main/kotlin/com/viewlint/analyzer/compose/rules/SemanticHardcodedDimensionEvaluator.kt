package com.viewlint.analyzer.compose.rules

import com.viewlint.analyzer.model.ComponentRole
import com.viewlint.analyzer.model.SemanticSourceKind
import com.viewlint.analyzer.model.SemanticUiModel
import com.viewlint.core.Confidence
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintFinding

internal object SemanticHardcodedDimensionEvaluator {
    private val callKey = Regex("""modifierChain\.(\d+)\.call\.(\d+)""")
    private val dimensionValue = Regex("""(?:width|height|size)\s*\(\s*([0-9]+(?:\.[0-9]+)?)\s*\.\s*dp""")

    fun evaluate(model: SemanticUiModel, ruleId: String): List<ViewlintFinding> = buildList {
        for (node in model.nodes) {
            if (node.source.kind != SemanticSourceKind.COMPOSE) continue
            val facts = node.rawFacts
            if (facts["isStateHolder"] == "true" ||
                facts["hasAdaptiveCues"] == "true" ||
                facts["hasDelegatedAdaptiveCues"] == "true"
            ) continue

            val hasTextContent = facts["hasTextContent"] == "true"
            if (node.role == ComponentRole.INPUT_SURFACE) continue
            if (node.role == ComponentRole.LEAF_CONTROL && !hasTextContent) continue

            val callsByChain = facts.keys.mapNotNull { key ->
                callKey.matchEntire(key)?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() }
            }.groupBy({ it.first }, { it.second }).toSortedMap()

            val reportedCalls = mutableSetOf<String>()
            for ((chainIndex, callIndexes) in callsByChain) {
                val prefix = "modifierChain.$chainIndex"
                val calls = callIndexes.distinct().sorted().mapNotNull { facts["$prefix.call.$it"] }
                val target = facts["$prefix.target"].orEmpty().lowercase()
                val scrollMitigated = facts["$prefix.scroll"] == "true" || target in setOf(
                    "lazycolumn", "lazyrow", "lazyverticalgrid", "lazyhorizontalgrid",
                    "lazyverticalstaggeredgrid", "lazyhorizontalstaggeredgrid"
                )
                if (scrollMitigated) continue

                val fixedWidth = calls.any { it.startsWith("width(") && "dp" in it && "required" !in it }
                val fixedHeight = calls.any { it.startsWith("height(") && "dp" in it && "required" !in it }
                val fixedSize = calls.any { it.startsWith("size(") && "dp" in it && "required" !in it }
                if ((fixedWidth && fixedHeight) || fixedSize) continue

                for (call in calls) {
                    if ("dp" !in call || "required" in call) continue
                    if (!(call.startsWith("width(") || call.startsWith("height(") || call.startsWith("size("))) continue
                    val dpValue = dimensionValue.find(call)?.groupValues?.get(1)?.toDoubleOrNull() ?: continue
                    if (dpValue <= 48.0) continue
                    if (dpValue <= 64.0 && !hasTextContent) continue
                    if (!reportedCalls.add(call)) continue

                    val dimensionType = when {
                        call.startsWith("height(") -> "height"
                        call.startsWith("width(") -> "width"
                        else -> "dimension"
                    }
                    val confidence = when {
                        node.role == ComponentRole.UNKNOWN -> Confidence.MEDIUM
                        (node.role == ComponentRole.SCREEN_LAYOUT || node.role == ComponentRole.CONTENT_CONTAINER) && dpValue > 120.0 -> Confidence.HIGH
                        dpValue > 64.0 -> Confidence.MEDIUM
                        else -> Confidence.LOW
                    }
                    add(
                        ViewlintFinding(
                            ruleId = ruleId,
                            title = "Composable uses hardcoded dimensions",
                            message = "Composable '${node.name}' uses a fixed ${dpValue.toInt()}dp $dimensionType ('$call') on a layout region without detectable adaptive handling.",
                            severity = Severity.WARNING,
                            confidence = confidence,
                            file = node.source.span.file.toString(),
                            evidence = call,
                            remediation = "Review whether '${node.name}' needs to expand across foldables, tablets, or split-screen windows. Consider using flexible modifiers (fillMaxWidth, weight) or adapting to WindowSizeClass / BoxWithConstraints.",
                            line = node.source.span.startLine
                        ).withSourceLocation(
                            column = node.source.span.startColumn ?: 1,
                            endLine = node.source.span.endLine,
                            endColumn = node.source.span.endColumn
                        )
                        )
                    )
                }
            }
        }
    }
}
