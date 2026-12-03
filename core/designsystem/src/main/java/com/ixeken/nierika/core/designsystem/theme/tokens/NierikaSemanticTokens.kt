package com.ixeken.nierika.core.designsystem.theme.tokens

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/**
 * Tokens de espaciado de Nivel 2 que asignan proposito funcional a los primitivos.
 * Asegura coherencia en margenes, separaciones entre elementos y blancos tactiles accesibles.
 */
@Immutable
data class NierikaSemanticSpacing(
    val inlineGap: Dp = NierikaPrimitives.space4,
    val elementGap: Dp = NierikaPrimitives.space8,
    val mediumGap: Dp = NierikaPrimitives.space12,
    val screenPadding: Dp = NierikaPrimitives.space16,
    val sectionGap: Dp = NierikaPrimitives.space24,
    val touchTargetMin: Dp = NierikaPrimitives.space48
)

/**
 * Tokens de forma de Nivel 2 que asignan curvaturas de acuerdo con la jerarquia visual.
 * Reutiliza las instancias estaticas de Nivel 1 para optimizar el dibujo de Compose.
 */
@Immutable
data class NierikaSemanticShapes(
    val fullBleed: Shape = NierikaPrimitives.shapeNone,
    val extraSmall: Shape = NierikaPrimitives.shape4,
    val small: Shape = NierikaPrimitives.shape8,
    val compactMedium: Shape = NierikaPrimitives.shape12,
    val medium: Shape = NierikaPrimitives.shape16,
    val mediumLarge: Shape = NierikaPrimitives.shape20,
    val large: Shape = NierikaPrimitives.shape28,
    val extraLarge: Shape = NierikaPrimitives.shape32,
    val pill: Shape = NierikaPrimitives.shapePill,
    val fastScrollerHandle: Shape = NierikaPrimitives.shapeFastScrollerHandle
)

/**
 * Tokens cromáticos de Nivel 2 que exponen los roles semanticos del tema visual activo.
 * Mapea directamente al ColorScheme animado para respetar dynamic color y semillas tonales.
 */
@Immutable
data class NierikaSemanticColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val background: Color,
    val onBackground: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color
) {
    companion object {
        fun fromColorScheme(scheme: ColorScheme): NierikaSemanticColors = NierikaSemanticColors(
            primary = scheme.primary,
            onPrimary = scheme.onPrimary,
            primaryContainer = scheme.primaryContainer,
            onPrimaryContainer = scheme.onPrimaryContainer,
            secondary = scheme.secondary,
            onSecondary = scheme.onSecondary,
            secondaryContainer = scheme.secondaryContainer,
            onSecondaryContainer = scheme.onSecondaryContainer,
            tertiary = scheme.tertiary,
            onTertiary = scheme.onTertiary,
            tertiaryContainer = scheme.tertiaryContainer,
            onTertiaryContainer = scheme.onTertiaryContainer,
            surface = scheme.surface,
            onSurface = scheme.onSurface,
            surfaceVariant = scheme.surfaceVariant,
            onSurfaceVariant = scheme.onSurfaceVariant,
            surfaceContainerLowest = scheme.surfaceContainerLowest,
            surfaceContainerLow = scheme.surfaceContainerLow,
            surfaceContainer = scheme.surfaceContainer,
            surfaceContainerHigh = scheme.surfaceContainerHigh,
            surfaceContainerHighest = scheme.surfaceContainerHighest,
            background = scheme.background,
            onBackground = scheme.onBackground,
            outline = scheme.outline,
            outlineVariant = scheme.outlineVariant,
            error = scheme.error,
            onError = scheme.onError,
            errorContainer = scheme.errorContainer,
            onErrorContainer = scheme.onErrorContainer
        )
    }
}

/**
 * Tokens tipograficos de Nivel 2 que asignan estilos de lectura y jerarquia editorial.
 */
@Immutable
data class NierikaSemanticTypography(
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val label: TextStyle
) {
    companion object {
        fun fromTypography(typography: Typography): NierikaSemanticTypography = NierikaSemanticTypography(
            headline = typography.headlineMedium,
            title = typography.titleMedium,
            body = typography.bodyLarge,
            label = typography.labelLarge
        )
    }
}

/**
 * Tokens semanticos de cristal esmerilado de Nivel 2 que modulan desenfoque, ruido y tintes.
 * Ajusta la densidad cromatica y transparencia segun la luminancia del lienzo base para
 * asegurar contraste WCAG en texto y controles interactivos sobre la reticula en scroll.
 */
@Immutable
data class NierikaSemanticGlass(
    val tintTop: Color,
    val tintBottom: Color,
    val blurRadius: Dp = NierikaPrimitives.blurRadiusGlass,
    val noiseFactor: Float = NierikaPrimitives.noiseFactorGlass,
    val blurIntensity: Float = NierikaPrimitives.blurFactorMax,
    val isAutoQualityEnabled: Boolean = true
) {
    companion object {
        fun fromColorScheme(
            scheme: ColorScheme,
            blurIntensity: Float = NierikaPrimitives.blurFactorMax
        ): NierikaSemanticGlass {
            val isLight = scheme.background.luminance() > 0.5f
            val baseTint = scheme.background
            val alphaTop = if (isLight) NierikaPrimitives.glassAlphaLight else NierikaPrimitives.glassAlphaDark
            val alphaBottom = if (isLight) NierikaPrimitives.glassAlphaLight + 0.05f else NierikaPrimitives.glassAlphaDark + 0.10f
            val clampedIntensity = blurIntensity.coerceIn(
                NierikaPrimitives.blurFactorMin,
                NierikaPrimitives.blurFactorMax
            )
            return NierikaSemanticGlass(
                tintTop = baseTint.copy(alpha = alphaTop),
                tintBottom = baseTint.copy(alpha = alphaBottom),
                blurRadius = NierikaPrimitives.blurRadiusGlass * clampedIntensity,
                noiseFactor = NierikaPrimitives.noiseFactorGlass,
                blurIntensity = clampedIntensity,
                isAutoQualityEnabled = true
            )
        }
    }
}
