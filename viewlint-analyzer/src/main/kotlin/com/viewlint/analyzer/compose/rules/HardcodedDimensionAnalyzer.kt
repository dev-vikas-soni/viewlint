package com.viewlint.analyzer.compose.rules

import com.viewlint.analyzer.compose.ComposeSemanticModelAdapter
import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule

class HardcodedDimensionAnalyzer : ViewlintRule {
    override val id = "FF007"
    override val description = "Detects potentially restrictive hardcoded dimensions in Compose modifier chains"

    override fun analyze(context: ViewlintContext): List<ViewlintFinding> {
        if (context.kotlinSources.isEmpty()) return emptyList()
        return buildList {
            val parsedFiles = ComposeSourceParser.parseSources(context.kotlinSources.map { it.toFile() })
            for (parsed in parsedFiles) {
                val model = ComposeSemanticModelAdapter.project(parsed) ?: continue
                addAll(SemanticHardcodedDimensionEvaluator.evaluate(model, id))
            }
        }
    }
}
