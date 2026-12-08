package com.viewlint.gradle

import com.viewlint.analyzer.ManifestPlatformResolver
import com.viewlint.analyzer.ViewlintRuleRegistry
import com.viewlint.api.AndroidVariantContext
import com.viewlint.api.ViewlintFinding
import com.viewlint.api.ViewlintRule
import com.viewlint.core.CustomRuleLoader
import com.viewlint.core.LayoutResource
import com.viewlint.core.MetadataField
import com.viewlint.core.PlatformContext
import com.viewlint.core.ResolutionSource
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintEngine
import com.viewlint.core.module.ModuleAttribution
import com.viewlint.core.qualitygate.QualityGateConfig
import com.viewlint.core.qualitygate.QualityGateEvaluator
import com.viewlint.core.qualitygate.QualityGateInput
import com.viewlint.core.qualitygate.QualityGateInputAdapter
import com.viewlint.core.reporting.ViewlintReport
import com.viewlint.core.reporting.insights.FindingInsightEngine
import com.viewlint.core.reporting.ViewlintReportMetadata
import com.viewlint.core.reporting.ViewlintSummary
import com.viewlint.core.reporting.baseline.RegressionAnalyzer
import com.viewlint.core.reporting.baseline.ViewlintBaseline
import com.viewlint.core.reporting.html.HtmlReportWriter
import com.viewlint.core.reporting.json.JsonReportWriter
import com.viewlint.core.reporting.sarif.SarifReportWriter
import com.viewlint.core.reporting.suppression.ViewlintSuppressionProcessor
import com.viewlint.core.scoring.AdaptiveUiScorer
import org.gradle.api.Action
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.Directory
import org.gradle.api.file.ProjectLayout
import org.gradle.api.file.RegularFile
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.problems.Problems
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity.RELATIVE
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.nio.file.Paths
import java.time.Instant
import java.util.Comparator
import javax.inject.Inject
import kotlin.io.path.isRegularFile
import kotlin.io.path.pathString

open class QualityGateExtension @Inject constructor(objects: ObjectFactory) {
    val enabled: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val maxCriticalFindings: Property<Int> = objects.property(Int::class.java).convention(Int.MAX_VALUE)
    val maxHighFindings: Property<Int> = objects.property(Int::class.java).convention(Int.MAX_VALUE)
    val maxMediumFindings: Property<Int> = objects.property(Int::class.java).convention(Int.MAX_VALUE)
    val maxLowFindings: Property<Int> = objects.property(Int::class.java).convention(Int.MAX_VALUE)
    val minimumScore: Property<Int> = objects.property(Int::class.java).convention(0)
    val failOnNewFindings: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val failOnSeverity: Property<String> = objects.property(String::class.java).convention("NEVER")

    @Suppress("UNCHECKED_CAST")
    val rulePolicies: MapProperty<String, Int> = objects.mapProperty(
        String::class.java,
        Int::class.java
    ).convention(emptyMap())

    fun qualityGate(action: Action<QualityGateExtension>) {
        action.execute(this)
    }
}

open class ViewlintSourceSetsExtension @Inject constructor(objects: ObjectFactory) {
    val includeTests: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val includeAndroidTests: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val includeBenchmarks: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val includeSamples: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val includeDemos: Property<Boolean> = objects.property(Boolean::class.java).convention(false)

    fun sourceSets(action: Action<ViewlintSourceSetsExtension>) {
        action.execute(this)
    }
}

open class ViewlintExtension @Inject constructor(
    objects: ObjectFactory,
    private val layout: ProjectLayout
) {
    // Managed properties are the source of truth. The legacy scalar DSL accessors
    // below remain as compatibility facades for existing Kotlin/Groovy build scripts.
    val enabledProperty: Property<Boolean> = objects.property(Boolean::class.java).convention(true)
    val runOnCheckProperty: Property<Boolean> = objects.property(Boolean::class.java).convention(true)
    val reportFormatsProperty: ListProperty<String> = objects.listProperty(String::class.java)
        .convention(listOf("console", "json", "html", "sarif"))
    val outputDirectory: DirectoryProperty = objects.directoryProperty()
        .convention(layout.buildDirectory.dir("reports/viewlint"))
    val failOnProperty: Property<String> = objects.property(String::class.java).convention("NEVER")
    val baselineFileProperty: RegularFileProperty = objects.fileProperty()
    val problemsApiEnabled: Property<Boolean> = objects.property(Boolean::class.java).convention(true)

    /** Backward-compatible scalar DSL: viewlint { enabled = false }. */
    var enabled: Boolean
        get() = enabledProperty.get()
        set(value) = enabledProperty.set(value)

    var runOnCheck: Boolean
        get() = runOnCheckProperty.get()
        set(value) = runOnCheckProperty.set(value)

    var reportFormats: List<String>
        get() = reportFormatsProperty.get()
        set(value) = reportFormatsProperty.set(value)

    var outputDir: Any
        get() = outputDirectory.get().asFile
        set(value) {
            when (value) {
                is Directory -> outputDirectory.set(value)
                is org.gradle.api.provider.Provider<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    outputDirectory.set(value as org.gradle.api.provider.Provider<Directory>)
                }
                is File -> {
                    if (value.isAbsolute) outputDirectory.set(value)
                    else outputDirectory.set(layout.projectDirectory.dir(value.path))
                }
                else -> outputDirectory.set(layout.projectDirectory.dir(value.toString()))
            }
        }

    var failOn: String
        get() = failOnProperty.get()
        set(value) = failOnProperty.set(value)

    /** Accepts the historical String/File DSL while storing a managed RegularFileProperty. */
    var baselineFile: Any?
        get() = baselineFileProperty.orNull?.asFile
        set(value) {
            when (value) {
                null -> baselineFileProperty.unset()
                is RegularFile -> baselineFileProperty.set(value)
                is org.gradle.api.provider.Provider<*> -> baselineFileProperty.fileProvider(
                    value.map { candidate ->
                        when (candidate) {
                            is RegularFile -> candidate.asFile
                            is File -> candidate
                            else -> throw GradleException(
                                "baselineFile provider must provide a File or RegularFile, but provided: ${candidate?.javaClass?.name ?: "null"}"
                            )
                        }
                    }
                )
                is File -> {
                    if (value.isAbsolute) baselineFileProperty.set(value)
                    else baselineFileProperty.set(layout.projectDirectory.file(value.path))
                }
                else -> baselineFileProperty.set(layout.projectDirectory.file(value.toString()))
            }
        }

    val customRules: CustomRulesExtension = objects.newInstance(CustomRulesExtension::class.java)
    val qualityGate: QualityGateExtension = objects.newInstance(QualityGateExtension::class.java)
    val sourceSets: ViewlintSourceSetsExtension = objects.newInstance(ViewlintSourceSetsExtension::class.java)

    fun customRules(action: Action<CustomRulesExtension>) {
        action.execute(customRules)
    }

    fun qualityGate(action: Action<QualityGateExtension>) {
        action.execute(qualityGate)
    }

    fun sourceSets(action: Action<ViewlintSourceSetsExtension>) {
        action.execute(sourceSets)
    }
}

@DisableCachingByDefault(because = "Audits project source files and manifests for adaptive risks.")
abstract class ViewlintTask : DefaultTask() {

    /** Gradle injects this service at task execution without retaining it in configuration-cache state. */
    @get:Inject
    abstract val problems: Problems

    // The project root is used as a location for discovery and path relativization,
    // not as a Gradle input directory: declaring the whole project root would make
    // variant tasks consume other variants' generated build outputs.
    @get:org.gradle.api.tasks.Internal
    abstract val targetProjectDir: DirectoryProperty

    /** Stable Gradle project identity; never derive cache inputs from an absolute checkout path. */
    @get:Input
    abstract val projectName: Property<String>

    // Track only checked-in/project source content. This keeps generated AGP outputs
    // (including other variants' resValues directories) out of this task's inputs.
    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    abstract val projectSourceFiles: ConfigurableFileCollection

    /** Variant-selected Java/Kotlin source roots supplied by AGP. */
    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    abstract val variantSourceDirectories: ConfigurableFileCollection

    /** Variant-selected Android resource roots supplied by AGP. */
    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    abstract val variantResourceDirectories: ConfigurableFileCollection

    @get:Input
    abstract val problemsApiEnabled: Property<Boolean>

    @get:Input
    abstract val suppressionEvaluationDate: Property<String>

    @get:Input
    abstract val reportFormats: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Input
    abstract val failOn: Property<String>

    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    abstract val baselineFiles: ConfigurableFileCollection

    @get:OutputFile
    abstract val qualityGateInputFile: RegularFileProperty

    @get:Input
    abstract val deferQualityGateFailure: Property<Boolean>

    @get:Input
    abstract val variantName: Property<String>

    @get:Input
    abstract val variantBuildType: Property<String>

    @get:Input
    abstract val variantProductFlavors: ListProperty<String>

    @get:Optional
    @get:InputFile
    @get:PathSensitive(RELATIVE)
    abstract val mergedManifestFile: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    abstract val sourceManifestFiles: ConfigurableFileCollection

    @get:Input
    abstract val sourceManifestPaths: ListProperty<String>

    @get:Optional
    @get:Input
    abstract val agpTargetSdk: Property<Int>

    @get:Optional
    @get:Input
    abstract val agpCompileSdk: Property<Int>

    @get:Classpath
    @get:InputFiles
    abstract val ruleClasspath: ConfigurableFileCollection

    @get:Input
    abstract val customRulesEnabled: Property<Boolean>

    @get:Input
    abstract val disabledRuleIds: SetProperty<String>

    @get:Input
    abstract val ruleOptionsMap: MapProperty<String, Map<String, String>>

    @get:Input
    abstract val qgEnabled: Property<Boolean>

    @get:Input
    abstract val qgMaxCritical: Property<Int>

    @get:Input
    abstract val qgMaxHigh: Property<Int>

    @get:Input
    abstract val qgMaxMedium: Property<Int>

    @get:Input
    abstract val qgMaxLow: Property<Int>

    @get:Input
    abstract val qgMinScore: Property<Int>

    @get:Input
    abstract val qgFailOnNew: Property<Boolean>

    @get:Input
    abstract val qgFailOnSeverity: Property<String>

    @get:Input
    abstract val qgRulePolicies: MapProperty<String, Int>

    @get:Input
    abstract val includeTests: Property<Boolean>

    @get:Input
    abstract val includeAndroidTests: Property<Boolean>

    @get:Input
    abstract val includeBenchmarks: Property<Boolean>

    @get:Input
    abstract val includeSamples: Property<Boolean>

    @get:Input
    abstract val includeDemos: Property<Boolean>

    private fun suppressionSourceFiles(): Set<Path> {
        val root = targetProjectDir.get().asFile.toPath().normalize()
        val candidates = linkedSetOf<Path>()

        fun addIfSupported(file: File) {
            if (file.isFile && (file.extension.equals("kt", true) || file.extension.equals("xml", true))) {
                candidates.add(file.toPath().normalize())
            }
        }

        projectSourceFiles.files.forEach(::addIfSupported)
        sourceManifestFiles.files.forEach(::addIfSupported)
        (variantSourceDirectories.files + variantResourceDirectories.files).forEach { directory ->
            if (directory.isFile) {
                addIfSupported(directory)
            } else if (directory.isDirectory) {
                runCatching {
                    Files.walk(directory.toPath()).use { paths ->
                        paths.filter { Files.isRegularFile(it) }
                            .filter {
                                it.fileName.toString().endsWith(".kt", ignoreCase = true) ||
                                    it.fileName.toString().endsWith(".xml", ignoreCase = true)
                            }
                            .forEach { candidates.add(it.normalize()) }
                    }
                }
            }
        }
        return candidates.filterTo(linkedSetOf()) { it.startsWith(root) }
    }

    @TaskAction
    fun analyze() {
        val root = targetProjectDir.get().asFile.toPath()
        val formats = reportFormats.get()
        val outDir = outputDirectory.get().asFile
        val legacyGate = failOn.get().uppercase()
        val baseFile = baselineFiles.files.singleOrNull()
        val stableProjectName = projectName.get()

        val isAndroidVariantTask = variantName.getOrElse("project") != "project"
        val declaredProjectFiles = projectSourceFiles.files
        val manifests = if (mergedManifestFile.isPresent) {
            val merged = mergedManifestFile.get().asFile
            if (!merged.isFile) {
                throw GradleException("Merged manifest for variant '${variantName.getOrElse("unknown")}' does not exist: ${merged.absolutePath}")
            }
            listOf(merged.toPath())
        } else if (isAndroidVariantTask) {
            discoverManifests(root, sourceManifestFiles.files)
        } else {
            discoverManifests(root, declaredProjectFiles)
        }
        val layouts = discoverLayouts(
            root,
            if (isAndroidVariantTask) variantResourceDirectories.files else null,
            declaredProjectFiles
        )
        val kotlinSources = discoverKotlinSources(
            root,
            if (isAndroidVariantTask) variantSourceDirectories.files else null,
            declaredProjectFiles
        )

        val primaryManifest = manifests.firstOrNull()?.toFile()
        val manifestPlatform = primaryManifest?.let { ManifestPlatformResolver.resolve(it) } ?: PlatformContext()

        val resolvedTargetSdk = when {
            agpTargetSdk.isPresent -> MetadataField(agpTargetSdk.get(), ResolutionSource.AGP_VARIANT)
            manifestPlatform.targetSdk.value != null -> manifestPlatform.targetSdk
            else -> MetadataField()
        }

        val resolvedCompileSdk = when {
            agpCompileSdk.isPresent -> MetadataField(agpCompileSdk.get(), ResolutionSource.AGP_VARIANT)
            manifestPlatform.compileSdk.value != null -> manifestPlatform.compileSdk
            else -> MetadataField()
        }

        val platformContext = PlatformContext(
            targetSdk = resolvedTargetSdk,
            compileSdk = resolvedCompileSdk,
            isGame = manifestPlatform.isGame,
            compatibilityOptOut = manifestPlatform.compatibilityOptOut
        )

        val builtinRules = ViewlintRuleRegistry.defaultRules()
        val builtinIds = builtinRules.map { it.id }.toSet()

        val isCustomRulesEnabled = customRulesEnabled.getOrElse(true)
        val disabledIds = disabledRuleIds.getOrElse(emptySet())
        val optionsMap = ruleOptionsMap.getOrElse(emptyMap())

        val customRules = mutableListOf<ViewlintRule>()
        val initialFindings = mutableListOf<ViewlintFinding>()
        val jarFiles = ruleClasspath.files.filter { it.exists() && (it.name.endsWith(".jar") || it.isDirectory) }
        val customRuleClassLoader = if (isCustomRulesEnabled && jarFiles.isNotEmpty()) {
            URLClassLoader(jarFiles.map { it.toURI().toURL() }.toTypedArray(), ViewlintTask::class.java.classLoader)
        } else {
            null
        }

        // Keep the provider classloader alive while custom rules execute, then close its
        // JAR handles deterministically so repeated Gradle invocations do not leak files.
        val rawFindings = try {
            if (customRuleClassLoader != null) {
                val loadResult = CustomRuleLoader.loadCustomRules(customRuleClassLoader, builtinIds)
                customRules.addAll(loadResult.rules)
                initialFindings.addAll(loadResult.systemFindings)
            }

            val activeRules = (builtinRules + customRules).filter { rule ->
                !disabledIds.contains(rule.id)
            }

            ViewlintEngine(
                rules = activeRules,
                initialFindings = initialFindings,
                ruleOptionsMap = optionsMap
            ).analyze(
                ViewlintContext(
                    projectRoot = root,
                    manifests = manifests,
                    layouts = layouts,
                    kotlinSources = kotlinSources,
                    platformContext = platformContext,
                    variantContext = createVariantContext(root, platformContext)
                )
            )
        } finally {
            customRuleClassLoader?.close()
        }

        val normalizedFindings = rawFindings.map { finding ->
            val relativePath = try {
                val path = Paths.get(finding.file)
                if (path.isAbsolute && path.startsWith(root)) {
                    root.relativize(path).toString().replace('\\', '/')
                } else {
                    finding.file.replace('\\', '/')
                }
            } catch (_: Exception) {
                finding.file.replace('\\', '/')
            }
            finding.withFileAndSourceLocation(relativePath)
        }

        val suppressionResult = ViewlintSuppressionProcessor.apply(
            findings = normalizedFindings,
            projectRoot = root,
            knownRuleIds = (builtinRules + customRules).map { it.id }.toSet(),
            sourceFiles = suppressionSourceFiles(),
            today = LocalDate.parse(suppressionEvaluationDate.get())
        )
        val findings = suppressionResult.activeFindings
        val problemsReporter = if (problemsApiEnabled.getOrElse(true)) ViewlintProblemsReporter(problems) else null
        if (problemsReporter?.isAvailable == true) problemsReporter.report(findings, root)
        val score = AdaptiveUiScorer.calculateScore(findings)

        var baselineComparison: com.viewlint.core.reporting.baseline.BaselineComparisonResult? = null
        if (baseFile != null && baseFile.exists()) {
            val baselineSignatures = ViewlintBaseline.loadBaseline(baseFile)
            baselineComparison = RegressionAnalyzer.compare(findings, baselineSignatures)
        }

        val modules = ModuleAttribution.attribute(findings, stableProjectName)

        val isQgEnabled = qgEnabled.getOrElse(false) || legacyGate != "NEVER"
        val effectiveFailOnSev = if (qgEnabled.getOrElse(false)) {
            qgFailOnSeverity.get()
        } else {
            legacyGate
        }

        val qgConfig = QualityGateConfig(
            enabled = isQgEnabled,
            maxCriticalFindings = qgMaxCritical.getOrElse(Int.MAX_VALUE),
            maxHighFindings = qgMaxHigh.getOrElse(Int.MAX_VALUE),
            maxMediumFindings = qgMaxMedium.getOrElse(Int.MAX_VALUE),
            maxLowFindings = qgMaxLow.getOrElse(Int.MAX_VALUE),
            minimumScore = qgMinScore.getOrElse(0),
            failOnNewFindings = qgFailOnNew.getOrElse(false) || legacyGate == "NEW",
            failOnSeverity = effectiveFailOnSev,
            rulePolicies = qgRulePolicies.getOrElse(emptyMap())
        )

        val summary = ViewlintSummary(
            totalFindings = findings.size,
            errorCount = findings.count { it.severity == Severity.ERROR },
            warningCount = findings.count { it.severity == Severity.WARNING },
            infoCount = findings.count { it.severity == Severity.INFO },
            byRule = findings.groupingBy { it.ruleId }.eachCount()
        )

        val report = ViewlintReport(
            metadata = ViewlintReportMetadata(
                generatedAt = Instant.now().toString(),
                projectName = stableProjectName,
                variantContext = createVariantContext(root, platformContext)
            ),
            summary = summary,
            findings = findings,
            score = score,
            qualityGateResult = null,
            baselineComparison = baselineComparison,
            modules = modules,
            suppressedFindings = suppressionResult.suppressedFindings,
            suppressionAudit = suppressionResult.audit.map { entry ->
                "${entry.file}:${entry.line} ${entry.ruleId} ${entry.status}${entry.reason?.let { " — $it" }.orEmpty()}${entry.expiresOn?.let { " (expires $it)" }.orEmpty()}"
            }
        )

        outDir.mkdirs()

        if (formats.any { it.equals("json", ignoreCase = true) }) {
            val jsonFile = File(outDir, "viewlint-report.json")
            jsonFile.writeText(JsonReportWriter.write(report))
            println("Viewlint JSON report written to: ${jsonFile.absolutePath}")
        }

        if (formats.any { it.equals("html", ignoreCase = true) }) {
            val htmlFile = File(outDir, "viewlint-report.html")
            htmlFile.writeText(HtmlReportWriter.write(report))
            println("Viewlint HTML report written to: ${htmlFile.absolutePath}")
        }

        if (formats.any { it.equals("sarif", ignoreCase = true) }) {
            val sarifFile = File(outDir, "viewlint-report.sarif")
            sarifFile.writeText(SarifReportWriter.write(report))
            println("Viewlint SARIF report written to: ${sarifFile.absolutePath}")
        }

        if (formats.any { it.equals("console", ignoreCase = true) }) {
            println()
            println("Viewlint — Adaptive UI Quality Gates & CI Intelligence")
            println("======================================================")

            if (problemsReporter?.isAvailable == true) {
                println("Findings are published through Gradle's Problems API; use --warning-mode=all to render them in the console.")
            } else {
                findings.forEach { finding ->
                    println()
                    println("[${finding.severity}] ${finding.ruleId}: ${finding.title}")
                    println("File: ${finding.file}:${finding.line}:${finding.column}")
                    println("Evidence: ${finding.evidence}")
                    println("Message: ${finding.message}")
                    println("Confidence: ${finding.confidence}")
                    val insight = FindingInsightEngine.enrich(finding)
                    println("Root cause: ${insight.rootCause}")
                    println("User impact: ${insight.userImpact}")
                    println("Recommended action: ${insight.recommendedAction}")
                    println("How to verify:")
                    insight.verificationSteps.forEach { step -> println("  - $step") }
                }
            }

            println()
            println("------------------------------------------------------")
            println("Overall Score:       ${score.overallScore}/100")
            println("Critical Findings:   ${score.criticalCount}")
            println("High Findings:       ${score.highCount}")
            println("Medium Findings:     ${score.mediumCount}")
            println("Low Findings:        ${score.lowCount}")
            println()
            println("Category Scores:")
            score.categoryScores.forEach { (cat, sc) ->
                println("  - $cat: $sc/100")
            }

            if (suppressionResult.suppressedFindings.isNotEmpty() || suppressionResult.audit.isNotEmpty()) {
                println()
                println("Suppression Audit:")
                println("  Suppressed findings: ${suppressionResult.suppressedFindings.size}")
                suppressionResult.audit.forEach { entry ->
                    println("  ${entry.file}:${entry.line} ${entry.ruleId} — ${entry.status}")
                }
            }

            if (baselineComparison != null) {
                println()
                println("Baseline Regression Summary:")
                println("  Existing findings:  ${baselineComparison.unchangedCount}")
                println("  New findings:       ${baselineComparison.newCount}")
                println("  Resolved findings:  ${baselineComparison.resolvedCount}")
            }

            if (modules.isNotEmpty()) {
                println()
                println("Module Attribution Summary:")
                println(String.format("%-20s %-8s %-8s %-8s", "Module", "Score", "Errors", "Warnings"))
                println("------------------------------------------------")
                modules.forEach { (_, mod) ->
                    println(String.format("%-20s %-8d %-8d %-8d", mod.moduleName, mod.score, mod.errorCount, mod.warningCount))
                }
            }
            println("------------------------------------------------------")
        }

        val qgInput = QualityGateInput(
            schemaVersion = QualityGateInputAdapter.CURRENT_SCHEMA_VERSION,
            variantName = variantName.getOrElse("project"),
            findings = findings,
            score = score,
            config = qgConfig,
            baselineComparison = baselineComparison
        )

        qualityGateInputFile.orNull?.asFile?.let { inputFile ->
            inputFile.parentFile.mkdirs()
            inputFile.writeText(QualityGateInputAdapter.toJson(qgInput))
        }
    }

    private fun createVariantContext(root: Path, platformContext: PlatformContext): AndroidVariantContext? {
        if (variantName.getOrElse("project") == "project") return null
        val flavors = variantProductFlavors.get().associate { entry ->
            val separator = entry.indexOf('=')
            if (separator > 0) entry.substring(0, separator) to entry.substring(separator + 1)
            else "unknown" to entry
        }
        val mergedManifest = mergedManifestFile.orNull?.asFile?.toPath()?.let { path ->
            MetadataField(root.relativize(path).toString().replace('\\', '/'), ResolutionSource.AGP_VARIANT)
        } ?: MetadataField()
        val sourcePaths = sourceManifestPaths.getOrElse(emptyList())
        return AndroidVariantContext(
            variantName = variantName.get(),
            buildType = MetadataField(variantBuildType.get(), ResolutionSource.AGP_VARIANT),
            productFlavors = MetadataField(flavors, ResolutionSource.AGP_VARIANT),
            platform = platformContext,
            sourceManifest = sourcePaths.firstOrNull()
                ?.let { MetadataField(it, ResolutionSource.AGP_VARIANT) } ?: MetadataField(),
            sourceManifests = MetadataField(sourcePaths, ResolutionSource.AGP_VARIANT),
            mergedManifest = mergedManifest
        )
    }

    /**
     * Manifest discovery is constrained to the task's declared file inputs.
     * Never walk the project root: doing so can read files that Gradle did not
     * fingerprint and can make cache results incorrect.
     */
    private fun discoverManifests(root: Path, declaredFiles: Set<File>): List<Path> =
        declaredFiles.asSequence()
            .map { it.toPath() }
            .filter { path ->
                try {
                    path.isRegularFile() && isAndroidManifest(root, path)
                } catch (_: Exception) {
                    false
                }
            }
            .distinct()
            .sorted()
            .toList()

    private fun isAndroidManifest(root: Path, path: Path): Boolean {
        if (path.fileName?.toString() != "AndroidManifest.xml") {
            return false
        }

        val relative = try {
            root.relativize(path)
        } catch (_: Exception) {
            return false
        }

        val hasIgnoredComponent = relative.any { component ->
            val name = component.toString()
            name == "build" || name == ".gradle" || name == ".git" || name == ".idea"
        }
        if (hasIgnoredComponent) {
            return false
        }

        return relative.any { it.toString() == "src" }
    }

    private fun discoverLayouts(
        root: Path,
        resourceDirectories: Set<File>?,
        declaredProjectFiles: Set<File>
    ): List<LayoutResource> {
        return candidateFiles(root, resourceDirectories, declaredProjectFiles)
            .filter { path -> isLayoutResourceFile(root, path) }
            .map { path ->
                val fileName = path.fileName.toString()
                val layoutName = fileName.removeSuffix(".xml")
                val parentName = path.parent?.fileName?.toString() ?: "layout"
                val qualifier = if (parentName.startsWith("layout")) parentName else "layout"
                LayoutResource(name = layoutName, qualifier = qualifier, path = path)
            }
            .sortedBy { it.path.toString() }
    }

    /**
     * Android variants receive AGP-selected directory inputs. The non-Android path
     * receives an explicit project file tree. An empty Android directory set is
     * meaningful and must never fall back to another variant's sources.
     */
    private fun candidateFiles(
        root: Path,
        directories: Set<File>?,
        declaredProjectFiles: Set<File>
    ): List<Path> {
        val candidates = if (directories != null) {
            directories.asSequence()
                .filter { it.isDirectory }
                .flatMap { directory ->
                    try {
                        Files.walk(directory.toPath()).use { paths ->
                            paths.filter { path ->
                                try { path.isRegularFile() } catch (_: Exception) { false }
                            }.toList().asSequence()
                        }
                    } catch (_: Exception) {
                        emptySequence()
                    }
                }
        } else {
            declaredProjectFiles.asSequence().map { it.toPath() }
        }
        return candidates.distinct().toList()
    }

    private fun isLayoutResourceFile(root: Path, path: Path): Boolean {
        if (path.fileName?.toString()?.endsWith(".xml") != true) {
            return false
        }

        val relative = try {
            root.relativize(path)
        } catch (_: Exception) {
            return false
        }

        val hasIgnoredComponent = relative.any { component ->
            val name = component.toString()
            name == "build" || name == ".gradle" || name == ".git" || name == ".idea"
        }
        if (hasIgnoredComponent) {
            return false
        }

        val parentDir = path.parent?.fileName?.toString() ?: return false
        return parentDir.startsWith("layout")
    }

    private fun discoverKotlinSources(
        root: Path,
        sourceDirectories: Set<File>?,
        declaredProjectFiles: Set<File>
    ): List<Path> {
        val incTests = includeTests.getOrElse(false)
        val incAndroidTests = includeAndroidTests.getOrElse(false)
        val incBenchmarks = includeBenchmarks.getOrElse(false)
        val incSamples = includeSamples.getOrElse(false)
        val incDemos = includeDemos.getOrElse(false)

        return candidateFiles(root, sourceDirectories, declaredProjectFiles)
            .filter { path ->
                isKotlinSourceFile(root, path, incTests, incAndroidTests, incBenchmarks, incSamples, incDemos)
            }
            .sortedBy { it.pathString }
    }

    private fun isKotlinSourceFile(
        root: Path,
        path: Path,
        incTests: Boolean,
        incAndroidTests: Boolean,
        incBenchmarks: Boolean,
        incSamples: Boolean,
        incDemos: Boolean
    ): Boolean {
        val fileName = path.fileName?.toString() ?: return false
        if (!fileName.endsWith(".kt")) {
            return false
        }

        val relative = try {
            root.relativize(path)
        } catch (_: Exception) {
            return false
        }

        val pathString = relative.toString().replace('\\', '/')
        if (pathString.contains("/build/") ||
            pathString.contains(".gradle/") ||
            pathString.contains(".git/") ||
            pathString.contains(".idea/") ||
            pathString.contains("/generated/")) {
            return false
        }

        if (!incTests && (pathString.contains("/src/test/") || pathString.contains("Test.kt"))) {
            return false
        }
        if (!incAndroidTests && pathString.contains("/src/androidTest/")) {
            return false
        }
        if (!incBenchmarks && (pathString.contains("/benchmark") || pathString.contains("/benchmarks/"))) {
            return false
        }
        if (!incSamples && (pathString.contains("/sample") || pathString.contains("/samples/"))) {
            return false
        }
        if (!incDemos && (pathString.contains("/demo") || pathString.contains("/demos/"))) {
            return false
        }

        return relative.any { it.toString() == "src" } || relative.any { it.toString() == "kotlin" || it.toString() == "java" }
    }
}


@DisableCachingByDefault(because = "Explicitly updates a user-owned baseline file.")
abstract class ViewlintBaselineTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(RELATIVE)
    abstract val qualityGateInputFile: RegularFileProperty

    @get:OutputFile
    abstract val baselineFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val inputFile = qualityGateInputFile.get().asFile
        if (!inputFile.isFile) {
            throw GradleException("Viewlint analysis input is missing: ${inputFile.absolutePath}")
        }
        val input = try {
            QualityGateInputAdapter.fromJson(inputFile.readText())
        } catch (exception: Exception) {
            throw GradleException(
                "Cannot generate baseline from malformed Viewlint analysis input: ${exception.message}",
                exception
            )
        }
        ViewlintBaseline.saveBaseline(baselineFile.get().asFile, input.findings)
    }
}


@DisableCachingByDefault(because = "Reports baseline differences and may fail according to the selected verification mode.")
abstract class ViewlintBaselineDiffTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(RELATIVE)
    abstract val qualityGateInputFile: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(RELATIVE)
    abstract val baselineFile: RegularFileProperty

    @get:Input
    abstract val variantName: Property<String>

    @get:Input
    abstract val failOnNewFindings: Property<Boolean>

    @TaskAction
    fun compare() {
        val inputFile = qualityGateInputFile.get().asFile
        if (!inputFile.isFile) {
            throw GradleException("Viewlint analysis input is missing: ${inputFile.absolutePath}")
        }
        val baseline = baselineFile.orNull?.asFile
            ?: throw GradleException("No ViewLint baseline is configured. Set viewlint.baselineFile and run viewlintBaseline first.")
        if (!baseline.isFile) {
            throw GradleException("ViewLint baseline does not exist: ${baseline.absolutePath}. Run viewlintBaseline first.")
        }
        val input = try {
            QualityGateInputAdapter.fromJson(inputFile.readText())
        } catch (exception: Exception) {
            throw GradleException("Cannot compare malformed ViewLint analysis input: ${exception.message}", exception)
        }
        val comparison = RegressionAnalyzer.compare(input.findings, ViewlintBaseline.loadBaseline(baseline))
        println("ViewLint baseline diff [${variantName.get()}]")
        println("  Existing: ${comparison.unchangedCount}")
        println("  New:      ${comparison.newCount}")
        println("  Resolved: ${comparison.resolvedCount}")
        comparison.newFindings.forEach { finding ->
            println("  NEW ${finding.ruleId} ${finding.file}:${finding.line} — ${finding.title}")
        }
        if (failOnNewFindings.get() && comparison.newCount > 0) {
            throw GradleException(
                "ViewLint baseline verification failed for '${variantName.get()}': ${comparison.newCount} new finding(s). Review viewlintBaselineDiff and update the baseline only after reviewing the changes."
            )
        }
    }
}


@CacheableTask
abstract class ViewlintQualityGateTask : DefaultTask() {

    @get:Optional
    @get:InputFile
    @get:PathSensitive(RELATIVE)
    abstract val qualityGateInputFile: RegularFileProperty

    @get:OutputFile
    abstract val qualityGateResultFile: RegularFileProperty

    @get:Input
    abstract val variantName: Property<String>

    @TaskAction
    fun evaluate() {
        val inputFile = qualityGateInputFile.orNull?.asFile
        if (inputFile == null || !inputFile.isFile) {
            throw GradleException(
                "Viewlint quality-gate input is missing: " + (inputFile?.absolutePath ?: "unspecified") +
                    ". Run the corresponding analysis task before evaluating the gate."
            )
        }

        val input = try {
            QualityGateInputAdapter.fromJson(inputFile.readText())
        } catch (e: Exception) {
            throw GradleException(
                "Viewlint quality-gate input is malformed: " + inputFile.absolutePath + ". " + e.message,
                e
            )
        }

        val qualityGateResult = QualityGateEvaluator.evaluate(
            input.findings,
            input.score,
            input.config,
            input.baselineComparison
        )

        val resultFile = qualityGateResultFile.get().asFile
        resultFile.parentFile.mkdirs()
        val encodedReasons = qualityGateResult.failedReasons.map { reason ->
            java.util.Base64.getEncoder().encodeToString(reason.toByteArray(Charsets.UTF_8))
        }
        val resultLines = listOf(
            input.variantName,
            qualityGateResult.passed.toString()
        ) + encodedReasons
        resultFile.writeText(resultLines.joinToString("\n", postfix = "\n"))
    }
}


@DisableCachingByDefault(because = "Aggregates per-variant quality-gate outcomes after every variant report is produced.")
abstract class ViewlintAggregateQualityGateTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    abstract val resultFiles: ConfigurableFileCollection

    @TaskAction
    fun verify() {
        data class VariantFailure(val variant: String, val reasons: List<String>)

        // Missing or malformed outcomes must never be interpreted as a passing gate.
        val outcomes = resultFiles.files
            .sortedBy { it.absolutePath }
            .map { file ->
                if (!file.isFile) {
                    throw GradleException(
                        "Viewlint quality-gate result is missing: " + file.absolutePath +
                            ". Run the corresponding analysis task before evaluating the gate."
                    )
                }

                val lines = file.readLines()
                if (lines.size < 2 || lines[0].isBlank()) {
                    throw GradleException(
                        "Viewlint quality-gate result is malformed: " + file.absolutePath +
                            ". Expected a variant name and a boolean outcome."
                    )
                }

                val passed = lines[1].toBooleanStrictOrNull()
                    ?: throw GradleException(
                        "Viewlint quality-gate result is malformed: " + file.absolutePath +
                            ". Expected true or false as the second line."
                    )

                val reasons = try {
                    lines.drop(2).filter { it.isNotBlank() }.map { encoded ->
                        String(java.util.Base64.getDecoder().decode(encoded), Charsets.UTF_8)
                    }
                } catch (exception: IllegalArgumentException) {
                    throw GradleException(
                        "Viewlint quality-gate result contains an invalid Base64 failure reason: " +
                            file.absolutePath,
                        exception
                    )
                }

                if (passed && reasons.isNotEmpty()) {
                    throw GradleException(
                        "Viewlint quality-gate result is inconsistent: a passing outcome contains " +
                            "failure reasons in " + file.absolutePath
                    )
                }

                if (passed) null else VariantFailure(
                    lines[0],
                    reasons.ifEmpty { listOf("Analysis reported a failed gate without a failure reason.") }
                )
            }

        val failures = outcomes.filterNotNull().sortedBy { it.variant }
        if (failures.isNotEmpty()) {
            val message = buildString {
                appendLine("Viewlint aggregate quality gate failed for " + failures.size + " variant(s).")
                failures.forEach { failure ->
                    appendLine("Variant: " + failure.variant)
                    failure.reasons.forEach { reason -> appendLine("  - " + reason) }
                }
            }.trimEnd()
            throw GradleException(message)
        }
    }
}

class ViewlintPlugin : Plugin<Project> {

    private fun configureRuntimeTask(
        project: Project,
        task: ViewlintRuntimeTask,
        extension: ViewlintRuntimeExtension,
        driverClasspath: org.gradle.api.artifacts.Configuration,
        variantName: String,
        includeManualApk: Boolean = true
    ) {
        task.group = "verification"
        task.variantName.set(variantName)
        if (includeManualApk) task.apkFile.set(extension.apkFile)
        task.scenarioPlanFile.set(extension.scenarioPlanFile)
        task.applicationId.set(extension.applicationId)
        task.emulatorSerial.set(extension.emulatorSerial)
        task.runTimeoutMillis.set(extension.runTimeoutMillis)
        task.scenarioTimeoutMillis.set(extension.scenarioTimeoutMillis)
        task.commandTimeoutMillis.set(extension.commandTimeoutMillis)
        task.uninstallAfterRun.set(extension.uninstallAfterRun)
        task.captureVisualEvidence.set(extension.captureVisualEvidence)
        task.visualBaselineDirectory.set(extension.visualBaselineDirectory)
        task.visualEvidenceDirectory.set(
            extension.visualEvidenceDirectory.orElse(project.layout.buildDirectory.dir("reports/viewlint/runtime/$variantName/visual"))
        )
        task.sourceAnchorsFile.set(extension.sourceAnchorsFile)
        task.visualDiffAllowedChangedPixelRatio.set(extension.visualDiffAllowedChangedPixelRatio)
        task.driverClasspath.from(driverClasspath)
        task.resultFile.set(project.layout.buildDirectory.file("reports/viewlint/runtime/$variantName/runtime-results.json"))
    }

    override fun apply(project: Project) {
        val viewlintRulesConfig = project.configurations.create("viewlintRules") { config ->
            config.isCanBeConsumed = false
            config.isCanBeResolved = true
            config.description = "Classpath containing custom ViewLint rule JARs and providers."
        }

        val extension = project.extensions.create(
            "viewlint",
            ViewlintExtension::class.java,
            project.objects,
            project.layout
        )

        val runtimeExtension = project.extensions.create(
            "viewlintRuntimeConfig",
            ViewlintRuntimeExtension::class.java,
            project.objects
        )
        // CI runners commonly expose the selected emulator through ANDROID_SERIAL.
        // An explicit DSL value still wins over this environment-backed convention.
        runtimeExtension.emulatorSerial.convention(project.providers.environmentVariable("ANDROID_SERIAL"))
        val runtimeDriversConfig = project.configurations.create("viewlintRuntimeDrivers") { config ->
            config.isCanBeConsumed = false
            config.isCanBeResolved = true
            config.description = "Explicit ViewLint runtime scenario driver providers."
        }
        val runtimeAggregateTask = project.tasks.register("viewlintRuntime", ViewlintRuntimeTask::class.java) { task ->
            configureRuntimeTask(project, task, runtimeExtension, runtimeDriversConfig, "project")
            task.description = "Runs explicitly configured ViewLint scenarios on a local emulator."
        }

        val aggregateQualityGateTask = project.tasks.register(
            "viewlintAggregateQualityGate",
            ViewlintAggregateQualityGateTask::class.java
        ) { task ->
            task.group = "verification"
            task.description = "Evaluates ViewLint quality-gate results across all Android variants."
        }

        val configureTask: (ViewlintTask) -> Unit = { task ->
            task.group = "verification"
            task.targetProjectDir.set(project.layout.projectDirectory)
            task.projectName.set(project.name)
            task.projectSourceFiles.from(project.fileTree(mapOf("dir" to project.projectDir, "includes" to listOf("src/**"))))
            task.enabled = extension.enabledProperty.get()
            task.reportFormats.set(extension.reportFormatsProperty)
            task.problemsApiEnabled.set(extension.problemsApiEnabled)
            task.suppressionEvaluationDate.set(project.providers.provider { LocalDate.now().toString() })
            task.outputDirectory.set(extension.outputDirectory)
            task.failOn.set(extension.failOnProperty)
            task.variantName.convention("project")
            task.deferQualityGateFailure.convention(false)
            task.variantBuildType.convention("")
            task.variantProductFlavors.convention(emptyList())
            task.sourceManifestPaths.convention(emptyList())
            task.baselineFiles.from(
                extension.baselineFileProperty
                    .map { baseline -> listOf(baseline.asFile) }
                    .orElse(emptyList())
            )
            task.ruleClasspath.from(viewlintRulesConfig)
            task.customRulesEnabled.set(extension.customRules.enabled)
            task.disabledRuleIds.set(extension.customRules.disabledRules)
            task.ruleOptionsMap.set(extension.customRules.ruleOptions)
            task.qgEnabled.set(extension.qualityGate.enabled)
            task.qgMaxCritical.set(extension.qualityGate.maxCriticalFindings)
            task.qgMaxHigh.set(extension.qualityGate.maxHighFindings)
            task.qgMaxMedium.set(extension.qualityGate.maxMediumFindings)
            task.qgMaxLow.set(extension.qualityGate.maxLowFindings)
            task.qgMinScore.set(extension.qualityGate.minimumScore)
            task.qgFailOnNew.set(extension.qualityGate.failOnNewFindings)
            task.qgFailOnSeverity.set(extension.qualityGate.failOnSeverity)
            task.qgRulePolicies.set(extension.qualityGate.rulePolicies)
            task.includeTests.set(extension.sourceSets.includeTests)
            task.includeAndroidTests.set(extension.sourceSets.includeAndroidTests)
            task.includeBenchmarks.set(extension.sourceSets.includeBenchmarks)
            task.includeSamples.set(extension.sourceSets.includeSamples)
            task.includeDemos.set(extension.sourceSets.includeDemos)
        }

        // One task owns analysis inputs and report outputs for the non-Android project path.
        // Public task names are lifecycle entry points and never claim the same output directory.
        val analysisTask = project.tasks.register("viewlintAnalyze", ViewlintTask::class.java) { task ->
            task.description = "Performs the authoritative ViewLint analysis and writes reports."
            configureTask(task)
            task.deferQualityGateFailure.set(true)
            task.qualityGateInputFile.set(
                project.layout.buildDirectory.file("intermediates/viewlint/gate-input/project.json")
            )
        }

        val projectGateTask = project.tasks.register("viewlintQualityGateProject", ViewlintQualityGateTask::class.java) { task ->
            task.group = "verification"
            task.description = "Evaluates ViewLint quality-gate results produced by project analysis."
            task.variantName.set("project")
            task.qualityGateInputFile.set(analysisTask.flatMap { it.qualityGateInputFile })
            task.qualityGateResultFile.set(project.layout.buildDirectory.file("intermediates/viewlint/quality-gate/project.txt"))
        }

        aggregateQualityGateTask.configure {
            it.resultFiles.from(projectGateTask.flatMap { gate -> gate.qualityGateResultFile })
        }

        val qualityGateTask = project.tasks.register("viewlintQualityGate") { task ->
            task.group = "verification"
            task.description = "Evaluates ViewLint quality-gate results produced by analysis."
            task.dependsOn(projectGateTask, aggregateQualityGateTask)
        }

        val taskProvider = project.tasks.register("viewlint") { task ->
            task.group = "verification"
            task.description = "Runs ViewLint analysis and evaluates its quality gate."
            task.dependsOn(analysisTask, qualityGateTask)
        }

        val reportTask = project.tasks.register("viewlintReport") { task ->
            task.group = "verification"
            task.description = "Generates ViewLint reports without enforcing the quality gate."
            task.dependsOn(analysisTask)
        }

        project.tasks.register("viewlintVerify") { task ->
            task.group = "verification"
            task.description = "Runs static ViewLint analysis and opt-in local runtime verification."
            task.dependsOn(taskProvider, runtimeAggregateTask)
        }

        val projectBaselineTask = project.tasks.register(
            "viewlintGenerateBaseline",
            ViewlintBaselineTask::class.java
        ) { task ->
            task.group = "verification"
            task.description = "Generates the configured ViewLint baseline from project analysis."
            task.qualityGateInputFile.set(analysisTask.flatMap { it.qualityGateInputFile })
            if (extension.baselineFileProperty.isPresent) {
                task.baselineFile.set(extension.baselineFileProperty)
            } else {
                task.enabled = false
            }
        }

        project.tasks.register("viewlintBaseline") { task ->
            task.group = "verification"
            task.description = "Generates or updates the configured ViewLint baseline file."
            task.dependsOn(projectBaselineTask)
        }

        val projectBaselineDiffTask = project.tasks.register(
            "viewlintBaselineDiffProject",
            ViewlintBaselineDiffTask::class.java
        ) { task ->
            task.group = "verification"
            task.description = "Shows new, unchanged and resolved ViewLint baseline findings."
            task.variantName.set("project")
            task.qualityGateInputFile.set(analysisTask.flatMap { it.qualityGateInputFile })
            task.failOnNewFindings.set(false)
            if (extension.baselineFileProperty.isPresent) task.baselineFile.set(extension.baselineFileProperty)
        }

        val projectBaselineVerifyTask = project.tasks.register(
            "viewlintVerifyBaselineProject",
            ViewlintBaselineDiffTask::class.java
        ) { task ->
            task.group = "verification"
            task.description = "Fails when ViewLint reports findings not present in the configured baseline."
            task.variantName.set("project")
            task.qualityGateInputFile.set(analysisTask.flatMap { it.qualityGateInputFile })
            task.failOnNewFindings.set(true)
            if (extension.baselineFileProperty.isPresent) task.baselineFile.set(extension.baselineFileProperty)
        }

        val baselineDiffLifecycle = project.tasks.register("viewlintBaselineDiff") { task ->
            task.group = "verification"
            task.description = "Reports the difference between current findings and the configured baseline."
            task.dependsOn(projectBaselineDiffTask)
        }

        val baselineVerifyLifecycle = project.tasks.register("viewlintVerifyBaseline") { task ->
            task.group = "verification"
            task.description = "Verifies that no new ViewLint findings have been introduced."
            task.dependsOn(projectBaselineVerifyTask)
        }

        val registerAndroidVariants: (String) -> Unit = { pluginId ->
            project.pluginManager.withPlugin(pluginId) {
                analysisTask.configure { it.enabled = false }
                projectGateTask.configure { it.enabled = false }
                projectBaselineTask.configure { it.enabled = false }
                projectBaselineDiffTask.configure { it.enabled = false }
                projectBaselineVerifyTask.configure { it.enabled = false }
                aggregateQualityGateTask.configure { it.resultFiles.setFrom(emptyList<File>()) }

                // AGP and third-party Gradle plugins are loaded in isolated classloader scopes.
                // Resolve the public AGP API from AGP's own classloader instead of packaging
                // a second copy of gradle-api in ViewLint's plugin classpath.
                val androidExtension = project.extensions.getByName("android")
                val compileSdk = AgpVariantAdapter.readProperty(androidExtension, "compileSdk") as? Int
                val components = project.extensions.getByName("androidComponents")
                val projectDirectory = project.layout.projectDirectory.asFile
                AgpVariantAdapter.registerVariants(
                    components = components,
                    projectDirectory = projectDirectory,
                    includeApplicationArtifacts = pluginId == "com.android.application"
                ) { variant ->
                    val variantName = variant.name
                    val suffix = variantName.replaceFirstChar { it.uppercase() }
                    if (variant.apkDirectory != null && variant.applicationId != null) {
                        val runtimeVariantTask = project.tasks.register(
                            "viewlintRuntime${suffix}",
                            ViewlintRuntimeTask::class.java
                        ) { runtimeTask ->
                            configureRuntimeTask(project, runtimeTask, runtimeExtension, runtimeDriversConfig, variantName, includeManualApk = false)
                            runtimeTask.apkDirectory.set(variant.apkDirectory)
                            runtimeTask.applicationId.set(variant.applicationId)
                        }
                        runtimeAggregateTask.configure { it.dependsOn(runtimeVariantTask) }
                    }
                    val variantTask = project.tasks.register("viewlint$suffix", ViewlintTask::class.java) { task ->
                        configureTask(task)
                        task.variantName.set(variantName)
                        task.deferQualityGateFailure.set(true)
                        task.qualityGateInputFile.set(
                            project.layout.buildDirectory.file("intermediates/viewlint/gate-input/$variantName.json")
                        )
                        task.variantBuildType.set(variant.buildType.orEmpty())
                        task.variantProductFlavors.set(
                            variant.productFlavors.map { (dimension, flavor) -> "$dimension=$flavor" }
                        )
                        @Suppress("UNCHECKED_CAST")
                        task.mergedManifestFile.set(variant.mergedManifest as org.gradle.api.provider.Provider<org.gradle.api.file.RegularFile>)
                        task.sourceManifestFiles.from(variant.sourceManifestFiles)
                        task.sourceManifestPaths.set(variant.sourceManifestPaths)
                        // Android variant tasks consume only their AGP-selected inputs below.
                        // Do not also fingerprint the entire src/** tree for every variant.
                        task.projectSourceFiles.setFrom(emptyList<File>())
                        task.variantSourceDirectories.from(variant.javaSourceDirectories)
                        task.variantResourceDirectories.from(variant.resourceDirectories)
                        if (compileSdk != null) task.agpCompileSdk.set(compileSdk)
                        task.outputDirectory.set(
                            project.layout.buildDirectory.dir("reports/viewlint/$variantName")
                        )
                        if (extension.baselineFileProperty.isPresent) {
                            task.baselineFiles.from(extension.baselineFileProperty.map { baseline ->
                                baseline.asFile.resolveSibling(
                                    "${baseline.asFile.nameWithoutExtension}-$variantName.${baseline.asFile.extension}"
                                )
                            })
                        }
                    }

                    val variantBaselineTask = project.tasks.register(
                        "viewlintGenerateBaseline$suffix",
                        ViewlintBaselineTask::class.java
                    ) { task ->
                        task.group = "verification"
                        task.description = "Generates the configured ViewLint baseline for variant '$variantName'."
                        task.qualityGateInputFile.set(variantTask.flatMap { it.qualityGateInputFile })
                        if (extension.baselineFileProperty.isPresent) {
                            task.baselineFile.set(project.layout.file(
                                extension.baselineFileProperty.map { baseline ->
                                    baseline.asFile.resolveSibling(
                                        "${baseline.asFile.nameWithoutExtension}-$variantName.${baseline.asFile.extension}"
                                    )
                                }
                            ))
                        } else {
                            task.enabled = false
                        }
                    }
                    project.tasks.named("viewlintBaseline").configure {
                        it.dependsOn(variantBaselineTask)
                    }

                    val variantBaselineDiffTask = project.tasks.register(
                        "viewlintBaselineDiff${suffix}",
                        ViewlintBaselineDiffTask::class.java
                    ) { task ->
                        task.group = "verification"
                        task.description = "Shows baseline differences for variant '$variantName'."
                        task.variantName.set(variantName)
                        task.qualityGateInputFile.set(variantTask.flatMap { it.qualityGateInputFile })
                        task.failOnNewFindings.set(false)
                        if (extension.baselineFileProperty.isPresent) {
                            task.baselineFile.set(project.layout.file(extension.baselineFileProperty.map { baseline ->
                                baseline.asFile.resolveSibling("${baseline.asFile.nameWithoutExtension}-$variantName.${baseline.asFile.extension}")
                            }))
                        }
                    }
                    val variantBaselineVerifyTask = project.tasks.register(
                        "viewlintVerifyBaseline${suffix}",
                        ViewlintBaselineDiffTask::class.java
                    ) { task ->
                        task.group = "verification"
                        task.description = "Verifies that variant '$variantName' has no new baseline findings."
                        task.variantName.set(variantName)
                        task.qualityGateInputFile.set(variantTask.flatMap { it.qualityGateInputFile })
                        task.failOnNewFindings.set(true)
                        if (extension.baselineFileProperty.isPresent) {
                            task.baselineFile.set(project.layout.file(extension.baselineFileProperty.map { baseline ->
                                baseline.asFile.resolveSibling("${baseline.asFile.nameWithoutExtension}-$variantName.${baseline.asFile.extension}")
                            }))
                        }
                    }
                    baselineDiffLifecycle.configure { it.dependsOn(variantBaselineDiffTask) }
                    baselineVerifyLifecycle.configure { it.dependsOn(variantBaselineVerifyTask) }

                    val variantGateTask = project.tasks.register("viewlintQualityGate$suffix", ViewlintQualityGateTask::class.java) { task ->
                        task.group = "verification"
                        task.description = "Evaluates ViewLint quality-gate results for variant '$variantName'."
                        task.variantName.set(variantName)
                        task.qualityGateInputFile.set(variantTask.flatMap { it.qualityGateInputFile })
                        task.qualityGateResultFile.set(
                            project.layout.buildDirectory.file("intermediates/viewlint/quality-gate/$variantName.txt")
                        )
                    }

                    aggregateQualityGateTask.configure {
                        it.dependsOn(variantGateTask)
                        it.resultFiles.from(variantGateTask.flatMap { gate -> gate.qualityGateResultFile })
                    }
                    analysisTask.configure {
                        it.enabled = false
                        it.outputDirectory.set(project.layout.buildDirectory.dir("intermediates/viewlint/aggregate"))
                        it.dependsOn(variantTask)
                    }
                    reportTask.configure { it.dependsOn(variantTask) }
                    qualityGateTask.configure { it.dependsOn(aggregateQualityGateTask) }
                }
            }
        }

        registerAndroidVariants("com.android.application")
        registerAndroidVariants("com.android.library")
        registerAndroidVariants("com.android.dynamic-feature")

        // Applying BasePlugin provides the standard check lifecycle task without afterEvaluate.
        project.pluginManager.apply("base")
        if (extension.enabledProperty.get() && extension.runOnCheckProperty.get()) {
            project.tasks.named("check").configure { it.dependsOn(taskProvider) }
        }
    }
}
