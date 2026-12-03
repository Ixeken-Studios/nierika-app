package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Estilos visuales disponibles para la barra de progreso del reproductor de video.
 * Permite desacoplar el motor de reproduccion del trazado visual para admitir
 * la onda viva con aplanamiento de Metrolist, la onda continua de M3 Expressive
 * o una linea recta minimalista.
 */
@Immutable
enum class PlayerSliderStyle {
    SQUIGGLY,
    WAVY,
    SLIM
}
