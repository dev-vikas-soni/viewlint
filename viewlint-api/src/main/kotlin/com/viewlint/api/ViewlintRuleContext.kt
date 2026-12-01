package com.viewlint.api

import java.nio.file.Path

data class ViewlintRuleContext(
    val projectRoot: Path,
    val manifests: List<Path> = emptyList(),
    val layouts: List<LayoutResource> = emptyList(),
    val kotlinSources: List<Path> = emptyList(),
    val platformContext: PlatformContext = PlatformContext(),
    val variantContext: AndroidVariantContext? = null,
    val options: Map<String, String> = emptyMap()
)
