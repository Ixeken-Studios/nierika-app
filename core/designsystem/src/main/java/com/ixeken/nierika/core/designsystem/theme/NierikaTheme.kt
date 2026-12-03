package com.ixeken.nierika.core.designsystem.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.ixeken.nierika.core.designsystem.component.LocalMediaBadgeSpec
import com.ixeken.nierika.core.designsystem.component.NierikaMediaBadgeSpec
import com.ixeken.nierika.core.designsystem.theme.tokens.LocalNierikaTokens
import com.ixeken.nierika.core.designsystem.theme.tokens.createNierikaTokens
import com.ixeken.nierika.core.designsystem.util.LocalMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.MediaTransitionTracker

/**
 * Genera la tipografía de Nierika con la fuente seleccionada.
 */
fun createNierikaTypography(
    fontFamily: FontFamily = FontFamily.Default
): Typography = Typography(fontFamily = fontFamily)

/**
 * Anima cada token del ColorScheme con un spring rápido para que los cambios
 * de tema se perciban fluidos en lugar de instantáneos.
 */
@Composable
private fun animateColor(
    target: Color,
    animationSpec: FiniteAnimationSpec<Color>
): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = animationSpec,
        label = "themeColor"
    ).value

@Composable
private fun animateColorScheme(
    target: ColorScheme,
    animationSpec: FiniteAnimationSpec<Color>
): ColorScheme = target.copy(
    primary = animateColor(target.primary, animationSpec),
    onPrimary = animateColor(target.onPrimary, animationSpec),
    primaryContainer = animateColor(target.primaryContainer, animationSpec),
    onPrimaryContainer = animateColor(target.onPrimaryContainer, animationSpec),
    inversePrimary = animateColor(target.inversePrimary, animationSpec),
    secondary = animateColor(target.secondary, animationSpec),
    onSecondary = animateColor(target.onSecondary, animationSpec),
    secondaryContainer = animateColor(target.secondaryContainer, animationSpec),
    onSecondaryContainer = animateColor(target.onSecondaryContainer, animationSpec),
    tertiary = animateColor(target.tertiary, animationSpec),
    onTertiary = animateColor(target.onTertiary, animationSpec),
    tertiaryContainer = animateColor(target.tertiaryContainer, animationSpec),
    onTertiaryContainer = animateColor(target.onTertiaryContainer, animationSpec),
    background = animateColor(target.background, animationSpec),
    onBackground = animateColor(target.onBackground, animationSpec),
    surface = animateColor(target.surface, animationSpec),
    onSurface = animateColor(target.onSurface, animationSpec),
    surfaceVariant = animateColor(target.surfaceVariant, animationSpec),
    onSurfaceVariant = animateColor(target.onSurfaceVariant, animationSpec),
    surfaceTint = animateColor(target.surfaceTint, animationSpec),
    inverseSurface = animateColor(target.inverseSurface, animationSpec),
    inverseOnSurface = animateColor(target.inverseOnSurface, animationSpec),
    error = animateColor(target.error, animationSpec),
    onError = animateColor(target.onError, animationSpec),
    errorContainer = animateColor(target.errorContainer, animationSpec),
    onErrorContainer = animateColor(target.onErrorContainer, animationSpec),
    outline = animateColor(target.outline, animationSpec),
    outlineVariant = animateColor(target.outlineVariant, animationSpec),
    scrim = animateColor(target.scrim, animationSpec),
    surfaceBright = animateColor(target.surfaceBright, animationSpec),
    surfaceDim = animateColor(target.surfaceDim, animationSpec),
    surfaceContainer = animateColor(target.surfaceContainer, animationSpec),
    surfaceContainerHigh = animateColor(target.surfaceContainerHigh, animationSpec),
    surfaceContainerHighest = animateColor(target.surfaceContainerHighest, animationSpec),
    surfaceContainerLow = animateColor(target.surfaceContainerLow, animationSpec),
    surfaceContainerLowest = animateColor(target.surfaceContainerLowest, animationSpec),
    primaryFixed = animateColor(target.primaryFixed, animationSpec),
    primaryFixedDim = animateColor(target.primaryFixedDim, animationSpec),
    onPrimaryFixed = animateColor(target.onPrimaryFixed, animationSpec),
    onPrimaryFixedVariant = animateColor(target.onPrimaryFixedVariant, animationSpec),
    secondaryFixed = animateColor(target.secondaryFixed, animationSpec),
    secondaryFixedDim = animateColor(target.secondaryFixedDim, animationSpec),
    onSecondaryFixed = animateColor(target.onSecondaryFixed, animationSpec),
    onSecondaryFixedVariant = animateColor(target.onSecondaryFixedVariant, animationSpec),
    tertiaryFixed = animateColor(target.tertiaryFixed, animationSpec),
    tertiaryFixedDim = animateColor(target.tertiaryFixedDim, animationSpec),
    onTertiaryFixed = animateColor(target.onTertiaryFixed, animationSpec),
    onTertiaryFixedVariant = animateColor(target.onTertiaryFixedVariant, animationSpec)
)

/**
 * Resuelve el ColorScheme efectivo combinando Dynamic Color del fondo de pantalla en Android 12+
 * con el estilo de paleta tonal, modo oscuro y negro puro OLED para mantener una unica fuente
 * de verdad entre NierikaTheme y las previsualizaciones de configuracion.
 */
fun resolveThemeColorScheme(
    context: Context,
    themeStyle: ColorSchemeStyle,
    darkTheme: Boolean,
    paletteStyle: PaletteStyle = PaletteStyle.EXPRESSIVE,
    pureBlack: Boolean = false,
    dynamicColor: Boolean = true
): ColorScheme {
    return when {
        paletteStyle == PaletteStyle.MONOCHROME -> resolveMonochromeColorScheme(
            darkTheme = darkTheme,
            pureBlack = pureBlack
        )
        themeStyle == ColorSchemeStyle.DYNAMIC && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val seedColor = context.getColor(android.R.color.system_accent1_500)
            val (hue, sat) = colorIntToHsl(seedColor)
            buildM3ColorScheme(
                hue = hue,
                saturation = sat,
                darkTheme = darkTheme,
                paletteStyle = paletteStyle,
                pureBlack = pureBlack
            )
        }
        else -> getM3ColorScheme(
            style = themeStyle,
            darkTheme = darkTheme,
            paletteStyle = paletteStyle,
            pureBlack = pureBlack
        )
    }
}

/**
 * Resuelve si debe activarse el tema oscuro combinando una preferencia explicita con el sistema.
 */
@Composable
fun resolveDarkTheme(explicitDarkTheme: Boolean?): Boolean =
    explicitDarkTheme ?: isSystemInDarkTheme()

/**
 * Proveedor central de tema para la aplicación Nierika.
 * Implementa el soporte completo de Material Design 3 Expressive Dynamic Color (Android 12+),
 * esquemas estáticos con contraste accesible, tipografía dinámica y escalado universal.
 * Todos los tokens de color se animan con spring para transiciones suaves entre temas.
 */
@Composable
fun NierikaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    themeStyle: ColorSchemeStyle = ColorSchemeStyle.DYNAMIC,
    paletteStyle: PaletteStyle = PaletteStyle.EXPRESSIVE,
    pureBlack: Boolean = false,
    fontFamily: FontFamily = FontFamily.Default,
    fontScaleMultiplier: Float = 1.0f,
    blurIntensity: Float = 0.6f,
    motionStyle: MotionStyle = MotionStyle.STANDARD,
    motionScheme: NierikaMotionScheme<*>? = null,
    mediaBadgeSpec: NierikaMediaBadgeSpec = NierikaMediaBadgeSpec(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val targetColorScheme = resolveThemeColorScheme(
        context = context,
        themeStyle = themeStyle,
        darkTheme = darkTheme,
        paletteStyle = paletteStyle,
        pureBlack = pureBlack,
        dynamicColor = dynamicColor
    )

    val effectiveMotionScheme = remember(motionStyle, motionScheme) {
        motionScheme ?: NierikaMotionScheme.fromStyle<Any>(motionStyle)
    }

    // Animar todos los tokens respetando el esquema de movimiento elegido
    val colorScheme = animateColorScheme(
        target = targetColorScheme,
        animationSpec = effectiveMotionScheme.fastEffectsSpec()
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val dynamicTypography = remember(fontFamily) {
        createNierikaTypography(fontFamily)
    }

    val tokens = remember(colorScheme, dynamicTypography, blurIntensity) {
        createNierikaTokens(colorScheme, dynamicTypography, blurIntensity)
    }

    val mediaTransitionTracker = remember { MediaTransitionTracker() }

    val currentDensity = LocalDensity.current
    val customDensity = remember(currentDensity, fontScaleMultiplier) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * fontScaleMultiplier
        )
    }

    CompositionLocalProvider(
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = dynamicTypography
        ) {
            CompositionLocalProvider(
                LocalNierikaTokens provides tokens,
                LocalNierikaMotionScheme provides effectiveMotionScheme,
                LocalMotionStyle provides motionStyle,
                LocalMediaTransitionTracker provides mediaTransitionTracker,
                LocalMediaBadgeSpec provides mediaBadgeSpec,
                LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(fontFamily = fontFamily),
                content = content
            )
        }
    }
}
