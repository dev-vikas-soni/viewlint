package com.viewlint.gradle

import org.gradle.api.GradleException
import org.gradle.api.provider.Provider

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
internal object AgpVariantAdapter {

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
