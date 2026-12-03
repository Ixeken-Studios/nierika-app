package com.ixeken.nierika.core.designsystem.util

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Escala de opacidad progresiva no lineal modelada mediante una curva cubica suavizada.
 * Distribuye la densidad visual emulando la atenuacion optica continua para erradicar
 * bandas de color perceptibles o lineas de corte rigidas en los bordes de la pantalla.
 */
private val PROGRESSIVE_ALPHA_STOPS = floatArrayOf(
    1.00f,
    0.97f,
    0.91f,
    0.82f,
    0.71f,
    0.58f,
    0.44f,
    0.30f,
    0.17f,
    0.06f,
    0.00f
)

/**
 * Construye y recuerda un gradiente vertical progresivo para la barra superior.
 * Comienza con opacidad total en el extremo superior y transiciona suavemente hacia
 * transparencia absoluta en la parte inferior para blindar la legibilidad de la cabecera.
 */
@Composable
fun rememberTopProgressiveGradient(
    color: Color = MaterialTheme.colorScheme.background
): Brush {
    return remember(color) {
        val colors = List(PROGRESSIVE_ALPHA_STOPS.size) { index ->
            val alpha = PROGRESSIVE_ALPHA_STOPS[index]
            if (alpha == 0f) Color.Transparent else color.copy(alpha = alpha)
        }
        Brush.verticalGradient(colors = colors)
    }
}

/**
 * Construye y recuerda un gradiente vertical progresivo para la base de la pantalla.
 * Comienza con transparencia absoluta en el extremo superior y transiciona suavemente hacia
 * opacidad total en la base inferior para integrar con fluidez las barras de navegacion flotantes.
 */
@Composable
fun rememberBottomProgressiveGradient(
    color: Color = MaterialTheme.colorScheme.background
): Brush {
    return remember(color) {
        val colors = List(PROGRESSIVE_ALPHA_STOPS.size) { index ->
            val alpha = PROGRESSIVE_ALPHA_STOPS[PROGRESSIVE_ALPHA_STOPS.lastIndex - index]
            if (alpha == 0f) Color.Transparent else color.copy(alpha = alpha)
        }
        Brush.verticalGradient(colors = colors)
    }
}
