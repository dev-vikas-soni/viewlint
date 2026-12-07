package com.viewlint.gradle

import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgpVariantAdapterTest {

    class FakeAgpModel {
        fun getName(): String = "freeDebug"
        fun isEnabled(): Boolean = true
        fun selector(): FakeSelector = FakeSelector()
        fun accept(selector: FakeSelector): String = selector.value
    }

    class FakeSelector(val value: String = "all") {
        fun all(): FakeSelector = this
    }

    class FakeComponents {
        var registered = false
        var selectedAllVariants = false

        fun selector(): FakeSelector = FakeSelector()

        fun onVariants(selector: FakeSelector, action: Action<Any>) {
            registered = true
            selectedAllVariants = selector.value == "all"
        }
    }

    class FakeSources(private val provider: org.gradle.api.provider.Provider<String>) {
        fun getJava(): FakeSourceDirectories = FakeSourceDirectories(provider)
    }

    class FakeSourceDirectories(private val provider: org.gradle.api.provider.Provider<String>) {
        fun getAll(): org.gradle.api.provider.Provider<String> = provider
    }

    @Test
    fun `registers variants through the public selector callback`() {
        val components = FakeComponents()

        AgpVariantAdapter.registerVariants(
            components = components,
            projectDirectory = java.io.File("."),
            includeApplicationArtifacts = false
        ) {
            error("No variants were expected from this registration fixture")
        }

        assertTrue(components.registered)
        assertTrue(components.selectedAllVariants)
    }

    @Test
    fun `reads public Java bean getters`() {
        val model = FakeAgpModel()

        assertEquals("freeDebug", AgpVariantAdapter.readProperty(model, "name"))
        assertTrue(AgpVariantAdapter.readProperty(model, "enabled") as Boolean)
    }

    @Test
    fun `invokes public no argument methods`() {
        val selector = AgpVariantAdapter.invokeNoArg(FakeAgpModel(), "selector")

        assertTrue(selector is FakeSelector)
    }

    @Test
    fun `invokes public methods with assignable argument types`() {
        val result = AgpVariantAdapter.invokeOneArg(
            FakeAgpModel(),
            "accept",
            FakeSelector("allVariants")
        )

        assertEquals("allVariants", result)
    }

    @Test
    fun `preserves lazy source directory provider`() {
        val project = ProjectBuilder.builder().build()
        val provider = project.providers.provider { "src/main/java" }
        val sources = FakeSources(provider)

        val result = AgpVariantAdapter.sourceDirectoriesProvider(sources, "java")

        assertEquals("src/main/java", result.get())
    }

    @Test(expected = GradleException::class)
    fun `fails with actionable message for missing public property`() {
        AgpVariantAdapter.readProperty(FakeAgpModel(), "missing")
    }

    @Test
    fun `unwraps AGP invocation failures`() {
        val failure = runCatching {
            AgpVariantAdapter.invokeNoArg(FailingAgpModel(), "broken")
        }.exceptionOrNull()

        val gradleException = failure as GradleException
        assertTrue(gradleException.message!!.contains("AGP public method"))
        assertFalse(gradleException.cause == null)
    }

    class FailingAgpModel {
        fun broken(): String = error("simulated AGP failure")
    }
}
