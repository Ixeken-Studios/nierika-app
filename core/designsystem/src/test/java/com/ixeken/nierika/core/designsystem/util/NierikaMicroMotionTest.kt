package com.ixeken.nierika.core.designsystem.util

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.createNierikaTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/**
 * Valida la tabla trigonometrica precalculada de las chispas de Favorito y la resolucion de MicroMotionTokens.
 */
class NierikaMicroMotionTest {

    @Test
    fun favoriteBurstVectorsAreUnitLengthAndBalanced() {
        assertEquals(FAVORITE_BURST_PARTICLE_COUNT * 2, FAVORITE_BURST_UNIT_VECTORS.size)
        var sumX = 0f
        var sumY = 0f
        for (i in 0 until FAVORITE_BURST_PARTICLE_COUNT) {
            val ux = FAVORITE_BURST_UNIT_VECTORS[i * 2]
            val uy = FAVORITE_BURST_UNIT_VECTORS[i * 2 + 1]
            assertEquals(1f, hypot(ux, uy), 1e-4f)
            sumX += ux
            sumY += uy
        }
        assertEquals(0f, sumX, 1e-4f)
        assertEquals(0f, sumY, 1e-4f)
    }

    @Test
    fun createNierikaTokensPopulatesMicroMotionContract() {
        val scheme = darkColorScheme()
        val tokens = createNierikaTokens(colorScheme = scheme, typography = Typography())
        assertEquals(scheme.primary, tokens.microMotion.ocrBeamColor)
        assertEquals(scheme.primary, tokens.microMotion.detentTickColor)
        assertTrue(tokens.microMotion.gridSelectedScale in 0.8f..0.95f)
        assertTrue(tokens.microMotion.peekCardScale < 1f)
        assertTrue(tokens.microMotion.peekCoverScale > 1f)
    }
}
