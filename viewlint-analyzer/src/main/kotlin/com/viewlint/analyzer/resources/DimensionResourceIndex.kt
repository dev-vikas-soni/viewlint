package com.viewlint.analyzer.resources

import com.viewlint.analyzer.SecureXmlParser
import java.io.File
import java.util.Locale
import org.w3c.dom.Element

/**
 * A deterministic, project-scoped index of Android dimension resources.
 *
 * Only the supplied values XML files are read. Callers are expected to pass Gradle-declared
 * resource inputs; this class never walks a project directory itself.
 */
class DimensionResourceIndex private constructor(
    private val entries: Map<String, List<DimensionResource>>,
    private val unsupportedQualifierNames: Set<String>
) {
    data class Configuration(
        val smallestWidthDp: Int? = null,
        val widthDp: Int? = null,
        val heightDp: Int? = null,
        val orientation: Orientation? = null
    )

    enum class Orientation { PORTRAIT, LANDSCAPE }

    data class Resolution(
        val valueDp: Double?,
        val status: Status,
        val resourceName: String,
        val selectedQualifier: String? = null,
        val chain: List<String> = emptyList()
    )

    enum class Status { RESOLVED, NOT_FOUND, AMBIGUOUS, UNSUPPORTED_VALUE, CYCLE }

    private data class Qualifier(
        val raw: String,
        val smallestWidth: Int? = null,
        val width: Int? = null,
        val height: Int? = null,
        val orientation: Orientation? = null
    )

    private data class DimensionResource(
        val name: String,
        val qualifier: Qualifier,
        val value: String
    )

    fun resolve(reference: String, configuration: Configuration = Configuration()): Resolution {
        val name = reference.removePrefix("@dimen/").removePrefix("@+dimen/")
        if (name.isBlank()) {
            return Resolution(null, Status.NOT_FOUND, name)
        }
        return resolveName(name, configuration, linkedSetOf())
    }

    private fun resolveName(
        name: String,
        configuration: Configuration,
        visited: LinkedHashSet<String>
    ): Resolution {
        if (!visited.add(name)) return Resolution(null, Status.CYCLE, name, chain = visited.toList() + name)
        if (name in unsupportedQualifierNames) {
            return Resolution(null, Status.UNSUPPORTED_VALUE, name, chain = visited.toList())
        }
        val candidates = entries[name].orEmpty().filter { it.qualifier.matches(configuration) }
        if (candidates.isEmpty()) return Resolution(null, Status.NOT_FOUND, name, chain = visited.toList())

        val ranked = candidates.sortedWith(
            compareByDescending<DimensionResource> { it.qualifier.smallestWidth ?: -1 }
                .thenByDescending { it.qualifier.width ?: -1 }
                .thenByDescending { it.qualifier.height ?: -1 }
                .thenByDescending { if (it.qualifier.orientation == null) 0 else 1 }
        )
        val best = ranked.first()
        val equallySpecific = ranked.takeWhile { it.qualifier.specificity() == best.qualifier.specificity() }
        if (equallySpecific.map { it.value }.distinct().size > 1) {
            return Resolution(null, Status.AMBIGUOUS, name, chain = visited.toList())
        }

        val value = best.value.trim()
        val alias = DIMEN_ALIAS.matchEntire(value)
        if (alias != null) {
            val resolved = resolveName(alias.groupValues[1], configuration, visited)
            return resolved.copy(
                resourceName = name,
                selectedQualifier = best.qualifier.raw.ifBlank { null },
                chain = listOf(name) + resolved.chain
            )
        }
        val dp = DP_VALUE.matchEntire(value)?.groupValues?.get(1)?.toDoubleOrNull()
        return if (dp != null && dp.isFinite() && dp >= 0.0) {
            Resolution(dp, Status.RESOLVED, name, best.qualifier.raw.ifBlank { null }, visited.toList())
        } else {
            Resolution(null, Status.UNSUPPORTED_VALUE, name, best.qualifier.raw.ifBlank { null }, visited.toList())
        }
    }

    private fun Qualifier.matches(configuration: Configuration): Boolean =
        (smallestWidth == null || configuration.smallestWidthDp?.let { it >= smallestWidth } == true) &&
            (width == null || configuration.widthDp?.let { it >= width } == true) &&
            (height == null || configuration.heightDp?.let { it >= height } == true) &&
            (orientation == null || configuration.orientation == orientation)

    private fun Qualifier.specificity(): List<Int> = listOf(
        smallestWidth ?: -1, width ?: -1, height ?: -1, if (orientation == null) 0 else 1
    )

    companion object {
        private val DIMEN_ALIAS = Regex("@(?:\\+)?dimen/([A-Za-z0-9_]+)")
        private val DP_VALUE = Regex("([+]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+))(?:dp|dip)", RegexOption.IGNORE_CASE)
        private val QUALIFIER = Regex("^(?:values)(?:-(.*))?$")

        fun fromFiles(valuesXmlFiles: Collection<File>): DimensionResourceIndex {
            val resources = mutableListOf<DimensionResource>()
            val unsupportedNames = mutableSetOf<String>()
            valuesXmlFiles.filter { it.isFile && it.extension.equals("xml", ignoreCase = true) }
                .sortedBy { it.absoluteFile.normalize().path }
                .forEach { file ->
                    val directory = file.parentFile?.name.orEmpty()
                    val match = QUALIFIER.matchEntire(directory) ?: return@forEach
                    val qualifier = parseQualifier(match.groupValues.getOrElse(1) { "" })
                    val document = SecureXmlParser.newDocumentBuilder().parse(file)
                    if (qualifier == null) {
                        val unsupportedNodes = document.documentElement.childNodes
                        for (index in 0 until unsupportedNodes.length) {
                            val element = unsupportedNodes.item(index) as? Element ?: continue
                            if (element.tagName == "dimen") element.getAttribute("name").trim()
                                .takeIf { it.isNotEmpty() }?.let(unsupportedNames::add)
                        }
                        return@forEach
                    }
                    val nodes = document.documentElement.childNodes
                    for (index in 0 until nodes.length) {
                        val element = nodes.item(index) as? Element ?: continue
                        if (element.tagName != "dimen") continue
                        val name = element.getAttribute("name").trim()
                        if (name.isNotEmpty()) resources += DimensionResource(name, qualifier, element.textContent.trim())
                    }
                }
            return DimensionResourceIndex(resources.groupBy { it.name }, unsupportedNames)
        }

        private fun parseQualifier(raw: String): Qualifier? {
            if (raw.isBlank()) return Qualifier("")
            var sw: Int? = null
            var width: Int? = null
            var height: Int? = null
            var orientation: Orientation? = null
            raw.split('-').forEach { part ->
                when {
                    part.matches(Regex("sw\\d+dp")) -> sw = part.removePrefix("sw").removeSuffix("dp").toInt()
                    part.matches(Regex("w\\d+dp")) -> width = part.removePrefix("w").removeSuffix("dp").toInt()
                    part.matches(Regex("h\\d+dp")) -> height = part.removePrefix("h").removeSuffix("dp").toInt()
                    part == "port" -> orientation = Orientation.PORTRAIT
                    part == "land" -> orientation = Orientation.LANDSCAPE
                    else -> return null
                }
            }
            return Qualifier(raw, sw, width, height, orientation)
        }
    }
}
