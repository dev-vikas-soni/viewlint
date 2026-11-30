package com.viewlint.analyzer

import com.viewlint.core.MetadataField
import com.viewlint.core.PlatformContext
import com.viewlint.core.ResolutionSource
import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

object ManifestPlatformResolver {

    const val PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY =
        "android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY"

    fun resolve(manifestFile: File): PlatformContext {
        if (!manifestFile.exists() || !manifestFile.isFile) {
            return PlatformContext()
        }

        return try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                try {
                    setFeature(
                        "http://apache.org/xml/features/disallow-doctype-decl",
                        true
                    )
                } catch (_: Exception) {
                }
                try {
                    setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
                } catch (_: Exception) {
                }
                try {
                    setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
                } catch (_: Exception) {
                }
            }

            val document = factory.newDocumentBuilder().parse(manifestFile)

            // Extract targetSdkVersion and compileSdkVersion
            var targetSdkVal: Int? = null
            var compileSdkVal: Int? = null

            val usesSdkNodes = document.getElementsByTagName("uses-sdk")
            if (usesSdkNodes.length > 0) {
                val node = usesSdkNodes.item(0)
                val targetStr = extractAndroidAttribute(node, "targetSdkVersion")
                targetSdkVal = PlatformContext.parseTargetSdkVersion(targetStr)

                val compileStr = extractAndroidAttribute(node, "compileSdkVersion")
                compileSdkVal = PlatformContext.parseTargetSdkVersion(compileStr)
            }

            if (compileSdkVal == null) {
                val manifestNode = document.documentElement
                val compileStr = extractAndroidAttribute(manifestNode, "compileSdkVersion")
                compileSdkVal = PlatformContext.parseTargetSdkVersion(compileStr)
            }

            // Extract application-level category (game) and PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY property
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

            // Fallback for opt-out if not specified directly on application tag
            if (optOutVal == null) {
                val propertyNodes = document.getElementsByTagName("property")
                for (i in 0 until propertyNodes.length) {
                    val propNode = propertyNodes.item(i)
                    val name = extractAndroidAttribute(propNode, "name")
                    if (name == PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY) {
                        val valueStr = extractAndroidAttribute(propNode, "value")
                        if (valueStr != null) {
                            optOutVal = valueStr.equals("true", ignoreCase = true)
                            if (optOutVal == true) break
                        }
                    }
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
