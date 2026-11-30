package com.viewlint.api

enum class ResolutionSource {
    AGP_VARIANT,
    MANIFEST,
    UNRESOLVED
}

data class MetadataField<T>(
    val value: T? = null,
    val source: ResolutionSource = ResolutionSource.UNRESOLVED
)
