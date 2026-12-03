package com.ixeken.nierika.core.designsystem.util

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.ixeken.nierika.core.designsystem.theme.tokens.GlassScrimTokens
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

/**
 * Construye y recuerda la configuracion de estilo de Haze para cristal esmerilado progresivo.
 * Aislado mediante tokens de Nivel 3 para garantizar consistencia visual y Strong Skipping.
 */
@Composable
fun rememberNierikaGlassStyle(
    isTop: Boolean,
    tokens: GlassScrimTokens = MaterialTheme.tokens.glassScrim
): HazeBlurStyle {
    return remember(tokens, isTop) {
        val progressive = if (isTop) {
            HazeProgressive.verticalGradient(
                startIntensity = 1f,
                endIntensity = 0f
            )
        } else {
            HazeProgressive.verticalGradient(
                startIntensity = 0f,
                endIntensity = 1f
            )
        }
        HazeBlurStyle {
            blurRadius(tokens.blurRadius)
            noiseFactor(0f)
            backgroundColor(Color.Transparent)
            progressive(progressive)
        }
    }
}

/**
 * Modificador unificado para aplicar velos de cristal esmerilado o desenfoque progresivo continuo.
 * Si el estado de Haze esta presente y los tokens lo habilitan, computa el efecto a nivel
 * shader con Haze 2.1 conmutando entre Blur y Glass segun la preferencia del usuario.
 * Si no esta disponible, conmuta de forma transparente al degradado original.
 */
fun Modifier.nierikaGlassScrim(
    hazeState: HazeState?,
    isTop: Boolean,
    tokens: GlassScrimTokens,
    fallbackBrush: Brush? = null,
    isGlass: Boolean = false,
    isGlassClear: Boolean = false,
    performanceMode: HazePerformanceMode = HazePerformanceMode.Default
): Modifier = when {
    tokens.isEnabled && hazeState != null -> {
        if (!isGlass) {
            val progressive = if (isTop) {
                HazeProgressive.verticalGradient(
                    startIntensity = 1f,
                    endIntensity = 0f
                )
            } else {
                HazeProgressive.verticalGradient(
                    startIntensity = 0f,
                    endIntensity = 1f
                )
            }
            val style = HazeBlurStyle {
                blurRadius(tokens.blurRadius)
                noiseFactor(0f)
                backgroundColor(Color.Transparent)
                progressive(progressive)
            }
            this.hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = style,
                performanceMode = performanceMode
            )
        } else {
            val baseGlassStyle = if (isGlassClear) GlassStyle.clear else GlassStyle.regular
            val targetTint = if (isTop) tokens.topScrimTint else tokens.bottomScrimTint
            this.hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = baseGlassStyle.then {
                    tint(targetTint)
                },
                performanceMode = performanceMode
            )
        }
    }
    fallbackBrush != null -> this.background(fallbackBrush)
    else -> this
}
