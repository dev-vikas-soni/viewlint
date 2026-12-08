package com.viewlint.core.qualitygate

import com.viewlint.api.Confidence
import com.viewlint.api.Priority
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.core.reporting.baseline.BaselineComparisonResult
import com.viewlint.core.scoring.AdaptiveUiScore
import org.json.JSONArray
import org.json.JSONObject

data class QualityGateInput(
    val schemaVersion: String = QualityGateInputAdapter.CURRENT_SCHEMA_VERSION,
    val variantName: String,
    val findings: List<ViewlintFinding>,
    val score: AdaptiveUiScore,
    val config: QualityGateConfig,
    val baselineComparison: BaselineComparisonResult? = null
)

object QualityGateInputAdapter {
    const val CURRENT_SCHEMA_VERSION = "1.1"
    private val SUPPORTED_SCHEMA_VERSIONS = setOf("1.0", CURRENT_SCHEMA_VERSION)

    fun toJson(input: QualityGateInput): String {
        val root = JSONObject()
        root.put("schemaVersion", input.schemaVersion)
        root.put("variantName", input.variantName)

        val findingsArray = JSONArray()
        input.findings.forEach { finding ->
            val findingObj = JSONObject()
            findingObj.put("ruleId", finding.ruleId)
            findingObj.put("title", finding.title)
            findingObj.put("message", finding.message)
            findingObj.put("severity", finding.severity.name)
            findingObj.put("confidence", finding.confidence.name)
            findingObj.put("priority", finding.priority.name)
            findingObj.put("file", finding.file)
            findingObj.put("evidence", finding.evidence)
            findingObj.put("remediation", finding.remediation)
            findingObj.put("line", finding.line)
            findingObj.put("column", finding.column)
            finding.endLine?.let { findingObj.put("endLine", it) }
            finding.endColumn?.let { findingObj.put("endColumn", it) }
            findingsArray.put(findingObj)
        }
        root.put("findings", findingsArray)

        val scoreObj = JSONObject()
        scoreObj.put("overallScore", input.score.overallScore)
        scoreObj.put("criticalCount", input.score.criticalCount)
        scoreObj.put("highCount", input.score.highCount)
        scoreObj.put("mediumCount", input.score.mediumCount)
        scoreObj.put("lowCount", input.score.lowCount)
        val catScoresObj = JSONObject()
        input.score.categoryScores.forEach { (cat, valScore) -> catScoresObj.put(cat, valScore) }
        scoreObj.put("categoryScores", catScoresObj)
        scoreObj.put("limitationNotice", input.score.limitationNotice)
        root.put("score", scoreObj)

        val configObj = JSONObject()
        configObj.put("enabled", input.config.enabled)
        configObj.put("maxCriticalFindings", input.config.maxCriticalFindings)
        configObj.put("maxHighFindings", input.config.maxHighFindings)
        configObj.put("maxMediumFindings", input.config.maxMediumFindings)
        configObj.put("maxLowFindings", input.config.maxLowFindings)
        configObj.put("minimumScore", input.config.minimumScore)
        configObj.put("failOnNewFindings", input.config.failOnNewFindings)
        configObj.put("failOnSeverity", input.config.failOnSeverity)
        val rulePoliciesObj = JSONObject()
        input.config.rulePolicies.forEach { (rId, limit) -> rulePoliciesObj.put(rId, limit) }
        configObj.put("rulePolicies", rulePoliciesObj)
        root.put("config", configObj)

        if (input.baselineComparison != null) {
            val bcObj = JSONObject()
            bcObj.put("unchangedCount", input.baselineComparison.unchangedCount)
            bcObj.put("newCount", input.baselineComparison.newCount)
            bcObj.put("resolvedCount", input.baselineComparison.resolvedCount)

            val existingArray = JSONArray()
            input.baselineComparison.existingFindings.forEach { f -> existingArray.put(findingToJson(f)) }
            bcObj.put("existingFindings", existingArray)

            val newArray = JSONArray()
            input.baselineComparison.newFindings.forEach { f -> newArray.put(findingToJson(f)) }
            bcObj.put("newFindings", newArray)

            val resArray = JSONArray()
            input.baselineComparison.resolvedFindings.forEach { r -> resArray.put(r) }
            bcObj.put("resolvedFindings", resArray)

            root.put("baselineComparison", bcObj)
        }

        return root.toString(2)
    }

    private fun findingToJson(finding: ViewlintFinding): JSONObject {
        val findingObj = JSONObject()
        findingObj.put("ruleId", finding.ruleId)
        findingObj.put("title", finding.title)
        findingObj.put("message", finding.message)
        findingObj.put("severity", finding.severity.name)
        findingObj.put("confidence", finding.confidence.name)
        findingObj.put("priority", finding.priority.name)
        findingObj.put("file", finding.file)
        findingObj.put("evidence", finding.evidence)
        findingObj.put("remediation", finding.remediation)
        findingObj.put("line", finding.line)
        findingObj.put("column", finding.column)
        finding.endLine?.let { findingObj.put("endLine", it) }
        finding.endColumn?.let { findingObj.put("endColumn", it) }
        return findingObj
    }

    private fun jsonToFinding(fObj: JSONObject): ViewlintFinding {
        val sev = Severity.valueOf(fObj.getString("severity"))
        val conf = Confidence.valueOf(fObj.getString("confidence"))
        val prioStr = fObj.optString("priority", "")
        val prio = if (prioStr.isNotBlank()) Priority.valueOf(prioStr) else ViewlintFinding.calculatePriority(sev, conf)
        return ViewlintFinding(
            ruleId = fObj.getString("ruleId"),
            title = fObj.getString("title"),
            message = fObj.optString("message", ""),
            severity = sev,
            confidence = conf,
            file = fObj.getString("file"),
            evidence = fObj.optString("evidence", ""),
            remediation = fObj.optString("remediation", ""),
            priority = prio,
            line = fObj.optInt("line", 1)
        ).withSourceLocation(
            column = fObj.optInt("column", 1),
            endLine = fObj.optInt("endLine", -1).takeIf { it > 0 },
            endColumn = fObj.optInt("endColumn", -1).takeIf { it > 0 }
        )
    }

    fun fromJson(jsonText: String): QualityGateInput {
        if (jsonText.isBlank()) {
            throw IllegalArgumentException("Viewlint quality-gate input is empty.")
        }
        val root = try {
            JSONObject(jsonText)
        } catch (e: Exception) {
            throw IllegalArgumentException("Viewlint quality-gate input is malformed: invalid JSON.", e)
        }

        val schemaVersion = root.optString("schemaVersion")
        if (schemaVersion.isBlank() || schemaVersion !in SUPPORTED_SCHEMA_VERSIONS) {
            throw IllegalArgumentException("Viewlint quality-gate input is malformed: unsupported schemaVersion '$schemaVersion'.")
        }

        val variantName = root.optString("variantName")
        if (variantName.isBlank()) {
            throw IllegalArgumentException("Viewlint quality-gate input is malformed: missing variantName.")
        }

        val findingsArray = root.optJSONArray("findings")
            ?: throw IllegalArgumentException("Viewlint quality-gate input is malformed: missing findings array.")
        val findings = mutableListOf<ViewlintFinding>()
        for (i in 0 until findingsArray.length()) {
            findings.add(jsonToFinding(findingsArray.getJSONObject(i)))
        }

        val scoreObj = root.optJSONObject("score")
            ?: throw IllegalArgumentException("Viewlint quality-gate input is malformed: missing score object.")
        val catObj = scoreObj.optJSONObject("categoryScores") ?: JSONObject()
        val catMap = mutableMapOf<String, Int>()
        catObj.keys().forEach { catMap[it] = catObj.getInt(it) }

        val score = AdaptiveUiScore(
            overallScore = scoreObj.getInt("overallScore"),
            criticalCount = scoreObj.getInt("criticalCount"),
            highCount = scoreObj.getInt("highCount"),
            mediumCount = scoreObj.getInt("mediumCount"),
            lowCount = scoreObj.getInt("lowCount"),
            categoryScores = catMap,
            limitationNotice = scoreObj.optString("limitationNotice", "")
        )

        val configObj = root.optJSONObject("config")
            ?: throw IllegalArgumentException("Viewlint quality-gate input is malformed: missing config object.")
        val rpObj = configObj.optJSONObject("rulePolicies") ?: JSONObject()
        val rpMap = mutableMapOf<String, Int>()
        rpObj.keys().forEach { rpMap[it] = rpObj.getInt(it) }

        val config = QualityGateConfig(
            enabled = configObj.getBoolean("enabled"),
            maxCriticalFindings = configObj.optInt("maxCriticalFindings", Int.MAX_VALUE),
            maxHighFindings = configObj.optInt("maxHighFindings", Int.MAX_VALUE),
            maxMediumFindings = configObj.optInt("maxMediumFindings", Int.MAX_VALUE),
            maxLowFindings = configObj.optInt("maxLowFindings", Int.MAX_VALUE),
            minimumScore = configObj.optInt("minimumScore", 0),
            failOnNewFindings = configObj.optBoolean("failOnNewFindings", false),
            failOnSeverity = configObj.optString("failOnSeverity", "NEVER"),
            rulePolicies = rpMap
        )

        val bcObj = root.optJSONObject("baselineComparison")
        val baselineComparison = if (bcObj != null) {
            val efArr = bcObj.optJSONArray("existingFindings") ?: JSONArray()
            val existingFindings = mutableListOf<ViewlintFinding>()
            for (i in 0 until efArr.length()) {
                existingFindings.add(jsonToFinding(efArr.getJSONObject(i)))
            }

            val nfArr = bcObj.optJSONArray("newFindings") ?: JSONArray()
            val newFindings = mutableListOf<ViewlintFinding>()
            for (i in 0 until nfArr.length()) {
                newFindings.add(jsonToFinding(nfArr.getJSONObject(i)))
            }

            val resArr = bcObj.optJSONArray("resolvedFindings") ?: JSONArray()
            val resolvedFindings = mutableListOf<String>()
            for (i in 0 until resArr.length()) {
                resolvedFindings.add(resArr.getString(i))
            }

            BaselineComparisonResult(
                existingFindings = existingFindings,
                newFindings = newFindings,
                resolvedFindings = resolvedFindings,
                unchangedCount = bcObj.optInt("unchangedCount", existingFindings.size),
                newCount = bcObj.optInt("newCount", newFindings.size),
                resolvedCount = bcObj.optInt("resolvedCount", resolvedFindings.size)
            )
        } else {
            null
        }

        return QualityGateInput(
            schemaVersion = schemaVersion,
            variantName = variantName,
            findings = findings,
            score = score,
            config = config,
            baselineComparison = baselineComparison
        )
    }
}
