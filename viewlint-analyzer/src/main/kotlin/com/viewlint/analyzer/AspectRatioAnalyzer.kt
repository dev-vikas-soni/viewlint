package com.viewlint.analyzer

import com.viewlint.core.Confidence
import com.viewlint.core.PlatformContext
import com.viewlint.core.Severity
import com.viewlint.core.ViewlintContext
import com.viewlint.core.ViewlintFinding
import com.viewlint.core.ViewlintRule
import java.io.File

class AspectRatioAnalyzer : ViewlintRule {

    override val id = "FF002"

    override val description =
        "Detects explicit activity aspect ratio restrictions in AndroidManifest.xml"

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
            // Merge manifest-derived isGame and optOut if external ctx left them unresolved
            PlatformContext(
                targetSdk = if (ctx.targetSdk.value != null) ctx.targetSdk else manifestResolved.targetSdk,
                compileSdk = if (ctx.compileSdk.value != null) ctx.compileSdk else manifestResolved.compileSdk,
                isGame = if (ctx.isGame.value != null) ctx.isGame else manifestResolved.isGame,
                compatibilityOptOut = if (ctx.compatibilityOptOut.value != null) ctx.compatibilityOptOut else manifestResolved.compatibilityOptOut
            )
        } ?: manifestResolved

        return try {
            val document = SecureXmlParser.parse(manifest)

            val platformDefaultResizeable = platformCtx.platformDefaultResizeable

            val applications = document.getElementsByTagName("application")
            val appNode = if (applications.length > 0) applications.item(0) else null
            val appElement = appNode as? org.w3c.dom.Element
            val appOptOut = ManifestPlatformResolver.extractProperty(
                appElement,
                ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
            )
            val globalOptOut = platformCtx.compatibilityOptOut.value ?: appOptOut

            val globalMaxAspectRatio = extractAttribute(appNode, "maxAspectRatio")
            val globalMinAspectRatio = extractAttribute(appNode, "minAspectRatio")
            val appResizeAttr = extractAttribute(appNode, "resizeableActivity")
            val globalResizeable = appResizeAttr?.toBoolean() ?: platformDefaultResizeable

            val activities = document.getElementsByTagName("activity")

            buildList {
                for (index in 0 until activities.length) {
                    val activity = activities.item(index)
                    val activityElement = activity as? org.w3c.dom.Element
                    val activityOptOut = ManifestPlatformResolver.extractProperty(
                        activityElement,
                        ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
                    ) ?: globalOptOut

                    val ignoredOnLargeScreens = platformCtx.isAspectRatioIgnoredOnLargeScreens(activityOptOut)

                    val activityResizeAttr = extractAttribute(activity, "resizeableActivity")
                    val effectiveResizable = activityResizeAttr?.toBoolean() ?: globalResizeable

                    // If effectiveResizable is true, aspect-ratio attributes are ignored by the Android platform
                    if (effectiveResizable) continue

                    val activityMaxAspect = extractAttribute(activity, "maxAspectRatio")
                    val activityMinAspect = extractAttribute(activity, "minAspectRatio")
                    val maxAspect = activityMaxAspect ?: globalMaxAspectRatio
                    val minAspect = activityMinAspect ?: globalMinAspectRatio
                    val maxAspectLocation = if (activityMaxAspect != null) {
                        ManifestSourceLocator.locateAttribute(manifest, "activity", index, "maxAspectRatio")
                    } else if (globalMaxAspectRatio != null) {
                        ManifestSourceLocator.locateAttribute(manifest, "application", 0, "maxAspectRatio")
                    } else null
                    val minAspectLocation = if (activityMinAspect != null) {
                        ManifestSourceLocator.locateAttribute(manifest, "activity", index, "minAspectRatio")
                    } else if (globalMinAspectRatio != null) {
                        ManifestSourceLocator.locateAttribute(manifest, "application", 0, "minAspectRatio")
                    } else null

                    val name = extractAttribute(activity, "name") ?: "Unknown activity"

                    if (maxAspect != null) {
                        if (ignoredOnLargeScreens) {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity maximum aspect ratio restriction is ignored on large displays",
                                    message = "$name restricts maxAspectRatio to $maxAspect while resizeableActivity is false. On Android 16+ (API 36+), aspect ratio restrictions are ignored by the OS on displays with smallest width >= 600dp, but remain active on compact screens (<600dp).",
                                    severity = Severity.INFO,
                                    confidence = Confidence.HIGH,
                                    file = manifest.path,
                                    evidence = "android:maxAspectRatio=\"$maxAspect\"",
                                    remediation = "Remove maxAspectRatio restrictions and enable resizeableActivity=\"true\" to support foldables, tablets, and multi-window displays."
                                ).withManifestSourceLocation(maxAspectLocation)
                            )
                        } else {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity maximum aspect ratio is restricted",
                                    message = "$name restricts maxAspectRatio to $maxAspect.",
                                    severity = Severity.WARNING,
                                    confidence = Confidence.MEDIUM,
                                    file = manifest.path,
                                    evidence = "android:maxAspectRatio=\"$maxAspect\"",
                                    remediation = "Remove maxAspectRatio restrictions to support ultra-wide foldables, split-screen, and multi-window displays. Note that on Android 16 (API 36), aspect-ratio restrictions are ignored on displays with smallest width >= 600dp unless opted out, but restrictions remain active on compact screens."
                                ).withManifestSourceLocation(maxAspectLocation)
                            )
                        }
                    }

                    if (minAspect != null) {
                        if (ignoredOnLargeScreens) {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity minimum aspect ratio restriction is ignored on large displays",
                                    message = "$name restricts minAspectRatio to $minAspect while resizeableActivity is false. On Android 16+ (API 36+), aspect ratio restrictions are ignored by the OS on displays with smallest width >= 600dp, but remain active on compact screens (<600dp).",
                                    severity = Severity.INFO,
                                    confidence = Confidence.HIGH,
                                    file = manifest.path,
                                    evidence = "android:minAspectRatio=\"$minAspect\"",
                                    remediation = "Remove minAspectRatio restrictions and enable resizeableActivity=\"true\" to ensure compatibility across varied screen proportions."
                                ).withManifestSourceLocation(minAspectLocation)
                            )
                        } else {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity minimum aspect ratio is restricted",
                                    message = "$name restricts minAspectRatio to $minAspect.",
                                    severity = Severity.WARNING,
                                    confidence = Confidence.MEDIUM,
                                    file = manifest.path,
                                    evidence = "android:minAspectRatio=\"$minAspect\"",
                                    remediation = "Remove minAspectRatio restrictions to ensure compatibility across varied screen proportions. Note that on Android 16 (API 36), aspect-ratio restrictions are ignored on displays with smallest width >= 600dp unless opted out, but restrictions remain active on compact screens."
                                ).withManifestSourceLocation(minAspectLocation)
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
