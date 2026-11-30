package com.viewlint.api

import java.nio.file.Path

data class LayoutResource(
    val name: String,
    val qualifier: String,
    val path: Path
)
