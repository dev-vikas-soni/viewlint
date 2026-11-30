package com.viewlint.core.validation

import java.util.Locale

enum class AdaptiveScenario {
    PHONE,
    TABLET,
    FOLDABLE_FOLDED,
    FOLDABLE_UNFOLDED,
    LANDSCAPE,
    SPLIT_SCREEN,
    RESIZABLE_WINDOW,
    CUSTOM
}

enum class DevicePosture {
    FOLDED,
    HALF_OPENED,
    FLAT,
    UNKNOWN
}

data class AdaptiveTestProfile(
    val id: String,
    val name: String,
    val widthDp: Int,
    val heightDp: Int,
    val scenario: AdaptiveScenario,
    val posture: DevicePosture = DevicePosture.UNKNOWN,
    val description: String = ""
) {
    init {
        require(id.isNotBlank()) { "Profile ID cannot be blank" }
        require(name.isNotBlank()) { "Profile name cannot be blank" }
        require(widthDp > 0) { "Width Dp must be positive, got $widthDp" }
        require(heightDp > 0) { "Height Dp must be positive, got $heightDp" }
    }
}

object AdaptiveTestProfiles {
    val COMPACT_PHONE = AdaptiveTestProfile(
        id = "compact-phone",
        name = "Compact Phone",
        widthDp = 360,
        heightDp = 800,
        scenario = AdaptiveScenario.PHONE,
        posture = DevicePosture.UNKNOWN,
        description = "Compact phone in portrait orientation"
    )

    val LARGE_PHONE = AdaptiveTestProfile(
        id = "large-phone",
        name = "Large Phone",
        widthDp = 412,
        heightDp = 915,
        scenario = AdaptiveScenario.PHONE,
        posture = DevicePosture.UNKNOWN,
        description = "Large phone in portrait orientation"
    )

    val COMPACT_LANDSCAPE = AdaptiveTestProfile(
        id = "compact-landscape",
        name = "Compact Landscape",
        widthDp = 640,
        heightDp = 360,
        scenario = AdaptiveScenario.LANDSCAPE,
        posture = DevicePosture.UNKNOWN,
        description = "Compact device in landscape orientation"
    )

    val MEDIUM_WINDOW = AdaptiveTestProfile(
        id = "medium-window",
        name = "Medium Window",
        widthDp = 700,
        heightDp = 900,
        scenario = AdaptiveScenario.RESIZABLE_WINDOW,
        posture = DevicePosture.UNKNOWN,
        description = "Medium window class (tablet or multi-window)"
    )

    val EXPANDED_TABLET = AdaptiveTestProfile(
        id = "expanded-tablet",
        name = "Expanded Tablet",
        widthDp = 840,
        heightDp = 1100,
        scenario = AdaptiveScenario.TABLET,
        posture = DevicePosture.FLAT,
        description = "Expanded tablet in portrait orientation"
    )

    val LARGE_TABLET = AdaptiveTestProfile(
        id = "large-tablet",
        name = "Large Tablet",
        widthDp = 1024,
        heightDp = 1366,
        scenario = AdaptiveScenario.TABLET,
        posture = DevicePosture.FLAT,
        description = "Large tablet device"
    )

    val FOLDABLE_FOLDED = AdaptiveTestProfile(
        id = "foldable-folded",
        name = "Foldable Folded",
        widthDp = 400,
        heightDp = 850,
        scenario = AdaptiveScenario.FOLDABLE_FOLDED,
        posture = DevicePosture.FOLDED,
        description = "Foldable device in folded outer display state"
    )

    val FOLDABLE_UNFOLDED = AdaptiveTestProfile(
        id = "foldable-unfolded",
        name = "Foldable Unfolded",
        widthDp = 840,
        heightDp = 900,
        scenario = AdaptiveScenario.FOLDABLE_UNFOLDED,
        posture = DevicePosture.FLAT,
        description = "Foldable device in unfolded inner display state"
    )

    val SPLIT_SCREEN = AdaptiveTestProfile(
        id = "split-screen",
        name = "Split-Screen",
        widthDp = 560,
        heightDp = 800,
        scenario = AdaptiveScenario.SPLIT_SCREEN,
        posture = DevicePosture.UNKNOWN,
        description = "Split-screen multi-window configuration"
    )

    fun defaultProfiles(): List<AdaptiveTestProfile> = listOf(
        COMPACT_PHONE,
        LARGE_PHONE,
        COMPACT_LANDSCAPE,
        MEDIUM_WINDOW,
        EXPANDED_TABLET,
        LARGE_TABLET,
        FOLDABLE_FOLDED,
        FOLDABLE_UNFOLDED,
        SPLIT_SCREEN
    ).sortedBy { it.id }

    fun validateProfiles(profiles: List<AdaptiveTestProfile>): List<String> {
        val errors = mutableListOf<String>()
        val seenIds = mutableSetOf<String>()
        for (profile in profiles) {
            if (!seenIds.add(profile.id)) {
                errors.add("Duplicate profile ID detected: '${profile.id}'")
            }
            if (profile.widthDp <= 0 || profile.heightDp <= 0) {
                errors.add("Profile '${profile.id}' has invalid dimensions: ${profile.widthDp}x${profile.heightDp}")
            }
        }
        return errors
    }

    fun toJson(profiles: List<AdaptiveTestProfile>): String {
        val sb = StringBuilder()
        sb.append("[\n")
        val sorted = profiles.sortedBy { it.id }
        sorted.forEachIndexed { index, p ->
            sb.append("  {\n")
            sb.append("    \"id\": \"${escapeJson(p.id)}\",\n")
            sb.append("    \"name\": \"${escapeJson(p.name)}\",\n")
            sb.append("    \"widthDp\": ${p.widthDp},\n")
            sb.append("    \"heightDp\": ${p.heightDp},\n")
            sb.append("    \"scenario\": \"${p.scenario}\",\n")
            sb.append("    \"posture\": \"${p.posture}\",\n")
            sb.append("    \"description\": \"${escapeJson(p.description)}\"\n")
            sb.append("  }")
            if (index < sorted.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("]\n")
        return sb.toString()
    }

    private fun escapeJson(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }
}
