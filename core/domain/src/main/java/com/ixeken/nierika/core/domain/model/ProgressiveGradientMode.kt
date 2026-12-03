package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Modos de despliegue para los degradados progresivos de atenuacion visual en bordes de pantalla.
 * Permite gobernar independientemente la presencia del scrim superior de cabecera y el scrim inferior de navegacion.
 */
@Immutable
enum class ProgressiveGradientMode {
    TOP_ONLY,
    BOTTOM_ONLY,
    BOTH,
    NONE;

    val isTopEnabled: Boolean get() = this == BOTH || this == TOP_ONLY
    val isBottomEnabled: Boolean get() = this == BOTH || this == BOTTOM_ONLY
}
