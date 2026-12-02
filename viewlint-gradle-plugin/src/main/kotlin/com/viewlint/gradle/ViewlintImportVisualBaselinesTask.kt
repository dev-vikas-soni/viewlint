package com.viewlint.gradle

import com.viewlint.runtime.visual.importer.ScreenshotImportDeclaration
import com.viewlint.runtime.visual.importer.ScreenshotImportManifest
import com.viewlint.runtime.visual.importer.ScreenshotProducer
import com.viewlint.runtime.visual.importer.ScreenshotProducerAdapters
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.time.Instant

@DisableCachingByDefault(because = "Imports externally generated screenshot baselines into a consumer-selected directory.")
abstract class ViewlintImportVisualBaselinesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val manifestFile: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val destinationDirectory: DirectoryProperty

    @get:Input
    abstract val overwriteExisting: Property<Boolean>

    @TaskAction
    fun importBaselines() {
        val raw = try {
            JsonSlurper().parse(manifestFile.get().asFile) as? Map<*, *>
                ?: throw GradleException("Screenshot import manifest must be a JSON object.")
        } catch (failure: GradleException) {
            throw failure
        } catch (failure: Exception) {
            throw GradleException("Could not parse ViewLint screenshot import manifest.", failure)
        }
        val schemaNumber = raw["schemaVersion"] as? Number
            ?: throw GradleException("Screenshot import manifest requires numeric schemaVersion.")
        if (schemaNumber.toDouble() != 1.0) {
            throw GradleException("Only integer screenshot import schemaVersion 1 is supported.")
        }
        val schemaVersion = 1
        val producerValue = raw["producer"] as? String
            ?: throw GradleException("Screenshot import manifest requires producer.")
        val producerVersion = raw["producerVersion"] as? String
            ?: throw GradleException("Screenshot import manifest requires producerVersion.")
        val variant = raw["variant"] as? String
            ?: throw GradleException("Screenshot import manifest requires variant.")
        val producer = try {
            ScreenshotProducer.fromManifest(producerValue)
        } catch (failure: IllegalArgumentException) {
            throw GradleException(failure.message ?: "Unsupported screenshot producer.", failure)
        }
        val artifactValues = raw["artifacts"] as? List<*>
            ?: throw GradleException("Screenshot import manifest requires an artifacts array.")
        val declarations = artifactValues.mapIndexed { index, value ->
            val item = value as? Map<*, *>
                ?: throw GradleException("Screenshot artifact at index $index must be an object.")
            val scenarioId = item["scenarioId"] as? String
                ?: throw GradleException("Screenshot artifact at index $index requires scenarioId.")
            val imagePath = item["imagePath"] as? String
                ?: throw GradleException("Screenshot artifact at index $index requires imagePath.")
            val sha256 = if (item.containsKey("sha256")) {
                item["sha256"] as? String
                    ?: throw GradleException("Screenshot artifact at index $index has a non-string sha256.")
            } else null
            ScreenshotImportDeclaration(scenarioId, imagePath, sha256)
        }
        val manifest = ScreenshotImportManifest(schemaVersion, producer, producerVersion, variant, declarations)
        val imported = try {
            ScreenshotProducerAdapters.forProducer(producer).importBaselines(
                manifest,
                sourceDirectory.get().asFile,
                destinationDirectory.get().asFile,
                overwriteExisting.get()
            )
        } catch (failure: Exception) {
            throw GradleException("ViewLint screenshot baseline import failed: ${failure.message}", failure)
        }
        val metadata = mapOf(
            "schemaVersion" to 1,
            "importedAt" to Instant.now().toString(),
            "producer" to producer.manifestValue,
            "producerVersion" to producerVersion,
            "variant" to variant,
            "baselines" to imported.map {
                mapOf(
                    "scenarioId" to it.scenarioId,
                    "sourcePath" to it.sourceRelativePath,
                    "file" to it.destination.name,
                    "sha256" to it.sha256,
                    "width" to it.width,
                    "height" to it.height
                )
            }
        )
        val output = File(destinationDirectory.get().asFile, "viewlint-imported-baselines.json")
        output.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(metadata)))
        logger.lifecycle("Imported ${imported.size} ${producer.manifestValue} screenshot baseline(s) into ${destinationDirectory.get().asFile}.")
    }
}
