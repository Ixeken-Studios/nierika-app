package com.ixeken.nierika.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrubbingPrecisionTest {

    @Test
    fun resolveTierReturnsHiSpeedForSmallVerticalOffsets() {
        val tier = resolveScrubbingTier(verticalOffsetPx = -20f, density = 2.5f)
        assertEquals(ScrubbingPrecisionTier.HI_SPEED, tier)
    }

    @Test
    fun resolveTierReturnsHalfSpeedBetweenFortyAndEightyDp() {
        val tier = resolveScrubbingTier(verticalOffsetPx = -125f, density = 2.5f)
        assertEquals(ScrubbingPrecisionTier.HALF_SPEED, tier)
    }

    @Test
    fun resolveTierReturnsQuarterSpeedBetweenEightyAndOneHundredTwentyDp() {
        val tier = resolveScrubbingTier(verticalOffsetPx = -225f, density = 2.5f)
        assertEquals(ScrubbingPrecisionTier.QUARTER_SPEED, tier)
    }

    @Test
    fun resolveTierReturnsFineAboveOneHundredTwentyDp() {
        val tier = resolveScrubbingTier(verticalOffsetPx = -350f, density = 2.5f)
        assertEquals(ScrubbingPrecisionTier.FINE, tier)
    }

    @Test
    fun formatHighPrecisionTimeFormatsMinutesSecondsAndHundredths() {
        val formatted = formatHighPrecisionTime(positionMs = 32370L)
        assertEquals("00:32.37", formatted)
    }

    @Test
    fun formatHighPrecisionTimeFormatsHoursWhenExceedingOneHour() {
        val formatted = formatHighPrecisionTime(positionMs = 3661050L)
        assertEquals("01:01:01.05", formatted)
    }
}
