package com.viewlint.core

import com.viewlint.api.AndroidVariantContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidVariantContextTest {

    @Test
    fun `variant contexts keep SDK and manifest metadata isolated`() {
        val debug = AndroidVariantContext(
            variantName = "freeDebug",
            buildType = MetadataField("debug", ResolutionSource.AGP_VARIANT),
            productFlavors = MetadataField(mapOf("tier" to "free"), ResolutionSource.AGP_VARIANT),
            platform = PlatformContext(
                targetSdk = MetadataField(35, ResolutionSource.AGP_VARIANT),
                compileSdk = MetadataField(36, ResolutionSource.AGP_VARIANT)
            ),
            sourceManifest = MetadataField("src/main/AndroidManifest.xml", ResolutionSource.MANIFEST),
            mergedManifest = MetadataField("build/intermediates/merged_manifest/freeDebug/AndroidManifest.xml", ResolutionSource.AGP_VARIANT)
        )
        val release = AndroidVariantContext(
            variantName = "paidRelease",
            buildType = MetadataField("release", ResolutionSource.AGP_VARIANT),
            productFlavors = MetadataField(mapOf("tier" to "paid"), ResolutionSource.AGP_VARIANT),
            platform = PlatformContext(
                targetSdk = MetadataField(36, ResolutionSource.AGP_VARIANT),
                compileSdk = MetadataField(36, ResolutionSource.AGP_VARIANT)
            )
        )

        assertEquals(35, debug.platform.targetSdk.value)
        assertEquals(36, release.platform.targetSdk.value)
        assertEquals("free", debug.productFlavors.value?.get("tier"))
        assertEquals("paid", release.productFlavors.value?.get("tier"))
        assertEquals("build/intermediates/merged_manifest/freeDebug/AndroidManifest.xml", debug.mergedManifest.value)
        assertNull(release.mergedManifest.value)
        assertEquals(ResolutionSource.UNRESOLVED, release.mergedManifest.source)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `variant name cannot be blank`() {
        AndroidVariantContext(variantName = " ")
    }
}
