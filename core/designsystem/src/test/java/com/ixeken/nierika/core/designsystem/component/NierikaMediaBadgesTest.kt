package com.ixeken.nierika.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas unitarias de roles en Connected Badge Group y formateo puro de duraciones.
 */
class NierikaMediaBadgesTest {

    @Test
    fun `resolveConnectedBadgeRole returns SOLO when corner holds one item`() {
        assertEquals(ConnectedBadgeRole.SOLO, resolveConnectedBadgeRole(totalInCorner = 1, indexInCorner = 0))
    }

    @Test
    fun `resolveConnectedBadgeRole returns LEADING and TRAILING for two items`() {
        assertEquals(ConnectedBadgeRole.LEADING, resolveConnectedBadgeRole(totalInCorner = 2, indexInCorner = 0))
        assertEquals(ConnectedBadgeRole.TRAILING, resolveConnectedBadgeRole(totalInCorner = 2, indexInCorner = 1))
    }

    @Test
    fun `resolveConnectedBadgeRole returns LEADING MIDDLE TRAILING for three items`() {
        assertEquals(ConnectedBadgeRole.LEADING, resolveConnectedBadgeRole(totalInCorner = 3, indexInCorner = 0))
        assertEquals(ConnectedBadgeRole.MIDDLE, resolveConnectedBadgeRole(totalInCorner = 3, indexInCorner = 1))
        assertEquals(ConnectedBadgeRole.TRAILING, resolveConnectedBadgeRole(totalInCorner = 3, indexInCorner = 2))
    }

    @Test
    fun `formatMediaDurationText formats seconds minutes and hours cleanly`() {
        assertEquals("", formatMediaDurationText(0L))
        assertEquals("", formatMediaDurationText(-500L))
        assertEquals("0:05", formatMediaDurationText(5_000L))
        assertEquals("0:21", formatMediaDurationText(21_000L))
        assertEquals("1:05", formatMediaDurationText(65_000L))
        assertEquals("1:01:01", formatMediaDurationText(3_661_000L))
    }
}
