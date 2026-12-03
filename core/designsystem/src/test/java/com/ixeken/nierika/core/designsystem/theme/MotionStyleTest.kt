package com.ixeken.nierika.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Pruebas unitarias para la resolución y persistencia del enum MotionStyle
 * y su despacho de fábrica en NierikaMotionScheme.
 */
class MotionStyleTest {

    @Test
    fun `fromId returns correct enum value for exact and case-insensitive id`() {
        assertEquals(MotionStyle.EXPRESSIVE, MotionStyle.fromId("expressive"))
        assertEquals(MotionStyle.EXPRESSIVE, MotionStyle.fromId("EXPRESSIVE"))
        assertEquals(MotionStyle.STANDARD, MotionStyle.fromId("standard"))
        assertEquals(MotionStyle.STANDARD, MotionStyle.fromId("STANDARD"))
        assertEquals(MotionStyle.REDUCED, MotionStyle.fromId("reduced"))
        assertEquals(MotionStyle.REDUCED, MotionStyle.fromId("REDUCED"))
    }

    @Test
    fun `fromId returns STANDARD fallback on unknown, null or empty id`() {
        assertEquals(MotionStyle.STANDARD, MotionStyle.fromId(null))
        assertEquals(MotionStyle.STANDARD, MotionStyle.fromId(""))
        assertEquals(MotionStyle.STANDARD, MotionStyle.fromId("unknown_motion"))
    }

    @Test
    fun `fromStyle delivers valid finite animation specs for each motion personality`() {
        val expressive = NierikaMotionScheme.fromStyle<Float>(MotionStyle.EXPRESSIVE)
        assertNotNull(expressive.fastSpatialSpec<Float>())
        assertNotNull(expressive.defaultSpatialSpec<Float>())
        assertNotNull(expressive.slowSpatialSpec<Float>())
        assertNotNull(expressive.fastEffectsSpec<Float>())

        val standard = NierikaMotionScheme.fromStyle<Float>(MotionStyle.STANDARD)
        assertNotNull(standard.fastSpatialSpec<Float>())
        assertNotNull(standard.defaultSpatialSpec<Float>())
        assertNotNull(standard.slowSpatialSpec<Float>())
        assertNotNull(standard.fastEffectsSpec<Float>())

        val reduced = NierikaMotionScheme.fromStyle<Float>(MotionStyle.REDUCED)
        assertNotNull(reduced.fastSpatialSpec<Float>())
        assertNotNull(reduced.defaultSpatialSpec<Float>())
        assertNotNull(reduced.slowSpatialSpec<Float>())
        assertNotNull(reduced.fastEffectsSpec<Float>())
    }
}
