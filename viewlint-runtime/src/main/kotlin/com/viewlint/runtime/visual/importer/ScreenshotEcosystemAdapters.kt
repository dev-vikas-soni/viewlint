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
    fun importBaselines(
        manifest: ScreenshotImportManifest,
        sourceRoot: File,
        destinationDirectory: File,
        overwriteExisting: Boolean = false
    ): List<ImportedScreenshotBaseline>
}

abstract class ManifestScreenshotAdapter(
    final override val producer: ScreenshotProducer
) : ScreenshotProducerAdapter {
    final override fun importBaselines(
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
        data class Prepared(
            val declaration: ScreenshotImportDeclaration,
            val source: Path,
            val target: Path,
            val digest: String,
            val width: Int,
            val height: Int
        )
        val ids = mutableSetOf<String>()
        // Validate every entry before writing any baseline so a malformed manifest
        // cannot leave a partially imported set behind.
        val prepared = manifest.artifacts.map { declaration ->
            validateScenarioId(declaration.scenarioId)
            if (!ids.add(declaration.scenarioId)) {
                throw ScreenshotImportException("Duplicate scenarioId '${declaration.scenarioId}' in screenshot import manifest.")
            }
            val source = resolveSource(root, declaration.imagePath)
            if (!source.fileName.toString().endsWith(".png", ignoreCase = true)) {
                throw ScreenshotImportException("Only PNG screenshots are supported: '${declaration.imagePath}'.")
            }
            val imageBytes = Files.readAllBytes(source)
            val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
            if (imageBytes.size < pngSignature.size || !pngSignature.indices.all { imageBytes[it] == pngSignature[it] }) {
                throw ScreenshotImportException("Screenshot is not a PNG file: '${declaration.imagePath}'.")
            }
            val digest = sha256(imageBytes)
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
            Prepared(declaration, source, target, digest, image.width, image.height)
        }
        val staged = mutableListOf<Pair<Path, Path>>()
        try {
            prepared.forEach { item ->
                val temporary = Files.createTempFile(destinationRoot, ".viewlint-import-", ".png")
                staged += temporary to item.target
                Files.copy(item.source, temporary, StandardCopyOption.REPLACE_EXISTING)
            }
            staged.forEach { (temporary, target) ->
                try {
                    if (overwriteExisting) {
                        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    } else {
                        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE)
                    }
                } catch (_: AtomicMoveNotSupportedException) {
                    if (overwriteExisting) Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
                    else Files.move(temporary, target)
                }
            }
        } finally {
            staged.forEach { (temporary, _) -> Files.deleteIfExists(temporary) }
        }
        return prepared.map { item ->
            ImportedScreenshotBaseline(
                producer, manifest.producerVersion, manifest.variant, item.declaration.scenarioId,
                item.declaration.imagePath.replace('\\', '/'), item.target.toFile(), item.digest,
                item.width, item.height, Instant.now()
            )
        }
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
