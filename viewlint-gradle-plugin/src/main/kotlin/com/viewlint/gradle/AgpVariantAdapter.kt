package com.viewlint.gradle

import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import java.io.File

/**
 * Narrow compatibility boundary for AGP's public Android Components API.
 *
 * AGP is loaded in a classloader scope that can differ from the ViewLint plugin's
 * implementation scope. Keep reflective access isolated here rather than allowing
 * AGP implementation details to leak into task execution or analysis code.
 *
 * Only public Java-visible getters/methods are considered. This is not permission
 * to depend on AGP internals; every supported AGP line must be covered by TestKit.
 */
internal data class AgpVariantDescriptor(
    val name: String,
    val buildType: String?,
    val productFlavors: List<Pair<String, String>>,
    val mergedManifest: Provider<*>,
    val sourceManifestFiles: Provider<List<File>>,
    val sourceManifestPaths: Provider<List<String>>,
    val javaSourceDirectories: Provider<*>,
    val resourceDirectories: Provider<*>,
    val apkDirectory: Provider<Directory>?,
    val applicationId: Provider<String>?
)

internal object AgpVariantAdapter {

    /**
     * Registers one callback through the public Android Components API and converts
     * each variant into a Gradle-provider-only descriptor. Plugin task wiring should
     * consume this descriptor instead of reflecting over AGP model objects itself.
     */
    fun registerVariants(
        components: Any,
        projectDirectory: File,
        includeApplicationArtifacts: Boolean,
        action: (AgpVariantDescriptor) -> Unit
    ) {
        val selector = invokeNoArg(invokeNoArg(components, "selector"), "all")
        val onVariants = components.javaClass.methods.firstOrNull { method ->
            method.name == "onVariants" &&
                method.parameterCount == 2 &&
                method.parameterTypes[0].isAssignableFrom(selector.javaClass) &&
                method.parameterTypes[1].name == "org.gradle.api.Action"
        } ?: throw GradleException(
            "AGP public AndroidComponentsExtension.onVariants(VariantSelector, Action) API was not found"
        )

        invokeSafely(
            components,
            onVariants,
            "method 'onVariants(VariantSelector, Action)'",
            selector,
            Action<Any> { variant ->
                action(
                    describeVariant(
                        variant = variant,
                        componentsClassLoader = components.javaClass.classLoader,
                        projectDirectory = projectDirectory,
                        includeApplicationArtifacts = includeApplicationArtifacts
                    )
                )
            }
        )
    }

    private fun describeVariant(
        variant: Any,
        componentsClassLoader: ClassLoader,
        projectDirectory: File,
        includeApplicationArtifacts: Boolean
    ): AgpVariantDescriptor {
        val name = readProperty(variant, "name") as? String
            ?: throw GradleException("AGP variant name was not a String")
        val buildType = readProperty(variant, "buildType") as? String
        @Suppress("UNCHECKED_CAST")
        val productFlavors = readProperty(variant, "productFlavors") as? List<Pair<String, String>>
            ?: emptyList()
        val artifacts = readProperty(variant, "artifacts")
            ?: throw GradleException("AGP variant '$name' does not expose artifacts")

        val mergedManifestArtifact = singletonArtifact(
            "com.android.build.api.artifact.SingleArtifact\$MERGED_MANIFEST",
            componentsClassLoader
        )
        val mergedManifest = invokeOneArg(artifacts, "get", mergedManifestArtifact) as? Provider<*>
            ?: throw GradleException("AGP variant '$name' did not expose a merged manifest provider")

        val sources = readProperty(variant, "sources")
            ?: throw GradleException("AGP variant '$name' does not expose sources")
        val manifests = readProperty(sources, "manifests")
            ?: throw GradleException("AGP variant '$name' does not expose manifest sources")
        val allManifests = readProperty(manifests, "all") as? Provider<*>
            ?: throw GradleException("AGP variant '$name' does not expose manifest source provider")

        val sourceManifestFiles = allManifests.map { entries ->
            (entries as? Iterable<*>)?.mapNotNull { entry ->
                entry?.let { readProperty(it, "asFile") as? File }
            } ?: emptyList()
        }
        val sourceManifestPaths = sourceManifestFiles.map { files ->
            files.map { manifest ->
                projectDirectory.toPath().relativize(manifest.toPath())
                    .toString().replace('\\', '/')
            }
        }

        val javaSourceDirectories = sourceDirectoriesProvider(sources, "java")
        val resourceDirectories = sourceDirectoriesProvider(sources, "res")

        val apkDirectory: Provider<Directory>?
        val applicationId: Provider<String>?
        if (includeApplicationArtifacts) {
            val apkArtifact = singletonArtifact(
                "com.android.build.api.artifact.SingleArtifact\$APK",
                componentsClassLoader
            )
            apkDirectory = invokeOneArg(artifacts, "get", apkArtifact) as? Provider<Directory>
                ?: throw GradleException("AGP variant '$name' did not expose an APK directory provider")
            val applicationIdValue = readProperty(variant, "applicationId") as? Provider<*>
                ?: throw GradleException("AGP variant '$name' did not expose applicationId")
            applicationId = applicationIdValue.map { it.toString() }
        } else {
            apkDirectory = null
            applicationId = null
        }

        return AgpVariantDescriptor(
            name = name,
            buildType = buildType,
            productFlavors = productFlavors,
            mergedManifest = mergedManifest,
            sourceManifestFiles = sourceManifestFiles,
            sourceManifestPaths = sourceManifestPaths,
            javaSourceDirectories = javaSourceDirectories,
            resourceDirectories = resourceDirectories,
            apkDirectory = apkDirectory,
            applicationId = applicationId
        )
    }

    private fun singletonArtifact(className: String, classLoader: ClassLoader): Any {
        val artifactClass = try {
            Class.forName(className, true, classLoader)
        } catch (exception: ReflectiveOperationException) {
            throw GradleException("Unable to load AGP public artifact '$className'", exception)
        }
        return try {
            artifactClass.getField("INSTANCE").get(null)
                ?: throw GradleException("AGP artifact '$className' INSTANCE was null")
        } catch (exception: ReflectiveOperationException) {
            throw GradleException("Unable to access AGP public artifact '$className'.INSTANCE", exception)
        }
    }


    fun sourceDirectoriesProvider(sources: Any, sourceKind: String): Provider<*> {
        val sourceDirectories = readProperty(sources, sourceKind)
            ?: throw GradleException("AGP source '$sourceKind' is not available")
        return readProperty(sourceDirectories, "all") as? Provider<*>
            ?: throw GradleException(
                "AGP source '$sourceKind' does not expose its public all-directories provider"
            )
    }

    fun readProperty(target: Any, property: String): Any? {
        val suffix = property.replaceFirstChar { it.uppercase() }
        val getter = target.javaClass.methods.firstOrNull {
            it.name == "get$suffix" && it.parameterCount == 0
        } ?: target.javaClass.methods.firstOrNull {
            it.name == "is$suffix" && it.parameterCount == 0
        } ?: throw GradleException(
            "AGP public property '$property' was not found on ${target.javaClass.name}"
        )
        return invokeSafely(target, getter, "property '$property'")
    }

    fun invokeNoArg(target: Any, methodName: String): Any {
        val method = target.javaClass.methods.firstOrNull {
            it.name == methodName && it.parameterCount == 0
        } ?: throw GradleException(
            "AGP public method '$methodName()' was not found on ${target.javaClass.name}"
        )
        return invokeSafely(target, method, "method '$methodName()'")
            ?: throw GradleException("AGP public method '$methodName()' returned null")
    }

    fun invokeOneArg(target: Any, methodName: String, argument: Any): Any {
        val method = target.javaClass.methods.firstOrNull {
            it.name == methodName &&
                it.parameterCount == 1 &&
                it.parameterTypes[0].isAssignableFrom(argument.javaClass)
        } ?: throw GradleException(
            "AGP public method '$methodName(${argument.javaClass.name})' was not found on ${target.javaClass.name}"
        )
        return invokeSafely(target, method, "method '$methodName'", argument)
            ?: throw GradleException("AGP public method '$methodName' returned null")
    }

    private fun invokeSafely(target: Any, method: java.lang.reflect.Method, description: String, vararg arguments: Any): Any? {
        try {
            return method.invoke(target, *arguments)
        } catch (exception: java.lang.reflect.InvocationTargetException) {
            val cause = exception.targetException ?: exception
            throw GradleException(
                "AGP public $description failed on ${target.javaClass.name}: ${cause.message}",
                cause
            )
        } catch (exception: ReflectiveOperationException) {
            throw GradleException(
                "Unable to invoke AGP public $description on ${target.javaClass.name}: ${exception.message}",
                exception
            )
        }
    }
}
