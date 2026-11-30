package com.viewlint.analyzer

import com.viewlint.core.Confidence
import com.viewlint.core.PlatformContext
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule
import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

class ResizabilityCompatibilityAnalyzer : ViewlintRule {

    override val id = "FF011"

    override val description =
        "Detects explicit non-resizable activity declarations in AndroidManifest.xml"

    override fun analyze(
        context: ViewlintContext
    ): List<ViewlintFinding> {
        return context.manifests.flatMap { path ->
            val manifestFile = path.toFile()
            val platformCtx = if (context.platformContext.targetSdk.value != null) {
                context.platformContext
            } else {
                ManifestPlatformResolver.resolve(manifestFile)
            }
            analyze(manifestFile, platformCtx)
        }
    }

    fun analyze(manifest: File, platformContext: PlatformContext? = null): List<ViewlintFinding> {
        if (!manifest.exists() || !manifest.isFile) return emptyList()

        val manifestResolved = ManifestPlatformResolver.resolve(manifest)
        val platformCtx = platformContext?.let { ctx ->
            PlatformContext(
                targetSdk = if (ctx.targetSdk.value != null) ctx.targetSdk else manifestResolved.targetSdk,
                compileSdk = if (ctx.compileSdk.value != null) ctx.compileSdk else manifestResolved.compileSdk,
                isGame = if (ctx.isGame.value != null) ctx.isGame else manifestResolved.isGame,
                compatibilityOptOut = if (ctx.compatibilityOptOut.value != null) ctx.compatibilityOptOut else manifestResolved.compatibilityOptOut
            )
        } ?: manifestResolved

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

            val document = factory.newDocumentBuilder().parse(manifest)
            val applications = document.getElementsByTagName("application")
            val appNode = if (applications.length > 0) applications.item(0) else null
            val appElement = appNode as? org.w3c.dom.Element
            val appOptOut = ManifestPlatformResolver.extractProperty(
                appElement,
                ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
            )
            val globalOptOut = platformCtx.compatibilityOptOut.value ?: appOptOut
            val appResizeAttr = extractAttribute(appNode, "resizeableActivity")

            val activities = document.getElementsByTagName("activity")

            buildList {
                for (index in 0 until activities.length) {
                    val activity = activities.item(index)
                    val activityElement = activity as? org.w3c.dom.Element
                    val activityOptOut = ManifestPlatformResolver.extractProperty(
                        activityElement,
                        ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
                    ) ?: globalOptOut

                    val ignoredOnLargeScreens = platformCtx.isResizabilityIgnoredOnLargeScreens(activityOptOut)

                    val activityResizeAttr = extractAttribute(activity, "resizeableActivity")
                    val isExplicitlyFalse = activityResizeAttr?.equals("false", ignoreCase = true) == true ||
                        (activityResizeAttr == null && appResizeAttr?.equals("false", ignoreCase = true) == true)

                    if (isExplicitlyFalse) {
                        val name = extractAttribute(activity, "name") ?: "Unknown activity"
                        val evidenceAttr = if (activityResizeAttr != null) {
                            "android:resizeableActivity=\"$activityResizeAttr\""
                        } else {
                            "android:resizeableActivity=\"$appResizeAttr\" (application)"
                        }

                        if (ignoredOnLargeScreens) {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity resizability restriction is ignored on large displays",
                                    message = "$name explicitly disables window resizability ('$evidenceAttr'). On Android 16+ (API 36+), this restriction is ignored by the OS on displays with smallest width >= 600dp, but prevents multi-window mode on compact screens (<600dp).",
                                    severity = Severity.INFO,
                                    confidence = Confidence.HIGH,
                                    file = manifest.path,
                                    evidence = evidenceAttr,
                                    remediation = "Remove resizeableActivity=\"false\" or set resizeableActivity=\"true\" to enable multi-window, split-screen, and desktop windowing across all device form factors."
                                )
                            )
                        } else {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity window resizability is disabled",
                                    message = "$name explicitly disables window resizability ('$evidenceAttr'). This prevents multi-window and split-screen mode.",
                                    severity = Severity.WARNING,
                                    confidence = Confidence.HIGH,
                                    file = manifest.path,
                                    evidence = evidenceAttr,
                                    remediation = "Set android:resizeableActivity=\"true\" or remove the attribute to allow activity resizability in multi-window and desktop windowing environments. Note that for apps targeting Android 16 (API 36) or higher, non-resizable declarations are ignored on displays with smallest width >= 600dp unless opted out."
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            listOf(
                ViewlintFinding(
                    ruleId = id,
                    title = "Failed to parse AndroidManifest.xml",
                    message = "Could not parse manifest at ${manifest.path}: ${e.message}",
                    severity = Severity.ERROR,
                    confidence = Confidence.HIGH,
                    file = manifest.path,
                    evidence = e.message ?: "XML parsing exception",
                    remediation = "Ensure AndroidManifest.xml is well-formed XML."
                )
            )
        }
    }

    private fun extractAttribute(node: org.w3c.dom.Node?, attrName: String): String? {
        if (node == null) return null
        return node.attributes
            ?.getNamedItemNS("http://schemas.android.com/apk/res/android", attrName)
            ?.nodeValue
    }
}
