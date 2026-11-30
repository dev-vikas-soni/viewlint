package com.viewlint.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformContextTest {

    @Test
    fun `parses integer and codename target sdk versions`() {
        assertEquals(36, PlatformContext.parseTargetSdkVersion("36"))
        assertEquals(36, PlatformContext.parseTargetSdkVersion("Baklava"))
        assertEquals(35, PlatformContext.parseTargetSdkVersion("VANILLA_ICE_CREAM"))
        assertEquals(34, PlatformContext.parseTargetSdkVersion("UPSIDE_DOWN_CAKE"))
        assertEquals(24, PlatformContext.parseTargetSdkVersion("N"))
        assertNull(PlatformContext.parseTargetSdkVersion("UNKNOWN_VERSION"))
        assertNull(PlatformContext.parseTargetSdkVersion(null))
    }

    @Test
    fun `unresolved target sdk returns false for large screen override`() {
        val context = PlatformContext()
        assertFalse(context.isOrientationIgnoredOnLargeScreens())
        assertFalse(context.isAspectRatioIgnoredOnLargeScreens())
        assertFalse(context.isResizabilityIgnoredOnLargeScreens())
        assertFalse(context.platformDefaultResizeable)
    }

    @Test
    fun `target sdk 35 honors restrictions on all screen sizes`() {
        val context = PlatformContext(
            targetSdk = MetadataField(35, ResolutionSource.MANIFEST)
        )
        assertFalse(context.isOrientationIgnoredOnLargeScreens())
        assertTrue(context.platformDefaultResizeable)
    }

    @Test
    fun `target sdk 36 overrides restrictions on large screens unless game or opted out`() {
        val defaultContext = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.MANIFEST)
        )
        assertTrue(defaultContext.isOrientationIgnoredOnLargeScreens())

        val gameContext = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.MANIFEST),
            isGame = MetadataField(true, ResolutionSource.MANIFEST)
        )
        assertFalse(gameContext.isOrientationIgnoredOnLargeScreens())

        val optOutContext = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.MANIFEST),
            compatibilityOptOut = MetadataField(true, ResolutionSource.MANIFEST)
        )
        assertFalse(optOutContext.isOrientationIgnoredOnLargeScreens())
    }

    @Test
    fun `target sdk 37 ignores temporary compatibility opt-out on large screens`() {
        val optOutContextApi37 = PlatformContext(
            targetSdk = MetadataField(37, ResolutionSource.AGP_VARIANT),
            compatibilityOptOut = MetadataField(true, ResolutionSource.MANIFEST)
        )
        // In API 37, temporary opt-out is removed by the platform
        assertTrue(optOutContextApi37.isOrientationIgnoredOnLargeScreens())

        val gameContextApi37 = PlatformContext(
            targetSdk = MetadataField(37, ResolutionSource.AGP_VARIANT),
            isGame = MetadataField(true, ResolutionSource.MANIFEST)
        )
        // Games remain an exception in API 37
        assertFalse(gameContextApi37.isOrientationIgnoredOnLargeScreens())
    }

    @Test
    fun `platform default resizeable is false for sdk below 24`() {
        val context23 = PlatformContext(
            targetSdk = MetadataField(23, ResolutionSource.MANIFEST)
        )
        assertFalse(context23.platformDefaultResizeable)
    }

    @Test
    fun `activity level opt out overrides application level opt out on SDK 36`() {
        val globalOptOutContext = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.AGP_VARIANT),
            compatibilityOptOut = MetadataField(true, ResolutionSource.MANIFEST)
        )
        // Activity explicitly disables opt-out -> restriction IS ignored on large screens
        assertTrue(globalOptOutContext.isOrientationIgnoredOnLargeScreens(activityOptOut = false))

        val globalNoOptOutContext = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.AGP_VARIANT),
            compatibilityOptOut = MetadataField(false, ResolutionSource.MANIFEST)
        )
        // Activity explicitly enables opt-out -> restriction is NOT ignored on large screens
        assertFalse(globalNoOptOutContext.isOrientationIgnoredOnLargeScreens(activityOptOut = true))
    }

    @Test
    fun `aspect ratio and resizability helpers follow orientation rules`() {
        val context36 = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.AGP_VARIANT)
        )
        assertTrue(context36.isAspectRatioIgnoredOnLargeScreens())
        assertTrue(context36.isResizabilityIgnoredOnLargeScreens())

        val context36OptOut = PlatformContext(
            targetSdk = MetadataField(36, ResolutionSource.AGP_VARIANT),
            compatibilityOptOut = MetadataField(true, ResolutionSource.MANIFEST)
        )
        assertFalse(context36OptOut.isAspectRatioIgnoredOnLargeScreens())
        assertFalse(context36OptOut.isResizabilityIgnoredOnLargeScreens())
    }
}
