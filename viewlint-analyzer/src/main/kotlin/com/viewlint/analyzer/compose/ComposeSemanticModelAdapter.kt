package com.viewlint.analyzer.compose

import com.viewlint.analyzer.model.*
import java.util.Locale

/**
 * Projects the existing lexical Compose frontend into the shared semantic contract.
 * The Kotlin extractor remains independent and its source-specific evidence is retained.
 */
object ComposeSemanticModelAdapter {

    fun project(
        parsedFile: ParsedKotlinFile,
        customAdaptiveContainerNames: Set<String> = emptySet()
    ): SemanticUiModel? {
        if (parsedFile.error != null) return null
        val file = parsedFile.file.toPath().toAbsolutePath().normalize()
        val composables = parsedFile.composables
        val ids = composables.mapIndexed { index, composable ->
            "${file}#composable-${composable.line}-$index"
        }
        val indexesByName = composables.indices.groupBy { composables[it].name }
        val parentIndexes = composables.mapIndexed { index, composable ->
            val candidates = composable.relationship.parentName?.let { indexesByName[it] }.orEmpty()
                .filter { it != index }
            candidates.singleOrNull()
        }
        val childIndexes = composables.indices.groupBy { index -> parentIndexes[index] }

        val nodes = composables.mapIndexed { index, composable ->
            val span = SourceSpan(
                file = file,
                startLine = composable.line,
                startColumn = composable.startColumn,
                endLine = composable.line + composable.text.count { it == '\\n' } - 1,
                endColumn = composable.endColumn,
                startOffset = composable.startOffset.takeIf { it >= 0 },
                endOffset = composable.endOffset.takeIf { it >= 0 }
            )
            val parentIndex = parentIndexes[index]
            val parentPrimitive = composable.relationship.parentPrimitive
            val modifierFacts = linkedMapOf<String, String>()
            composable.modifierChains.forEachIndexed { chainIndex, chain ->
                modifierFacts["modifierChain.$chainIndex.raw"] = chain.rawText
                modifierFacts["modifierChain.$chainIndex.target"] = chain.targetPrimitive.orEmpty()
                modifierFacts["modifierChain.$chainIndex.scroll"] = chain.hasScrollModifier.toString()
                chain.calls.forEachIndexed { callIndex, call ->
                    modifierFacts["modifierChain.$chainIndex.call.$callIndex"] = call
                }
            }
            modifierFacts["declaration"] = composable.name
            modifierFacts["layoutPrimitive"] = composable.layoutPrimitive.name
            modifierFacts["parseStatus"] = parsedFile.status.name
            modifierFacts["incompleteDeclarationCount"] = parsedFile.incompleteDeclarations.size.toString()
            modifierFacts["modifierCalls"] = composable.modifierCalls.joinToString(" | ")
            modifierFacts["hasAdaptiveCues"] = composable.hasAdaptiveCues.toString()
            modifierFacts["hasDelegatedAdaptiveCues"] = composable.hasDelegatedAdaptiveCues.toString()
            modifierFacts["isStateHolder"] = composable.isStateHolder.toString()
            modifierFacts["hasTextContent"] = composable.hasTextContent.toString()
            composable.relationship.parentName?.let { modifierFacts["relationship.parentName"] = it }
            composable.relationship.evidence.takeIf { it.isNotBlank() }?.let {
                modifierFacts["relationship.evidence"] = it
            }
            modifierFacts["relationship.scroll"] = composable.relationship.scrollRelationship.name

            val modifiers = composable.modifierChains.flatMap { it.parsedModifiers }
            SemanticUiNode(
                id = ids[index],
                name = composable.name,
                source = SemanticSource(
                    kind = SemanticSourceKind.COMPOSE,
                    span = span,
                    provenance = mapOf(
                        "declaration" to composable.name,
                        "parseStatus" to parsedFile.status.name
                    )
                ),
                parentId = parentIndex?.let { ids[it] },
                childIds = childIndexes[index].orEmpty().map { ids[it] },
                role = role(composable.role),
                roleConfidence = if (composable.role == ComponentRole.UNKNOWN) {
                    SemanticConfidence.LOW
                } else {
                    SemanticConfidence.MEDIUM
                },
                widthConstraint = constraintFor(modifiers, LayoutAxis.WIDTH, parentPrimitive),
                heightConstraint = constraintFor(modifiers, LayoutAxis.HEIGHT, parentPrimitive),
                scrollContext = when (composable.relationship.scrollRelationship) {
                    ScrollRelationship.SELF_SCROLLABLE -> ScrollContext.SELF_SCROLLABLE
                    ScrollRelationship.SCROLLABLE_PARENT -> ScrollContext.INSIDE_SCROLLABLE
                    ScrollRelationship.SCROLLABLE_CHILD -> ScrollContext.CONTAINS_SCROLLABLE_DESCENDANT
                    ScrollRelationship.NONE -> ScrollContext.NONE
                    ScrollRelationship.UNKNOWN -> ScrollContext.UNKNOWN
                },
                adaptiveEvidence = adaptiveEvidence(composable, span, customAdaptiveContainerNames),
                rawFacts = modifierFacts,
                confidence = if (parsedFile.status == ComposeParseStatus.NO_KNOWN_GAPS) {
                    SemanticConfidence.MEDIUM
                } else {
                    SemanticConfidence.LOW
                }
            )
        }
        return SemanticUiModel(nodes = nodes)
    }

    private fun role(role: ComponentRole): com.viewlint.analyzer.model.ComponentRole = when (role) {
        ComponentRole.SCREEN_OR_CONTAINER -> com.viewlint.analyzer.model.ComponentRole.SCREEN_LAYOUT
        ComponentRole.CONTENT_CONTAINER -> com.viewlint.analyzer.model.ComponentRole.CONTENT_CONTAINER
        ComponentRole.LEAF_OR_SMALL -> com.viewlint.analyzer.model.ComponentRole.LEAF_CONTROL
        ComponentRole.INPUT_SURFACE -> com.viewlint.analyzer.model.ComponentRole.INPUT_SURFACE
        ComponentRole.UNKNOWN -> com.viewlint.analyzer.model.ComponentRole.UNKNOWN
    }

    private fun constraintFor(
        modifiers: List<ParsedDimensionModifier>,
        axis: LayoutAxis,
        parentPrimitive: LayoutPrimitive
    ): DimensionConstraint {
        val applicable = modifiers.filter { modifier ->
            modifier.axis == axis || modifier.axis == LayoutAxis.BOTH &&
                (modifier.kind != DimensionKind.FLEXIBLE_WEIGHT ||
                    (axis == LayoutAxis.WIDTH && parentPrimitive == LayoutPrimitive.ROW) ||
                    (axis == LayoutAxis.HEIGHT && parentPrimitive == LayoutPrimitive.COLUMN))
        }
        if (applicable.size != 1) {
            return DimensionConstraint(
                rawExpression = applicable.takeIf { it.isNotEmpty() }
                    ?.joinToString(" -> ") { it.callName }
            )
        }
        val modifier = applicable.single()
        val raw = modifier.callName
        return when (modifier.kind) {
            DimensionKind.FIXED -> modifier.minDp?.let {
                DimensionConstraint(ConstraintType.EXACT_DP, valueDp = it, rawExpression = raw)
            } ?: DimensionConstraint(rawExpression = raw)
            DimensionKind.REQUIRED_FIXED -> modifier.minDp?.let {
                DimensionConstraint(ConstraintType.REQUIRED_EXACT_DP, valueDp = it, rawExpression = raw)
            } ?: DimensionConstraint(rawExpression = raw)
            DimensionKind.MIN_CONSTRAINT, DimensionKind.MAX_CONSTRAINT, DimensionKind.RANGE_CONSTRAINT ->
                if (modifier.minDp != null || modifier.maxDp != null) {
                    DimensionConstraint(
                        ConstraintType.RANGE_DP,
                        minDp = modifier.minDp,
                        maxDp = modifier.maxDp,
                        rawExpression = raw
                    )
                } else DimensionConstraint(rawExpression = raw)
            DimensionKind.FLEXIBLE_FILL -> DimensionConstraint(ConstraintType.FLEXIBLE_FILL, rawExpression = raw)
            DimensionKind.FLEXIBLE_WRAP -> DimensionConstraint(ConstraintType.FLEXIBLE_WRAP, rawExpression = raw)
            DimensionKind.FLEXIBLE_WEIGHT -> DimensionConstraint(ConstraintType.WEIGHT, rawExpression = raw)
            DimensionKind.OTHER -> DimensionConstraint(rawExpression = raw)
        }
    }

    private fun adaptiveEvidence(
        composable: ParsedComposable,
        span: SourceSpan,
        customAdaptiveContainerNames: Set<String>
    ): List<AdaptiveEvidence> {
        val text = composable.text.lowercase(Locale.ROOT)
        val evidence = mutableListOf<AdaptiveEvidence>()
        fun addIf(condition: Boolean, kind: AdaptiveEvidenceKind, description: String, inferred: Boolean = true) {
            if (condition) evidence += AdaptiveEvidence(
                kind = kind,
                description = description,
                source = span,
                confidence = if (inferred) SemanticConfidence.MEDIUM else SemanticConfidence.HIGH,
                isInferred = inferred
            )
        }
        addIf(text.contains("windowsizeclass") || text.contains("calculatewindowsizeclass") || text.contains("rememberadaptiveinfo"),
            AdaptiveEvidenceKind.WINDOW_SIZE_CLASS, "Compose declaration references window-size classification")
        addIf(text.contains("boxwithconstraints"), AdaptiveEvidenceKind.BOX_WITH_CONSTRAINTS,
            "Compose declaration uses BoxWithConstraints")
        addIf(text.contains("gridcells.adaptive"), AdaptiveEvidenceKind.ADAPTIVE_GRID,
            "Compose declaration uses adaptive grid cells")
        addIf(
            listOf("listdetailpanescaffold", "supportingpanescaffold", "threepanescaffold", "adaptivescaffold")
                .any { text.contains(it) },
            AdaptiveEvidenceKind.ADAPTIVE_SCAFFOLD,
            "Compose declaration uses a Material adaptive pane scaffold"
        )
        addIf(
            listOf("paneadaptedvalue", "panescaffoldDirective", "threepaneScaffoldnavigator")
                .any { text.contains(it.lowercase(Locale.ROOT)) },
            AdaptiveEvidenceKind.ADAPTIVE_PANE,
            "Compose declaration references adaptive pane values or directives"
        )
        addIf(
            customAdaptiveContainerNames.any { it.isNotBlank() && text.contains(it.lowercase(Locale.ROOT)) },
            AdaptiveEvidenceKind.CUSTOM_ADAPTIVE_CONTAINER,
            "Compose declaration references a configured custom adaptive container"
        )
        addIf(text.contains("flowrow") || text.contains("flowcolumn"), AdaptiveEvidenceKind.FLOW_LAYOUT,
            "Compose declaration uses a flow layout")
        addIf(text.contains("displayfeature") || text.contains("foldingfeature"), AdaptiveEvidenceKind.FOLD_FEATURE,
            "Compose declaration references fold/display features")
        addIf(text.contains("navigationrail") || text.contains("navigationsuitescaffold"), AdaptiveEvidenceKind.NAVIGATION_ADAPTATION,
            "Compose declaration references adaptive navigation")
        addIf(composable.hasDelegatedAdaptiveCues, AdaptiveEvidenceKind.DELEGATED_COMPOSABLE,
            "Adaptive behavior is inferred through a delegated composable")
        addIf(composable.modifierChains.any { chain ->
            chain.parsedModifiers.any { it.kind == DimensionKind.FLEXIBLE_FILL || it.kind == DimensionKind.FLEXIBLE_WRAP }
        }, AdaptiveEvidenceKind.FLEXIBLE_CONSTRAINT, "Compose modifiers include flexible dimension constraints", inferred = false)
        return evidence.distinctBy { it.kind }
    }
}
