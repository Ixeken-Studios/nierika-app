package com.ixeken.nierika.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Convierte coordenadas HSL (Hue, Saturation, Lightness) a un Color de Compose.
 * Implementación matemática pura en Kotlin que no depende de APIs del framework Android,
 * garantizando determinismo absoluto y compatibilidad en previews y pruebas unitarias.
 */
private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = (hue % 360f + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}

/**
 * Factores de modulación cromática para cada variante de paleta de Material Design 3.
 * Modula saturación, desfases angulares de matiz y luminosidades de superficies para
 * conferir identidades visuales únicas y distinguibles a cada estilo tonal.
 */
private data class PaletteFactors(
    val primSat: Float,
    val secSat: Float,
    val secHue: Float,
    val tertSat: Float,
    val tertHue: Float,
    val neutralSat: Float,
    val neutralVarSat: Float,
    val surfaceHue: Float,
    val bgLightness: Float,
    val onBgLightness: Float,
    val onBgSat: Float,
    val neutralDarkSat: Float,
    val neutralVarDarkSat: Float,
    val bgDarkLightness: Float,
    val onBgDarkLightness: Float,
    val onBgDarkSat: Float
)

/**
 * Resuelve la modulación de saturación, luminosidad y desfases angulares de matices según la variante de paleta.
 * Implementa la jerarquía tonal solicitada:
 * - Fidelity: Base neutral acromática con color reservado estrictamente a los acentos interactivos.
 * - Tonal Spot: Predeterminada con tinte cromático sutil en fondos y contenedores sin fluorescencia.
 * - Expressive: Inmersión cromática vibrante con superficies luminosas y color dominante perceptible.
 */
private fun resolvePaletteFactors(
    hue: Float,
    saturation: Float,
    paletteStyle: PaletteStyle
): PaletteFactors {
    val isLowSat = saturation <= 0.12f
    return when (paletteStyle) {
        PaletteStyle.TONAL_SPOT -> {
            PaletteFactors(
                primSat = saturation.coerceIn(0f, 0.80f),
                secSat = (saturation * 0.35f).coerceIn(0f, 0.30f),
                secHue = hue,
                tertSat = (saturation * 0.45f).coerceIn(0f, 0.45f),
                tertHue = (hue + 60f) % 360f,
                neutralSat = if (isLowSat) saturation else 0.28f,
                neutralVarSat = if (isLowSat) (saturation * 1.15f).coerceAtMost(0.14f) else 0.34f,
                surfaceHue = hue,
                bgLightness = 0.965f,
                onBgLightness = 0.10f,
                onBgSat = if (isLowSat) saturation * 0.5f else 0.18f,
                neutralDarkSat = if (isLowSat) saturation else 0.08f,
                neutralVarDarkSat = if (isLowSat) (saturation * 1.15f).coerceAtMost(0.14f) else 0.14f,
                bgDarkLightness = 0.06f,
                onBgDarkLightness = 0.90f,
                onBgDarkSat = if (isLowSat) saturation * 0.5f else 0.08f
            )
        }
        PaletteStyle.EXPRESSIVE -> {
            PaletteFactors(
                primSat = if (isLowSat) saturation else (saturation * 0.85f).coerceIn(0.70f, 0.85f),
                secSat = if (isLowSat) saturation * 0.65f else (saturation * 0.55f).coerceIn(0.40f, 0.60f),
                secHue = (hue + 25f) % 360f,
                tertSat = if (isLowSat) saturation * 0.80f else (saturation * 0.65f).coerceIn(0.45f, 0.70f),
                tertHue = (hue + 180f) % 360f,
                neutralSat = if (isLowSat) saturation else (saturation * 0.65f).coerceIn(0.48f, 0.60f),
                neutralVarSat = if (isLowSat) (saturation * 1.15f).coerceAtMost(0.14f) else (saturation * 0.70f).coerceIn(0.52f, 0.65f),
                surfaceHue = hue,
                bgLightness = 0.925f,
                onBgLightness = 0.10f,
                onBgSat = if (isLowSat) saturation * 0.5f else 0.32f,
                neutralDarkSat = if (isLowSat) saturation else (saturation * 0.58f).coerceIn(0.36f, 0.52f),
                neutralVarDarkSat = if (isLowSat) (saturation * 1.15f).coerceAtMost(0.14f) else (saturation * 0.65f).coerceIn(0.42f, 0.58f),
                bgDarkLightness = 0.10f,
                onBgDarkLightness = 0.93f,
                onBgDarkSat = if (isLowSat) saturation * 0.5f else 0.18f
            )
        }
        PaletteStyle.FIDELITY -> {
            PaletteFactors(
                primSat = saturation.coerceIn(0f, 1.0f),
                secSat = if (isLowSat) saturation * 0.65f else (saturation * 0.45f).coerceIn(0.20f, 0.45f),
                secHue = (hue + 10f) % 360f,
                tertSat = if (isLowSat) saturation * 0.80f else (saturation * 0.50f).coerceIn(0.25f, 0.50f),
                tertHue = (hue + 35f) % 360f,
                neutralSat = if (isLowSat) (saturation * 0.5f).coerceAtMost(0.03f) else 0.03f,
                neutralVarSat = if (isLowSat) saturation.coerceAtMost(0.06f) else 0.06f,
                surfaceHue = hue,
                bgLightness = 0.985f,
                onBgLightness = 0.10f,
                onBgSat = if (isLowSat) saturation * 0.4f else 0.04f,
                neutralDarkSat = if (isLowSat) (saturation * 0.5f).coerceAtMost(0.03f) else 0.03f,
                neutralVarDarkSat = if (isLowSat) saturation.coerceAtMost(0.06f) else 0.06f,
                bgDarkLightness = 0.06f,
                onBgDarkLightness = 0.90f,
                onBgDarkSat = if (isLowSat) saturation * 0.4f else 0.06f
            )
        }
        PaletteStyle.MONOCHROME -> {
            PaletteFactors(
                primSat = 0f,
                secSat = 0f,
                secHue = 0f,
                tertSat = 0f,
                tertHue = 0f,
                neutralSat = 0f,
                neutralVarSat = 0f,
                surfaceHue = 0f,
                bgLightness = 0.97f,
                onBgLightness = 0.07f,
                onBgSat = 0f,
                neutralDarkSat = 0f,
                neutralVarDarkSat = 0f,
                bgDarkLightness = 0.07f,
                onBgDarkLightness = 0.95f,
                onBgDarkSat = 0f
            )
        }
    }
}

/**
 * Contenedor inmutable para las siete superficies tonales de Material Design 3.
 */
private data class TonalSurfaces(
    val lowest: Color,
    val low: Color,
    val normal: Color,
    val high: Color,
    val highest: Color,
    val dim: Color,
    val bright: Color
)

/**
 * Extrae el tono (0..360°) y saturación (0..1) de un entero ARGB de 32 bits.
 * Implementación matemática pura en Kotlin sin dependencias de plataforma Android,
 * garantizando determinismo y compatibilidad en previews y pruebas unitarias.
 */
fun colorIntToHsl(colorInt: Int): Pair<Float, Float> {
    val r = ((colorInt shr 16) and 0xFF) / 255f
    val g = ((colorInt shr 8) and 0xFF) / 255f
    val b = (colorInt and 0xFF) / 255f

    val max = maxOf(r, maxOf(g, b))
    val min = minOf(r, minOf(g, b))
    val delta = max - min

    val l = (max + min) / 2f
    val s = when {
        delta == 0f -> 0f
        l > 0.5f -> delta / (2f - max - min)
        else -> delta / (max + min)
    }

    val h = when {
        delta == 0f -> 0f
        max == r -> ((g - b) / delta + (if (g < b) 6f else 0f)) * 60f
        max == g -> ((b - r) / delta + 2f) * 60f
        else -> ((r - g) / delta + 4f) * 60f
    }

    return Pair((h % 360f + 360f) % 360f, s.coerceIn(0f, 1f))
}

/**
 * Construye un ColorScheme oficial de Material Design 3 a partir de un tono (hue), saturación
 * y variante de estilo de paleta, respetando la progresión de luminancia y contraste accesible.
 */
fun buildM3ColorScheme(
    hue: Float,
    saturation: Float,
    darkTheme: Boolean,
    paletteStyle: PaletteStyle = PaletteStyle.TONAL_SPOT,
    pureBlack: Boolean = false
): ColorScheme {
    if (paletteStyle == PaletteStyle.MONOCHROME) {
        return resolveMonochromeColorScheme(darkTheme = darkTheme, pureBlack = pureBlack)
    }

    val factors = resolvePaletteFactors(hue, saturation, paletteStyle)
    val primSat = factors.primSat
    val secSat = factors.secSat
    val secHue = factors.secHue
    val tertSat = factors.tertSat
    val tertHue = factors.tertHue
    val neutralSat = factors.neutralSat
    val neutralVarSat = factors.neutralVarSat
    val surfaceHue = factors.surfaceHue

    val isExpressive = paletteStyle == PaletteStyle.EXPRESSIVE
    val isFidelityPureBlack = darkTheme && pureBlack && paletteStyle == PaletteStyle.FIDELITY

    return if (darkTheme) {
        val surfaces = when {
            isExpressive -> {
                TonalSurfaces(
                    lowest = hslColor(surfaceHue, factors.neutralDarkSat * 0.60f, 0.06f),
                    low = hslColor(surfaceHue, factors.neutralDarkSat * 0.75f, 0.11f),
                    normal = hslColor(surfaceHue, factors.neutralDarkSat * 0.85f, 0.14f),
                    high = hslColor(surfaceHue, factors.neutralDarkSat * 0.90f, 0.18f),
                    highest = hslColor(surfaceHue, factors.neutralDarkSat * 0.95f, 0.23f),
                    dim = hslColor(surfaceHue, factors.neutralDarkSat, 0.08f),
                    bright = hslColor(surfaceHue, factors.neutralDarkSat, 0.27f)
                )
            }
            isFidelityPureBlack -> {
                TonalSurfaces(
                    lowest = Color.Black,
                    low = hslColor(surfaceHue, factors.neutralDarkSat, 0.04f),
                    normal = hslColor(surfaceHue, factors.neutralDarkSat, 0.08f),
                    high = hslColor(surfaceHue, factors.neutralDarkSat, 0.12f),
                    highest = hslColor(surfaceHue, factors.neutralDarkSat, 0.17f),
                    dim = Color.Black,
                    bright = hslColor(surfaceHue, factors.neutralDarkSat, 0.20f)
                )
            }
            else -> {
                TonalSurfaces(
                    lowest = hslColor(surfaceHue, factors.neutralDarkSat, 0.04f),
                    low = hslColor(surfaceHue, factors.neutralDarkSat, 0.10f),
                    normal = hslColor(surfaceHue, factors.neutralDarkSat, 0.12f),
                    high = hslColor(surfaceHue, factors.neutralDarkSat, 0.17f),
                    highest = hslColor(surfaceHue, factors.neutralDarkSat, 0.22f),
                    dim = hslColor(surfaceHue, factors.neutralDarkSat, 0.06f),
                    bright = hslColor(surfaceHue, factors.neutralDarkSat, 0.24f)
                )
            }
        }

        darkColorScheme(
            primary = if (isExpressive) hslColor(hue, primSat, 0.75f) else hslColor(hue, primSat, 0.80f),
            onPrimary = if (isExpressive) hslColor(hue, primSat, 0.16f) else hslColor(hue, primSat, 0.20f),
            primaryContainer = if (isExpressive) hslColor(hue, primSat * 0.65f, 0.24f) else hslColor(hue, primSat, 0.30f),
            onPrimaryContainer = hslColor(hue, primSat, 0.92f),
            inversePrimary = hslColor(hue, primSat, 0.40f),

            secondary = hslColor(secHue, secSat, 0.80f),
            onSecondary = hslColor(secHue, secSat, 0.20f),
            secondaryContainer = if (isExpressive) hslColor(secHue, secSat * 0.65f, 0.24f) else hslColor(secHue, secSat, 0.30f),
            onSecondaryContainer = hslColor(secHue, secSat, 0.90f),

            tertiary = hslColor(tertHue, tertSat, 0.80f),
            onTertiary = hslColor(tertHue, tertSat, 0.20f),
            tertiaryContainer = if (isExpressive) hslColor(tertHue, tertSat * 0.65f, 0.24f) else hslColor(tertHue, tertSat, 0.30f),
            onTertiaryContainer = hslColor(tertHue, tertSat, 0.90f),

            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),

            background = if (isFidelityPureBlack) Color.Black else hslColor(surfaceHue, if (isExpressive) factors.neutralDarkSat else factors.neutralDarkSat * 0.80f, factors.bgDarkLightness),
            onBackground = if (isFidelityPureBlack) Color.White else hslColor(surfaceHue, factors.onBgDarkSat, factors.onBgDarkLightness),
            surface = if (isFidelityPureBlack) Color.Black else hslColor(surfaceHue, if (isExpressive) factors.neutralDarkSat else factors.neutralDarkSat * 0.80f, factors.bgDarkLightness),
            onSurface = if (isFidelityPureBlack) Color.White else hslColor(surfaceHue, factors.onBgDarkSat, factors.onBgDarkLightness),
            surfaceVariant = if (isExpressive) hslColor(surfaceHue, factors.neutralVarDarkSat, 0.22f) else hslColor(surfaceHue, factors.neutralVarDarkSat, 0.30f),
            onSurfaceVariant = hslColor(surfaceHue, factors.neutralVarDarkSat, 0.80f),
            surfaceTint = hslColor(hue, primSat, 0.80f),

            surfaceContainerLowest = surfaces.lowest,
            surfaceContainerLow = surfaces.low,
            surfaceContainer = surfaces.normal,
            surfaceContainerHigh = surfaces.high,
            surfaceContainerHighest = surfaces.highest,

            surfaceDim = surfaces.dim,
            surfaceBright = surfaces.bright,

            outline = if (isExpressive) hslColor(surfaceHue, factors.neutralVarDarkSat, 0.50f) else hslColor(hue, factors.neutralVarDarkSat, 0.60f),
            outlineVariant = if (isExpressive) hslColor(surfaceHue, factors.neutralVarDarkSat, 0.26f) else hslColor(hue, factors.neutralVarDarkSat, 0.30f),
            scrim = Color.Black,
            inverseSurface = hslColor(surfaceHue, factors.neutralDarkSat, 0.90f),
            inverseOnSurface = hslColor(surfaceHue, factors.neutralDarkSat, 0.20f)
        )
    } else {
        val surfaces = if (isExpressive) {
            TonalSurfaces(
                lowest = hslColor(surfaceHue, neutralSat * 0.70f, 0.955f),
                low = hslColor(surfaceHue, neutralSat * 0.90f, 0.890f),
                normal = hslColor(surfaceHue, neutralSat, 0.855f),
                high = hslColor(surfaceHue, neutralVarSat * 0.90f, 0.820f),
                highest = hslColor(surfaceHue, neutralVarSat, 0.780f),
                dim = hslColor(surfaceHue, neutralSat, 0.800f),
                bright = hslColor(surfaceHue, neutralSat * 0.80f, 0.950f)
            )
        } else {
            TonalSurfaces(
                lowest = Color.White,
                low = hslColor(surfaceHue, neutralSat * 0.90f, 0.945f),
                normal = hslColor(surfaceHue, neutralSat, 0.920f),
                high = hslColor(surfaceHue, neutralVarSat * 0.90f, 0.890f),
                highest = hslColor(surfaceHue, neutralVarSat, 0.860f),
                dim = hslColor(surfaceHue, neutralSat, 0.850f),
                bright = hslColor(surfaceHue, neutralSat * 0.80f, 0.980f)
            )
        }

        val primaryLightness = if (hue in 35f..180f) 0.30f else 0.38f

        lightColorScheme(
            primary = hslColor(hue, primSat, primaryLightness),
            onPrimary = Color.White,
            primaryContainer = if (isExpressive) hslColor(hue, primSat * 0.55f, 0.83f) else hslColor(hue, primSat * 0.45f, 0.90f),
            onPrimaryContainer = if (isExpressive) hslColor(hue, primSat, 0.10f) else hslColor(hue, primSat, 0.12f),
            inversePrimary = hslColor(hue, primSat, 0.80f),

            secondary = hslColor(secHue, secSat, if (isExpressive) 0.40f else 0.42f),
            onSecondary = Color.White,
            secondaryContainer = if (isExpressive) hslColor(secHue, secSat * 0.50f, 0.83f) else hslColor(secHue, secSat * 0.40f, 0.90f),
            onSecondaryContainer = if (isExpressive) hslColor(secHue, secSat, 0.10f) else hslColor(secHue, secSat, 0.12f),

            tertiary = hslColor(tertHue, tertSat, if (isExpressive) 0.40f else 0.42f),
            onTertiary = Color.White,
            tertiaryContainer = if (isExpressive) hslColor(tertHue, tertSat * 0.50f, 0.83f) else hslColor(tertHue, tertSat * 0.40f, 0.90f),
            onTertiaryContainer = if (isExpressive) hslColor(tertHue, tertSat, 0.10f) else hslColor(tertHue, tertSat, 0.12f),

            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),

            background = hslColor(surfaceHue, factors.neutralSat, factors.bgLightness),
            onBackground = hslColor(surfaceHue, factors.onBgSat, factors.onBgLightness),
            surface = hslColor(surfaceHue, factors.neutralSat, factors.bgLightness),
            onSurface = hslColor(surfaceHue, factors.onBgSat, factors.onBgLightness),
            surfaceVariant = if (isExpressive) hslColor(surfaceHue, neutralVarSat * 0.75f, 0.84f) else hslColor(surfaceHue, neutralVarSat * 0.70f, 0.90f),
            onSurfaceVariant = if (isExpressive) hslColor(surfaceHue, neutralVarSat, 0.26f) else hslColor(surfaceHue, neutralVarSat, 0.32f),
            surfaceTint = hslColor(hue, primSat, primaryLightness),

            surfaceContainerLowest = surfaces.lowest,
            surfaceContainerLow = surfaces.low,
            surfaceContainer = surfaces.normal,
            surfaceContainerHigh = surfaces.high,
            surfaceContainerHighest = surfaces.highest,

            surfaceDim = surfaces.dim,
            surfaceBright = surfaces.bright,

            outline = if (isExpressive) hslColor(surfaceHue, neutralVarSat, 0.45f) else hslColor(surfaceHue, neutralVarSat, 0.50f),
            outlineVariant = if (isExpressive) hslColor(surfaceHue, neutralVarSat, 0.74f) else hslColor(surfaceHue, neutralVarSat, 0.82f),
            scrim = Color.Black,
            inverseSurface = hslColor(surfaceHue, neutralSat, 0.20f),
            inverseOnSurface = hslColor(surfaceHue, neutralSat, 0.95f)
        )
    }
}

// 13. Purple (265° - Nierika Baseline)
val NierikaLightColorScheme = buildM3ColorScheme(hue = 265f, saturation = 0.75f, darkTheme = false)
val NierikaDarkColorScheme = buildM3ColorScheme(hue = 265f, saturation = 0.75f, darkTheme = true)

/**
 * Resuelve el esquema acromatico puro de alto contraste para PaletteStyle.MONOCHROME,
 * aplicando Negro Puro OLED en modo oscuro cuando pureBlack esta activo.
 */
fun resolveMonochromeColorScheme(
    darkTheme: Boolean,
    pureBlack: Boolean = false
): ColorScheme {
    if (!darkTheme) return monochromeLightColorScheme
    if (!pureBlack) return monochromeDarkColorScheme
    return monochromeDarkColorScheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF141414),
        surfaceContainerHigh = Color(0xFF1F1F1F),
        surfaceContainerHighest = Color(0xFF2B2B2B),
        onBackground = Color.White,
        onSurface = Color.White
    )
}

/**
 * Genera el esquema de color oficial de Material Design 3 según la semilla y la variante de paleta seleccionadas.
 */
fun getM3ColorScheme(
    style: ColorSchemeStyle,
    darkTheme: Boolean,
    paletteStyle: PaletteStyle = PaletteStyle.TONAL_SPOT,
    pureBlack: Boolean = false
): ColorScheme {
    if (paletteStyle == PaletteStyle.MONOCHROME) {
        return resolveMonochromeColorScheme(darkTheme = darkTheme, pureBlack = pureBlack)
    }

    if (paletteStyle == PaletteStyle.TONAL_SPOT) {
        return when (style) {
            ColorSchemeStyle.DYNAMIC, ColorSchemeStyle.PURPLE -> if (darkTheme) NierikaDarkColorScheme else NierikaLightColorScheme
            ColorSchemeStyle.PINK -> if (darkTheme) pinkDarkColorScheme else pinkLightColorScheme
            ColorSchemeStyle.ROSE -> if (darkTheme) roseDarkColorScheme else roseLightColorScheme
            ColorSchemeStyle.RED -> if (darkTheme) redDarkColorScheme else redLightColorScheme
            ColorSchemeStyle.ORANGE -> if (darkTheme) orangeDarkColorScheme else orangeLightColorScheme
            ColorSchemeStyle.YELLOW -> if (darkTheme) yellowDarkColorScheme else yellowLightColorScheme
            ColorSchemeStyle.CHARTREUSE -> if (darkTheme) chartreuseDarkColorScheme else chartreuseLightColorScheme
            ColorSchemeStyle.GREEN -> if (darkTheme) greenDarkColorScheme else greenLightColorScheme
            ColorSchemeStyle.TEAL -> if (darkTheme) tealDarkColorScheme else tealLightColorScheme
            ColorSchemeStyle.CYAN -> if (darkTheme) cyanDarkColorScheme else cyanLightColorScheme
            ColorSchemeStyle.BLUE -> if (darkTheme) blueDarkColorScheme else blueLightColorScheme
            ColorSchemeStyle.INDIGO -> if (darkTheme) indigoDarkColorScheme else indigoLightColorScheme
            ColorSchemeStyle.MONOCHROME -> if (darkTheme) graphiteDarkColorScheme else graphiteLightColorScheme
        }
    }

    val (hue, sat) = when (style) {
        ColorSchemeStyle.DYNAMIC, ColorSchemeStyle.PURPLE -> 265f to 0.75f
        ColorSchemeStyle.PINK -> 340f to 0.85f
        ColorSchemeStyle.ROSE -> 350f to 0.80f
        ColorSchemeStyle.RED -> 5f to 0.85f
        ColorSchemeStyle.ORANGE -> 32f to 0.90f
        ColorSchemeStyle.YELLOW -> 48f to 0.90f
        ColorSchemeStyle.CHARTREUSE -> 82f to 0.75f
        ColorSchemeStyle.GREEN -> 135f to 0.70f
        ColorSchemeStyle.TEAL -> 175f to 0.70f
        ColorSchemeStyle.CYAN -> 192f to 0.80f
        ColorSchemeStyle.BLUE -> 215f to 0.85f
        ColorSchemeStyle.INDIGO -> 235f to 0.75f
        ColorSchemeStyle.MONOCHROME -> 220f to 0.06f
    }
    return buildM3ColorScheme(
        hue = hue,
        saturation = sat,
        darkTheme = darkTheme,
        paletteStyle = paletteStyle,
        pureBlack = pureBlack
    )
}

// 1. Semilla neutra Grafito (pizarra sutil compatible con todas las variantes de PaletteStyle)
val graphiteLightColorScheme = buildM3ColorScheme(hue = 220f, saturation = 0.06f, darkTheme = false)
val graphiteDarkColorScheme = buildM3ColorScheme(hue = 220f, saturation = 0.06f, darkTheme = true)

// 1. Monochrome
// 1. Monochrome (Alto contraste en escala de grises pura según guía M3)
val monochromeLightColorScheme = lightColorScheme(
    primary = Color(0xFF141414),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2E2E30),
    onPrimaryContainer = Color(0xFFF2F2F5),
    secondary = Color(0xFF424245),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E2E5),
    onSecondaryContainer = Color(0xFF141414),
    tertiary = Color(0xFF5A5A5E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6D6DA),
    onTertiaryContainer = Color(0xFF1A1A1C),
    background = Color(0xFFF8F8FA),
    surface = Color(0xFFF8F8FA),
    onBackground = Color(0xFF121214),
    onSurface = Color(0xFF121214),
    surfaceVariant = Color(0xFFE2E2E5),
    onSurfaceVariant = Color(0xFF424245),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F5),
    surfaceContainer = Color(0xFFEBEBEF),
    surfaceContainerHigh = Color(0xFFE2E2E6),
    surfaceContainerHighest = Color(0xFFD8D8DC),
    outline = Color(0xFF75757A),
    outlineVariant = Color(0xFFC5C5C9),
    scrim = Color.Black,
    surfaceDim = Color(0xFFE0E0E4),
    surfaceBright = Color(0xFFFDFDFD),
    inverseSurface = Color(0xFF2E2E32),
    inverseOnSurface = Color(0xFFF2F2F5),
    inversePrimary = Color(0xFFE2E2E6)
)

val monochromeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF121214),
    primaryContainer = Color(0xFFE2E2E6),
    onPrimaryContainer = Color(0xFF141414),
    inversePrimary = Color(0xFF2E2E30),
    secondary = Color(0xFFD0D0D4),
    onSecondary = Color(0xFF1B1B1E),
    secondaryContainer = Color(0xFF3A3A3E),
    onSecondaryContainer = Color(0xFFEAEAEA),
    tertiary = Color(0xFFB8B8BC),
    onTertiary = Color(0xFF18181A),
    tertiaryContainer = Color(0xFF2E2E32),
    onTertiaryContainer = Color(0xFFE2E2E5),
    background = Color(0xFF121214),
    surface = Color(0xFF121214),
    onBackground = Color(0xFFF2F2F5),
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF3A3A3E),
    onSurfaceVariant = Color(0xFFD0D0D4),
    surfaceTint = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFF0C0C0E),
    surfaceContainerLow = Color(0xFF1A1A1D),
    surfaceContainer = Color(0xFF222225),
    surfaceContainerHigh = Color(0xFF2B2B2F),
    surfaceContainerHighest = Color(0xFF36363B),
    surfaceDim = Color(0xFF121214),
    surfaceBright = Color(0xFF3A3A3E),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFF4A4A4F),
    scrim = Color.Black,
    inverseSurface = Color(0xFFE2E2E6),
    inverseOnSurface = Color(0xFF1A1A1D)
)

// 2. Pink (340°)
val pinkLightColorScheme = buildM3ColorScheme(hue = 340f, saturation = 0.85f, darkTheme = false)
val pinkDarkColorScheme = buildM3ColorScheme(hue = 340f, saturation = 0.85f, darkTheme = true)

// 3. Rose (350°)
val roseLightColorScheme = buildM3ColorScheme(hue = 350f, saturation = 0.80f, darkTheme = false)
val roseDarkColorScheme = buildM3ColorScheme(hue = 350f, saturation = 0.80f, darkTheme = true)

// 4. Red (5°)
val redLightColorScheme = buildM3ColorScheme(hue = 5f, saturation = 0.85f, darkTheme = false)
val redDarkColorScheme = buildM3ColorScheme(hue = 5f, saturation = 0.85f, darkTheme = true)

// 5. Orange (32°)
val orangeLightColorScheme = buildM3ColorScheme(hue = 32f, saturation = 0.90f, darkTheme = false)
val orangeDarkColorScheme = buildM3ColorScheme(hue = 32f, saturation = 0.90f, darkTheme = true)

// 6. Yellow (48°)
val yellowLightColorScheme = buildM3ColorScheme(hue = 48f, saturation = 0.90f, darkTheme = false)
val yellowDarkColorScheme = buildM3ColorScheme(hue = 48f, saturation = 0.90f, darkTheme = true)

// 7. Chartreuse (82°)
val chartreuseLightColorScheme = buildM3ColorScheme(hue = 82f, saturation = 0.75f, darkTheme = false)
val chartreuseDarkColorScheme = buildM3ColorScheme(hue = 82f, saturation = 0.75f, darkTheme = true)

// 8. Green (135°)
val greenLightColorScheme = buildM3ColorScheme(hue = 135f, saturation = 0.70f, darkTheme = false)
val greenDarkColorScheme = buildM3ColorScheme(hue = 135f, saturation = 0.70f, darkTheme = true)

// 9. Teal (175°)
val tealLightColorScheme = buildM3ColorScheme(hue = 175f, saturation = 0.70f, darkTheme = false)
val tealDarkColorScheme = buildM3ColorScheme(hue = 175f, saturation = 0.70f, darkTheme = true)

// 10. Cyan (192°)
val cyanLightColorScheme = buildM3ColorScheme(hue = 192f, saturation = 0.80f, darkTheme = false)
val cyanDarkColorScheme = buildM3ColorScheme(hue = 192f, saturation = 0.80f, darkTheme = true)

// 11. Blue (215°)
val blueLightColorScheme = buildM3ColorScheme(hue = 215f, saturation = 0.85f, darkTheme = false)
val blueDarkColorScheme = buildM3ColorScheme(hue = 215f, saturation = 0.85f, darkTheme = true)

// 12. Indigo (235°)
val indigoLightColorScheme = buildM3ColorScheme(hue = 235f, saturation = 0.75f, darkTheme = false)
val indigoDarkColorScheme = buildM3ColorScheme(hue = 235f, saturation = 0.75f, darkTheme = true)
