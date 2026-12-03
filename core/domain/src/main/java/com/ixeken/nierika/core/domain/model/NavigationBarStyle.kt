package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Variantes estructurales disponibles para la barra de navegacion principal.
 * Permite desacoplar la eleccion del estilo visual de las pantallas consumidoras
 * y agregar nuevas variantes experimentales sin alterar contratos booleanos.
 */
@Immutable
enum class NavigationBarStyle {
    FLOATING_PILL,
    DOCKED_BAR,
    EXPERIMENTAL_PILL,
    EXPERIMENTAL_SPLIT_PILL;

    val isFloating: Boolean
        get() = when (this) {
            FLOATING_PILL, EXPERIMENTAL_PILL, EXPERIMENTAL_SPLIT_PILL -> true
            DOCKED_BAR -> false
        }
}
