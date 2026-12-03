package com.ixeken.nierika.core.domain.model

import com.ixeken.nierika.core.domain.repository.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias para [ThemeMode] y los valores predeterminados iniciales de [UserPreferences].
 */
class ThemeModeTest {

    @Test
    fun `fromStorage maps valid theme modes and falls back to SYSTEM`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("UNKNOWN"))
    }

    @Test
    fun `toExplicitDarkThemeOrNull maps SYSTEM to null and explicit modes to boolean`() {
        assertNull(ThemeMode.SYSTEM.toExplicitDarkThemeOrNull())
        assertEquals(false, ThemeMode.LIGHT.toExplicitDarkThemeOrNull())
        assertEquals(true, ThemeMode.DARK.toExplicitDarkThemeOrNull())
    }

    @Test
    fun `userPreferences defaults match initial onboarding configuration`() {
        val prefs = UserPreferences()
        assertEquals(ThemeMode.SYSTEM, prefs.themeMode)
        assertEquals("dynamic", prefs.selectedThemeId)
        assertTrue(prefs.useDynamicColor)
        assertEquals("expressive", prefs.paletteStyle)
        assertEquals(NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL, prefs.navigationBarStyle)
        assertEquals("standard", prefs.motionStyle)
        assertEquals(ProgressiveGradientMode.BOTH, prefs.progressiveGradientMode)
        assertEquals(0.6f, prefs.blurIntensity, 0.0001f)
        assertEquals(HazePerformanceProfile.DEFAULT, prefs.hazePerformanceProfile)
        assertFalse(prefs.showAppLogoInTopBar)
        assertTrue(prefs.splitHeaderMediaCount)
        assertEquals(AlbumButtonsLocation.TOP, prefs.albumButtonsLocation)
        assertEquals(MediaBadgeStyle.BLUR, prefs.mediaBadgeDisplay.style)
        assertEquals(MediaBadgeSize.SMALL, prefs.mediaBadgeDisplay.size)
        assertEquals(MediaBadgeCorner.BOTTOM_START, prefs.mediaBadgeDisplay.mediaTypeCorner)
        assertEquals(MediaBadgeCorner.BOTTOM_END, prefs.mediaBadgeDisplay.favoriteCorner)
        assertEquals(MediaBadgeCorner.TOP_END, prefs.mediaBadgeDisplay.trashDaysCorner)
        assertFalse(prefs.isDeleteConfirmationEnabled)
        assertTrue(prefs.isThumbnailCarouselEnabled)
        assertEquals(PlayerSliderStyle.SQUIGGLY, prefs.playerSliderStyle)
    }
}
