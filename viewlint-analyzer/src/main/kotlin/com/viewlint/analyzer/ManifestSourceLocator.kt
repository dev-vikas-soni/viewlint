package com.viewlint.analyzer

import java.io.File
import java.nio.file.Files

internal object ManifestSourceLocator {
    data class Location(
        val line: Int,
        val column: Int,
        val endLine: Int,
        val endColumn: Int
    )

    fun locateAttribute(
        file: File,
        elementName: String,
        elementIndex: Int,
        attributeName: String
    ): Location? = runCatching {
        if (!file.isFile || elementIndex < 0) return@runCatching null
        val source = Files.readString(file.toPath())
        val tagPattern = Regex(
            """(?s)<(?:[A-Za-z_][\\w.-]*:)?${Regex.escape(elementName)}(?=\\s|/|>)[^>]*>"""
        )
        val tag = tagPattern.findAll(source).elementAtOrNull(elementIndex) ?: return@runCatching null
        val attributePattern = Regex(
            """(?:[A-Za-z_][\\w.-]*:)?${Regex.escape(attributeName)}\\s*=\\s*["'][^"']*["']"""
        )
        val attribute = attributePattern.find(tag.value)
        val startOffset = tag.range.first + (attribute?.range?.first ?: 0)
        val endOffset = tag.range.first + (attribute?.range?.last?.plus(1) ?: tag.value.length)

        fun lineAt(offset: Int): Int = source.substring(0, offset.coerceIn(0, source.length)).count { it == '\n' } + 1
        fun columnAt(offset: Int): Int {
            val safeOffset = offset.coerceIn(0, source.length)
            val previousNewline = source.lastIndexOf('\n', (safeOffset - 1).coerceAtLeast(0))
            return safeOffset - previousNewline
        }

        Location(
            line = lineAt(startOffset),
            column = columnAt(startOffset),
            endLine = lineAt(endOffset),
            endColumn = columnAt(endOffset)
        )
    }.getOrNull()
}
