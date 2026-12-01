package com.viewlint.analyzer

import com.viewlint.core.LayoutResource

/**
 * Resource-qualifier semantics shared by XML adaptive-layout rules.
 *
 * Orientation-only qualifiers such as "land" are not evidence of a width-adaptive
 * resource strategy. Only explicit width/smallest-width buckets count here.
 */
internal object AdaptiveLayoutQualifier {

    private val adaptiveWidthBuckets = setOf(
        "w600dp",
        "sw600dp",
        "w720dp",
        "sw720dp"
    )

    fun hasDistinctWidthVariant(layout: LayoutResource, variants: List<LayoutResource>): Boolean =
        variants.any { candidate ->
            candidate.path != layout.path &&
                candidate.name == layout.name &&
                candidate.qualifier.split('-').any { it in adaptiveWidthBuckets }
        }
}
