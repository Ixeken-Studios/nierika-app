package com.ixeken.nierika.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class PaletteStyleTest {

    @Test
    fun `fromId returns correct enum value for exact and case-insensitive id`() {
        assertEquals(PaletteStyle.TONAL_SPOT, PaletteStyle.fromId("tonal_spot"))
        assertEquals(PaletteStyle.EXPRESSIVE, PaletteStyle.fromId("EXPRESSIVE"))
        assertEquals(PaletteStyle.FIDELITY, PaletteStyle.fromId("Fidelity"))
        assertEquals(PaletteStyle.MONOCHROME, PaletteStyle.fromId("monochrome"))
        assertEquals(PaletteStyle.MONOCHROME, PaletteStyle.fromId("MONOCHROME"))
    }

    @Test
    fun `fromId returns TONAL_SPOT fallback on unknown, obsolete or empty id`() {
        assertEquals(PaletteStyle.TONAL_SPOT, PaletteStyle.fromId(""))
        assertEquals(PaletteStyle.TONAL_SPOT, PaletteStyle.fromId("unknown_style"))
        assertEquals(PaletteStyle.TONAL_SPOT, PaletteStyle.fromId("vibrant"))
        assertEquals(PaletteStyle.TONAL_SPOT, PaletteStyle.fromId("rainbow"))
    }
}
