package com.viewlint.core.validation

/** Multi-window and typography stress scenarios, kept separate from device baselines. */
object AdaptiveScenarioCatalogExtensions {
    fun windowAndFontScenarios(): List<AdaptiveScenarioSpec> = listOf(
        AdaptiveScenarioSpec(
            "split-screen-half", "Split-screen half width", AdaptiveScenario.SPLIT_SCREEN, 560, 800,
            tags = setOf(ScenarioTag.SPLIT_SCREEN, ScenarioTag.MEDIUM_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "App rendered in a half-width multi-window region"
        ),
        AdaptiveScenarioSpec(
            "split-screen-narrow", "Narrow split-screen", AdaptiveScenario.SPLIT_SCREEN, 400, 800,
            tags = setOf(ScenarioTag.SPLIT_SCREEN, ScenarioTag.COMPACT_WIDTH, ScenarioTag.DEFAULT_FONT),
            description = "App rendered in a narrow resizable multi-window region"
        ),
        AdaptiveScenarioSpec(
            "phone-font-130", "Phone font scale 1.3", AdaptiveScenario.PHONE, 360, 800,
            fontScale = 1.3f, tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.LARGE_FONT),
            description = "Compact phone with moderately enlarged system text"
        ),
        AdaptiveScenarioSpec(
            "phone-font-150", "Phone font scale 1.5", AdaptiveScenario.PHONE, 360, 800,
            fontScale = 1.5f, tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.LARGE_FONT),
            description = "Compact phone with large system text"
        ),
        AdaptiveScenarioSpec(
            "tablet-font-150", "Tablet font scale 1.5", AdaptiveScenario.TABLET, 840, 1100,
            fontScale = 1.5f, tags = setOf(ScenarioTag.EXPANDED_WIDTH, ScenarioTag.LARGE_FONT),
            description = "Expanded tablet with large system text"
        ),
        AdaptiveScenarioSpec(
            "phone-font-200", "Phone font scale 2.0", AdaptiveScenario.PHONE, 360, 800,
            fontScale = 2.0f, tags = setOf(ScenarioTag.COMPACT_WIDTH, ScenarioTag.LARGE_FONT),
            description = "Compact phone with maximum stress text scaling"
        )
    )
}
