package com.viewlint.analyzer

import com.viewlint.core.MetadataField
import com.viewlint.core.PlatformContext
import com.viewlint.core.ResolutionSource
import java.io.File
import org.w3c.dom.Element

object ManifestPlatformResolver {

    const val PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY =
        "android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"

    fun resolve(manifestFile: File): PlatformContext {
        if (!manifestFile.exists() || !manifestFile.isFile) {
            return PlatformContext()
        }

        return try {
            val document = SecureXmlParser.parse(manifestFile)

            var targetSdkVal: Int? = null
            var compileSdkVal: Int? = null

            val usesSdkNodes = document.getElementsByTagName("uses-sdk")
            if (usesSdkNodes.length > 0) {
                val node = usesSdkNodes.item(0)
                targetSdkVal = PlatformContext.parseTargetSdkVersion(extractAndroidAttribute(node, "targetSdkVersion"))
                compileSdkVal = PlatformContext.parseTargetSdkVersion(extractAndroidAttribute(node, "compileSdkVersion"))
            }

            if (compileSdkVal == null) {
                compileSdkVal = PlatformContext.parseTargetSdkVersion(
                    extractAndroidAttribute(document.documentElement, "compileSdkVersion")
                )
            }

            var isGameVal: Boolean? = null
            var optOutVal: Boolean? = null

            val appNodes = document.getElementsByTagName("application")
            if (appNodes.length > 0) {
                val appNode = appNodes.item(0) as? Element
                if (appNode != null) {
                    val category = extractAndroidAttribute(appNode, "appCategory")
                    if (category != null) {
                        isGameVal = category.equals("game", ignoreCase = true) || category == "0"
                    }
                    optOutVal = extractProperty(appNode, PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY)
                }
            }

            PlatformContext(
                targetSdk = if (targetSdkVal != null) MetadataField(targetSdkVal, ResolutionSource.MANIFEST) else MetadataField(),
                compileSdk = if (compileSdkVal != null) MetadataField(compileSdkVal, ResolutionSource.MANIFEST) else MetadataField(),
                isGame = if (isGameVal != null) MetadataField(isGameVal, ResolutionSource.MANIFEST) else MetadataField(),
                compatibilityOptOut = if (optOutVal != null) MetadataField(optOutVal, ResolutionSource.MANIFEST) else MetadataField()
            )
        } catch (_: Exception) {
            PlatformContext()
        }
    }

    fun extractProperty(element: Element?, propertyName: String): Boolean? {
        if (element == null) return null
        val children = element.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child is Element && child.tagName == "property") {
                val name = extractAndroidAttribute(child, "name")
                if (name == propertyName) {
                    val valueStr = extractAndroidAttribute(child, "value")
                    if (valueStr != null) {
                        return valueStr.equals("true", ignoreCase = true)
                    }
                }
            }
        }
        return null
    }

    fun extractAndroidAttribute(node: org.w3c.dom.Node?, attrName: String): String? {
        if (node == null) return null
        return node.attributes
            ?.getNamedItemNS("http://schemas.android.com/apk/res/android", attrName)
            ?.nodeValue
            ?: (node as? Element)?.getAttribute("android:$attrName")?.takeIf { it.isNotBlank() }
    }
}
