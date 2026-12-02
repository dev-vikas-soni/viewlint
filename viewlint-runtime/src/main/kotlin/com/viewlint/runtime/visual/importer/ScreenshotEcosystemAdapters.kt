package com.viewlint.runtime.visual.importer

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Instant
import javax.imageio.ImageIO

enum class ScreenshotProducer(val manifestValue: String) {
    PAPARAZZI("paparazzi"),
    ROBORAZZI("roborazzi");

    companion object {
        fun fromManifest(value: String): ScreenshotProducer =
            entries.firstOrNull { it.manifestValue == value.lowercase() }
                ?: throw ScreenshotImportException("Unsupported screenshot producer '$value'.")
    }
}

data class ScreenshotImportDeclaration(
    val scenarioId: String,
    val imagePath: String,
    val sha256: String? = null
)

data class ScreenshotImportManifest(
    val schemaVersion: Int,
    val producer: ScreenshotProducer,
    val producerVersion: String,
    val variant: String,
    val artifacts: List<ScreenshotImportDeclaration>
)

data class ImportedScreenshotBaseline(
    val producer: ScreenshotProducer,
    val producerVersion: String,
    val variant: String,
    val scenarioId: String,
    val sourceRelativePath: String,
    val destination: File,
    val sha256: String,
    val width: Int,
    val height: Int,
    val importedAt: Instant
)

class ScreenshotImportException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

interface ScreenshotProducerAdapter {
    val producer: ScreenshotProducer
    fun import(
        manifest: ScreenshotImportManifest,
        sourceRoot: File,
        destinationDirectory: File,
        overwriteExisting: Boolean = false
    ): List<ImportedScreenshotBaseline>
}

abstract class ManifestScreenshotAdapter(
    final override val producer: ScreenshotProducer
) : ScreenshotProducerAdapter {
    final override fun import(
        manifest: ScreenshotImportManifest,
        sourceRoot: File,
        destinationDirectory: File,
        overwriteExisting: Boolean
    ): List<ImportedScreenshotBaseline> {
        validateManifest(manifest)
        if (manifest.producer != producer) {
            throw ScreenshotImportException(
                "Manifest producer '${manifest.producer.manifestValue}' does not match adapter '${producer.manifestValue}'."
            )
        }
        val root = try { sourceRoot.canonicalFile.toPath() } catch (failure: Exception) {
            throw ScreenshotImportException("Could not resolve screenshot source root.", failure)
        }
        if (!Files.isDirectory(root)) throw ScreenshotImportException("Screenshot source root does not exist: $sourceRoot")
        val destination = destinationDirectory.toPath().toAbsolutePath().normalize()
        try { Files.createDirectories(destination) } catch (failure: Exception) {
            throw ScreenshotImportException("Could not create baseline destination: $destinationDirectory", failure)
        }
        val destinationRoot = destination.toRealPath()
        val ids = mutableSetOf<String>()
        val results = mutableListOf<ImportedScreenshotBaseline>()
        manifest.artifacts.forEach { declaration ->
            validateScenarioId(declaration.scenarioId)
            if (!ids.add(declaration.scenarioId)) {
                throw ScreenshotImportException("Duplicate scenarioId '${declaration.scenarioId}' in screenshot import manifest.")
            }
            val source = resolveSource(root, declaration.imagePath)
            if (!source.fileName.toString().endsWith(".png", ignoreCase = true)) {
                throw ScreenshotImportException("Only PNG screenshots are supported: '${declaration.imagePath}'.")
            }
            val digest = sha256(Files.readAllBytes(source))
            declaration.sha256?.let { expected ->
                if (!expected.matches(Regex("[a-fA-F0-9]{64}")) || !expected.equals(digest, ignoreCase = true)) {
                    throw ScreenshotImportException("SHA-256 mismatch for '${declaration.imagePath}'.")
                }
            }
            val image = try { ImageIO.read(source.toFile()) } catch (failure: Exception) {
                throw ScreenshotImportException("Could not decode PNG '${declaration.imagePath}'.", failure)
            } ?: throw ScreenshotImportException("Screenshot is not a decodable PNG: '${declaration.imagePath}'.")
            if (image.width <= 0 || image.height <= 0) {
                throw ScreenshotImportException("Screenshot dimensions must be positive: '${declaration.imagePath}'.")
            }
            val target = destinationRoot.resolve("${declaration.scenarioId}.png")
            if (target.parent != destinationRoot) {
                throw ScreenshotImportException("Scenario ID resolves outside the baseline destination.")
            }
            if (Files.isSymbolicLink(target)) {
                throw ScreenshotImportException("Refusing to replace a symbolic-link baseline: $target")
            }
            if (Files.exists(target) && !overwriteExisting) {
                throw FileAlreadyExistsException(target.toString(), null, "Existing baseline is preserved; set overwriteExisting=true to replace it.")
            }
            val staged = Files.createTempFile(destinationRoot, ".viewlint-import-", ".png")
            try {
                Files.copy(source, staged, StandardCopyOption.REPLACE_EXISTING)
                try {
                    if (overwriteExisting) {
                        Files.move(staged, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    } else {
                        Files.move(staged, target, StandardCopyOption.ATOMIC_MOVE)
                    }
                } catch (_: AtomicMoveNotSupportedException) {
                    if (overwriteExisting) Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING)
                    else Files.move(staged, target)
                }
            } finally {
                Files.deleteIfExists(staged)
            }
            results += ImportedScreenshotBaseline(
                producer, manifest.producerVersion, manifest.variant, declaration.scenarioId,
                declaration.imagePath.replace('\\', '/'), target.toFile(), digest,
                image.width, image.height, Instant.now()
            )
        }
        return results
    }

    private fun validateManifest(manifest: ScreenshotImportManifest) {
        if (manifest.schemaVersion != 1) {
            throw ScreenshotImportException("Unsupported screenshot import schemaVersion '${manifest.schemaVersion}'.")
        }
        if (manifest.producerVersion.isBlank()) throw ScreenshotImportException("producerVersion must not be blank.")
        if (manifest.variant.isBlank()) throw ScreenshotImportException("variant must not be blank.")
        if (manifest.artifacts.isEmpty()) throw ScreenshotImportException("Screenshot import manifest must contain at least one artifact.")
    }

    private fun validateScenarioId(value: String) {
        if (!value.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,127}") ) || value == "." || value == "..") {
            throw ScreenshotImportException("Invalid scenarioId '$value'.")
        }
    }

    private fun resolveSource(root: Path, imagePath: String): Path {
        if (imagePath.isBlank()) throw ScreenshotImportException("imagePath must not be blank.")
        val relative = try { Path.of(imagePath) } catch (failure: Exception) {
            throw ScreenshotImportException("Invalid imagePath '$imagePath'.", failure)
        }
        if (relative.isAbsolute || relative.any { it.toString() == ".." }) {
            throw ScreenshotImportException("Screenshot path must remain relative to the configured source root: '$imagePath'.")
        }
        val candidate = root.resolve(relative).normalize()
        val real = try { candidate.toRealPath() } catch (failure: Exception) {
            throw ScreenshotImportException("Screenshot does not exist: '$imagePath'.", failure)
        }
        if (!real.startsWith(root) || !Files.isRegularFile(real)) {
            throw ScreenshotImportException("Screenshot path escapes the configured source root or is not a regular file: '$imagePath'.")
        }
        return real
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
