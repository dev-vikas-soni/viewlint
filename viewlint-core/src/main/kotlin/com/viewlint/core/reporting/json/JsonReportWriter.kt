package com.viewlint.core.reporting.json

import com.viewlint.core.reporting.ViewlintReport
import com.viewlint.core.reporting.insights.FindingInsightEngine

object JsonReportWriter {

    fun write(report: ViewlintReport): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"schemaVersion\": \"${report.metadata.schemaVersion}\",\n")
        sb.append("  \"toolName\": \"${report.metadata.toolName}\",\n")
        sb.append("  \"toolVersion\": \"${report.metadata.toolVersion}\",\n")
        sb.append("  \"generatedAt\": \"${report.metadata.generatedAt}\",\n")
        sb.append("  \"projectName\": \"${escapeJson(report.metadata.projectName)}\",\n")
        val variant = report.metadata.variantContext
        if (variant != null) {
            sb.append("  \"variant\": {\n")
            sb.append("    \"name\": \""+escapeJson(variant.variantName)+"\",\n")
            sb.append("    \"buildType\": "+(variant.buildType.value?.let { "\""+escapeJson(it)+"\"" } ?: "null")+",\n")
            sb.append("    \"productFlavors\": {")
            val flavors = variant.productFlavors.value.orEmpty().entries.sortedBy { it.key }
            if (flavors.isNotEmpty()) sb.append("\n")
            flavors.forEachIndexed { index, entry ->
                sb.append("      \""+escapeJson(entry.key)+"\": \""+escapeJson(entry.value)+"\"")
                if (index < flavors.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append(if (flavors.isEmpty()) "},\n" else "    },\n")
            sb.append("    \"targetSdk\": "+(variant.platform.targetSdk.value?.toString() ?: "null")+",\n")
            sb.append("    \"targetSdkSource\": \""+variant.platform.targetSdk.source+"\",\n")
            sb.append("    \"compileSdk\": "+(variant.platform.compileSdk.value?.toString() ?: "null")+",\n")
            sb.append("    \"compileSdkSource\": \""+variant.platform.compileSdk.source+"\",\n")
            sb.append("    \"sourceManifest\": "+(variant.sourceManifest.value?.let { "\""+escapeJson(it)+"\"" } ?: "null")+",\n")
            sb.append("    \"sourceManifests\": "+(variant.sourceManifests.value?.let { paths ->
                paths.joinToString(prefix = "[", postfix = "]") { "\""+escapeJson(it)+"\"" }
            } ?: "null")+",\n")
            sb.append("    \"mergedManifest\": "+(variant.mergedManifest.value?.let { "\""+escapeJson(it)+"\"" } ?: "null")+"\n")
            sb.append("  },\n")
        }
        
        if (report.score != null) {
            sb.append("  \"score\": {\n")
            sb.append("    \"overallScore\": ${report.score.overallScore},\n")
            sb.append("    \"criticalCount\": ${report.score.criticalCount},\n")
            sb.append("    \"highCount\": ${report.score.highCount},\n")
            sb.append("    \"mediumCount\": ${report.score.mediumCount},\n")
            sb.append("    \"lowCount\": ${report.score.lowCount},\n")
            sb.append("    \"limitationNotice\": \"${escapeJson(report.score.limitationNotice)}\",\n")
            sb.append("    \"categoryScores\": {\n")
            val sortedCategories = report.score.categoryScores.entries.sortedBy { it.key }
            sortedCategories.forEachIndexed { index, entry ->
                sb.append("      \"${escapeJson(entry.key)}\": ${entry.value}")
                if (index < sortedCategories.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("    }\n")
            sb.append("  },\n")
        }

        if (report.qualityGateResult != null) {
            sb.append("  \"qualityGate\": {\n")
            sb.append("    \"passed\": ${report.qualityGateResult.passed},\n")
            sb.append("    \"failedReasons\": [\n")
            report.qualityGateResult.failedReasons.forEachIndexed { index, reason ->
                sb.append("      \"${escapeJson(reason)}\"")
                if (index < report.qualityGateResult.failedReasons.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("    ]\n")
            sb.append("  },\n")
        }

        if (report.validationCoverage != null) {
            val vc = report.validationCoverage
            sb.append("  \"validationCoverage\": {\n")
            sb.append("    \"overallCoveragePercentage\": ${vc.overallCoveragePercentage},\n")
            sb.append("    \"totalProfiles\": ${vc.totalProfiles},\n")
            sb.append("    \"coveredProfiles\": ${vc.coveredProfiles},\n")
            sb.append("    \"unknownEvidenceCount\": ${vc.unknownEvidenceCount},\n")
            sb.append("    \"profileSummaries\": [\n")
            vc.profileSummaries.forEachIndexed { index, ps ->
                sb.append("      {\n")
                sb.append("        \"profileId\": \"${escapeJson(ps.profileId)}\",\n")
                sb.append("        \"profileName\": \"${escapeJson(ps.profileName)}\",\n")
                sb.append("        \"scenario\": \"${ps.scenario}\",\n")
                sb.append("        \"status\": \"${ps.status}\",\n")
                sb.append("        \"evidenceCount\": ${ps.evidenceCount}\n")
                sb.append("      }")
                if (index < vc.profileSummaries.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("    ]\n")
            sb.append("  },\n")
        }

        if (report.baselineComparison != null) {
            sb.append("  \"baselineComparison\": {\n")
            sb.append("    \"unchangedCount\": ${report.baselineComparison.unchangedCount},\n")
            sb.append("    \"newCount\": ${report.baselineComparison.newCount},\n")
            sb.append("    \"resolvedCount\": ${report.baselineComparison.resolvedCount},\n")
            sb.append("    \"resolvedFindings\": [\n")
            report.baselineComparison.resolvedFindings.forEachIndexed { index, sig ->
                sb.append("      \"${escapeJson(sig)}\"")
                if (index < report.baselineComparison.resolvedFindings.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("    ]\n")
            sb.append("  },\n")
        }

        if (report.modules != null) {
            sb.append("  \"modules\": {\n")
            val sortedModules = report.modules.entries.sortedBy { it.key }
            sortedModules.forEachIndexed { index, entry ->
                val mod = entry.value
                sb.append("    \"${escapeJson(entry.key)}\": {\n")
                sb.append("      \"moduleName\": \"${escapeJson(mod.moduleName)}\",\n")
                sb.append("      \"score\": ${mod.score},\n")
                sb.append("      \"totalFindings\": ${mod.totalFindings},\n")
                sb.append("      \"errorCount\": ${mod.errorCount},\n")
                sb.append("      \"warningCount\": ${mod.warningCount}\n")
                sb.append("    }")
                if (index < sortedModules.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("  },\n")
        }

        appendReportIntelligence(sb, report)
        sb.append("  \"summary\": {\n")
        sb.append("    \"totalFindings\": ${report.summary.totalFindings},\n")
        sb.append("    \"errorCount\": ${report.summary.errorCount},\n")
        sb.append("    \"warningCount\": ${report.summary.warningCount},\n")
        sb.append("    \"infoCount\": ${report.summary.infoCount},\n")
        sb.append("    \"byRule\": {\n")
        val sortedRules = report.summary.byRule.entries.sortedBy { it.key }
        sortedRules.forEachIndexed { index, entry ->
            sb.append("      \"${entry.key}\": ${entry.value}")
            if (index < sortedRules.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("    }\n")
        sb.append("  },\n")
        sb.append("  \"suppressionSummary\": {\n")
        sb.append("    \"suppressedCount\": ${report.suppressedFindings.size},\n")
        sb.append("    \"auditEntryCount\": ${report.suppressionAudit.size}\n")
        sb.append("  },\n")
        sb.append("  \"suppressedFindings\": [\n")
        report.suppressedFindings.sortedWith(compareBy({ it.ruleId }, { it.file }, { it.evidence })).forEachIndexed { index, finding ->
            sb.append("    {\n")
            sb.append("      \"ruleId\": \"${escapeJson(finding.ruleId)}\",\n")
            sb.append("      \"title\": \"${escapeJson(finding.title)}\",\n")
            sb.append("      \"message\": \"${escapeJson(finding.message)}\",\n")
            sb.append("      \"severity\": \"${finding.severity.name}\",\n")
            sb.append("      \"confidence\": \"${finding.confidence.name}\",\n")
            sb.append("      \"file\": \"${escapeJson(finding.file)}\",\n")
            sb.append("      \"line\": ${finding.line},\n")
            sb.append("      \"column\": ${finding.column},\n")
            finding.endLine?.let { sb.append("      \"endLine\": $it,\n") }
            finding.endColumn?.let { sb.append("      \"endColumn\": $it,\n") }
            sb.append("      \"evidence\": \"${escapeJson(finding.evidence)}\",\n")
            sb.append("      \"remediation\": \"${escapeJson(finding.remediation)}\"\n")
            sb.append("    }")
            if (index < report.suppressedFindings.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")
        sb.append("  \"suppressionAudit\": [\n")
        report.suppressionAudit.forEachIndexed { index, entry ->
            sb.append("    \"${escapeJson(entry)}\"")
            if (index < report.suppressionAudit.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")
        sb.append("  \"findings\": [\n")
        val sortedFindings = report.findings.sortedWith(compareBy({ it.ruleId }, { it.file }, { it.evidence }))
        sortedFindings.forEachIndexed { index, finding ->
            sb.append("    {\n")
            sb.append("      \"ruleId\": \"${escapeJson(finding.ruleId)}\",\n")
            sb.append("      \"title\": \"${escapeJson(finding.title)}\",\n")
            sb.append("      \"message\": \"${escapeJson(finding.message)}\",\n")
            sb.append("      \"severity\": \"${finding.severity}\",\n")
            sb.append("      \"confidence\": \"${finding.confidence}\",\n")
            sb.append("      \"priority\": \"${finding.priority}\",\n")
            sb.append("      \"file\": \"${escapeJson(finding.file)}\",\n")
            sb.append("      \"line\": ${finding.line},\n")
            sb.append("      \"column\": ${finding.column},\n")
            finding.endLine?.let { sb.append("      \"endLine\": $it,\n") }
            finding.endColumn?.let { sb.append("      \"endColumn\": $it,\n") }
            sb.append("      \"evidence\": \"${escapeJson(finding.evidence)}\",\n")
            val insight = FindingInsightEngine.enrich(finding)
            sb.append("      \"remediation\": \"${escapeJson(finding.remediation)}\",\n")
            sb.append("      \"insight\": {\n")
            sb.append("        \"rootCause\": \"${escapeJson(insight.rootCause)}\",\n")
            sb.append("        \"userImpact\": \"${escapeJson(insight.userImpact)}\",\n")
            sb.append("        \"recommendedAction\": \"${escapeJson(insight.recommendedAction)}\",\n")
            sb.append("        \"verificationSteps\": [")
            insight.verificationSteps.forEachIndexed { stepIndex, step ->
                if (stepIndex > 0) sb.append(", ")
                sb.append("\"${escapeJson(step)}\"")
            }
            sb.append("],\n")
            sb.append("        \"affectedConfigurations\": [")
            insight.affectedConfigurations.forEachIndexed { configIndex, configuration ->
                if (configIndex > 0) sb.append(", ")
                sb.append("\"${escapeJson(configuration)}\"")
            }
            sb.append("]\n")
            sb.append("      }\n")
            sb.append("    }")
            if (index < sortedFindings.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    private fun appendReportIntelligence(sb: StringBuilder, report: ViewlintReport) {
        val data = com.viewlint.core.reporting.ReportIntelligenceBuilder.build(report)
        sb.append("  \"rootCauseGroups\": [")
        sb.append(data.rootCauseGroups.joinToString(", ") { group ->
            "{ \"id\": \"${escapeJson(group.id)}\", \"rootCause\": \"${escapeJson(group.rootCause)}\", \"findingCount\": ${group.findings.size} }"
        })
        sb.append("],\n  \"inferredConfigurations\": [")
        sb.append(data.inferredConfigurations.joinToString(", ") { item ->
            "{ \"configuration\": \"${escapeJson(item.configuration)}\", \"state\": \"${item.state}\", \"scenarioIds\": [${item.scenarioIds.joinToString(", ") { id -> "\" ${escapeJson(id)}\"".trim() }}] }"
        })
        sb.append("],\n")
        val delta = data.riskDelta
        if (delta == null) sb.append("  \"riskDelta\": null,\n")
        else sb.append("  \"riskDelta\": { \"beforeRisk\": ${delta.beforeRisk}, \"afterRisk\": ${delta.afterRisk}, \"riskChange\": ${delta.riskChange}, \"newCount\": ${delta.newCount}, \"resolvedCount\": ${delta.resolvedCount}, \"escalatedCount\": ${delta.escalatedCount}, \"deescalatedCount\": ${delta.deescalatedCount} },\n")
    }

    private fun escapeJson(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\u000C", "\\f")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }
}
