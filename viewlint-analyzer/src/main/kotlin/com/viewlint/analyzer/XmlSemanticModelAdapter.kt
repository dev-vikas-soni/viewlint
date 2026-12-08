package com.viewlint.analyzer

import com.viewlint.analyzer.model.*
import com.viewlint.analyzer.resources.DimensionResourceIndex
import java.util.Locale

/** Projects the existing SAX XML tree into the shared semantic contract without changing parsing or rule inputs. */
object XmlSemanticModelAdapter {
    /**
     * [dimensionResources] must be built from the declared resource XML inputs for this project.
     * Missing, ambiguous, unsupported, or cyclic resource references remain UNKNOWN.
     */
    fun project(
        parsedLayout: ParsedLayout,
        dimensionResources: DimensionResourceIndex? = null,
        resourceConfiguration: DimensionResourceIndex.Configuration = DimensionResourceIndex.Configuration()
    ): SemanticUiModel? {
        val root = parsedLayout.root ?: return null
        val file = parsedLayout.file.toPath().toAbsolutePath().normalize()
        val resourceDirectory = parsedLayout.file.parentFile?.name
        val nodes = mutableListOf<SemanticUiNode>()
        var nextId = 0

        fun visit(node: LayoutNode, parentId: String?, insideScrollable: Boolean, isRoot: Boolean): String {
            val id = "${file}#node-${nextId++}"
            val scrollable = node.isScrollContainer
            val childrenScrollable = node.children.any { it.isScrollContainer || hasScrollableDescendant(it) }
            val attrs = LinkedHashMap(node.attributes)
            node.weight?.let { attrs.putIfAbsent("android:layout_weight", it) }
            val width = dimension(node.width, dimensionResources, resourceConfiguration)
            val height = dimension(node.height, dimensionResources, resourceConfiguration)
            width.resourceStatus?.let { attrs["viewlint:layout_width_resource_status"] = it }
            height.resourceStatus?.let { attrs["viewlint:layout_height_resource_status"] = it }
            val semantic = SemanticUiNode(
                id = id,
                name = node.tagName,
                source = SemanticSource(
                    SemanticSourceKind.XML_LAYOUT,
                    SourceSpan(file, node.line, node.column, startOffset = node.offset.takeIf { it >= 0 }),
                    buildMap {
                        if (!resourceDirectory.isNullOrBlank()) put("resourceDirectory", resourceDirectory)
                        put("element", node.tagName)
                    }
                ),
                parentId = parentId,
                role = role(node.tagName, isRoot),
                roleConfidence = SemanticConfidence.MEDIUM,
                widthConstraint = width.constraint,
                heightConstraint = height.constraint,
                scrollContext = when {
                    scrollable -> ScrollContext.SELF_SCROLLABLE
                    insideScrollable -> ScrollContext.INSIDE_SCROLLABLE
                    childrenScrollable -> ScrollContext.CONTAINS_SCROLLABLE_DESCENDANT
                    else -> ScrollContext.NONE
                },
                rawFacts = attrs,
                confidence = SemanticConfidence.HIGH
            )
            val nodeIndex = nodes.size
            nodes.add(semantic)
            val childIds = node.children.map { visit(it, id, insideScrollable || scrollable, false) }
            nodes[nodeIndex] = semantic.copy(childIds = childIds)
            return id
        }
        visit(root, null, false, true)
        return SemanticUiModel(nodes = nodes)
    }

    private data class DimensionProjection(
        val constraint: DimensionConstraint,
        val resourceStatus: String? = null
    )

    private fun dimension(
        raw: String?,
        resources: DimensionResourceIndex?,
        configuration: DimensionResourceIndex.Configuration
    ): DimensionProjection {
        if (raw == null) return DimensionProjection(DimensionConstraint())
        val value = raw.trim()
        when (value.lowercase(Locale.ROOT)) {
            "match_parent", "fill_parent" ->
                return DimensionProjection(DimensionConstraint(ConstraintType.FLEXIBLE_FILL, rawExpression = value))
            "wrap_content" ->
                return DimensionProjection(DimensionConstraint(ConstraintType.FLEXIBLE_WRAP, rawExpression = value))
        }
        val dp = DP.matchEntire(value)?.groupValues?.get(1)?.toDoubleOrNull()
        if (dp != null && dp > 0.0 && dp.isFinite()) {
            return DimensionProjection(DimensionConstraint(ConstraintType.EXACT_DP, valueDp = dp, rawExpression = value))
        }
        if (value.startsWith("@dimen/") || value.startsWith("@+dimen/")) {
            val resolution = resources?.resolve(value, configuration)
            if (resolution?.status == DimensionResourceIndex.Status.RESOLVED && resolution.valueDp != null) {
                return DimensionProjection(
                    DimensionConstraint(ConstraintType.EXACT_DP, valueDp = resolution.valueDp, rawExpression = value),
                    resolution.status.name
                )
            }
            return DimensionProjection(DimensionConstraint(rawExpression = value), resolution?.status?.name ?: "INDEX_UNAVAILABLE")
        }
        // 0dp and other units remain unknown without parent/layout-parameter context.
        return DimensionProjection(DimensionConstraint(rawExpression = value))
    }

    private fun hasScrollableDescendant(node: LayoutNode): Boolean =
        node.children.any { it.isScrollContainer || hasScrollableDescendant(it) }

    private fun role(tag: String, root: Boolean): ComponentRole {
        if (root) return ComponentRole.SCREEN_LAYOUT
        val name = tag.substringAfterLast('.').lowercase(Locale.ROOT)
        return when {
            name in CONTAINERS || name.endsWith("layout") -> ComponentRole.CONTENT_CONTAINER
            name in NAVIGATION -> ComponentRole.NAVIGATION_COMPONENT
            name in INPUTS -> ComponentRole.INPUT_SURFACE
            name in DECORATIVE -> ComponentRole.DECORATIVE_ELEMENT
            name in LEAVES -> ComponentRole.LEAF_CONTROL
            else -> ComponentRole.UNKNOWN
        }
    }

    private val DP = Regex("([+]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+))dp", RegexOption.IGNORE_CASE)
    private val CONTAINERS = setOf("linearlayout","relativelayout","framelayout","constraintlayout","coordinatorlayout","drawerlayout","scrollview","horizontalscrollview","nestedscrollview","recyclerview","viewpager","viewpager2","gridlayout","tablelayout","tablerow")
    private val NAVIGATION = setOf("bottomnavigationview","navigationrailview","navigationview")
    private val INPUTS = setOf("edittext","textinputedittext","textinputlayout","checkbox","radiobutton","switch","switchcompat","spinner","seekbar","autocompletetextview")
    private val DECORATIVE = setOf("view","space","viewstub")
    private val LEAVES = setOf("textview","button","imageview","imagebutton","progressbar","checkedtextview","ratingbar","surfaceview","textureview")
}
