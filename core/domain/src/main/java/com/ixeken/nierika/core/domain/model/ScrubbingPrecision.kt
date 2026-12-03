package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * Niveles de precision para el arrastre interactivo del deslizador de video.
 * Modulan la razon entre el movimiento horizontal del dedo y el avance temporal,
 * permitiendo una busqueda milimetrica de cuadros conforme el usuario aleja el dedo verticalmente de la pista.
 */
@Immutable
enum class ScrubbingPrecisionTier(
    val multiplier: Float,
    val speedLabel: String
) {
    HI_SPEED(multiplier = 1.0f, speedLabel = "1x"),
    HALF_SPEED(multiplier = 0.5f, speedLabel = "0.5x"),
    QUARTER_SPEED(multiplier = 0.25f, speedLabel = "0.25x"),
    FINE(multiplier = 0.1f, speedLabel = "Fine");
}

/**
 * Determina el nivel de precision segun la distancia vertical recorrida hacia arriba.
 * Un desplazamiento vertical negativo indica que el dedo se desplazo hacia la parte superior de la pantalla,
 * incrementando la precision temporal para emular el comportamiento de busqueda fina en interfaces tactiles profesionales.
 */
fun resolveScrubbingTier(verticalOffsetPx: Float, density: Float): ScrubbingPrecisionTier {
    val upwardDistancePx = -verticalOffsetPx
    if (upwardDistancePx <= 0f || density <= 0f) {
        return ScrubbingPrecisionTier.HI_SPEED
    }

    val upwardDp = upwardDistancePx / density
    return when {
        upwardDp >= 120f -> ScrubbingPrecisionTier.FINE
        upwardDp >= 80f -> ScrubbingPrecisionTier.QUARTER_SPEED
        upwardDp >= 40f -> ScrubbingPrecisionTier.HALF_SPEED
        else -> ScrubbingPrecisionTier.HI_SPEED
    }
}

/**
 * Formatea una marca temporal en milisegundos con resolucion de centesimas de segundo.
 * Emplea representacion fija con relleno de ceros para evitar saltos de ancho durante el arrastre continuo en pantalla.
 */
fun formatHighPrecisionTime(positionMs: Long): String {
    val clampedMs = positionMs.coerceAtLeast(0L)
    val totalSeconds = clampedMs / 1000L
    val hundredths = (clampedMs % 1000L) / 10L
    val seconds = totalSeconds % 60L
    val minutes = (totalSeconds / 60L) % 60L
    val hours = totalSeconds / 3600L

    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d.%02d", hours, minutes, seconds, hundredths)
    } else {
        String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, hundredths)
    }
}
