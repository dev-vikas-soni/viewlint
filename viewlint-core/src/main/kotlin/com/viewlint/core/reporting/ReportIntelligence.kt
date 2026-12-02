package com.viewlint.core.reporting
import com.viewlint.core.reporting.baseline.ReportRiskDelta
import com.viewlint.core.reporting.baseline.ReportRiskDeltaAnalyzer
import com.viewlint.core.reporting.insights.*
data class ReportIntelligence(val rootCauseGroups: List<FindingRootCauseGroup>, val inferredConfigurations: List<InferredConfiguration>, val riskDelta: ReportRiskDelta?)
object ReportIntelligenceBuilder {
 fun build(report: ViewlintReport): ReportIntelligence {
  val inferred = (report.potentialConfigurations + report.findings.flatMap { FindingInsightEngine.enrich(it).affectedConfigurations }).distinct().sorted()
  return ReportIntelligence(FindingRootCauseGrouper.group(report.findings), EvidenceAwareConfigurationInference.infer(inferred, report.configurationEvidence), report.baselineFindings?.let { ReportRiskDeltaAnalyzer.compare(it, report.findings) })
 }
}
