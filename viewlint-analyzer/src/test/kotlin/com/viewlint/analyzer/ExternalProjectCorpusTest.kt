package com.viewlint.analyzer

import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.analyzer.compose.rules.MissingAdaptiveHandlingAnalyzer
import com.viewlint.core.LayoutResource
import com.viewlint.core.ViewlintContext
import java.nio.file.Paths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression corpus pinned to immutable upstream revisions.
 *
 * These tests exercise selected production source files through the analyzers. They are
 * source-level regression evidence, not a claim of runtime/device validation or a
 * statistically representative precision/recall study.
 */
class ExternalProjectCorpusTest {

    @Test
    fun `iosched adaptive XML layout pairs do not trigger fixed-size or missing-variant rules`() {
        val ioschedRoot = fixturePath("/external-corpus/iosched")
        val layouts = listOf(
            LayoutResource(
                name = "activity_main",
                qualifier = "layout",
                path = ioschedRoot.resolve("res/layout/activity_main.xml")
            ),
            LayoutResource(
                name = "activity_main",
                qualifier = "layout-w720dp",
                path = ioschedRoot.resolve("res/layout-w720dp/activity_main.xml")
            ),
            LayoutResource(
                name = "event_card_content",
                qualifier = "layout",
                path = ioschedRoot.resolve("res/layout/event_card_content.xml")
            ),
            LayoutResource(
                name = "event_card_content",
                qualifier = "layout-w500dp",
                path = ioschedRoot.resolve("res/layout-w500dp/event_card_content.xml")
            )
        )
        val context = ViewlintContext(
            projectRoot = ioschedRoot,
            manifests = emptyList(),
            layouts = layouts
        )

        assertTrue(FixedRootWidthAnalyzer().analyze(context).isEmpty())
        assertTrue(FixedDimensionAnalyzer().analyze(context).isEmpty())
        assertTrue(MissingAdaptiveVariantsAnalyzer().analyze(context).isEmpty())
        assertTrue(LayoutPositioningAnalyzer().analyze(context).isEmpty())
    }

    @Test
    fun `now in android delegated adaptive staggered grid is not reported as missing adaptive handling`() {
        val source = fixturePath("/external-corpus/nowinandroid/BookmarksScreen.kt")
        val parsed = ComposeSourceParser.parseSources(listOf(source.toFile())).single()
        val parsedNames = parsed.composables.map { it.name }
        val grid = parsed.composables.firstOrNull { it.name == "BookmarksGrid" }
        assertTrue("BookmarksGrid not parsed; parsed composables: $parsedNames", grid != null)
        val screen = parsed.composables.firstOrNull {
            it.name == "BookmarksScreen" && it.text.contains("BookmarksGrid(")
        }
        assertTrue("Delegating BookmarksScreen not parsed; parsed composables: $parsedNames", screen != null)

        assertTrue(grid!!.hasAdaptiveCues)
        assertTrue(grid.hasInternalScroll)
        assertTrue(screen!!.hasDelegatedAdaptiveCues)

        val context = ViewlintContext(
            projectRoot = source.parent,
            manifests = emptyList(),
            kotlinSources = listOf(source)
        )
        val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
        assertTrue(findings.none { it.message.contains("BookmarksScreen") })
    }


    @Test
    fun `architecture samples and sunflower XML controls do not trigger rigid layout rules`() {
        val architectureRoot = fixturePath("/external-corpus/architecture-components")
        val sunflowerRoot = fixturePath("/external-corpus/sunflower")
        val layouts = listOf(
            LayoutResource(
                name = "contributor_item",
                qualifier = "layout",
                path = architectureRoot.resolve("res/layout/contributor_item.xml")
            ),
            LayoutResource(
                name = "repo_item",
                qualifier = "layout",
                path = architectureRoot.resolve("res/layout/repo_item.xml")
            ),
            LayoutResource(
                name = "item_plant_description",
                qualifier = "layout",
                path = sunflowerRoot.resolve("res/layout/item_plant_description.xml")
            )
        )
        val context = ViewlintContext(
            projectRoot = architectureRoot,
            manifests = emptyList(),
            layouts = layouts
        )

        assertTrue(FixedRootWidthAnalyzer().analyze(context).isEmpty())
        assertTrue(FixedDimensionAnalyzer().analyze(context).isEmpty())
        assertTrue(MissingAdaptiveVariantsAnalyzer().analyze(context).isEmpty())
        assertTrue(LayoutPositioningAnalyzer().analyze(context).isEmpty())
    }

    @Test
    fun `sunflower fixed column plant list remains a review candidate for FF009`() {
        val source = fixturePath("/external-corpus/sunflower/PlantListScreen.kt")
        val parsed = ComposeSourceParser.parseSources(listOf(source.toFile())).single()
        val screens = parsed.composables.filter { it.name == "PlantListScreen" }

        assertEquals(2, screens.size)
        assertTrue(screens.any { it.text.contains("GridCells.Fixed(2)") })

        val context = ViewlintContext(
            projectRoot = source.parent,
            manifests = emptyList(),
            kotlinSources = listOf(source)
        )
        val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)

        // This is a candidate review signal, not an independently adjudicated true positive.
        assertTrue(findings.any { it.message.contains("PlantListScreen") })
    }

    private fun fixturePath(resource: String) =
        Paths.get(requireNotNull(javaClass.getResource(resource)) { "Missing corpus resource: $resource" }.toURI())
}
