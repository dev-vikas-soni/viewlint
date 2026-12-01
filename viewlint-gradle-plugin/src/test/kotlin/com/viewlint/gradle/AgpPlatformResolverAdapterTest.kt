package com.viewlint.gradle

import com.viewlint.core.ResolutionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgpPlatformResolverAdapterTest {
    private val adapter = DefaultAgpPlatformResolverAdapter()

    @Test
    fun `returns null when compile SDK is unresolved`() {
        assertNull(adapter.resolve(null))
        assertNull(adapter.resolve(0))
    }

    @Test
    fun `resolves compile SDK from typed AGP metadata`() {
        val result = adapter.resolve(36)
        assertEquals(36, result?.compileSdk?.value)
        assertEquals(ResolutionSource.AGP_VARIANT, result?.compileSdk?.source)
        assertNull(result?.targetSdk?.value)
    }
}
