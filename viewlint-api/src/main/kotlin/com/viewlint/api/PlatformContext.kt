package com.viewlint.api

data class PlatformContext(
    val targetSdk: MetadataField<Int> = MetadataField(),
    val compileSdk: MetadataField<Int> = MetadataField(),
    val isGame: MetadataField<Boolean> = MetadataField(),
    val compatibilityOptOut: MetadataField<Boolean> = MetadataField()
) {

    /**
     * Determines whether orientation restrictions (e.g. screenOrientation) are ignored by the OS
     * on displays with smallest width >= 600dp.
     *
     * @param activityOptOut Optional activity-level PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY opt-out override.
     */
    fun isOrientationIgnoredOnLargeScreens(activityOptOut: Boolean? = null): Boolean {
        val sdk = targetSdk.value ?: return false
        if (sdk < 36) return false
        if (isGame.value == true) return false
        val effectiveOptOut = activityOptOut ?: compatibilityOptOut.value
        if (sdk == 36 && effectiveOptOut == true) return false
        // For API 37+, temporary compatibility opt-out is removed by the platform
        return true
    }

    /**
     * Determines whether aspect-ratio restrictions (maxAspectRatio, minAspectRatio) are ignored by the OS
     * on displays with smallest width >= 600dp.
     */
    fun isAspectRatioIgnoredOnLargeScreens(activityOptOut: Boolean? = null): Boolean {
        return isOrientationIgnoredOnLargeScreens(activityOptOut)
    }

    /**
     * Determines whether window resizability restrictions (resizeableActivity="false") are ignored by the OS
     * on displays with smallest width >= 600dp.
     */
    fun isResizabilityIgnoredOnLargeScreens(activityOptOut: Boolean? = null): Boolean {
        return isOrientationIgnoredOnLargeScreens(activityOptOut)
    }

    /**
     * Platform default for resizeableActivity when omitted from manifest attributes.
     * Apps targeting API 24 (Android 7.0) or higher default to true.
     * Apps targeting below API 24 default to false.
     * When targetSdkVersion is unresolved/missing, conservatively default to false to ensure potential restrictions are audited.
     */
    val platformDefaultResizeable: Boolean
        get() = when {
            targetSdk.value != null -> targetSdk.value >= 24
            else -> false
        }

    companion object {
        fun parseTargetSdkVersion(targetSdkStr: String?): Int? {
            if (targetSdkStr == null) return null
            val trimmed = targetSdkStr.trim()
            return trimmed.toIntOrNull() ?: when (trimmed.uppercase()) {
                "BAKLAVA" -> 36
                "VANILLA_ICE_CREAM" -> 35
                "UPSIDE_DOWN_CAKE" -> 34
                "TIRAMISU" -> 33
                "S", "SV2" -> 31
                "R" -> 30
                "Q" -> 29
                "P" -> 28
                "O", "OMR1" -> 26
                "N", "NMR1" -> 24
                else -> null
            }
        }
    }
}
