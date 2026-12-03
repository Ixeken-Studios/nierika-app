package com.ixeken.nierika.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteSchemeTest {

    @Test
    fun `colorIntToHsl extracts expected hue and saturation from primary colors`() {
        // Red 0xFFFF0000 -> hue 0, sat 1.0
        val (redHue, redSat) = colorIntToHsl(0xFFFF0000.toInt())
        assertEquals(0f, redHue, 1f)
        assertEquals(1.0f, redSat, 0.05f)

        // Green 0xFF00FF00 -> hue 120, sat 1.0
        val (greenHue, greenSat) = colorIntToHsl(0xFF00FF00.toInt())
        assertEquals(120f, greenHue, 1f)
        assertEquals(1.0f, greenSat, 0.05f)

        // Blue 0xFF0000FF -> hue 240, sat 1.0
        val (blueHue, blueSat) = colorIntToHsl(0xFF0000FF.toInt())
        assertEquals(240f, blueHue, 1f)
        assertEquals(1.0f, blueSat, 0.05f)
    }

    @Test
    fun `buildM3ColorScheme generates valid schemes for all 3 palette styles in dark and light mode`() {
        val styles = listOf(
            PaletteStyle.TONAL_SPOT,
            PaletteStyle.EXPRESSIVE,
            PaletteStyle.FIDELITY
        )

        for (style in styles) {
            val darkScheme = buildM3ColorScheme(hue = 265f, saturation = 0.75f, darkTheme = true, paletteStyle = style)
            val lightScheme = buildM3ColorScheme(hue = 265f, saturation = 0.75f, darkTheme = false, paletteStyle = style)

            assertNotNull(darkScheme.primary)
            assertNotNull(darkScheme.secondary)
            assertNotNull(darkScheme.tertiary)
            assertNotNull(darkScheme.surfaceContainerHighest)

            assertNotNull(lightScheme.primary)
            assertNotNull(lightScheme.secondary)
            assertNotNull(lightScheme.tertiary)
            assertNotNull(lightScheme.surfaceContainerHighest)
        }
    }

    @Test
    fun `getM3ColorScheme respects PaletteStyle across seed colors`() {
        val tonalPurple = getM3ColorScheme(ColorSchemeStyle.PURPLE, darkTheme = true, paletteStyle = PaletteStyle.TONAL_SPOT)
        val expressivePurple = getM3ColorScheme(ColorSchemeStyle.PURPLE, darkTheme = true, paletteStyle = PaletteStyle.EXPRESSIVE)

        assertNotNull(tonalPurple)
        assertNotNull(expressivePurple)
        assertTrue(tonalPurple.background != expressivePurple.background)
    }

    @Test
    fun `palette hierarchy fulfills user contract across Fidelity TonalSpot and Expressive`() {
        val greenHue = 135f
        val greenSat = 0.70f

        val fidelity = buildM3ColorScheme(greenHue, greenSat, darkTheme = false, paletteStyle = PaletteStyle.FIDELITY)
        val tonal = buildM3ColorScheme(greenHue, greenSat, darkTheme = false, paletteStyle = PaletteStyle.TONAL_SPOT)
        val expressive = buildM3ColorScheme(greenHue, greenSat, darkTheme = false, paletteStyle = PaletteStyle.EXPRESSIVE)

        // Jerarquía cromática de saturación en fondos y contenedores:
        // Fidelity (casi acromático, neutral) < Tonal Spot (sutil tinte verde) < Expressive (vibrante y luminoso)
        val fidelityChroma = fidelity.background.green - fidelity.background.red
        val tonalChroma = tonal.background.green - tonal.background.red
        val expressiveChroma = expressive.background.green - expressive.background.red

        assertTrue("Fidelity debe ser más neutral que Tonal", fidelityChroma < tonalChroma)
        assertTrue("Tonal debe tener menos saturación que Expressive", tonalChroma < expressiveChroma)

        // Jerarquía de contenedores: Expressive tiene mayor inmersión cromática que Tonal
        val tonalContainerChroma = tonal.surfaceContainer.green - tonal.surfaceContainer.red
        val expressiveContainerChroma = expressive.surfaceContainer.green - expressive.surfaceContainer.red
        assertTrue("Contenedor Expressive debe ser más saturado que Tonal", expressiveContainerChroma > tonalContainerChroma)
    }

    @Test
    fun `expressive palette delivers full chromatic immersion with high contrast text`() {
        val blueHue = 215f
        val blueSat = 0.85f
        val lightExpressive = buildM3ColorScheme(blueHue, blueSat, darkTheme = false, paletteStyle = PaletteStyle.EXPRESSIVE)
        val darkExpressive = buildM3ColorScheme(blueHue, blueSat, darkTheme = true, paletteStyle = PaletteStyle.EXPRESSIVE)

        val lightTonal = buildM3ColorScheme(blueHue, blueSat, darkTheme = false, paletteStyle = PaletteStyle.TONAL_SPOT)

        // Comprobar que el fondo de Expressive no es blanco plano (su componente azul es claramente mayor)
        assertTrue(lightExpressive.background.blue > lightExpressive.background.red)
        assertTrue(lightExpressive.background != lightTonal.background)

        // Contraste WCAG AAA (mínimo 7:1) en modo claro y oscuro
        val lightContrast = contrastRatio(lightExpressive.background, lightExpressive.onBackground)
        val darkContrast = contrastRatio(darkExpressive.background, darkExpressive.onBackground)

        assertTrue("Light contrast ($lightContrast) must be >= 7.0", lightContrast >= 7.0f)
        assertTrue("Dark contrast ($darkContrast) must be >= 7.0", darkContrast >= 7.0f)
    }

    @Test
    fun `warm hues yellow chartreuse and green avoid neon glare and preserve M3 container progression`() {
        val warmHues = listOf(48f, 65f, 82f, 135f)
        for (hue in warmHues) {
            val tonalScheme = buildM3ColorScheme(hue = hue, saturation = 0.80f, darkTheme = false, paletteStyle = PaletteStyle.TONAL_SPOT)
            val expressiveScheme = buildM3ColorScheme(hue = hue, saturation = 0.80f, darkTheme = false, paletteStyle = PaletteStyle.EXPRESSIVE)

            // 1. Fondos luminosos y no neón (luminancia >= 0.88 para Tonal y >= 0.80 para Expressive)
            assertTrue(relativeLuminance(tonalScheme.background) >= 0.88f)
            assertTrue(relativeLuminance(expressiveScheme.background) >= 0.80f)

            // 2. Contraste accesible WCAG AAA (>= 7:1) entre fondo y texto
            assertTrue(contrastRatio(tonalScheme.background, tonalScheme.onBackground) >= 7.0f)
            assertTrue(contrastRatio(expressiveScheme.background, expressiveScheme.onBackground) >= 7.0f)

            // 3. Progresión tonal de contenedores canónica de M3:
            // Lowest (Tone 100) >= Low (Tone 96) >= Container (Tone 94) >= High (Tone 92) >= Highest (Tone 90)
            assertTrue(relativeLuminance(tonalScheme.surfaceContainerLowest) >= relativeLuminance(tonalScheme.surfaceContainerLow))
            assertTrue(relativeLuminance(tonalScheme.surfaceContainerLow) >= relativeLuminance(tonalScheme.surfaceContainer))
            assertTrue(relativeLuminance(tonalScheme.surfaceContainer) >= relativeLuminance(tonalScheme.surfaceContainerHigh))
            assertTrue(relativeLuminance(tonalScheme.surfaceContainerHigh) >= relativeLuminance(tonalScheme.surfaceContainerHighest))

            assertTrue(relativeLuminance(expressiveScheme.surfaceContainerLowest) >= relativeLuminance(expressiveScheme.surfaceContainerLow))
            assertTrue(relativeLuminance(expressiveScheme.surfaceContainerLow) >= relativeLuminance(expressiveScheme.surfaceContainer))
            assertTrue(relativeLuminance(expressiveScheme.surfaceContainer) >= relativeLuminance(expressiveScheme.surfaceContainerHigh))
            assertTrue(relativeLuminance(expressiveScheme.surfaceContainerHigh) >= relativeLuminance(expressiveScheme.surfaceContainerHighest))
        }
    }

    @Test
    fun `pureBlack in Fidelity forces pitch black background and surfaces in dark theme`() {
        val scheme = buildM3ColorScheme(
            hue = 265f,
            saturation = 0.75f,
            darkTheme = true,
            paletteStyle = PaletteStyle.FIDELITY,
            pureBlack = true
        )
        assertEquals(androidx.compose.ui.graphics.Color.Black, scheme.background)
        assertEquals(androidx.compose.ui.graphics.Color.Black, scheme.surface)
        assertEquals(androidx.compose.ui.graphics.Color.Black, scheme.surfaceContainerLowest)
        assertEquals(androidx.compose.ui.graphics.Color.White, scheme.onBackground)
        assertEquals(androidx.compose.ui.graphics.Color.White, scheme.onSurface)
    }

    @Test
    fun `pureBlack does not affect TonalSpot or Expressive or light theme`() {
        val tonalDarkPure = buildM3ColorScheme(
            hue = 265f,
            saturation = 0.75f,
            darkTheme = true,
            paletteStyle = PaletteStyle.TONAL_SPOT,
            pureBlack = true
        )
        val tonalDarkNormal = buildM3ColorScheme(
            hue = 265f,
            saturation = 0.75f,
            darkTheme = true,
            paletteStyle = PaletteStyle.TONAL_SPOT,
            pureBlack = false
        )
        assertEquals(tonalDarkNormal.background, tonalDarkPure.background)
        assertTrue(tonalDarkPure.background != androidx.compose.ui.graphics.Color.Black)

        val fidelityLightPure = buildM3ColorScheme(
            hue = 265f,
            saturation = 0.75f,
            darkTheme = false,
            paletteStyle = PaletteStyle.FIDELITY,
            pureBlack = true
        )
        assertTrue(fidelityLightPure.background != androidx.compose.ui.graphics.Color.Black)
    }

    @Test
    fun `palette style MONOCHROME ignores chromatic hue and supports pureBlack`() {
        val monoDark = buildM3ColorScheme(
            hue = 265f,
            saturation = 0.85f,
            darkTheme = true,
            paletteStyle = PaletteStyle.MONOCHROME,
            pureBlack = false
        )
        val monoDarkOtherHue = buildM3ColorScheme(
            hue = 48f,
            saturation = 0.90f,
            darkTheme = true,
            paletteStyle = PaletteStyle.MONOCHROME,
            pureBlack = false
        )
        assertEquals(monoDark.primary, monoDarkOtherHue.primary)
        assertEquals(monoDark.surfaceContainer, monoDarkOtherHue.surfaceContainer)
        assertEquals(monoDark.primary.red, monoDark.primary.green, 0.001f)
        assertEquals(monoDark.primary.green, monoDark.primary.blue, 0.001f)
        assertEquals(monoDark.surfaceContainer.red, monoDark.surfaceContainer.blue, 0.02f)
        assertTrue(monoDark.background != androidx.compose.ui.graphics.Color.Black)

        val monoPureBlack = buildM3ColorScheme(
            hue = 265f,
            saturation = 0.85f,
            darkTheme = true,
            paletteStyle = PaletteStyle.MONOCHROME,
            pureBlack = true
        )
        assertEquals(androidx.compose.ui.graphics.Color.Black, monoPureBlack.background)
        assertEquals(androidx.compose.ui.graphics.Color.White, monoPureBlack.onBackground)
        assertTrue(monoPureBlack.surfaceContainer != androidx.compose.ui.graphics.Color.Black)
    }

    @Test
    fun `graphite theme seed responds to palette styles without neon boost`() {
        val graphiteTonal = getM3ColorScheme(
            style = ColorSchemeStyle.MONOCHROME,
            darkTheme = true,
            paletteStyle = PaletteStyle.TONAL_SPOT
        )
        val graphiteExpressive = getM3ColorScheme(
            style = ColorSchemeStyle.MONOCHROME,
            darkTheme = true,
            paletteStyle = PaletteStyle.EXPRESSIVE
        )
        val graphiteFidelityPure = getM3ColorScheme(
            style = ColorSchemeStyle.MONOCHROME,
            darkTheme = true,
            paletteStyle = PaletteStyle.FIDELITY,
            pureBlack = true
        )

        assertTrue(graphiteExpressive.primary != graphiteTonal.primary)
        assertTrue(graphiteExpressive.tertiary != graphiteTonal.tertiary)
        assertEquals(androidx.compose.ui.graphics.Color.Black, graphiteFidelityPure.background)
        // Verifica que el guarda de baja saturación no dispare el tono primario a un azul neón
        assertTrue((graphiteExpressive.primary.blue - graphiteExpressive.primary.red) < 0.25f)

        val contrastRatioValue = contrastRatio(graphiteTonal.onBackground, graphiteTonal.background)
        assertTrue("Expected high contrast on Graphite dark theme, got $contrastRatioValue", contrastRatioValue >= 7.0f)
    }

    private fun relativeLuminance(color: androidx.compose.ui.graphics.Color): Float {
        fun component(c: Float): Float =
            if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055) / 1.055), 2.4).toFloat()
        return 0.2126f * component(color.red) + 0.7152f * component(color.green) + 0.0722f * component(color.blue)
    }

    private fun contrastRatio(c1: androidx.compose.ui.graphics.Color, c2: androidx.compose.ui.graphics.Color): Float {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val max = maxOf(l1, l2)
        val min = minOf(l1, l2)
        return (max + 0.05f) / (min + 0.05f)
    }
}
