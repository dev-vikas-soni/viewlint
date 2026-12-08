package com.viewlint.core.reporting.sarif

import com.viewlint.core.reporting.ViewlintReport
import com.viewlint.core.reporting.insights.FindingInsightEngine
import java.security.MessageDigest

object SarifReportWriter {

    fun write(report: ViewlintReport): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"\$schema\": \"https://docs.oasis-open.org/sarif/sarif/v2.1.0/os/schemas/sarif-schema-2.1.0.json\",\n")
        sb.append("  \"version\": \"2.1.0\",\n")
        sb.append("  \"runs\": [\n")
        sb.append("    {\n")
        sb.append("      \"tool\": {\n")
        sb.append("        \"driver\": {\n")
        sb.append("          \"name\": \"${escapeJson(report.metadata.toolName)}\",\n")
        sb.append("          \"version\": \"${escapeJson(report.metadata.toolVersion)}\",\n")
        sb.append("          \"rules\": [\n")

        val allFindings = report.findings + report.suppressedFindings
        val uniqueRules = allFindings.map { it.ruleId }.distinct().sorted()
        uniqueRules.forEachIndexed { index, ruleId ->
            val finding = allFindings.first { it.ruleId == ruleId }
            sb.append("            {\n")
            sb.append("              \"id\": \"${escapeJson(ruleId)}\",\n")
            sb.append("              \"name\": \"${escapeJson(finding.title)}\",\n")
            sb.append("              \"shortDescription\": {\n")
            sb.append("                \"text\": \"${escapeJson(finding.title)}\"\n")
            sb.append("              },\n")
            sb.append("              \"fullDescription\": {\n")
            sb.append("                \"text\": \"${escapeJson(finding.message)}\"\n")
            sb.append("              },\n")
            sb.append("              \"helpUri\": \"https://github.com/dev-vikas-soni/viewlint/tree/main/docs/rules\"\n")
            sb.append("            }")
            if (index < uniqueRules.size - 1) sb.append(",")
            sb.append("\n")
        }

        sb.append("          ]\n")
        sb.append("        }\n")
        sb.append("      },\n")
        appendReportIntelligence(sb, report)
        sb.append("      \"results\": [\n")

        val sortedFindings = (report.findings.map { it to false } + report.suppressedFindings.map { it to true })
            .sortedWith(compareBy({ it.first.ruleId }, { it.first.file }, { it.first.evidence }))
        sortedFindings.forEachIndexed { index, entry ->
            val finding = entry.first
            val isSuppressed = entry.second
            val level = when (finding.severity.name) {
                "ERROR" -> "error"
                "WARNING" -> "warning"
                else -> "note"
            }
            val relativePath = normalizePath(finding.file)
            val fingerprintInput = "${finding.ruleId}|$relativePath|${finding.evidence.trim().replace(Regex("\\s+"), " ")}"
            val fingerprint = MessageDigest.getInstance("SHA-256")
                .digest(fingerprintInput.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val insight = FindingInsightEngine.enrich(finding)

            sb.append("        {\n")
            sb.append("          \"ruleId\": \"${escapeJson(finding.ruleId)}\",\n")
            sb.append("          \"level\": \"$level\",\n")
            if (isSuppressed) {
                sb.append("          \"suppressions\": [{ \"kind\": \"inSource\", \"status\": \"accepted\", \"justification\": \"Source-level ViewLint suppression\" }],\n")
            }
            finding.fix?.let { fix ->
                val startLine = fix.startLine.coerceAtLeast(1)
                val startColumn = fix.startColumn.coerceAtLeast(1)
                val endLine = fix.endLine.coerceAtLeast(startLine)
                val endColumn = if (endLine == startLine) fix.endColumn.coerceAtLeast(startColumn) else fix.endColumn.coerceAtLeast(1)
                sb.append("          \"fixes\": [{\n")
                sb.append("            \"description\": { \"text\": \"${escapeJson(fix.description)}\" },\n")
                sb.append("            \"artifactChanges\": [{\n")
                sb.append("              \"artifactLocation\": { \"uri\": \"${escapeJson(normalizePath(fix.file))}\" },\n")
                sb.append("              \"replacements\": [{\n")
                sb.append("                \"deletedRegion\": { \"startLine\": $startLine, \"startColumn\": $startColumn, \"endLine\": $endLine, \"endColumn\": $endColumn },\\n")
                sb.append("                \"insertedContent\": { \"text\": \"${escapeJson(fix.replacement)}\" }\n")
                sb.append("              }]\n")
                sb.append("            }]\n")
                sb.append("          }],\n")
            }
            sb.append("          \"message\": {\n")
            sb.append("            \"text\": \"${escapeJson(finding.message)} Remediation: ${escapeJson(finding.remediation)}\"\n")
            sb.append("          },\n")
            sb.append("          \"properties\": {\n")
            sb.append("            \"confidence\": \"${finding.confidence.name}\",\n")
            sb.append("            \"priority\": \"${finding.priority.name}\",\n")
            sb.append("            \"rootCause\": \"${escapeJson(insight.rootCause)}\",\n")
            sb.append("            \"userImpact\": \"${escapeJson(insight.userImpact)}\",\n")
            sb.append("            \"recommendedAction\": \"${escapeJson(insight.recommendedAction)}\",\n")
            sb.append("            \"verificationSteps\": [")
            insight.verificationSteps.forEachIndexed { stepIndex, step ->
                if (stepIndex > 0) sb.append(", ")
                sb.append("\"${escapeJson(step)}\"")
            }
            sb.append("],\n")
            sb.append("            \"affectedConfigurations\": [")
            insight.affectedConfigurations.forEachIndexed { configIndex, configuration ->
                if (configIndex > 0) sb.append(", ")
                sb.append("\"${escapeJson(configuration)}\"")
            }
            sb.append("]\n")
            sb.append("          },\n")
            sb.append("          \"partialFingerprints\": {\n")
            sb.append("            \"primaryLocationLineHash\": \"$fingerprint\"\n")
            sb.append("          },\n")
            sb.append("          \"locations\": [\n")
            sb.append("            {\n")
            sb.append("              \"physicalLocation\": {\n")
            sb.append("                \"artifactLocation\": {\n")
            sb.append("                  \"uri\": \"${escapeJson(relativePath)}\"\n")
            sb.append("                },\n")
            sb.append("                \"region\": { \"startLine\": ${finding.line.coerceAtLeast(1)}, \"startColumn\": ${finding.column.coerceAtLeast(1)}")
            finding.endLine?.let { sb.append(", \"endLine\": ${it.coerceAtLeast(finding.line)}") }
            finding.endColumn?.let { sb.append(", \"endColumn\": ${it.coerceAtLeast(1)}") }
            sb.append(" }\n")
            sb.append("              }\n")
            sb.append("            }\n")
            sb.append("          ]\n")
            sb.append("        }")
            if (index < sortedFindings.size - 1) sb.append(",")
            sb.append("\n")
        }

        sb.append("      ]\n")
        sb.append("    }\n")
        sb.append("  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    private fun appendReportIntelligence(sb: StringBuilder, report: ViewlintReport) {
        val data = com.viewlint.core.reporting.ReportIntelligenceBuilder.build(report)
        sb.append("      \"properties\": { \"rootCauseGroups\": [")
        sb.append(data.rootCauseGroups.joinToString(", ") { group ->
            "{ \"id\": \"${escapeJson(group.id)}\", \"rootCause\": \"${escapeJson(group.rootCause)}\", \"findingCount\": ${group.findings.size} }"
        })
        sb.append("], \"inferredConfigurations\": [")
        sb.append(data.inferredConfigurations.joinToString(", ") { item ->
            "{ \"configuration\": \"${escapeJson(item.configuration)}\", \"state\": \"${item.state}\", \"scenarioIds\": [${item.scenarioIds.joinToString(", ") { id -> "\" ${escapeJson(id)}\"".trim() }}] }"
        })
        sb.append("], \"suppressedFindingCount\": ${report.suppressedFindings.size}, \"suppressionAudit\": [")
        sb.append(report.suppressionAudit.joinToString(", ") { entry -> "\"${escapeJson(entry)}\"" })
        sb.append("], ")
        val delta = data.riskDelta
        if (delta == null) sb.append("\"riskDelta\": null },\n")
        else sb.append("\"riskDelta\": { \"beforeRisk\": ${delta.beforeRisk}, \"afterRisk\": ${delta.afterRisk}, \"riskChange\": ${delta.riskChange}, \"newCount\": ${delta.newCount}, \"resolvedCount\": ${delta.resolvedCount}, \"escalatedCount\": ${delta.escalatedCount}, \"deescalatedCount\": ${delta.deescalatedCount} } },\n")
    }

    private fun normalizePath(filePath: String): String {
        var normalized = filePath.replace("\\", "/")
        if (normalized.contains("/viewlint/")) {
            normalized = normalized.substringAfter("/viewlint/")
        } else if (normalized.contains("/fold-fail/")) {
            normalized = normalized.substringAfter("/fold-fail/")
        } else if (normalized.startsWith("/")) {
            val parts = normalized.split("/")
            if (parts.size > 3) {
                normalized = parts.takeLast(3).joinToString("/")
            }
        }
        return normalized
    }

    private fun escapeJson(input: String): String =
        input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\u000C", "\\f")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
}
