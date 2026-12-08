package com.viewlint.gradle

import org.gradle.api.Action
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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

        fun onVariants(selector: String, action: Action<Any>) {
            error("The adapter selected an incompatible overload")
        }

        fun onVariants(selector: FakeSelector, action: Action<Any>) {
            registered = true
            selectedAllVariants = selector.value == "all"
        }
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


    class FakeManifestSource(private val file: File) {
        fun getAsFile(): File = file
    }

    class FakeManifestSources(private val provider: Provider<List<FakeManifestSource>>) {
        fun getAll(): Provider<List<FakeManifestSource>> = provider
    }

    class FakeSourceDirectories(private val provider: Provider<Set<Directory>>) {
        fun getAll(): Provider<Set<Directory>> = provider
    }

    class FakeSources(
        private val manifests: FakeManifestSources,
        private val directories: FakeSourceDirectories
    ) {
        fun getManifests(): FakeManifestSources = manifests
        fun getJava(): FakeSourceDirectories = directories
        fun getRes(): FakeSourceDirectories = directories
    }

    class FakeArtifacts(
        private val manifest: Provider<*>,
        private val apk: Provider<Directory>
    ) {
        fun get(artifact: Any): Provider<*> =
            if (artifact.javaClass.name.endsWith("\$APK")) apk else manifest
    }

    class FakeVariant(
        private val artifacts: FakeArtifacts,
        private val sources: FakeSources,
        private val applicationId: Provider<String>
    ) {
        fun getName(): String = "freeDebug"
        fun getBuildType(): String = "debug"
        fun getProductFlavors(): List<Pair<String, String>> = listOf("tier" to "free")
        fun getArtifacts(): FakeArtifacts = artifacts
        fun getSources(): FakeSources = sources
        fun getApplicationId(): Provider<String> = applicationId
    }

    class DeliveringComponents(private val variant: Any) {
        fun selector(): FakeSelector = FakeSelector()
        fun onVariants(selector: FakeSelector, action: Action<Any>) {
            action.execute(variant)
        }
    }

    @Test
    fun adaptsRealAgpArtifactTokensAndPreservesVariantProviders() {
        val project = ProjectBuilder.builder().build()
        val root = kotlin.io.path.createTempDirectory("viewlint-agp-adapter").toFile()
        val manifestFile = File(root, "src/main/AndroidManifest.xml").apply {
            parentFile.mkdirs()
            writeText("<manifest />")
        }
        val sourceDirectory = File(root, "src/main/java").apply { mkdirs() }
        val manifestProvider = project.layout.file(project.providers.provider { manifestFile })
        val apkProvider = project.layout.dir(
            project.providers.provider { File(root, "build/outputs/apk") }
        )
        val sourceDirectoryProvider = project.layout.dir(
            project.providers.provider { sourceDirectory }
        ).map { directory -> setOf(directory) }
        val sourceFilesProvider = project.providers.provider {
            listOf(FakeManifestSource(manifestFile))
        }
        val artifacts = FakeArtifacts(manifestProvider, apkProvider)
        val sources = FakeSources(
            FakeManifestSources(sourceFilesProvider),
            FakeSourceDirectories(sourceDirectoryProvider)
        )
        val variant = FakeVariant(
            artifacts,
            sources,
            project.providers.provider { "com.example.free" }
        )
        var descriptor: AgpVariantDescriptor? = null

        try {
            AgpVariantAdapter.registerVariants(
                components = DeliveringComponents(variant),
                projectDirectory = root,
                includeApplicationArtifacts = true
            ) {
                descriptor = it
            }

            val result = descriptor ?: throw AssertionError("Expected an adapted variant descriptor")
            assertEquals("freeDebug", result.name)
            assertEquals("debug", result.buildType)
            assertEquals(listOf("tier" to "free"), result.productFlavors)
            assertEquals(manifestFile, result.sourceManifestFiles.get().single())
            assertEquals(
                listOf("src/main/AndroidManifest.xml"),
                result.sourceManifestPaths.get()
            )
            assertEquals("com.example.free", result.applicationId?.get())
            assertEquals(
                "build/outputs/apk",
                root.toPath().relativize(result.apkDirectory!!.get().asFile.toPath())
                    .toString().replace('\\', '/')
            )
        } finally {
            root.deleteRecursively()
        }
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
        val sourceDirectory = kotlin.io.path.createTempDirectory("viewlint-source").toFile()
        val provider = project.layout.dir(project.providers.provider { sourceDirectory })
            .map { directory -> setOf(directory) }
        val sources = FakeSources(
            FakeManifestSources(project.providers.provider { emptyList() }),
            FakeSourceDirectories(provider)
        )

        val result = AgpVariantAdapter.sourceDirectoriesProvider(sources, "java")
            as Provider<Set<Directory>>

        assertEquals(sourceDirectory, result.get().single().asFile)
        sourceDirectory.deleteRecursively()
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
