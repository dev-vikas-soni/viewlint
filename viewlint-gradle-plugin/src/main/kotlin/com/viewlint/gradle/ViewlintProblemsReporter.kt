package com.viewlint.gradle

import com.viewlint.api.ViewlintFinding
import org.gradle.api.Action
import org.gradle.api.problems.ProblemReporter
import org.gradle.api.problems.ProblemSpec
import org.gradle.api.problems.Problems
import java.nio.file.Path

/**
 * Optional Gradle Problems API bridge.
 *
 * Gradle 8.9/8.10 expose the incubating Problems service but not the
 * Problems.getReporter() accessor. The bridge therefore detects that accessor
 * at runtime and leaves SARIF/console reporting as the portable fallback.
 * Gradle 8.11+ receives structured, source-linked diagnostics.
 */
internal class ViewlintProblemsReporter(problems: Problems) {
    private val reporter: ProblemReporter? = runCatching {
        val accessor = problems.javaClass.methods.firstOrNull {
            it.name == "getReporter" && it.parameterCount == 0
        } ?: return@runCatching null
        accessor.invoke(problems) as? ProblemReporter
    }.getOrNull()

    val isAvailable: Boolean
        get() = reporter != null

    fun report(findings: List<ViewlintFinding>, projectRoot: Path) {
        val target = reporter ?: return
        findings.forEach { finding ->
            val sourcePath = projectRoot.resolve(finding.file).normalize().toString()
            target.reporting(Action<ProblemSpec> { spec ->
                spec.id(
                    "viewlint-${finding.ruleId.lowercase().replace('_', '-')}",
                    "${finding.ruleId}: ${finding.title}"
                )
                    .contextualLabel("${finding.ruleId} in ${finding.file}")
                    .details(finding.message)
                    .solution(finding.remediation)
                    .documentedAt("https://github.com/dev-vikas-soni/viewlint/tree/main/docs/rules")
                    .lineInFileLocation(sourcePath, finding.line.coerceAtLeast(1), finding.column.coerceAtLeast(1))
            })
        }
    }
}
