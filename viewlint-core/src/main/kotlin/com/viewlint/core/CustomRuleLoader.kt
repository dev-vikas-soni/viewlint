package com.viewlint.core

import com.viewlint.api.ViewlintApiVersion
import com.viewlint.api.ViewlintRule
import com.viewlint.api.ViewlintRuleProvider
import java.util.ServiceLoader

data class CustomRuleLoadResult(
    val rules: List<ViewlintRule>,
    val systemFindings: List<ViewlintFinding> = emptyList()
)

object CustomRuleLoader {

    private const val RESERVED_PREFIX = "FF"
    private val VALID_ID_REGEX = Regex("^[A-Za-z0-9_-]+$")

    fun loadCustomRules(
        classLoader: ClassLoader,
        builtinRuleIds: Set<String> = emptySet()
    ): CustomRuleLoadResult {
        val rules = mutableListOf<ViewlintRule>()
        val systemFindings = mutableListOf<ViewlintFinding>()
        val seenIds = HashSet(builtinRuleIds)

        val providers = try {
            ServiceLoader.load(ViewlintRuleProvider::class.java, classLoader).toList()
        } catch (e: Exception) {
            systemFindings.add(
                ViewlintFinding(
                    ruleId = "SYSTEM",
                    title = "Failed to load custom rule providers",
                    message = "ServiceLoader failed to instantiate rule providers: ${e.message}",
                    severity = Severity.ERROR,
                    confidence = Confidence.HIGH,
                    file = "viewlintRules",
                    evidence = e.stackTraceToString().take(500),
                    remediation = "Verify custom rule JAR packaging and provider class availability."
                )
            )
            return CustomRuleLoadResult(emptyList(), systemFindings)
        }

        for (provider in providers) {
            val providerName = provider.javaClass.name
            val createdRules = try {
                provider.createRules()
            } catch (e: Exception) {
                systemFindings.add(
                    ViewlintFinding(
                        ruleId = "SYSTEM",
                        title = "Custom rule provider failure",
                        message = "Provider '$providerName' threw an exception during createRules(): ${e.message}",
                        severity = Severity.ERROR,
                        confidence = Confidence.HIGH,
                        file = providerName,
                        evidence = e.stackTraceToString().take(500),
                        remediation = "Fix exception in $providerName.createRules()."
                    )
                )
                continue
            }

            for (rule in createdRules) {
                val ruleId = rule.id
                if (ruleId.isBlank()) {
                    systemFindings.add(
                        ViewlintFinding(
                            ruleId = "SYSTEM",
                            title = "Invalid custom rule ID",
                            message = "Provider '$providerName' produced a rule with a blank ID.",
                            severity = Severity.ERROR,
                            confidence = Confidence.HIGH,
                            file = providerName,
                            evidence = "Rule class: ${rule.javaClass.name}",
                            remediation = "Specify a non-blank, unique rule ID."
                        )
                    )
                    continue
                }

                if (!VALID_ID_REGEX.matches(ruleId)) {
                    systemFindings.add(
                        ViewlintFinding(
                            ruleId = "SYSTEM",
                            title = "Invalid custom rule ID format",
                            message = "Rule '$ruleId' in provider '$providerName' contains invalid characters. Must match regex: ${VALID_ID_REGEX.pattern}",
                            severity = Severity.ERROR,
                            confidence = Confidence.HIGH,
                            file = providerName,
                            evidence = "Rule ID: $ruleId",
                            remediation = "Use alphanumeric characters, underscores, or hyphens for custom rule IDs."
                        )
                    )
                    continue
                }

                if (ruleId.uppercase().startsWith(RESERVED_PREFIX)) {
                    systemFindings.add(
                        ViewlintFinding(
                            ruleId = "SYSTEM",
                            title = "Reserved rule ID namespace violation",
                            message = "Custom rule '$ruleId' uses the reserved '$RESERVED_PREFIX' namespace. 'FF' rule IDs are reserved for built-in ViewLint rules.",
                            severity = Severity.ERROR,
                            confidence = Confidence.HIGH,
                            file = providerName,
                            evidence = "Rule ID: $ruleId",
                            remediation = "Rename custom rule ID to use a vendor prefix (e.g. ACME001, DESIGN001)."
                        )
                    )
                    continue
                }

                if (!seenIds.add(ruleId)) {
                    systemFindings.add(
                        ViewlintFinding(
                            ruleId = "SYSTEM",
                            title = "Duplicate rule ID detected",
                            message = "Rule ID '$ruleId' from provider '$providerName' collides with an existing built-in or custom rule ID.",
                            severity = Severity.ERROR,
                            confidence = Confidence.HIGH,
                            file = providerName,
                            evidence = "Rule ID: $ruleId",
                            remediation = "Ensure all custom rule IDs across all rule JARs are unique."
                        )
                    )
                    continue
                }

                val apiVersion = rule.metadata.apiVersion
                if (!ViewlintApiVersion.isCompatible(apiVersion)) {
                    systemFindings.add(
                        ViewlintFinding(
                            ruleId = "SYSTEM",
                            title = "Incompatible rule API version",
                            message = "Rule '$ruleId' targets API version '$apiVersion', which is incompatible with runtime API version '${ViewlintApiVersion.CURRENT}'.",
                            severity = Severity.WARNING,
                            confidence = Confidence.HIGH,
                            file = providerName,
                            evidence = "Rule API version: $apiVersion, Runtime API version: ${ViewlintApiVersion.CURRENT}",
                            remediation = "Recompile custom rule artifact against ViewLint API ${ViewlintApiVersion.CURRENT}."
                        )
                    )
                }

                rules.add(rule)
            }
        }

        return CustomRuleLoadResult(
            rules = rules.sortedBy { it.id },
            systemFindings = systemFindings
        )
    }
}
