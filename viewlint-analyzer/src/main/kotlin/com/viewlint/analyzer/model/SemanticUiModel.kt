package com.viewlint.analyzer.model

import java.nio.file.Path

/**
 * Source-neutral facts shared by XML and Compose analysis.
 *
 * Frontends must preserve source-specific facts in [rawFacts] and attach explicit provenance
 * to inferred facts. Unknown values are represented explicitly; they are never treated as
 * evidence that a layout is adaptive or unconstrained.
 */
enum class SemanticSourceKind {
    XML_LAYOUT,
    COMPOSE
}

data class SourceSpan(
    val file: Path,
    val startLine: Int,
    val startColumn: Int? = null,
    val endLine: Int? = null,
    val endColumn: Int? = null,
    /** Zero-based character offsets; endOffset is exclusive when both are available. */
    val startOffset: Int? = null,
    val endOffset: Int? = null
) {
    init {
        require(startLine >= 1) { "startLine must be 1-based" }
        require(startColumn == null || startColumn >= 1) { "startColumn must be 1-based" }
        require(endLine == null || endLine >= startLine) { "endLine must not precede startLine" }
        require(endColumn == null || endColumn >= 1) { "endColumn must be 1-based" }
        require(startOffset == null || startOffset >= 0) { "startOffset must be non-negative" }
        require(endOffset == null || endOffset >= 0) { "endOffset must be non-negative" }
        require(startOffset == null || endOffset == null || endOffset >= startOffset) {
            "endOffset must not precede startOffset"
        }
    }
}

data class SemanticSource(
    val kind: SemanticSourceKind,
    val span: SourceSpan,
    /** Resource directory, qualifier, or frontend-specific declaration identity when known. */
    val provenance: Map<String, String> = emptyMap()
)

enum class ComponentRole {
    LEAF_CONTROL,
    DECORATIVE_ELEMENT,
    INPUT_SURFACE,
    CONTENT_CONTAINER,
    SCREEN_LAYOUT,
    NAVIGATION_COMPONENT,
    UNKNOWN
}

enum class ConstraintType {
    EXACT_DP,
    REQUIRED_EXACT_DP,
    RANGE_DP,
    FLEXIBLE_FILL,
    FLEXIBLE_WRAP,
    WEIGHT,
    UNCONSTRAINED,
    UNKNOWN
}

data class DimensionConstraint(
    val type: ConstraintType = ConstraintType.UNKNOWN,
    val valueDp: Double? = null,
    val minDp: Double? = null,
    val maxDp: Double? = null,
    val weight: Double? = null,
    val rawExpression: String? = null,
    /** True only when the source/API explicitly makes the constraint mandatory. */
    val isRequired: Boolean = type == ConstraintType.REQUIRED_EXACT_DP
) {
    init {
        require(valueDp == null || valueDp >= 0.0) { "valueDp must be non-negative" }
        require(minDp == null || minDp >= 0.0) { "minDp must be non-negative" }
        require(maxDp == null || maxDp >= 0.0) { "maxDp must be non-negative" }
        require(weight == null || weight >= 0.0) { "weight must be non-negative" }
        require(minDp == null || maxDp == null || minDp <= maxDp) {
            "minDp must not exceed maxDp"
        }
    }
}

enum class ScrollContext {
    NONE,
    SELF_SCROLLABLE,
    INSIDE_SCROLLABLE,
    CONTAINS_SCROLLABLE_DESCENDANT,
    UNKNOWN
}

enum class SemanticConfidence {
    HIGH,
    MEDIUM,
    LOW,
    UNKNOWN
}

enum class AdaptiveEvidenceKind {
    WINDOW_SIZE_CLASS,
    WINDOW_SIZE,
    BOX_WITH_CONSTRAINTS,
    ADAPTIVE_GRID,
    ADAPTIVE_SCAFFOLD,
    ADAPTIVE_PANE,
    CUSTOM_ADAPTIVE_CONTAINER,
    FLOW_LAYOUT,
    FOLD_FEATURE,
    NAVIGATION_ADAPTATION,
    FLEXIBLE_CONSTRAINT,
    DELEGATED_COMPOSABLE,
    OTHER
}

/** An observed or inferred adaptive cue, with its origin kept reviewable. */
data class AdaptiveEvidence(
    val kind: AdaptiveEvidenceKind,
    val description: String,
    val source: SourceSpan? = null,
    val confidence: SemanticConfidence = SemanticConfidence.UNKNOWN,
    val isInferred: Boolean = false
)

/**
 * One semantic UI element. Nodes are stored flat in [SemanticUiModel]; relationships use IDs
 * so frontends can preserve incomplete or cyclic source relationships without recursive copies.
 */
data class SemanticUiNode(
    val id: String,
    val name: String,
    val source: SemanticSource,
    val parentId: String? = null,
    val childIds: List<String> = emptyList(),
    val role: ComponentRole = ComponentRole.UNKNOWN,
    val roleConfidence: SemanticConfidence = SemanticConfidence.UNKNOWN,
    val widthConstraint: DimensionConstraint = DimensionConstraint(),
    val heightConstraint: DimensionConstraint = DimensionConstraint(),
    val scrollContext: ScrollContext = ScrollContext.UNKNOWN,
    val adaptiveEvidence: List<AdaptiveEvidence> = emptyList(),
    /** Ordered source-specific facts; e.g. XML attributes or Compose modifier calls. */
    val rawFacts: Map<String, String> = emptyMap(),
    val confidence: SemanticConfidence = SemanticConfidence.UNKNOWN
)

/** Versioned internal interchange contract. It is not part of the public custom-rule SPI. */
data class SemanticUiModel(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val nodes: List<SemanticUiNode>
) {
    init {
        require(schemaVersion == CURRENT_SCHEMA_VERSION) {
            "Unsupported semantic UI model schema version: $schemaVersion"
        }
        require(nodes.map { it.id }.toSet().size == nodes.size) {
            "Semantic UI node IDs must be unique within a model"
        }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 1
    }
}
