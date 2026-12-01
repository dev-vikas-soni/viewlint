package com.viewlint.core

/**
 * Holds parsed source inputs for the lifetime of one ViewlintEngine analysis.
 *
 * The scope is thread-local and is always cleared when the outer analysis completes,
 * so cached parse trees cannot leak into later Gradle invocations or retain project files.
 * Direct analyzer calls outside an engine scope continue to parse normally.
 */
object AnalysisScope {

    private val values = ThreadLocal<MutableMap<String, Any>?>()

    fun <T> withScope(block: () -> T): T {
        if (values.get() != null) return block()

        values.set(mutableMapOf())
        return try {
            block()
        } finally {
            values.remove()
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> getOrCompute(namespace: String, normalizedPath: String, compute: () -> T): T {
        val current = values.get() ?: return compute()
        val key = "$namespace:$normalizedPath"
        return current.getOrPut(key, compute) as T
    }
}
