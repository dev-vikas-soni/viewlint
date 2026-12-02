package com.viewlint.runtime.visual

enum class CorrelationConfidence { EXACT, HIGH, MEDIUM, LOW, UNMATCHED }

data class StaticSourceAnchor(
    val findingId: String,
    val sourcePath: String,
    val startLine: Int?,
    val resourceId: String? = null,
    val composeTestTag: String? = null,
    val accessibleLabel: String? = null
) {
    init {
        require(findingId.isNotBlank() && sourcePath.isNotBlank())
        require(startLine == null || startLine > 0)
    }
}

data class SourceRuntimeCorrelation(
    val findingId: String,
    val sourcePath: String,
    val startLine: Int?,
    val runtimeNodeIndex: Int?,
    val confidence: CorrelationConfidence,
    val matchedBy: String?,
    val explanation: String
)

class SourceRuntimeCorrelator {
    fun correlate(anchors: List<StaticSourceAnchor>, hierarchy: RuntimeHierarchy): List<SourceRuntimeCorrelation> =
        anchors.map { anchor ->
            val resourceMatches = anchor.resourceId?.let { id -> hierarchy.nodes.filter { it.resourceId == id } }.orEmpty()
            val tagMatches = anchor.composeTestTag?.let { tag -> hierarchy.nodes.filter { it.testTag == tag || it.resourceId == tag } }.orEmpty()
            val labelMatches = anchor.accessibleLabel?.let { label ->
                hierarchy.nodes.filter { it.text == label || it.contentDescription == label }
            }.orEmpty()
            when {
                resourceMatches.size == 1 -> match(anchor, resourceMatches.single(), CorrelationConfidence.HIGH, "resource-id")
                tagMatches.size == 1 -> match(anchor, tagMatches.single(), CorrelationConfidence.HIGH, "compose-test-tag")
                labelMatches.size == 1 -> match(anchor, labelMatches.single(), CorrelationConfidence.MEDIUM, "accessible-label")
                resourceMatches.size > 1 || tagMatches.size > 1 || labelMatches.size > 1 ->
                    SourceRuntimeCorrelation(anchor.findingId, anchor.sourcePath, anchor.startLine, null,
                        CorrelationConfidence.LOW, null, "Multiple runtime nodes match this source anchor; correlation is ambiguous")
                else -> SourceRuntimeCorrelation(anchor.findingId, anchor.sourcePath, anchor.startLine, null,
                    CorrelationConfidence.UNMATCHED, null, "No stable runtime identifier or accessible label matched")
            }
        }

    private fun match(
        anchor: StaticSourceAnchor,
        node: RuntimeHierarchyNode,
        confidence: CorrelationConfidence,
        method: String
    ) = SourceRuntimeCorrelation(
        anchor.findingId, anchor.sourcePath, anchor.startLine, node.index, confidence, method,
        "Matched runtime node by $method; this is evidence correlation, not proof of causal ownership"
    )
}
