package com.viewlint.api

/**
 * Build-variant-scoped Android metadata.
 *
 * A variant is the unit of analysis when Android build configuration changes the effective
 * platform or manifest. Unresolved fields remain explicit; callers must not substitute metadata
 * from another variant or from an arbitrary source manifest.
 */
data class AndroidVariantContext(
    val variantName: String,
    val buildType: MetadataField<String> = MetadataField(),
    val productFlavors: MetadataField<Map<String, String>> = MetadataField(),
    val platform: PlatformContext = PlatformContext(),
    /** Manifest authored by the variant's source sets, before manifest merging. */
    val sourceManifest: MetadataField<String> = MetadataField(),
    /** Manifest artifact produced by the Android manifest merger for this variant. */
    val mergedManifest: MetadataField<String> = MetadataField()
) {
    init {
        require(variantName.isNotBlank()) { "variantName must not be blank" }
    }
}
