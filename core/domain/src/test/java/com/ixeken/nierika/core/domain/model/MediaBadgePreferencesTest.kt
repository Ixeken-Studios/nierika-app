package com.ixeken.nierika.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas unitarias de mapeo seguro y valores predeterminados para MediaBadgePreferences.
 */
class MediaBadgePreferencesTest {

    @Test
    fun `fromStorage maps valid badge styles and falls back to BLUR`() {
        assertEquals(MediaBadgeStyle.BLUR, MediaBadgeStyle.fromStorage("BLUR"))
        assertEquals(MediaBadgeStyle.SOLID_M3E, MediaBadgeStyle.fromStorage("SOLID_M3E"))
        assertEquals(MediaBadgeStyle.MINIMAL, MediaBadgeStyle.fromStorage("MINIMAL"))
        assertEquals(MediaBadgeStyle.BLUR, MediaBadgeStyle.fromStorage(null))
        assertEquals(MediaBadgeStyle.BLUR, MediaBadgeStyle.fromStorage("UNKNOWN"))
    }

    @Test
    fun `fromStorage maps valid badge sizes and falls back to SMALL`() {
        assertEquals(MediaBadgeSize.SMALL, MediaBadgeSize.fromStorage("SMALL"))
        assertEquals(MediaBadgeSize.MEDIUM, MediaBadgeSize.fromStorage("MEDIUM"))
        assertEquals(MediaBadgeSize.LARGE, MediaBadgeSize.fromStorage("LARGE"))
        assertEquals(MediaBadgeSize.SMALL, MediaBadgeSize.fromStorage(null))
        assertEquals(MediaBadgeSize.SMALL, MediaBadgeSize.fromStorage("INVALID"))
    }

    @Test
    fun `fromStorage maps corners and preserves explicit fallback`() {
        assertEquals(
            MediaBadgeCorner.TOP_START,
            MediaBadgeCorner.fromStorage("TOP_START", MediaBadgeCorner.BOTTOM_END)
        )
        assertEquals(
            MediaBadgeCorner.TOP_END,
            MediaBadgeCorner.fromStorage("TOP_END", MediaBadgeCorner.BOTTOM_START)
        )
        assertEquals(
            MediaBadgeCorner.BOTTOM_START,
            MediaBadgeCorner.fromStorage(null, MediaBadgeCorner.BOTTOM_START)
        )
        assertEquals(
            MediaBadgeCorner.TOP_END,
            MediaBadgeCorner.fromStorage("UNKNOWN", MediaBadgeCorner.TOP_END)
        )
    }

    @Test
    fun `default display preserves distinct corners and small blur`() {
        val display = MediaBadgeDisplay()
        assertEquals(MediaBadgeStyle.BLUR, display.style)
        assertEquals(MediaBadgeSize.SMALL, display.size)
        assertEquals(MediaBadgeCorner.BOTTOM_START, display.mediaTypeCorner)
        assertEquals(MediaBadgeCorner.BOTTOM_END, display.favoriteCorner)
        assertEquals(MediaBadgeCorner.TOP_END, display.trashDaysCorner)
    }
}
