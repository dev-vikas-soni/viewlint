package com.acme.rules

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.api.ViewlintRule
import com.viewlint.api.ViewlintRuleContext
import com.viewlint.api.ViewlintRuleMetadata
import java.nio.file.Files

class HardcodedContainerWidthRule : ViewlintRule {

    override val id: String = "ACME001"

    override val metadata: ViewlintRuleMetadata = ViewlintRuleMetadata(
        id = "ACME001",
        name = "No Fixed Width on Adaptive Content Containers",
        description = "Detects hardcoded width constraints on content containers which break screen adaptability.",
        category = "Design System",
        defaultSeverity = Severity.WARNING,
        documentationUrl = "https://acme.internal/design/adaptive-containers"
    )

    override fun analyze(context: ViewlintRuleContext): List<ViewlintFinding> {
        val findings = mutableListOf<ViewlintFinding>()
        val maxAllowedWidthDp = context.options["maxAllowedWidth"]?.removeSuffix("dp")?.toIntOrNull() ?: 360

        for (sourcePath in context.kotlinSources) {
            if (!Files.exists(sourcePath)) continue
            val lines = try { Files.readAllLines(sourcePath) } catch (_: Exception) { continue }

            lines.forEachIndexed { index, line ->
                if (line.contains("Modifier.width(") || line.contains("Modifier.requiredWidth(")) {
                    val match = Regex("""(width|requiredWidth)\((\d+)\.dp\)""").find(line)
                    val widthVal = match?.groupValues?.get(2)?.toIntOrNull()
                    if (widthVal != null && widthVal >= maxAllowedWidthDp) {
                        findings.add(
                            ViewlintFinding(
                                ruleId = id,
                                title = metadata.name,
                                message = "Container width of ${widthVal}dp exceeds maximum allowed adaptive container width of ${maxAllowedWidthDp}dp.",
                                severity = metadata.defaultSeverity,
                                confidence = Confidence.HIGH,
                                file = sourcePath.toString(),
                                evidence = line.trim(),
                                remediation = "Use Modifier.fillMaxWidth() or weight() instead of hardcoded container width.",
                                line = index + 1
                            )
                        )
                    }
                }
            }
        }

        for (layoutRes in context.layouts) {
            if (!Files.exists(layoutRes.path)) continue
            val lines = try { Files.readAllLines(layoutRes.path) } catch (_: Exception) { continue }

            lines.forEachIndexed { index, line ->
                if (line.contains("android:layout_width=\"")) {
                    val match = Regex("""android:layout_width="(\d+)dp"""").find(line)
                    val widthVal = match?.groupValues?.get(1)?.toIntOrNull()
                    if (widthVal != null && widthVal >= maxAllowedWidthDp) {
                        findings.add(
                            ViewlintFinding(
                                ruleId = id,
                                title = metadata.name,
                                message = "XML layout container width of ${widthVal}dp exceeds maximum allowed adaptive width of ${maxAllowedWidthDp}dp.",
                                severity = metadata.defaultSeverity,
                                confidence = Confidence.HIGH,
                                file = layoutRes.path.toString(),
                                evidence = line.trim(),
                                remediation = "Use match_parent or 0dp with weight instead of hardcoded width.",
                                line = index + 1
                            )
                        )
                    }
                }
            }
        }

        return findings
    }
}
