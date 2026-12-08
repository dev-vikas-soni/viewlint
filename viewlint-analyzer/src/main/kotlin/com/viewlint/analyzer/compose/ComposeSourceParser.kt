package com.viewlint.analyzer.compose

import com.viewlint.core.AnalysisScope
import com.viewlint.core.Confidence
import java.io.File

enum class ComponentRole {
    SCREEN_OR_CONTAINER,
    CONTENT_CONTAINER,
    LEAF_OR_SMALL,
    INPUT_SURFACE,
    UNKNOWN
}

enum class LayoutPrimitive {
    COLUMN,
    ROW,
    BOX,
    BOX_WITH_CONSTRAINTS,
    LAZY_COLUMN,
    LAZY_ROW,
    LAZY_VERTICAL_GRID,
    LAZY_HORIZONTAL_GRID,
    CARD,
    SCAFFOLD,
    FLOW_ROW,
    FLOW_COLUMN,
    UNKNOWN
}

enum class DimensionKind {
    FIXED,
    MIN_CONSTRAINT,
    MAX_CONSTRAINT,
    RANGE_CONSTRAINT,
    FLEXIBLE_FILL,
    FLEXIBLE_WRAP,
    FLEXIBLE_WEIGHT,
    REQUIRED_FIXED,
    OTHER
}

enum class LayoutAxis {
    WIDTH,
    HEIGHT,
    BOTH
}

data class ParsedDimensionModifier(
    val callName: String,
    val axis: LayoutAxis,
    val kind: DimensionKind,
    val minDp: Double? = null,
    val maxDp: Double? = null,
    val isRequired: Boolean = false
)

enum class ScrollRelationship {
    NONE,
    SELF_SCROLLABLE,
    SCROLLABLE_PARENT,
    SCROLLABLE_CHILD,
    UNKNOWN
}

data class ComposableRelationship(
    val parentName: String? = null,
    val parentPrimitive: LayoutPrimitive = LayoutPrimitive.UNKNOWN,
    val scrollRelationship: ScrollRelationship = ScrollRelationship.UNKNOWN,
    val confidence: Confidence = Confidence.LOW,
    val evidence: String = ""
)

data class ParsedModifierChain(
    val rawText: String,
    val calls: List<String>,
    val parsedModifiers: List<ParsedDimensionModifier> = emptyList(),
    val hasScrollModifier: Boolean = false,
    val targetPrimitive: String? = null,
    val positionInChain: Int = 0
)

data class ParsedComposable(
    val name: String,
    val text: String,
    val modifierChains: List<ParsedModifierChain>,
    val modifierCalls: List<String>,
    val role: ComponentRole,
    val hasAdaptiveCues: Boolean,
    val isScreenOrContainer: Boolean,
    val isLeafOrSmallComponent: Boolean,
    val isInputSurface: Boolean = false,
    val hasInternalScroll: Boolean = false,
    val hasTextContent: Boolean = false,
    val hasScrollableParent: Boolean = false,
    val isStateHolder: Boolean = false,
    val hasDelegatedAdaptiveCues: Boolean = false,
    val relationship: ComposableRelationship = ComposableRelationship(),
    val layoutPrimitive: LayoutPrimitive = LayoutPrimitive.UNKNOWN,
    val line: Int,
    /** Exact 1-based start column and zero-based, end-exclusive source offsets. */
    val startColumn: Int = 1,
    val startOffset: Int = -1,
    val endOffset: Int = -1,
    val endColumn: Int? = null
)

data class IncompleteComposableDeclaration(
    val line: Int,
    val reason: String
)

/**
 * Describes only the lexical extractor's observable state.
 *
 * NO_KNOWN_GAPS means no read failure or unsupported declaration was detected; it does not
 * mean the Kotlin file was fully parsed or that all Compose declarations were discovered.
 */
enum class ComposeParseStatus {
    FAILED,
    PARTIAL,
    NO_KNOWN_GAPS
}

data class ParsedKotlinFile(
    val file: File,
    val composables: List<ParsedComposable>,
    val error: String? = null,
    val incompleteDeclarations: List<IncompleteComposableDeclaration> = emptyList()
) {
    val status: ComposeParseStatus
        get() = when {
            error != null -> ComposeParseStatus.FAILED
            incompleteDeclarations.isNotEmpty() -> ComposeParseStatus.PARTIAL
            else -> ComposeParseStatus.NO_KNOWN_GAPS
        }
}

private data class ComposableExtractionResult(
    val composables: List<ParsedComposable>,
    val incompleteDeclarations: List<IncompleteComposableDeclaration>
)

object ComposeSourceParser {

    private val screenOrContainerKeywords = listOf(
        "screen", "page", "dashboard", "form", "scaffold", "navhost", "card", "sheet", "panel", "dialog", "container", "overview"
    )

    private val leafOrSmallKeywords = listOf(
        "icon", "avatar", "badge", "divider", "spacer", "chip", "button", "tab",
        "indicator", "thumb", "handle", "logo", "bullet", "selector", "quantity", "price",
        "label", "counter", "progress", "progressbar", "checkbox", "switch", "radio",
        "image", "thumbnail", "photo", "pic", "graphic", "illustration", "dot", "star", "rating",
        "field", "input", "otp", "textfield", "pin", "cell", "textinput", "character", "entry", "item"
    )

    fun parse(file: File): ParsedKotlinFile =
        AnalysisScope.getOrCompute("compose-source", file.toPath().toAbsolutePath().normalize().toString()) {
            parseUncached(file)
        }

    private fun parseUncached(file: File): ParsedKotlinFile {
        if (!file.exists() || !file.isFile) {
            return ParsedKotlinFile(file, emptyList(), "File does not exist")
        }

        return try {
            val rawText = file.readText()
            val sanitizedText = sanitizeKotlinSource(rawText)
            val extraction = extractComposables(sanitizedText)
            ParsedKotlinFile(
                file = file,
                composables = extraction.composables,
                incompleteDeclarations = extraction.incompleteDeclarations
            )
        } catch (e: Exception) {
            ParsedKotlinFile(file, emptyList(), e.message ?: "Parsing exception")
        }
    }

    fun parseSources(files: List<File>): List<ParsedKotlinFile> {
        val sourceSetKey = files.joinToString("\u0000") {
            it.toPath().toAbsolutePath().normalize().toString()
        }
        return AnalysisScope.getOrCompute("compose-source-set", sourceSetKey) {
            parseSourcesUncached(files)
        }
    }

    private fun parseSourcesUncached(files: List<File>): List<ParsedKotlinFile> {
        val parsedFiles = files.map { parse(it) }
        val allComposables = parsedFiles.flatMap { it.composables }
        val resolvedComposables = resolveModuleRelationships(allComposables)

        val resolvedMap = resolvedComposables.associateBy { "${it.name}:${it.line}" }

        return parsedFiles.map { pFile ->
            val updatedList = pFile.composables.map { c ->
                resolvedMap["${c.name}:${c.line}"] ?: c
            }
            pFile.copy(composables = updatedList)
        }
    }

    /**
     * Masks comments and literal contents while preserving every source newline and character offset.
     *
     * This is a lexical pre-pass, not a Kotlin parser. In particular, code inside string-template
     * interpolations is intentionally not analyzed until the Compose frontend has structured syntax
     * support for it.
     */
    private fun sanitizeKotlinSource(source: String): String {
        val masked = CharArray(source.length) { ' ' }
        var index = 0

        while (index < source.length) {
            when {
                source[index] == '\n' -> {
                    masked[index] = '\n'
                    index++
                }

                source.startsWith("//", index) -> {
                    index += 2
                    while (index < source.length && source[index] != '\n') index++
                }

                source.startsWith("/*", index) -> {
                    var depth = 1
                    index += 2
                    while (index < source.length && depth > 0) {
                        when {
                            source.startsWith("/*", index) -> {
                                depth++
                                index += 2
                            }
                            source.startsWith("*/", index) -> {
                                depth--
                                index += 2
                            }
                            else -> {
                                if (source[index] == '\n') masked[index] = '\n'
                                index++
                            }
                        }
                    }
                }

                source.startsWith("\"\"\"", index) -> {
                    index += 3
                    while (index < source.length) {
                        if (source.startsWith("\"\"\"", index)) {
                            index += 3
                            break
                        }
                        if (source[index] == '\n') masked[index] = '\n'
                        index++
                    }
                }

                source[index] == '"' -> {
                    index++
                    while (index < source.length) {
                        when {
                            source[index] == '\\' -> index = (index + 2).coerceAtMost(source.length)
                            source[index] == '"' -> {
                                index++
                                break
                            }
                            source[index] == '\n' -> {
                                masked[index] = '\n'
                                index++
                            }
                            else -> index++
                        }
                    }
                }

                source[index] == '\'' -> {
                    index++
                    while (index < source.length) {
                        when {
                            source[index] == '\\' -> index = (index + 2).coerceAtMost(source.length)
                            source[index] == '\'' -> {
                                index++
                                break
                            }
                            source[index] == '\n' -> {
                                masked[index] = '\n'
                                index++
                            }
                            else -> index++
                        }
                    }
                }

                else -> {
                    masked[index] = source[index]
                    index++
                }
            }
        }

        return String(masked)
    }

    private fun composableAnnotationAliases(sanitizedText: String): Set<String> =
        Regex("""(?m)^\s*import\s+androidx\.compose\.runtime\.Composable\s+as\s+([A-Za-z_][A-Za-z0-9_]*)\s*$""")
            .findAll(sanitizedText)
            .map { it.groupValues[1] }
            .toSet()

    private fun isComposableAnnotationLine(line: String, aliases: Set<String>): Boolean {
        if (
            Regex("""@Composable\b""").containsMatchIn(line) ||
            Regex("""@androidx\.compose\.runtime\.Composable\b""").containsMatchIn(line)
        ) {
            return true
        }
        return aliases.any { alias ->
            Regex("@" + Regex.escape(alias) + "\\b").containsMatchIn(line)
        }
    }

    private fun extractComposables(sanitizedText: String): ComposableExtractionResult {
        val rawComposables = mutableListOf<ParsedComposable>()
        val incompleteDeclarations = mutableListOf<IncompleteComposableDeclaration>()
        val annotationAliases = composableAnnotationAliases(sanitizedText)
        val lines = sanitizedText.lines()
        val lineStartOffsets = buildList {
            add(0)
            sanitizedText.forEachIndexed { index, character -> if (character == '\\n') add(index + 1) }
        }

        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()

            if (isComposableAnnotationLine(line, annotationAliases)) {
                var funcName: String? = null
                val funcTextBuilder = StringBuilder()
                var braceCount = 0
                var foundFunctionBody = false
                var bodyComplete = false
                val startLine = i + 1
                val annotationLineIndex = i
                var endLineIndex = i
                var closingColumn: Int? = null

                for (j in i until lines.size) {
                    val l = lines[j]
                    funcTextBuilder.append(l).append("\n")

                    if (funcName == null && l.contains("fun ")) {
                        val match = Regex("fun\\s+(?:<[^>]+>\\s*)?([a-zA-Z0-9_]+)").find(l)
                        if (match != null) {
                            funcName = match.groupValues[1]
                        }
                    }

                    if (funcName != null) {
                        if (!foundFunctionBody) {
                            // Ignore braces in default lambda arguments; the body begins after
                            // the function parameter list, not at the first opening brace.
                            val body = composableBody(funcTextBuilder.toString())
                            if (body != null) {
                                foundFunctionBody = true
                                braceCount = 1 + body.count { it == '{' } - body.count { it == '}' }
                            }
                        } else {
                            braceCount += l.count { it == '{' } - l.count { it == '}' }
                        }
                    }

                    if (foundFunctionBody && braceCount == 0) {
                        endLineIndex = j
                        closingColumn = l.lastIndexOf('}').takeIf { it >= 0 }?.plus(2)
                        i = j
                        bodyComplete = true
                        break
                    }
                }

                if (funcName != null && foundFunctionBody && bodyComplete) {
                    val funcText = funcTextBuilder.toString()
                    val chains = extractModifierChains(funcText)
                    val modifierCalls = chains.flatMap { it.calls }
                    val hasAdaptive = hasAdaptiveCues(funcName, funcText)
                    val isInput = isInputSurfaceComponent(funcName, funcText)
                    val isLeaf = isLeafComponent(funcName, funcText, isInput)
                    val isContainer = isContainerComponent(funcName, funcText)
                    val primaryPrimitive = determinePrimaryLayoutPrimitive(funcText)
                    val isHolder = funcName.startsWith("remember") || funcName.lowercase().contains("stateholder") || (funcName.lowercase().contains("state") && !funcName.lowercase().contains("screen"))
                    val role = if (isHolder) ComponentRole.UNKNOWN else determineRole(isInput, isLeaf, isContainer, funcText)

                    val internalScroll = hasInternalScrollState(funcText)
                    val textContent = hasVariableTextContent(funcText)
                    val scrollParent = hasScrollableContainer(funcText)

                    rawComposables.add(
                        ParsedComposable(
                            name = funcName,
                            text = funcText,
                            modifierChains = chains,
                            modifierCalls = modifierCalls,
                            role = role,
                            hasAdaptiveCues = hasAdaptive,
                            isScreenOrContainer = (role == ComponentRole.SCREEN_OR_CONTAINER || role == ComponentRole.CONTENT_CONTAINER),
                            isLeafOrSmallComponent = (role == ComponentRole.LEAF_OR_SMALL),
                            isInputSurface = (role == ComponentRole.INPUT_SURFACE),
                            hasInternalScroll = internalScroll,
                            hasTextContent = textContent,
                            hasScrollableParent = scrollParent,
                            isStateHolder = isHolder,
                            layoutPrimitive = primaryPrimitive,
                            line = startLine,
                            startColumn = lines[annotationLineIndex].indexOfFirst { !it.isWhitespace() }.let { if (it < 0) 1 else it + 1 },
                            startOffset = lineStartOffsets.getOrElse(annotationLineIndex) { 0 } + lines[annotationLineIndex].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0),
                            endOffset = lineStartOffsets.getOrElse(endLineIndex) { sanitizedText.length } + (closingColumn?.minus(1) ?: 0),
                            endColumn = closingColumn
                        )
                    )
                } else {
                    val reason = when {
                        funcName == null -> "Could not locate a supported named composable function declaration."
                        !foundFunctionBody -> "Could not identify a block body; expression-bodied or unsupported declarations are not analyzed."
                        else -> "Could not find a matching closing brace for the composable body."
                    }
                    incompleteDeclarations += IncompleteComposableDeclaration(startLine, reason)
                }
            }
            i++
        }

        return ComposableExtractionResult(
            composables = resolveModuleRelationships(rawComposables),
            incompleteDeclarations = incompleteDeclarations
        )
    }

    private fun resolveModuleRelationships(composables: List<ParsedComposable>): List<ParsedComposable> {
        return composables.map { comp ->
            var parentName: String? = null
            var parentPrimitive = LayoutPrimitive.UNKNOWN
            var scrollRel = if (comp.hasInternalScroll) ScrollRelationship.SELF_SCROLLABLE else ScrollRelationship.NONE
            var confidence = Confidence.LOW
            var evidence = ""

            for (parentCandidate in composables) {
                if (parentCandidate.line == comp.line) continue

                val parentBody = composableBody(parentCandidate.text) ?: continue
                val callRegex = Regex("\\b${Regex.escape(comp.name)}\\s*\\(")
                if (callRegex.containsMatchIn(parentBody)) {
                    parentName = parentCandidate.name

                    val (enclosingPrimitive, isScrollable) = findEnclosingPrimitive(parentBody, comp.name)
                    parentPrimitive = if (enclosingPrimitive != LayoutPrimitive.UNKNOWN) enclosingPrimitive else parentCandidate.layoutPrimitive

                    if (isScrollable) {
                        scrollRel = ScrollRelationship.SCROLLABLE_PARENT
                        confidence = Confidence.HIGH
                        evidence = "Invoked inside scrollable container in ${parentCandidate.name}"
                    } else if (parentPrimitive != LayoutPrimitive.UNKNOWN) {
                        scrollRel = ScrollRelationship.NONE
                        confidence = Confidence.HIGH
                        evidence = "Invoked inside ${parentPrimitive.name} in ${parentCandidate.name}"
                    }
                    break
                }
            }

            if (scrollRel == ScrollRelationship.NONE && comp.hasScrollableParent) {
                scrollRel = ScrollRelationship.SELF_SCROLLABLE
                confidence = Confidence.MEDIUM
                evidence = "Contains internal scroll container"
            }

            val parentBody = composableBody(comp.text).orEmpty()
            val delegatedAdaptive = composables.any { child ->
                child.line != comp.line &&
                Regex("\\b${Regex.escape(child.name)}\\s*\\(").containsMatchIn(parentBody) &&
                (child.hasAdaptiveCues || child.hasInternalScroll || child.layoutPrimitive == LayoutPrimitive.LAZY_VERTICAL_GRID || child.layoutPrimitive == LayoutPrimitive.LAZY_COLUMN || child.layoutPrimitive == LayoutPrimitive.LAZY_ROW || child.isScreenOrContainer)
            }

            val relationship = ComposableRelationship(
                parentName = parentName,
                parentPrimitive = parentPrimitive,
                scrollRelationship = scrollRel,
                confidence = confidence,
                evidence = evidence
            )

            comp.copy(
                relationship = relationship,
                hasScrollableParent = (scrollRel == ScrollRelationship.SCROLLABLE_PARENT || comp.hasScrollableParent),
                hasDelegatedAdaptiveCues = delegatedAdaptive
            )
        }
    }

    private fun composableBody(text: String): String? {
        val functionKeyword = Regex("\\bfun\\b").find(text) ?: return null
        val parameterOpen = text.indexOf('(', functionKeyword.range.last + 1)
        if (parameterOpen < 0) return null

        var parameterDepth = 0
        var parameterClose = -1
        for (index in parameterOpen until text.length) {
            when (text[index]) {
                '(' -> parameterDepth++
                ')' -> {
                    parameterDepth--
                    if (parameterDepth == 0) {
                        parameterClose = index
                        break
                    }
                }
            }
        }
        if (parameterClose < 0) return null

        var angleDepth = 0
        var nestedParentheses = 0
        var bracketDepth = 0
        var cursor = parameterClose + 1
        while (cursor < text.length) {
            when (text[cursor]) {
                '<' -> angleDepth++
                '>' -> if (angleDepth > 0) angleDepth--
                '(' -> nestedParentheses++
                ')' -> if (nestedParentheses > 0) nestedParentheses--
                '[' -> bracketDepth++
                ']' -> if (bracketDepth > 0) bracketDepth--
                '=' -> if (angleDepth == 0 && nestedParentheses == 0 && bracketDepth == 0) return null
                '{' -> if (angleDepth == 0 && nestedParentheses == 0 && bracketDepth == 0) {
                    return text.substring(cursor + 1)
                }
            }
            cursor++
        }
        return null
    }

    private fun findEnclosingPrimitive(parentText: String, childName: String): Pair<LayoutPrimitive, Boolean> {
        val childMatch = Regex("\\b${childName}\\s*\\(").find(parentText) ?: return Pair(LayoutPrimitive.UNKNOWN, false)
        val childIdx = childMatch.range.first

        val blockRegex = Regex("\\b(LazyColumn|LazyRow|LazyVerticalGrid|LazyHorizontalGrid|LazyVerticalStaggeredGrid|LazyHorizontalStaggeredGrid|Column|Row|Box|Card|Scaffold|FlowRow|FlowColumn|items|itemsIndexed)\\b[^{]*\\{")
        val matches = blockRegex.findAll(parentText)

        var innermostPrimitive = LayoutPrimitive.UNKNOWN
        var isScrollable = false
        var smallestRangeSize = Int.MAX_VALUE

        for (match in matches) {
            val blockKeyword = match.groupValues[1]
            val startBraceIdx = match.range.last

            var braceDepth = 1
            var endBraceIdx = -1
            for (k in (startBraceIdx + 1) until parentText.length) {
                if (parentText[k] == '{') braceDepth++
                else if (parentText[k] == '}') {
                    braceDepth--
                    if (braceDepth == 0) {
                        endBraceIdx = k
                        break
                    }
                }
            }

            if (endBraceIdx != -1 && childIdx in startBraceIdx..endBraceIdx) {
                val rangeSize = endBraceIdx - startBraceIdx
                if (rangeSize < smallestRangeSize) {
                    smallestRangeSize = rangeSize
                    innermostPrimitive = parsePrimitiveKeyword(blockKeyword)
                    val headerText = parentText.substring(0, startBraceIdx)
                    isScrollable = isScrollablePrimitiveKeyword(blockKeyword) || headerText.contains("verticalScroll") || headerText.contains("horizontalScroll")
                }
            }
        }

        return Pair(innermostPrimitive, isScrollable)
    }

    private fun parsePrimitiveKeyword(keyword: String): LayoutPrimitive {
        return when (keyword) {
            "LazyColumn", "items", "itemsIndexed" -> LayoutPrimitive.LAZY_COLUMN
            "LazyRow" -> LayoutPrimitive.LAZY_ROW
            "LazyVerticalGrid", "LazyVerticalStaggeredGrid" -> LayoutPrimitive.LAZY_VERTICAL_GRID
            "LazyHorizontalGrid", "LazyHorizontalStaggeredGrid" -> LayoutPrimitive.LAZY_HORIZONTAL_GRID
            "Column" -> LayoutPrimitive.COLUMN
            "Row" -> LayoutPrimitive.ROW
            "Box" -> LayoutPrimitive.BOX
            "Card" -> LayoutPrimitive.CARD
            "Scaffold" -> LayoutPrimitive.SCAFFOLD
            "FlowRow" -> LayoutPrimitive.FLOW_ROW
            "FlowColumn" -> LayoutPrimitive.FLOW_COLUMN
            else -> LayoutPrimitive.UNKNOWN
        }
    }

    private fun isScrollablePrimitiveKeyword(keyword: String): Boolean {
        return keyword.startsWith("Lazy") || keyword == "items" || keyword == "itemsIndexed"
    }

    private fun determinePrimaryLayoutPrimitive(funcText: String): LayoutPrimitive {
        val lower = funcText.lowercase()
        return when {
            lower.contains("scaffold") -> LayoutPrimitive.SCAFFOLD
            lower.contains("lazyverticalstaggeredgrid") || lower.contains("lazyverticalgrid") -> LayoutPrimitive.LAZY_VERTICAL_GRID
            lower.contains("lazyhorizontalstaggeredgrid") || lower.contains("lazyhorizontalgrid") -> LayoutPrimitive.LAZY_HORIZONTAL_GRID
            lower.contains("lazycolumn") -> LayoutPrimitive.LAZY_COLUMN
            lower.contains("lazyrow") -> LayoutPrimitive.LAZY_ROW
            lower.contains("boxwithconstraints") -> LayoutPrimitive.BOX_WITH_CONSTRAINTS
            lower.contains("flowrow") -> LayoutPrimitive.FLOW_ROW
            lower.contains("flowcolumn") -> LayoutPrimitive.FLOW_COLUMN
            lower.contains("card(") || lower.contains("card ") -> LayoutPrimitive.CARD
            lower.contains("column(") || lower.contains("column ") -> LayoutPrimitive.COLUMN
            lower.contains("row(") || lower.contains("row ") -> LayoutPrimitive.ROW
            lower.contains("box(") || lower.contains("box ") -> LayoutPrimitive.BOX
            else -> LayoutPrimitive.UNKNOWN
        }
    }

    private fun determineRole(
        isInput: Boolean,
        isLeaf: Boolean,
        isContainer: Boolean,
        funcText: String
    ): ComponentRole {
        if (isInput) return ComponentRole.INPUT_SURFACE

        if (isLeaf) {
            val hasContainerStructures = funcText.contains("Column(") || funcText.contains("Row(") || funcText.contains("Card(") || funcText.contains("LazyColumn(") || funcText.contains("LazyVerticalStaggeredGrid(") || funcText.contains("LazyHorizontalStaggeredGrid(")
            if (!hasContainerStructures) {
                return ComponentRole.LEAF_OR_SMALL
            }
            return ComponentRole.CONTENT_CONTAINER
        }

        if (isContainer) {
            val isScreen = funcText.lowercase().contains("scaffold") ||
                funcText.lowercase().contains("navhost") ||
                funcText.lowercase().contains("listdetailpanescaffold") ||
                funcText.lowercase().contains("navigationsuitescaffold")
            if (isScreen) return ComponentRole.SCREEN_OR_CONTAINER
            return ComponentRole.CONTENT_CONTAINER
        }

        return ComponentRole.UNKNOWN
    }

    private fun extractModifierChains(funcText: String): List<ParsedModifierChain> {
        val chains = mutableListOf<ParsedModifierChain>()

        val chainRegex = Regex("(?:[a-zA-Z0-9_]*\\.)?Modifier((?:\\.[a-zA-Z0-9_]+\\([^)]*\\))+)")
        val matches = chainRegex.findAll(funcText)

        var pos = 0
        for (match in matches) {
            val fullChainText = match.value
            val callsText = match.groupValues[1]

            val calls = extractModifierCalls(callsText)
            val parsedMods = calls.mapNotNull { parseDimensionModifier(it) }
            val hasScroll = calls.any {
                it.contains("verticalScroll") || it.contains("horizontalScroll") || it.contains("scrollable")
            }

            val targetPrimitive = findTargetPrimitiveForChain(funcText, match.range.first)

            chains.add(
                ParsedModifierChain(
                    rawText = fullChainText,
                    calls = calls,
                    parsedModifiers = parsedMods,
                    hasScrollModifier = hasScroll,
                    targetPrimitive = targetPrimitive,
                    positionInChain = pos++
                )
            )
        }

        if (chains.isEmpty()) {
            val calls = extractModifierCalls(funcText)
            if (calls.isNotEmpty()) {
                val parsedMods = calls.mapNotNull { parseDimensionModifier(it) }
                val hasScroll = calls.any {
                    it.contains("verticalScroll") || it.contains("horizontalScroll") || it.contains("scrollable")
                }
                chains.add(
                    ParsedModifierChain(
                        rawText = funcText,
                        calls = calls,
                        parsedModifiers = parsedMods,
                        hasScrollModifier = hasScroll,
                        targetPrimitive = null,
                        positionInChain = 0
                    )
                )
            }
        }

        return chains
    }

    fun parseDimensionModifier(call: String): ParsedDimensionModifier? {
        val trimmed = call.trim()
        val isReq = trimmed.contains("required")

        if (trimmed.contains("defaultMinSize")) {
            return ParsedDimensionModifier(
                callName = trimmed,
                axis = LayoutAxis.BOTH,
                kind = DimensionKind.MIN_CONSTRAINT,
                isRequired = false
            )
        }

        if (trimmed.contains("widthIn") || trimmed.contains("heightIn") || trimmed.contains("sizeIn")) {
            val axis = when {
                trimmed.contains("widthIn") -> LayoutAxis.WIDTH
                trimmed.contains("heightIn") -> LayoutAxis.HEIGHT
                else -> LayoutAxis.BOTH
            }

            val minVal = extractParamDp(trimmed, "min") ?: if (!trimmed.contains("max") && !trimmed.contains("min")) extractFirstDp(trimmed) else null
            val maxVal = extractParamDp(trimmed, "max")

            val kind = when {
                minVal != null && maxVal != null -> {
                    if (minVal == maxVal) DimensionKind.FIXED else DimensionKind.RANGE_CONSTRAINT
                }
                maxVal != null -> DimensionKind.MAX_CONSTRAINT
                minVal != null -> DimensionKind.MIN_CONSTRAINT
                else -> DimensionKind.OTHER
            }

            return ParsedDimensionModifier(
                callName = trimmed,
                axis = axis,
                kind = kind,
                minDp = minVal,
                maxDp = maxVal,
                isRequired = isReq
            )
        }

        if (trimmed.startsWith("width(") || trimmed.startsWith("height(") || trimmed.startsWith("size(") ||
            trimmed.startsWith("requiredWidth(") || trimmed.startsWith("requiredHeight(") || trimmed.startsWith("requiredSize(")) {
            val axis = when {
                trimmed.contains("width") || trimmed.contains("Width") -> LayoutAxis.WIDTH
                trimmed.contains("height") || trimmed.contains("Height") -> LayoutAxis.HEIGHT
                else -> LayoutAxis.BOTH
            }

            val dp = extractFirstDp(trimmed)
            val kind = if (isReq) DimensionKind.REQUIRED_FIXED else DimensionKind.FIXED

            return ParsedDimensionModifier(
                callName = trimmed,
                axis = axis,
                kind = kind,
                minDp = dp,
                maxDp = dp,
                isRequired = isReq
            )
        }

        if (trimmed.contains("fillMaxWidth") || trimmed.contains("fillMaxHeight") || trimmed.contains("fillMaxSize")) {
            val axis = when {
                trimmed.contains("fillMaxWidth") -> LayoutAxis.WIDTH
                trimmed.contains("fillMaxHeight") -> LayoutAxis.HEIGHT
                else -> LayoutAxis.BOTH
            }
            return ParsedDimensionModifier(
                callName = trimmed,
                axis = axis,
                kind = DimensionKind.FLEXIBLE_FILL,
                isRequired = isReq
            )
        }

        if (trimmed.contains("wrapContentWidth") || trimmed.contains("wrapContentHeight") || trimmed.contains("wrapContentSize")) {
            val axis = when {
                trimmed.contains("wrapContentWidth") -> LayoutAxis.WIDTH
                trimmed.contains("wrapContentHeight") -> LayoutAxis.HEIGHT
                else -> LayoutAxis.BOTH
            }
            return ParsedDimensionModifier(
                callName = trimmed,
                axis = axis,
                kind = DimensionKind.FLEXIBLE_WRAP,
                isRequired = isReq
            )
        }

        if (trimmed.startsWith("weight(")) {
            return ParsedDimensionModifier(
                callName = trimmed,
                axis = LayoutAxis.BOTH,
                kind = DimensionKind.FLEXIBLE_WEIGHT,
                isRequired = false
            )
        }

        return null
    }

    private fun extractParamDp(text: String, paramName: String): Double? {
        val regex = Regex("$paramName\\s*=\\s*([0-9]+(?:\\.[0-9]+)?)\\s*\\.\\s*dp")
        val match = regex.find(text) ?: return null
        return match.groupValues[1].toDoubleOrNull()
    }

    private fun extractFirstDp(text: String): Double? {
        val regex = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*\\.\\s*dp")
        val match = regex.find(text) ?: return null
        return match.groupValues[1].toDoubleOrNull()
    }

    private fun findTargetPrimitiveForChain(funcText: String, chainIndex: Int): String? {
        val textBefore = funcText.substring(0, chainIndex).trimEnd()
        val primitives = listOf("LazyColumn", "LazyRow", "LazyVerticalGrid", "LazyHorizontalGrid", "LazyVerticalStaggeredGrid", "LazyHorizontalStaggeredGrid", "Column", "Row", "Box", "Card", "Scaffold")
        for (prim in primitives) {
            if (Regex("$prim\\s*\\(\\s*(?:modifier\\s*=\\s*)?$").containsMatchIn(textBefore)) {
                return prim
            }
        }
        return null
    }

    private fun extractModifierCalls(text: String): List<String> {
        val calls = mutableListOf<String>()
        val length = text.length
        var i = 0
        while (i < length) {
            if (text[i] == '.') {
                var j = i + 1
                while (j < length && (text[j].isLetterOrDigit() || text[j] == '_')) {
                    j++
                }
                if (j < length && text[j] == '(') {
                    var parenCount = 1
                    var k = j + 1
                    while (k < length && parenCount > 0) {
                        if (text[k] == '(') parenCount++
                        else if (text[k] == ')') parenCount--
                        k++
                    }
                    val fullCall = text.substring(i + 1, k).replace(Regex("\\s+"), " ")
                    calls.add(fullCall)
                    i = k - 1
                }
            }
            i++
        }
        return calls
    }

    private fun hasAdaptiveCues(funcName: String, funcText: String): Boolean {
        val lowerText = funcText.lowercase()
        val lowerName = funcName.lowercase()

        val textCues = lowerText.contains("windowsizeclass") ||
            lowerText.contains("boxwithconstraints") ||
            lowerText.contains("calculatewindowsizeclass") ||
            lowerText.contains("currentwindowadaptiveinfo") ||
            lowerText.contains("windowadaptiveinfo") ||
            lowerText.contains("config.screenwidthdp") ||
            lowerText.contains("localconfiguration.current") ||
            lowerText.contains("displayfeature") ||
            lowerText.contains("foldingfeature") ||
            lowerText.contains("flowrow") ||
            lowerText.contains("flowcolumn") ||
            lowerText.contains("navigationsuitescaffold") ||
            lowerText.contains("navigationrail") ||
            lowerText.contains("gridcells.adaptive") ||
            lowerText.contains("listdetailpanescaffold") ||
            lowerText.contains("supportingpanescaffold") ||
            lowerText.contains("threepanescaffold") ||
            lowerText.contains("rememberadaptiveinfo") ||
            lowerText.contains("remembercolumnwidth") ||
            lowerText.contains("rememberresponsivevalue") ||
            lowerText.contains("isexpanded") ||
            lowerText.contains("panestate")

        val nameCues = lowerName.contains("adaptive") || lowerName.contains("responsive")

        return textCues || nameCues || hasAdaptiveBooleanParameter(funcText)
    }

    /**
     * Recognizes responsive state deliberately passed into a composable by its caller.
     *
     * This is intentionally narrower than treating every Boolean parameter as adaptive:
     * the parameter must have an adaptive-layout intent in its name and be referenced in
     * the composable body. That keeps ordinary flags such as isLoading/isEnabled from
     * suppressing FF009.
     */
    private fun hasAdaptiveBooleanParameter(funcText: String): Boolean {
        val functionKeyword = Regex("\\bfun\\b").find(funcText) ?: return false
        val parameterOpen = funcText.indexOf('(', functionKeyword.range.last + 1)
        if (parameterOpen < 0) return false

        var depth = 0
        var parameterClose = -1
        for (index in parameterOpen until funcText.length) {
            when (funcText[index]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) {
                        parameterClose = index
                        break
                    }
                }
            }
        }
        if (parameterClose < 0) return false

        val parameterText = funcText.substring(parameterOpen + 1, parameterClose)
        val bodyText = composableBody(funcText).orEmpty()
        if (bodyText.isBlank()) return false

        val booleanParameter = Regex(
            """([A-Za-z_][A-Za-z0-9_]*)\s*:\s*(?:kotlin\.)?Boolean\b"""
        )
        val adaptiveIntentTokens = listOf(
            "pane", "expanded", "compact", "wide", "fold", "tablet",
            "rail", "multipane", "dual", "largescreen", "largewindow"
        )

        return booleanParameter.findAll(parameterText).any { match ->
            val name = match.groupValues[1]
            val lowerName = name.lowercase()
            val hasIntentPrefix = lowerName.startsWith("is") ||
                lowerName.startsWith("show") ||
                lowerName.startsWith("use")
            val hasAdaptiveIntent = adaptiveIntentTokens.any { token -> lowerName.contains(token) }
            hasIntentPrefix &&
                hasAdaptiveIntent &&
                Regex("\\b" + Regex.escape(name) + "\\b").containsMatchIn(bodyText)
        }
    }

    private fun isInputSurfaceComponent(funcName: String, funcText: String): Boolean {
        val nameLower = funcName.lowercase()
        val textLower = funcText.lowercase()

        val nameMatches = nameLower.contains("otp") ||
            nameLower.contains("input") ||
            nameLower.contains("textfield") ||
            nameLower.contains("pin") ||
            nameLower.contains("cell") ||
            nameLower.contains("selector")

        val textMatches = textLower.contains("basictextfield") ||
            textLower.contains("textfield(") ||
            textLower.contains("outlinedtextfield(") ||
            textLower.contains("checkbox(") ||
            textLower.contains("switch(") ||
            textLower.contains("radiobutton(")

        return nameMatches || textMatches
    }

    private fun isContainerComponent(funcName: String, funcText: String): Boolean {
        val nameLower = funcName.lowercase()
        val textLower = funcText.lowercase()

        val nameMatches = screenOrContainerKeywords.any { nameLower.contains(it) }
        val textMatches = textLower.contains("scaffold") ||
            textLower.contains("navhost") ||
            textLower.contains("listdetailpanescaffold") ||
            textLower.contains("navigationsuitescaffold") ||
            textLower.contains("supportingpanescaffold")

        return nameMatches || textMatches
    }

    private fun isLeafComponent(funcName: String, funcText: String, isInput: Boolean): Boolean {
        if (isInput) return true

        val nameLower = funcName.lowercase()
        val textLower = funcText.lowercase()

        val nameMatches = leafOrSmallKeywords.any { nameLower.contains(it) }
        val pureLeafGraphics = (textLower.contains("image(") || textLower.contains("icon(") || textLower.contains("spacer(") || textLower.contains("divider(")) &&
            !textLower.contains("text(") && !textLower.contains("column(") && !textLower.contains("card(")

        return nameMatches || pureLeafGraphics
    }

    private fun hasInternalScrollState(funcText: String): Boolean {
        val lower = funcText.lowercase()
        return lower.contains("verticalscroll(") ||
            lower.contains("horizontalscroll(") ||
            lower.contains("rememberscrollstate()") ||
            lower.contains("lazycolumn") ||
            lower.contains("lazyrow") ||
            lower.contains("lazyverticalgrid") ||
            lower.contains("lazyhorizontalgrid") ||
            lower.contains("lazyverticalstaggeredgrid") ||
            lower.contains("lazyhorizontalstaggeredgrid")
    }

    private fun hasVariableTextContent(funcText: String): Boolean {
        val lower = funcText.lowercase()
        return lower.contains("text(") || lower.contains("basictext(")
    }

    private fun hasScrollableContainer(funcText: String): Boolean {
        val lower = funcText.lowercase()
        return lower.contains("lazycolumn") ||
            lower.contains("lazyrow") ||
            lower.contains("lazyverticalgrid") ||
            lower.contains("lazyhorizontalgrid") ||
            lower.contains("lazyverticalstaggeredgrid") ||
            lower.contains("lazyhorizontalstaggeredgrid") ||
            lower.contains("verticalscroll") ||
            lower.contains("horizontalscroll") ||
            lower.contains("items(") ||
            lower.contains("itemsindexed(")
    }
}
