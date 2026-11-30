package com.acme.rules

import com.viewlint.api.ViewlintRule
import com.viewlint.api.ViewlintRuleProvider

class AcmeRuleProvider : ViewlintRuleProvider {
    override fun createRules(): List<ViewlintRule> {
        return listOf(HardcodedContainerWidthRule())
    }
}
