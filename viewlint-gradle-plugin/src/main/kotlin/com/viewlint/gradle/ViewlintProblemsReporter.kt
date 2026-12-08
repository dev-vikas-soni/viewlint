package com.viewlint.gradle

import com.viewlint.api.ViewlintFinding
import org.gradle.api.Action
import org.gradle.api.problems.ProblemReporter
import org.gradle.api.problems.ProblemSpec
import org.gradle.api.problems.Problems
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

/**
 * Optional Gradle Problems API bridge.
 *
 * Gradle 8.9/8.10 do not expose Problems.getReporter(), so the bridge falls
 * back to ViewLint's normal report channels. Gradle 8.11/8.12 use the
 * incubating reporter.reporting(ProblemSpec) API. Gradle 8.13+ use the
 * ProblemId-based reporter.report(ProblemId, Action) API.
 *
 * Reflection is intentionally limited to version-dependent entry points;
 * source metadata is configured through the stable ProblemSpec contract.
 */
internal class ViewlintProblemsReporter(problems: Problems) {
    private val reporter: ProblemReporter? = runCatching {
        val accessor = problems.javaClass.methods.firstOrNull {
            it.name == "getReporter" && it.parameterCount == 0
        } ?: return@runCatching null
        accessor.invoke(problems) as? ProblemReporter
    }.getOrNull()

    private val problemIds = ConcurrentHashMap<String, Any>()
    private val problemGroup: Any? by lazy { createProblemGroup() }

    val isAvailable: Boolean
        get() = reporter != null

    fun report(findings: List<ViewlintFinding>, projectRoot: Path) {
        val target = reporter ?: return
        findings.forEach { finding ->
            val sourcePath = projectRoot.resolve(finding.file).normalize().toString()
            val action = Action<ProblemSpec> { spec ->
                spec.contextualLabel("${finding.severity.name}: ${finding.ruleId} in ${finding.file}")
                    .details(finding.message)
                    .solution(finding.remediation)
                    .documentedAt("https://github.com/dev-vikas-soni/viewlint/tree/main/docs/rules")
                    .lineInFileLocation(sourcePath, finding.line.coerceAtLeast(1), finding.column.coerceAtLeast(1))
            }

            if (!reportWithProblemId(target, finding, action)) {
                reportWithLegacySpecId(target, finding, action)
            }
        }
    }

    private fun reportWithProblemId(
        target: ProblemReporter,
        finding: ViewlintFinding,
        action: Action<ProblemSpec>
    ): Boolean = runCatching {
        val problemIdClass = Class.forName("org.gradle.api.problems.ProblemId", false, target.javaClass.classLoader)
        val id = problemIds.computeIfAbsent(finding.ruleId) {
            val group = problemGroup ?: error("Gradle ProblemGroup API is unavailable")
            val factory = problemIdClass.methods.firstOrNull {
                it.name == "create" && it.parameterCount == 3
            } ?: error("Gradle ProblemId factory is unavailable")
            factory.invoke(
                null,
                problemName(finding.ruleId),
                "${finding.ruleId}: ${finding.title}",
                group
            )
        }
        val reportMethod = target.javaClass.methods.firstOrNull {
            it.name == "report" && it.parameterCount == 2 && it.parameterTypes[0] == problemIdClass
        } ?: error("Gradle ProblemReporter.report(ProblemId, Action) is unavailable")
        reportMethod.invoke(target, id, action)
        true
    }.getOrDefault(false)

    private fun reportWithLegacySpecId(
        target: ProblemReporter,
        finding: ViewlintFinding,
        action: Action<ProblemSpec>
    ): Boolean = runCatching {
        val method = target.javaClass.methods.firstOrNull {
            it.name == "reporting" && it.parameterCount == 1
        } ?: error("Gradle legacy ProblemReporter.reporting(Action) is unavailable")
        val legacyAction = Action<ProblemSpec> { spec ->
            val idMethod = spec.javaClass.methods.firstOrNull {
                it.name == "id" && it.parameterCount == 2
            } ?: error("Gradle legacy ProblemSpec.id(String, String) is unavailable")
            idMethod.invoke(spec, problemName(finding.ruleId), "${finding.ruleId}: ${finding.title}")
            action.execute(spec)
        }
        method.invoke(target, legacyAction)
        true
    }.getOrDefault(false)

    private fun problemName(ruleId: String): String =
        "viewlint-" + ruleId.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    private fun createProblemGroup(): Any? = runCatching {
        val groupClass = Class.forName("org.gradle.api.problems.ProblemGroup", false, reporter?.javaClass?.classLoader)
        val factory = groupClass.methods.firstOrNull {
            it.name == "create" && it.parameterCount == 2
        } ?: return@runCatching null
        factory.invoke(null, "viewlint", "ViewLint")
    }.getOrNull()
}
