package com.viewlint.core.reporting.insights

import com.viewlint.api.ViewlintFinding

/** Deterministic guidance bounded by the rule and source evidence available to ViewLint. */
data class FindingInsight(
    val rootCause: String,
    val userImpact: String,
    val recommendedAction: String,
    val verificationSteps: List<String>,
    val affectedConfigurations: List<String>
)

object FindingInsightEngine {
    fun enrich(finding: ViewlintFinding): FindingInsight =
        guidance[finding.ruleId]?.invoke(finding) ?: fallback(finding)

    private val guidance: Map<String, (ViewlintFinding) -> FindingInsight> = mapOf(
        "FF001" to { insight("The activity declares a fixed screen orientation.", "The activity may not respond naturally when a user rotates a device, unfolds a foldable, or resizes a multi-window task.", "Remove the orientation lock when the screen can support reflow. If intentional, document the product requirement and validate supported window states.", "Rotate a phone between portrait and landscape.", "Resize the activity in split-screen.", "Open on a tablet or unfolded foldable.") },
        "FF002" to { insight("The activity declares a maximum aspect ratio that can constrain its available window.", "The app may leave unused space or fail to use the full available area on wide displays and resizable windows.", "Review whether the aspect-ratio cap is still required. Prefer responsive layouts; retain a cap only for a documented product constraint.", "Inspect on a wide tablet.", "Resize to a wide split-screen window.", "Compare unfolded foldable layout with the intended design.") },
        "FF003" to { insight("The root XML layout uses a fixed width rather than a parent- or constraint-aware width.", "The root container may be too narrow or too wide when the app window changes size.", "Use match_parent or a constraint-based root when the screen should occupy available width. Add qualified resources only when the design genuinely differs by window size.", "Check compact and expanded window widths.", "Resize in split-screen.", "Check landscape and unfolded foldable layouts.") },
        "FF004" to { insight("An inner XML view declares a large fixed dimension.", "The child may overflow, compress neighboring content, or waste space when its parent changes size.", "Replace the fixed dimension with constraints, weights, wrap_content, or a bounded dimension appropriate to the parent. Preserve fixed sizing only when it represents an intentional design token.", "Check at compact phone width.", "Check the parent after split-screen resizing.", "Increase font scale and inspect neighboring content.") },
        "FF005" to { insight("The layout does not contain an adaptive resource variant recognized by this source analysis.", "A single layout may be serving window sizes that need different information hierarchy or spacing.", "Review whether the screen needs a qualified layout such as layout-w600dp. If already adaptive through runtime constraints or custom code, verify that behavior and treat this as a review prompt.", "Compare default layout on phone and tablet widths.", "Inspect in landscape.", "Verify custom adaptive behavior directly.") },
        "FF006" to { insight("The layout uses absolute positioning or coordinate-based placement.", "Elements may overlap or drift when screen dimensions, font scale, or available window bounds change.", "Replace coordinate placement with ConstraintLayout constraints, relative positioning, or a responsive container such as a properly constrained FrameLayout.", "Increase and decrease available window width.", "Increase font scale and inspect for overlap.", "Check landscape and split-screen.") },
        "FF007" to { insight("A Compose element uses a fixed dimension that the rule considers potentially restrictive.", "The element may not adapt to compact windows, expanded windows, or user font/display settings.", "Prefer constraints derived from the parent or available window, such as fillMaxWidth, widthIn, weight, or an adaptive layout. Choose the modifier that preserves the intended design rather than replacing every fixed size mechanically.", "Check compact phone width.", "Check expanded tablet width.", "Resize the window and inspect text/content clipping.") },
        "FF008" to { insight("A required-size modifier can force a child beyond the constraints offered by its parent.", "The component may overflow or become clipped when its parent has less room than the required size.", "Use sizeIn or widthIn/heightIn to express bounds, or let the parent allocate space with fillMaxWidth or weight. Keep requiredSize only when overflow is deliberate and tested.", "Inspect in a narrow window.", "Check parent clipping and sibling overlap.", "Resize and increase font scale.") },
        "FF009" to { insight("The Compose source does not expose an adaptive cue recognized by this rule.", "The screen may not account for materially different window sizes or postures.", "Review whether the screen should respond to WindowSizeClass, window size, or fold posture. Custom design-system abstractions may already provide this behavior and should be verified before changing code.", "Check compact and expanded window sizes.", "Check split-screen resizing.", "Check folded and unfolded states where supported.") },
        "FF010" to { insight("Multiple restrictive Compose modifiers are combined on the same layout path.", "The combined constraints may leave insufficient room for content when the parent or window becomes smaller.", "Review the modifier chain and remove redundant constraints. Prefer parent-driven sizing and bounded constraints; retain each modifier only when its purpose is clear.", "Inspect at compact width.", "Check the modifier chain under a constrained parent.", "Verify expanded and split-screen layouts.") },
        "FF011" to { insight("The activity or application declares that the window is not resizable.", "The app may be prevented from participating fully in split-screen, freeform, or other resizable-window experiences.", "Enable resizing when the app is expected to support multi-window and large screens. If intentional, record the supported device/window policy.", "Enter split-screen and attempt to resize.", "Open on a tablet.", "Test folded and unfolded states.") }
    )

    private fun insight(rootCause: String, userImpact: String, recommendedAction: String, vararg steps: String) =
        FindingInsight(
            rootCause, userImpact, recommendedAction, steps.toList(),
            listOf("Window sizes and resizability", "Orientation and device posture", "Font scale where content reflow is relevant")
        )

    private fun fallback(finding: ViewlintFinding) = FindingInsight(
        rootCause = "ViewLint matched the source evidence recorded for " + finding.ruleId + ".",
        userImpact = "The impact is rule-specific and cannot be inferred safely from the available finding metadata alone.",
        recommendedAction = finding.remediation,
        verificationSteps = listOf("Review the rule documentation and source location.", "Validate the affected screen on representative device and window configurations.", "Rerun ViewLint and relevant UI tests after a change."),
        affectedConfigurations = listOf("Review device and window configurations relevant to this screen")
    )
}
