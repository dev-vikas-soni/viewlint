package com.viewlint.analyzer

import com.viewlint.core.Confidence
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule
import com.viewlint.core.Severity

class MissingAdaptiveVariantsAnalyzer : ViewlintRule {

    override val id = "FF005"

    override val description =
        "Identifies complex layouts lacking alternative adaptive resource qualifiers"

    override fun analyze(context: ViewlintContext): List<ViewlintFinding> {
        if (context.layouts.isEmpty()) return emptyList()

        val layoutsByName = context.layouts.groupBy { it.name }

        return buildList {
            for ((name, variants) in layoutsByName) {
                // Only the default resource is the baseline whose adaptive alternatives are checked.
                val layout = variants.firstOrNull { it.qualifier == "layout" } ?: continue

                if (AdaptiveLayoutQualifier.hasDistinctWidthVariant(layout, variants)) continue

                val parsed = LayoutParser.parse(layout.path.toFile())
                if (parsed.error != null || parsed.root == null) continue

                val nodeCount = countNodes(parsed.root)
                if (nodeCount > 15) {
                    add(
                        ViewlintFinding(
                            ruleId = id,
                            title = "Complex layout lacks adaptive variants",
                            message = "Layout '$name' has high structural complexity ($nodeCount nodes) but only a single width-adaptive layout variant.",
                            severity = Severity.INFO,
                            confidence = Confidence.LOW,
                            file = layout.path.toString(),
                            evidence = "Node count: $nodeCount, variants: ${variants.map { it.qualifier }}",
                            remediation = "Provide alternative width qualifiers (e.g. layout-w600dp or layout-sw600dp) for tablets and foldables.",
                            line = parsed.root.line
                        ).withSourceLocation(column = parsed.root.column)
                    )
                }
            }
        }
    }

    private fun countNodes(node: LayoutNode): Int {
        return 1 + node.children.sumOf { countNodes(it) }
    }
}
