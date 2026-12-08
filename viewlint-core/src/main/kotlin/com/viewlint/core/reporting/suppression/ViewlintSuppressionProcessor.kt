package com.viewlint.core.reporting.suppression

import com.viewlint.api.ViewlintFinding
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * Applies source-declared suppressions without discarding the evidence.
 *
 * Kotlin supports @file:Suppress and declaration-level @Suppress. XML supports
 * tools:ignore on an element and its descendants. Suppression metadata is
 * optional for compatibility, but missing reasons and expired entries are
 * surfaced in the audit output.
 */
object ViewlintSuppressionProcessor {
    data class AuditEntry(
        val file: String,
        val line: Int,
        val ruleId: String,
        val status: Status,
        val reason: String? = null,
        val expiresOn: String? = null
    )

    enum class Status {
        APPLIED,
        UNKNOWN_RULE,
        EXPIRED,
        MISSING_REASON,
        INVALID_EXPIRY,
        STALE
    }

    data class Result(
        val activeFindings: List<ViewlintFinding>,
        val suppressedFindings: List<ViewlintFinding>,
        val audit: List<AuditEntry>
    )

    private data class Directive(
        val line: Int,
        val endLine: Int,
        val ruleIds: Set<String>,
        val reason: String?,
        val expiresOn: String?
    )

    fun apply(
        findings: List<ViewlintFinding>,
        projectRoot: Path,
        knownRuleIds: Set<String>,
        sourceFiles: Collection<Path> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): Result {
        val root = projectRoot.normalize()
        val normalizedKnownRuleIds = knownRuleIds.map { it.uppercase() }.toSet()
        val findingsByPath = findings.groupBy { root.resolve(it.file).normalize().toString() }
        val sourceCache = mutableMapOf<String, List<Directive>>()
        val active = mutableListOf<ViewlintFinding>()
        val suppressed = mutableListOf<ViewlintFinding>()
        val audit = mutableListOf<AuditEntry>()

        // Parse only files already declared as task inputs, plus any finding
        // locations. This also discovers stale suppressions in files that no
        // longer produce findings.
        val candidatePaths = (sourceFiles + findings.map { root.resolve(it.file) })
            .map { candidate ->
                if (candidate.isAbsolute) candidate.normalize() else root.resolve(candidate).normalize()
            }
            .filter { path ->
                path.startsWith(root) &&
                    Files.isRegularFile(path) &&
                    (path.fileName.toString().endsWith(".kt", ignoreCase = true) ||
                        path.fileName.toString().endsWith(".xml", ignoreCase = true))
            }
            .distinct()

        candidatePaths.forEach { path ->
            sourceCache[path.toString()] = runCatching {
                val text = Files.readString(path)
                if (path.fileName.toString().endsWith(".xml", ignoreCase = true)) parseXml(text)
                else parseKotlin(text)
            }.getOrDefault(emptyList())
        }

        fun relativePath(path: String): String =
            root.relativize(Path.of(path)).toString().replace('\\\\', '/')

        sourceCache.forEach { (path, directives) ->
            val file = relativePath(path)
            directives.forEach { directive ->
                directive.ruleIds.filter { it != "ALL" && it !in normalizedKnownRuleIds }.forEach { unknownId ->
                    audit += AuditEntry(file, directive.line, unknownId, Status.UNKNOWN_RULE, directive.reason, directive.expiresOn)
                }
                val fileFindings = findingsByPath[path].orEmpty()
                directive.ruleIds.filter { ruleId ->
                    if (ruleId == "ALL") {
                        fileFindings.none { finding -> finding.line in directive.line..directive.endLine }
                    } else {
                        ruleId in normalizedKnownRuleIds && fileFindings.none { finding ->
                            finding.line in directive.line..directive.endLine &&
                                finding.ruleId.uppercase() == ruleId
                        }
                    }
                }.forEach { staleId ->
                    audit += AuditEntry(file, directive.line, staleId, Status.STALE, directive.reason, directive.expiresOn)
                }
            }
        }

        findings.forEach { finding ->
            val path = root.resolve(finding.file).normalize()
            val directives = sourceCache[path.toString()].orEmpty()
            val directive = directives.firstOrNull { candidate ->
                finding.line in candidate.line..candidate.endLine &&
                    (candidate.ruleIds.contains("ALL") || candidate.ruleIds.contains(finding.ruleId.uppercase()))
            }

            if (directive == null) {
                active += finding
                return@forEach
            }

            when {
                directive.ruleIds.none { it == "ALL" || it in normalizedKnownRuleIds } -> {
                    audit += AuditEntry(finding.file, directive.line, finding.ruleId, Status.UNKNOWN_RULE, directive.reason, directive.expiresOn)
                    active += finding
                }
                directive.expiresOn != null && runCatching { LocalDate.parse(directive.expiresOn) }.getOrNull() == null -> {
                    audit += AuditEntry(finding.file, directive.line, finding.ruleId, Status.INVALID_EXPIRY, directive.reason, directive.expiresOn)
                    active += finding
                }
                directive.expiresOn != null && LocalDate.parse(directive.expiresOn).isBefore(today) -> {
                    audit += AuditEntry(finding.file, directive.line, finding.ruleId, Status.EXPIRED, directive.reason, directive.expiresOn)
                    active += finding
                }
                directive.reason.isNullOrBlank() -> {
                    suppressed += finding
                    audit += AuditEntry(finding.file, directive.line, finding.ruleId, Status.MISSING_REASON, null, directive.expiresOn)
                }
                else -> {
                    suppressed += finding
                    audit += AuditEntry(finding.file, directive.line, finding.ruleId, Status.APPLIED, directive.reason, directive.expiresOn)
                }
            }
        }

        return Result(active, suppressed, audit.distinct())
    }

    private fun parseKotlin(source: String): List<Directive> {
        val lines = source.lines()
        val result = mutableListOf<Directive>()
        val fileAnnotations = Regex("""@file:Suppress\s*\(([^)]*)\)""")
        fileAnnotations.findAll(source).forEach { match ->
            val ids = parseIds(match.groupValues[1])
            val annotationLine = source.substring(0, match.range.first).count { it == '\n' } + 1
            val metadataLine = lines.getOrNull(annotationLine - 2).orEmpty()
            val metadata = parseKotlinMetadata(metadataLine)
            if (ids.isNotEmpty()) result += Directive(1, lines.size.coerceAtLeast(1), ids, metadata.first, metadata.second)
        }

        val annotation = Regex("""^\s*@Suppress\s*\(([^)]*)\)""")
        lines.forEachIndexed { index, line ->
            val match = annotation.find(line) ?: return@forEachIndexed
            val ids = parseIds(match.groupValues[1])
            if (ids.isEmpty()) return@forEachIndexed

            val metadataLine = if (index > 0) lines[index - 1] else ""
            val metadata = parseKotlinMetadata(metadataLine)
            val declarationIndex = (index + 1 until minOf(lines.size, index + 12))
                .firstOrNull { declarationPattern.containsMatchIn(lines[it]) }
            val end = declarationIndex?.let { declarationEnd(lines, it) } ?: (index + 1).coerceAtMost(lines.size)
            result += Directive(index + 1, end, ids, metadata.first, metadata.second)
        }
        return result
    }

    private val declarationPattern = Regex(
        """^\s*(?:(?:public|private|internal|protected|inline|suspend|override|open|final|abstract|tailrec|operator|infix|external|expect|actual|data|sealed)\s+)*(?:fun|class|object|interface|val|var)\b"""
    )

    private enum class KotlinLexState {
        CODE,
        LINE_COMMENT,
        BLOCK_COMMENT,
        STRING,
        RAW_STRING,
        CHARACTER
    }

    private fun declarationEnd(lines: List<String>, start: Int): Int {
        var depth = 0
        var opened = false
        var blockCommentDepth = 0
        var state = KotlinLexState.CODE
        var escaped = false

        for (lineIndex in start until lines.size) {
            val line = lines[lineIndex]
            var index = 0
            while (index < line.length) {
                val current = line[index]
                val next = line.getOrNull(index + 1)
                when (state) {
                    KotlinLexState.CODE -> when {
                        current == '/' && next == '/' -> {
                            state = KotlinLexState.LINE_COMMENT
                            index = line.length
                        }
                        current == '/' && next == '*' -> {
                            state = KotlinLexState.BLOCK_COMMENT
                            blockCommentDepth = 1
                            index++
                        }
                        current == '"' && line.startsWith("\"\"\"", index) -> {
                            state = KotlinLexState.RAW_STRING
                            index += 2
                        }
                        current == '"' -> {
                            state = KotlinLexState.STRING
                            escaped = false
                        }
                        current == '\'' -> {
                            state = KotlinLexState.CHARACTER
                            escaped = false
                        }
                        current == '{' -> {
                            depth++
                            opened = true
                        }
                        current == '}' && opened -> {
                            depth--
                            if (depth <= 0) return lineIndex + 1
                        }
                    }
                    KotlinLexState.LINE_COMMENT -> index = line.length
                    KotlinLexState.BLOCK_COMMENT -> when {
                        current == '/' && next == '*' -> {
                            blockCommentDepth++
                            index++
                        }
                        current == '*' && next == '/' -> {
                            blockCommentDepth--
                            index++
                            if (blockCommentDepth == 0) state = KotlinLexState.CODE
                        }
                    }
                    KotlinLexState.STRING, KotlinLexState.CHARACTER -> {
                        if (escaped) {
                            escaped = false
                        } else if (current == '\\') {
                            escaped = true
                        } else if (
                            (state == KotlinLexState.STRING && current == '"') ||
                            (state == KotlinLexState.CHARACTER && current == '\'')
                        ) {
                            state = KotlinLexState.CODE
                        }
                    }
                    KotlinLexState.RAW_STRING -> {
                        if (line.startsWith("\"\"\"", index)) {
                            state = KotlinLexState.CODE
                            index += 2
                        }
                    }
                }
                index++
            }

            if (state == KotlinLexState.LINE_COMMENT) state = KotlinLexState.CODE
            if (!opened && lineIndex > start && declarationPattern.containsMatchIn(line)) return lineIndex
        }
        return lines.size
    }

    private fun parseKotlinMetadata(line: String): Pair<String?, String?> {
        if (!line.trimStart().startsWith("//")) return null to null
        val reason = Regex("""reason\s*=\s*["']?(.+?)(?:\s+expires\s*=|$)""")
            .find(line)?.groupValues?.get(1)?.trim()?.trimEnd('"', '\'')
        val expires = Regex("""expires\s*=\s*["']?(\d{4}-\d{2}-\d{2})""")
            .find(line)?.groupValues?.get(1)
        return reason to expires
    }

    private fun parseXml(source: String): List<Directive> {
        val withoutComments = Regex("""(?s)<!--.*?-->|<!\[CDATA\[.*?]]>""").replace(source) { match ->
            match.value.map { if (it == '\n') '\n' else ' ' }.joinToString("")
        }
        val token = Regex("<(/?)([A-Za-z_][A-Za-z0-9_.:-]*)([^<>]*?)>")
        data class OpenTag(val name: String, val startLine: Int, val ids: Set<String>, val reason: String?, val expires: String?)
        val stack = mutableListOf<OpenTag>()
        val result = mutableListOf<Directive>()
        token.findAll(withoutComments).forEach { match ->
            val line = withoutComments.substring(0, match.range.first).count { it == '\n' } + 1
            val tagEndLine = withoutComments.substring(0, match.range.last + 1).count { it == '\n' } + 1
            val closing = match.groupValues[1] == "/"
            val name = match.groupValues[2]
            val attributes = match.groupValues[3]
            if (closing) {
                val openIndex = stack.indexOfLast { it.name == name }
                if (openIndex >= 0) {
                    val closed = stack.subList(openIndex, stack.size).toList()
                    closed.forEach { open ->
                        if (open.ids.isNotEmpty()) result += Directive(open.startLine, line, open.ids, open.reason, open.expires)
                    }
                    while (stack.size > openIndex) stack.removeAt(stack.lastIndex)
                }
            } else {
                val ids = Regex("""tools:ignore\s*=\s*["']([^"']+)["']""")
                    .find(attributes)?.groupValues?.get(1)?.let(::parseIds).orEmpty()
                val reasonMatch = Regex("""viewlint:reason\s*=\s*"([^"]*)"|viewlint:reason\s*=\s*'([^']*)'""")
                    .find(attributes)
                val reason = reasonMatch?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }
                val expires = Regex("""viewlint:expires\s*=\s*["']([^"']*)["']""")
                    .find(attributes)?.groupValues?.get(1)
                val open = OpenTag(name, line, ids, reason, expires)
                if (attributes.trimEnd().endsWith("/")) {
                    if (ids.isNotEmpty()) result += Directive(line, tagEndLine, ids, reason, expires)
                } else {
                    stack += open
                }
            }
        }
        stack.filter { it.ids.isNotEmpty() }.forEach { open ->
            result += Directive(open.startLine, Int.MAX_VALUE, open.ids, open.reason, open.expires)
        }
        return result
    }

    private fun parseIds(value: String): Set<String> {
        val quoted = Regex("""["']([^"']+)["']""").findAll(value).map { it.groupValues[1] }.toList()
        val candidates = if (quoted.isNotEmpty()) quoted else value.split(',')
        return candidates.map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
    }
}
