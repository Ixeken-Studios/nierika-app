package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Define el motor visual de atenuacion para los velos de interfaz.
 * Determina si se aplica desenfoque gaussiano progresivo o refraccion fisica de cristal.
 */
@Immutable
enum class HazeEffectMode {
    BLUR,
    GLASS
}

/**
 * Define la politica de optimizacion y presupuesto de renderizado en Haze.
 * Permite modular el consumo de bateria y la tasa de cuadros por segundo.
 */
@Immutable
enum class HazePerformanceProfile {
    DEFAULT,
    BALANCED,
    PERFORMANCE,
    QUALITY
}

/**
 * Define el tratamiento de refraccion optica cuando el modo Glass esta activo.
 * Regular aplica acabado satinado y Clear actua como lente transparente de alto brillo.
 */
@Immutable
enum class HazeGlassStylePreference {
    REGULAR,
    CLEAR
}
