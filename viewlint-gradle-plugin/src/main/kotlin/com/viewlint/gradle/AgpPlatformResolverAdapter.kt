package com.viewlint.gradle

import com.viewlint.core.MetadataField
import com.viewlint.core.PlatformContext
import com.viewlint.core.ResolutionSource

/** Resolves compile SDK metadata from the typed AGP DSL API. */
interface AgpPlatformResolverAdapter {
    fun resolve(compileSdk: Int?): PlatformContext?
}

class DefaultAgpPlatformResolverAdapter : AgpPlatformResolverAdapter {
    override fun resolve(compileSdk: Int?): PlatformContext? {
        if (compileSdk == null || compileSdk <= 0) return null
        return PlatformContext(
            compileSdk = MetadataField(compileSdk, ResolutionSource.AGP_VARIANT)
        )
    }
}
