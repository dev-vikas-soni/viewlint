package com.viewlint.gradle
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import javax.inject.Inject
open class ViewlintRuntimeExtension @Inject constructor(objects: ObjectFactory) {
    val apkFile: RegularFileProperty = objects.fileProperty()
    val scenarioPlanFile: RegularFileProperty = objects.fileProperty()
    val applicationId: Property<String> = objects.property(String::class.java)
    val emulatorSerial: Property<String> = objects.property(String::class.java)
    val runTimeoutMillis: Property<Long> = objects.property(Long::class.java).convention(300_000L)
    val scenarioTimeoutMillis: Property<Long> = objects.property(Long::class.java).convention(60_000L)
    val commandTimeoutMillis: Property<Long> = objects.property(Long::class.java).convention(60_000L)
    val uninstallAfterRun: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val captureVisualEvidence: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
    val visualBaselineDirectory: org.gradle.api.file.DirectoryProperty = objects.directoryProperty()
    val visualEvidenceDirectory: org.gradle.api.file.DirectoryProperty = objects.directoryProperty()
    val sourceAnchorsFile: RegularFileProperty = objects.fileProperty()
    val visualDiffAllowedChangedPixelRatio: Property<Double> = objects.property(Double::class.java).convention(0.0)
    val visualBaselineImportManifest: RegularFileProperty = objects.fileProperty()
    val visualBaselineImportSourceDirectory: org.gradle.api.file.DirectoryProperty = objects.directoryProperty()
    val visualBaselineImportOverwriteExisting: Property<Boolean> = objects.property(Boolean::class.java).convention(false)
}
