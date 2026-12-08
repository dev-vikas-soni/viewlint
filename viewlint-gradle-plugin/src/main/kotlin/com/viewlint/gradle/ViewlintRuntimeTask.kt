package com.viewlint.gradle

import com.viewlint.core.runtime.ExecutionState
import com.viewlint.core.runtime.ExecutionTimeouts
import com.viewlint.core.runtime.RuntimeScenarioDescriptor
import com.viewlint.core.runtime.ScenarioDriver
import com.viewlint.runtime.adb.AndroidApkArtifact
import com.viewlint.runtime.adb.AndroidAppSession
import com.viewlint.runtime.adb.LocalEmulatorAdapter
import com.viewlint.runtime.adb.ProcessAdbCommandRunner
import com.viewlint.runtime.engine.ScenarioExecutionEngine
import com.viewlint.runtime.visual.AdbVisualEvidenceCollector
import com.viewlint.runtime.visual.DeterministicScreenshotComparator
import com.viewlint.runtime.visual.EvidenceSource
import com.viewlint.runtime.visual.RuntimeHierarchyParser
import com.viewlint.runtime.visual.RuntimeEvidenceDiagnostics
import com.viewlint.runtime.visual.SourceRuntimeCorrelator
import com.viewlint.runtime.visual.StaticSourceAnchor
import com.viewlint.runtime.visual.VisualDiffConfig
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.net.URLClassLoader
import java.time.Instant
import java.util.ServiceLoader

@DisableCachingByDefault(because = "Executes an explicitly requested local emulator verification run.")
abstract class ViewlintRuntimeTask : DefaultTask() {
    @get:Optional @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val apkFile: RegularFileProperty
    @get:Optional @get:InputDirectory @get:PathSensitive(PathSensitivity.NONE)
    abstract val apkDirectory: DirectoryProperty
    @get:Optional @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val scenarioPlanFile: RegularFileProperty
    @get:Optional @get:Input abstract val applicationId: Property<String>
    @get:Input abstract val variantName: Property<String>
    @get:Optional @get:Input abstract val emulatorSerial: Property<String>
    @get:Input abstract val runTimeoutMillis: Property<Long>
    @get:Input abstract val scenarioTimeoutMillis: Property<Long>
    @get:Input abstract val commandTimeoutMillis: Property<Long>
    @get:Input abstract val uninstallAfterRun: Property<Boolean>
    @get:Classpath abstract val driverClasspath: ConfigurableFileCollection
    @get:OutputFile abstract val resultFile: RegularFileProperty
    @get:Input abstract val captureVisualEvidence: Property<Boolean>
    @get:Optional @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val visualBaselineDirectory: DirectoryProperty
    @get:OutputDirectory abstract val visualEvidenceDirectory: DirectoryProperty
    @get:Optional @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceAnchorsFile: RegularFileProperty
    @get:Input abstract val visualDiffAllowedChangedPixelRatio: Property<Double>

    @TaskAction
    fun verifyRuntime() {
        val apk = resolveApk()
        if (apk == null) {
            logger.info("No APK configured for $name; Android variant runtime tasks, if any, are dependencies.")
            return
        }
        if (!scenarioPlanFile.isPresent) throw GradleException("Configure viewlintRuntimeConfig.scenarioPlanFile with the selected M4 scenario plan before running $name.")
        val serial = emulatorSerial.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Configure viewlintRuntimeConfig.emulatorSerial with a ready local emulator serial.")
        val appId = applicationId.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Android applicationId is unavailable for $name.")
        val plan = readSelectedPlan(scenarioPlanFile.get().asFile)
        if (plan.isEmpty()) throw GradleException("The M4 scenario plan contains no selected scenarios; refusing to report an empty runtime pass.")
        val adb = ProcessAdbCommandRunner()
        val target = try { LocalEmulatorAdapter(adb, commandTimeoutMillis.get()).inspect(serial) }
        catch (failure: Exception) { throw GradleException("Could not validate local emulator '$serial': ${failure.message}", failure) }
        val artifact = AndroidApkArtifact(apk, variantName.get(), appId, uninstallAfterRun = uninstallAfterRun.get())
        val session = AndroidAppSession(adb, serial, artifact, commandTimeoutMillis.get())
        var runResult: com.viewlint.core.runtime.RuntimeRunResult? = null
        var primaryFailure: Throwable? = null
        var cleanupDiagnostics = emptyList<com.viewlint.runtime.adb.CleanupDiagnostic>()
        val visualEvidenceSummaries = mutableListOf<Map<String, Any?>>()
        try {
            session.install()
            session.launch()
            val urls = driverClasspath.files.map { it.toURI().toURL() }.toTypedArray()
            URLClassLoader(urls, javaClass.classLoader).use { loader ->
                val drivers = ServiceLoader.load(ScenarioDriver::class.java, loader).toList()
                runResult = ScenarioExecutionEngine().execute(
                    plan, target.capabilities, drivers,
                    ExecutionTimeouts(runTimeoutMillis.get(), scenarioTimeoutMillis.get()),
                    onScenarioCompleted = if (captureVisualEvidence.get()) { scenarioResult ->
                        if (scenarioResult.state != ExecutionState.PASSED && scenarioResult.state != ExecutionState.FAILED) {
                            visualEvidenceSummaries += mapOf(
                                "scenarioId" to scenarioResult.scenarioId,
                                "executionState" to scenarioResult.state.name,
                                "captureStatus" to "NOT_CAPTURED_FOR_NON_EXECUTED_SCENARIO"
                            )
                        } else {
                            val captured = AdbVisualEvidenceCollector(adb, serial, commandTimeoutMillis.get()).capture(
                                EvidenceSource(scenarioResult.scenarioId, variantName.get(), serial),
                                visualEvidenceDirectory.get().asFile
                            )
                            val hierarchy = RuntimeHierarchyParser().parse(captured.hierarchyFile)
                            val baseline = if (visualBaselineDirectory.isPresent) {
                                java.io.File(visualBaselineDirectory.get().asFile, "${scenarioResult.scenarioId}.png")
                            } else null
                            val comparison = if (baseline?.isFile == true) {
                                DeterministicScreenshotComparator().compare(
                                    baseline, captured.screenshot.file,
                                    VisualDiffConfig(allowedChangedPixelRatio = visualDiffAllowedChangedPixelRatio.get())
                                )
                            } else null
                            val correlations = if (sourceAnchorsFile.isPresent) {
                                val raw = JsonSlurper().parse(sourceAnchorsFile.get().asFile) as? List<*>
                                    ?: throw GradleException("ViewLint source anchors must be a JSON array.")
                                val anchors = raw.mapIndexed { index, value ->
                                    val item = value as? Map<*, *>
                                        ?: throw GradleException("ViewLint source anchor at index $index must be an object.")
                                    StaticSourceAnchor(
                                        findingId = item["findingId"] as? String ?: throw GradleException("source anchor findingId is required"),
                                        sourcePath = item["sourcePath"] as? String ?: throw GradleException("source anchor sourcePath is required"),
                                        startLine = (item["startLine"] as? Number)?.toInt(),
                                        resourceId = item["resourceId"] as? String,
                                        composeTestTag = item["composeTestTag"] as? String,
                                        accessibleLabel = item["accessibleLabel"] as? String
                                    )
                                }
                                SourceRuntimeCorrelator().correlate(anchors, hierarchy).map { match ->
                                    mapOf(
                                        "findingId" to match.findingId, "sourcePath" to match.sourcePath,
                                        "startLine" to match.startLine, "runtimeNodeIndex" to match.runtimeNodeIndex,
                                        "confidence" to match.confidence.name, "matchedBy" to match.matchedBy,
                                        "explanation" to match.explanation
                                    )
                                }
                            } else emptyList()
                            visualEvidenceSummaries += mapOf(
                                "scenarioId" to scenarioResult.scenarioId,
                                "screenshot" to captured.screenshot.file.absolutePath,
                                "screenshotSha256" to captured.screenshot.sha256,
                                "hierarchy" to captured.hierarchyFile.absolutePath,
                                "hierarchyNodeCount" to hierarchy.nodes.size,
                                "comparisonStatus" to (comparison?.status?.name ?: "BASELINE_MISSING"),
                                "changedPixels" to comparison?.changedPixels,
                                "totalPixels" to comparison?.totalPixels,
                                "changedPixelRatio" to comparison?.changedPixelRatio,
                                "comparisonMessage" to comparison?.message,
                                "sourceCorrelations" to correlations,
                                "diagnostics" to RuntimeEvidenceDiagnostics.evaluate(
                                    hierarchyNodeCount = hierarchy.nodes.size,
                                    comparisonStatus = comparison?.status,
                                    correlationConfidences = correlations.mapNotNull { it["confidence"] as? String }
                                ).map { diagnostic ->
                                    mapOf(
                                        "code" to diagnostic.code,
                                        "severity" to diagnostic.severity.name,
                                        "message" to diagnostic.message,
                                        "remediation" to diagnostic.remediation
                                    )
                                }
                            )
                            if (comparison != null && !comparison.passed) {
                                throw GradleException("Visual comparison for scenario '${scenarioResult.scenarioId}' did not pass: ${comparison.status} (${comparison.changedPixelRatio})")
                            }
                        }
                    } else null
                )
            }
        } catch (failure: Throwable) {
            primaryFailure = failure
        } finally { cleanupDiagnostics = session.cleanup() }

        val result = runResult
        val output = resultFile.get().asFile
        output.parentFile.mkdirs()
        output.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(mapOf(
            "variant" to variantName.get(), "applicationId" to appId, "emulatorSerial" to serial,
            "generatedAt" to Instant.now().toString(), "aggregateState" to result?.aggregateState?.name,
            "successful" to result?.successful, "counts" to result?.counts?.mapKeys { it.key.name },
            "scenarios" to result?.scenarioResults?.map { scenario ->
                mapOf("id" to scenario.scenarioId, "state" to scenario.state.name, "driverId" to scenario.driverId,
                    "reasonCode" to scenario.reasonCode, "message" to scenario.message, "elapsedNanos" to scenario.elapsedNanos,
                    "selectionScore" to scenario.requestedScenario.selectionScore,
                    "selectionReasons" to scenario.requestedScenario.selectionReasons,
                    "observations" to scenario.observations.map { mapOf("type" to it.type.name, "source" to it.source, "name" to it.name, "payload" to it.payload) },
                    "primaryFailure" to scenario.primaryFailure,
                    "diagnostics" to buildList {
                        when (scenario.state) {
                            ExecutionState.UNSUPPORTED -> add(mapOf(
                                "code" to "SCENARIO_UNSUPPORTED",
                                "severity" to "WARNING",
                                "message" to (scenario.message ?: "No registered driver supports this scenario."),
                                "remediation" to "Register a ScenarioDriver provider whose supportFor method accepts this scenario and target."
                            ))
                            ExecutionState.TIMED_OUT -> add(mapOf(
                                "code" to "SCENARIO_TIMED_OUT",
                                "severity" to "ERROR",
                                "message" to (scenario.message ?: "The scenario exceeded its deadline."),
                                "remediation" to "Inspect driver logs and reduce expensive operations or increase the scenario timeout."
                            ))
                            ExecutionState.CANCELLED -> add(mapOf(
                                "code" to "SCENARIO_CANCELLED",
                                "severity" to "INFO",
                                "message" to (scenario.message ?: "Scenario execution was cancelled."),
                                "remediation" to "Rerun the selected scenario set when cancellation is no longer requested."
                            ))
                            ExecutionState.FAILED -> add(mapOf(
                                "code" to "SCENARIO_FAILED",
                                "severity" to "ERROR",
                                "message" to (scenario.message ?: "The scenario driver reported a failure."),
                                "remediation" to "Inspect primaryFailure, driver logs, and recorded assertions for the first failing condition."
                            ))
                            else -> Unit
                        }
                    })
            },
            "cleanupDiagnostics" to cleanupDiagnostics.map { mapOf("command" to it.command, "message" to it.message) },
            "visualEvidence" to visualEvidenceSummaries,
            "primaryFailure" to primaryFailure?.toString()
        ))))
        if (primaryFailure != null) throw GradleException("ViewLint runtime verification failed; see $output", primaryFailure)
        if (cleanupDiagnostics.isNotEmpty()) throw GradleException("ViewLint runtime cleanup reported ${cleanupDiagnostics.size} failure(s); see $output")
        if (result == null || !result.successful) throw GradleException("ViewLint runtime scenarios did not all pass; see $output")
    }

    private fun resolveApk(): java.io.File? {
        if (apkFile.isPresent) return apkFile.get().asFile.canonicalFile
        if (!apkDirectory.isPresent) return null
        val directory = apkDirectory.get().asFile.canonicalFile
        val metadata = java.io.File(directory, "output-metadata.json")
        val selected = if (metadata.isFile) {
            val root = JsonSlurper().parse(metadata) as? Map<*, *>
            val elements = root?.get("elements") as? List<*>
            val files = elements.orEmpty().mapNotNull { (it as? Map<*, *>)?.get("outputFile") as? String }
            if (files.size != 1) throw GradleException("Expected one APK output for $name, found ${files.size}. Configure an explicit APK for multi-output variants.")
            java.io.File(directory, files.single()).canonicalFile
        } else {
            val files = directory.listFiles { file -> file.isFile && file.extension.equals("apk", true) }.orEmpty()
            if (files.size != 1) throw GradleException("Expected one APK in $directory, found ${files.size}.")
            files.single().canonicalFile
        }
        if (!selected.toPath().startsWith(directory.toPath()) || !selected.isFile || !selected.extension.equals("apk", true)) {
            throw GradleException("AGP APK metadata resolved to an invalid file: $selected")
        }
        return selected
    }

    private fun readSelectedPlan(file: java.io.File): List<RuntimeScenarioDescriptor> {
        if (!file.isFile) throw GradleException("M4 scenario plan file does not exist: $file")
        val root = JsonSlurper().parse(file) as? Map<*, *> ?: throw GradleException("M4 scenario plan must be a JSON object.")
        val selected = root["selected"] as? List<*> ?: throw GradleException("M4 scenario plan must contain the M4 'selected' array.")
        return selected.mapIndexed { index, entry ->
            val item = entry as? Map<*, *> ?: throw GradleException("M4 selected[$index] must be an object.")
            val scenario = item["scenario"] as? Map<*, *> ?: throw GradleException("M4 selected[$index] must contain a scenario object.")
            fun string(key: String) = scenario[key] as? String ?: throw GradleException("M4 selected[$index].scenario.$key must be a string.")
            fun integer(key: String) = (scenario[key] as? Number)?.toInt() ?: throw GradleException("M4 selected[$index].scenario.$key must be a number.")
            val tags = (scenario["tags"] as? List<*>)?.map { it.toString() }?.toSet() ?: emptySet()
            val reasons = (item["reasons"] as? List<*>)?.map { it.toString() } ?: emptyList()
            RuntimeScenarioDescriptor(
                id = string("id"), name = string("name"), category = string("category"),
                widthDp = integer("widthDp"), heightDp = integer("heightDp"),
                posture = (scenario["posture"] as? String) ?: "UNKNOWN",
                fontScale = (scenario["fontScale"] as? Number)?.toFloat() ?: 1f,
                tags = tags, description = (scenario["description"] as? String).orEmpty(),
                selectionScore = (item["score"] as? Number)?.toInt() ?: 0, selectionReasons = reasons
            )
        }
    }
}
