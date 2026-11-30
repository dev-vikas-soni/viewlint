package com.viewlint.gradle

import com.viewlint.core.ResolutionSource
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgpPlatformResolverAdapterTest {

    private val adapter = DefaultAgpPlatformResolverAdapter()

    @Test
    fun `returns null when android extension is not present`() {
        val project = ProjectBuilder.builder().build()
        val result = adapter.resolve(project)
        assertNull(result)
    }

    @Test
    fun `extracts targetSdk and compileSdk when mock extension is registered`() {
        val project = ProjectBuilder.builder().build()

        class DummyDefaultConfig {
            fun getTargetSdkVersion(): Any = "Baklava"
        }

        class DummyAndroidExtension {
            fun getDefaultConfig(): Any = DummyDefaultConfig()
            fun getCompileSdkVersion(): Any = "android-36"
        }

        project.extensions.add("android", DummyAndroidExtension())

        val result = adapter.resolve(project)
        assertEquals(36, result?.targetSdk?.value)
        assertEquals(ResolutionSource.AGP_VARIANT, result?.targetSdk?.source)
        assertEquals(36, result?.compileSdk?.value)
        assertEquals(ResolutionSource.AGP_VARIANT, result?.compileSdk?.source)
    }
}
