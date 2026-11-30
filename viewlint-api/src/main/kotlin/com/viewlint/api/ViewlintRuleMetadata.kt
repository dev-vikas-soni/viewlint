package com.viewlint.api

data class ViewlintRuleMetadata(
    val id: String,
    val name: String,
    val description: String,
    val category: String = "General",
    val defaultSeverity: Severity = Severity.WARNING,
    val documentationUrl: String? = null,
    val apiVersion: String = ViewlintApiVersion.CURRENT
) {
    init {
        require(id.isNotBlank()) { "Rule ID cannot be blank." }
        require(name.isNotBlank()) { "Rule name cannot be blank." }
        require(description.isNotBlank()) { "Rule description cannot be blank." }
    }
}
