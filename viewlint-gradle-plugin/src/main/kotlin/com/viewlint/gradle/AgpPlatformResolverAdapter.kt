package com.viewlint.gradle

import com.viewlint.core.MetadataField
import com.viewlint.core.PlatformContext
import com.viewlint.core.ResolutionSource
import org.gradle.api.Project

interface AgpPlatformResolverAdapter {
    fun resolve(project: Project): PlatformContext?
}

class DefaultAgpPlatformResolverAdapter : AgpPlatformResolverAdapter {

    override fun resolve(project: Project): PlatformContext? {
        return try {
            val androidExt = project.extensions.findByName("android") ?: return null

            var targetSdkVal: Int? = null
            var compileSdkVal: Int? = null

            // Extract targetSdkVersion from defaultConfig or extension
            try {
                val defaultConfig = invokeMethod(androidExt, "getDefaultConfig")
                if (defaultConfig != null) {
                    val targetSdkObj = invokeMethod(defaultConfig, "getTargetSdkVersion")
                    targetSdkVal = extractSdkValue(targetSdkObj)
                }
            } catch (_: Exception) {
            }

            if (targetSdkVal == null) {
                try {
                    val targetSdkObj = invokeMethod(androidExt, "getTargetSdkVersion")
                    targetSdkVal = extractSdkValue(targetSdkObj)
                } catch (_: Exception) {
                }
            }

            // Extract compileSdkVersion
            try {
                val compileSdkObj = invokeMethod(androidExt, "getCompileSdkVersion")
                compileSdkVal = extractSdkValue(compileSdkObj)
            } catch (_: Exception) {
            }

            if (targetSdkVal == null && compileSdkVal == null) {
                return null
            }

            PlatformContext(
                targetSdk = if (targetSdkVal != null) MetadataField(targetSdkVal, ResolutionSource.AGP_VARIANT) else MetadataField(),
                compileSdk = if (compileSdkVal != null) MetadataField(compileSdkVal, ResolutionSource.AGP_VARIANT) else MetadataField()
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSdkValue(sdkObj: Any?): Int? {
        if (sdkObj == null) return null
        if (sdkObj is Int) return sdkObj

        // If ApiVersion instance, try getApiLevel()
        try {
            val getApiLevel = sdkObj.javaClass.methods.firstOrNull { it.name == "getApiLevel" }
            if (getApiLevel != null) {
                val level = getApiLevel.invoke(sdkObj)
                if (level is Int && level > 0) return level
            }
        } catch (_: Exception) {
        }

        // Fallback to string parsing (handles "android-36", "Baklava", "36")
        val str = sdkObj.toString().removePrefix("android-")
        return PlatformContext.parseTargetSdkVersion(str)
    }

    private fun invokeMethod(target: Any, methodName: String): Any? {
        val method = target.javaClass.methods.firstOrNull { it.name == methodName && it.parameterCount == 0 }
            ?: return null
        return method.invoke(target)
    }
}
