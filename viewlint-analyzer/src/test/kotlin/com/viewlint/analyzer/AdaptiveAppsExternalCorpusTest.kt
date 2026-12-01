package com.viewlint.analyzer

import com.viewlint.analyzer.compose.ComposeSourceParser
import com.viewlint.analyzer.compose.rules.MissingAdaptiveHandlingAnalyzer
import com.viewlint.core.ViewlintContext
import java.nio.file.Paths
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level regression controls from Google's pinned adaptive-apps-samples repository.
 *
 * These tests do not build the upstream applications or claim independent accuracy labels.
 */
class AdaptiveAppsExternalCorpusTest {

    @Test
    fun `adaptive navigation and window-size grid samples are recognized as adaptive by FF009`() {
        val root = fixturePath("/external-corpus/adaptive-apps-samples")
        val sources = listOf(
            root.resolve("AdaptiveNavigationSample/MainActivity.kt"),
            root.resolve("CanonicalLayouts/feed-compose/SweetsFeed.kt")
        )
        val parsed = ComposeSourceParser.parseSources(sources.map { it.toFile() })

        assertTrue("All pinned external Kotlin sources should be readable and lexically parseable", parsed.all { it.error == null })
        val composables = parsed.flatMap { it.composables }

        val navigationSample = composables.single { it.name == "NavigationSample" }
        assertTrue("NavigationSuiteScaffold should be recognized as an adaptive cue", navigationSample.hasAdaptiveCues)

        val sweetsFeed = composables.single { it.name == "SweetsFeed" }
        val adaptiveColumns = composables.single { it.name == "rememberColumns" }
        assertTrue("WindowSizeClass + GridCells.Adaptive helper should be recognized", adaptiveColumns.hasAdaptiveCues)
        assertTrue("SweetsFeed should inherit the adaptive cue from its delegated columns helper", sweetsFeed.hasDelegatedAdaptiveCues)

        val context = ViewlintContext(
            projectRoot = root,
            manifests = emptyList(),
            kotlinSources = sources
        )
        val findings = MissingAdaptiveHandlingAnalyzer().analyze(context)
        assertTrue(
            "FF009 must not report Google's NavigationSuiteScaffold or WindowSizeClass/GridCells.Adaptive samples",
            findings.none { it.message.contains("NavigationSample") || it.message.contains("SweetsFeed") }
        )
    }

    private fun fixturePath(resource: String) =
        Paths.get(requireNotNull(javaClass.getResource(resource)) { "Missing corpus resource: $resource" }.toURI())
}
