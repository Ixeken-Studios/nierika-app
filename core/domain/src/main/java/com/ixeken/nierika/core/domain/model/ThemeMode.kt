package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Modo de brillo del tema de la aplicacion.
 * Permite delegar la apariencia claro u oscuro al sistema operativo o fijarla manualmente.
 */
@Immutable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    /**
     * Convierte el modo en un booleano explicito o nulo cuando depende del sistema operativo.
     */
    fun toExplicitDarkThemeOrNull(): Boolean? = when (this) {
        SYSTEM -> null
        LIGHT -> false
        DARK -> true
    }

    companion object {
        /**
         * Resuelve el modo persistido en almacenamiento con respaldo seguro en el tema del sistema.
         */
        fun fromStorage(value: String?): ThemeMode = when (value) {
            LIGHT.name -> LIGHT
            DARK.name -> DARK
            else -> SYSTEM
        }
    }
}
