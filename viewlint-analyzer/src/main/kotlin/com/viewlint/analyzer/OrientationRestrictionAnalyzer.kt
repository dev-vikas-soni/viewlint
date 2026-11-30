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

class OrientationRestrictionAnalyzer : ViewlintRule {

    override val id = "FF001"

    override val description =
        "Detects explicit activity orientation restrictions in AndroidManifest.xml"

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

    private val restrictedOrientations = setOf(
        "portrait",
        "landscape",
        "reversePortrait",
        "reverseLandscape",
        "sensorPortrait",
        "sensorLandscape",
        "locked"
    )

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
            val appElement = if (applications.length > 0) applications.item(0) as? org.w3c.dom.Element else null
            val appOptOut = ManifestPlatformResolver.extractProperty(
                appElement,
                ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
            )

            val activities = document.getElementsByTagName("activity")

            buildList {
                for (index in 0 until activities.length) {
                    val activity = activities.item(index)
                    val activityElement = activity as? org.w3c.dom.Element
                    val activityOptOut = ManifestPlatformResolver.extractProperty(
                        activityElement,
                        ManifestPlatformResolver.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY
                    ) ?: appOptOut

                    val ignoredOnLargeScreens = platformCtx.isOrientationIgnoredOnLargeScreens(activityOptOut)

                    val orientation = activity.attributes
                        ?.getNamedItemNS(
                            "http://schemas.android.com/apk/res/android",
                            "screenOrientation"
                        )
                        ?.nodeValue

                    if (orientation in restrictedOrientations) {
                        val name = activity.attributes
                            ?.getNamedItemNS(
                                "http://schemas.android.com/apk/res/android",
                                "name"
                            )
                            ?.nodeValue ?: "Unknown activity"

                        if (ignoredOnLargeScreens) {
                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity orientation restriction is ignored on large displays",
                                    message = "$name explicitly restricts orientation to '$orientation'. On Android 16+ (API 36+), this restriction is ignored by the OS on displays with smallest width >= 600dp, but remains active on compact screens (<600dp).",
                                    severity = Severity.INFO,
                                    confidence = Confidence.HIGH,
                                    file = manifest.path,
                                    evidence = "android:screenOrientation=\"$orientation\"",
                                    remediation = "Remove fixed orientation restrictions to build adaptive layouts for all form factors. On Android 16+ (API 36+), orientation restrictions are ignored on displays with smallest width >= 600dp, but remain effective on compact screens."
                                )
                            )
                        } else {
                            val remediationText = if (platformCtx.targetSdk.value == 36 && (activityOptOut == true || platformCtx.compatibilityOptOut.value == true)) {
                                "Review whether this restriction is necessary. Although PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY temporarily keeps orientation restrictions active on API 36, this opt-out capability is eliminated on Android 17 (API 37+)."
                            } else {
                                "Review whether this restriction is necessary. Explicit orientation restrictions can degrade user experience on foldables, tablets, and multi-window environments."
                            }

                            add(
                                ViewlintFinding(
                                    ruleId = id,
                                    title = "Activity orientation is restricted",
                                    message = "$name explicitly restricts orientation to '$orientation'.",
                                    severity = Severity.WARNING,
                                    confidence = Confidence.MEDIUM,
                                    file = manifest.path,
                                    evidence = "android:screenOrientation=\"$orientation\"",
                                    remediation = remediationText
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
}
