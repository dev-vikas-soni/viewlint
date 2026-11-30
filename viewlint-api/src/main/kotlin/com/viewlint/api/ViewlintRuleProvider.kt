package com.viewlint.api

interface ViewlintRuleProvider {
    fun createRules(): List<ViewlintRule>
}
