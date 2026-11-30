package com.viewlint.api

interface ViewlintRule {
    val id: String
    val description: String
        get() = metadata.description
    val metadata: ViewlintRuleMetadata
        get() = ViewlintRuleMetadata(
            id = id,
            name = id,
            description = "Rule $id",
            category = "General",
            defaultSeverity = Severity.WARNING
        )

    fun analyze(context: ViewlintRuleContext): List<ViewlintFinding>
}
