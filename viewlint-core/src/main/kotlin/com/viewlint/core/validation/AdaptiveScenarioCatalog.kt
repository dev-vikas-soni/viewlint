package com.viewlint.core.validation

/** Baseline phone, tablet, foldable and orientation scenarios used by the planner. */
object AdaptiveScenarioCatalog {
    fun deviceScenarios(): List<AdaptiveScenarioSpec> = listOf(
        AdaptiveScenarioSpec(
            "phone-compact", "Compact phone", AdaptiveScenario.PHONE, 360, 800,
            tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "Narrow portrait phone baseline"
        ),
        AdaptiveScenarioSpec(
            "phone-large", "Large phone", AdaptiveScenario.PHONE, 412, 915,
            tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "Large portrait phone baseline"
        ),
        AdaptiveScenarioSpec(
            "phone-landscape", "Phone landscape", AdaptiveScenario.LANDSCAPE, 800, 360,
            tags = setOf(ScenarioTag.LANDSCAPE, ScenarioTag.COMPACT_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "Compact device in landscape orientation"
        ),
        AdaptiveScenarioSpec(
            "tablet-medium", "Medium tablet window", AdaptiveScenario.TABLET, 700, 900,
            tags = setOf(ScenarioTag.MEDIUM_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "Medium-width tablet or resized window"
        ),
        AdaptiveScenarioSpec(
            "tablet-expanded", "Expanded tablet", AdaptiveScenario.TABLET, 840, 1100,
            tags = setOf(ScenarioTag.EXPANDED_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "Expanded tablet portrait"
        ),
        AdaptiveScenarioSpec(
            "foldable-folded", "Foldable folded", AdaptiveScenario.FOLDABLE_FOLDED, 400, 850,
            posture = DevicePosture.FOLDED,
            tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.FOLDABLE, ScenarioTag.DEFAULT_FONT),
            description = "Outer display while folded"
        ),
        AdaptiveScenarioSpec(
            "foldable-unfolded", "Foldable unfolded", AdaptiveScenario.FOLDABLE_UNFOLDED, 840, 900,
            posture = DevicePosture.FLAT,
            tags = setOf(ScenarioTag.EXPANDED_WIDTH, ScenarioTag.FOLDABLE, ScenarioTag.DEFAULT_FONT),
            description = "Inner display while fully unfolded"
        ),
        AdaptiveScenarioSpec(
            "resizable-window", "Resizable medium window", AdaptiveScenario.RESIZABLE_WINDOW, 700, 800,
            tags = setOf(ScenarioTag.MEDIUM_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "Medium-width app window with resizable bounds"
        )
    )
}
