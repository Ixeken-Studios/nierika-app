package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Estilo visual configurable para las insignias superpuestas sobre miniaturas multimedia.
 * Permite equilibrar fidelidad optica de cristal, lectura tonal solida M3 Expressive o minimo impacto visual.
 */
@Immutable
enum class MediaBadgeStyle {
    BLUR,
    SOLID_M3E,
    MINIMAL;

    companion object {
        /**
         * Recupera el estilo persistido aplicando desenfoque como valor predeterminado seguro.
         */
        fun fromStorage(value: String?): MediaBadgeStyle = when (value) {
            SOLID_M3E.name -> SOLID_M3E
            MINIMAL.name -> MINIMAL
            else -> BLUR
        }
    }
}

/**
 * Escala uniforme de altura y tipografia compartida entre todas las insignias de cuadrícula.
 * Garantiza alineacion homogenea entre duracion, etiqueta GIF, favorito y dias restantes en papelera.
 */
@Immutable
enum class MediaBadgeSize {
    SMALL,
    MEDIUM,
    LARGE;

    companion object {
        /**
         * Recupera el tamano guardado garantizando compatibilidad ante claves desconocidas.
         */
        fun fromStorage(value: String?): MediaBadgeSize = when (value) {
            MEDIUM.name -> MEDIUM
            LARGE.name -> LARGE
            else -> SMALL
        }
    }
}

/**
 * Esquina de anclaje disponible dentro de cada celda fotografica o de video.
 * Cuando dos o mas insignias coinciden en una misma esquina se enlazan como Connected Badge Group.
 */
@Immutable
enum class MediaBadgeCorner {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END;

    companion object {
        /**
         * Mapea el nombre persistido hacia una esquina valida con respaldo determinista.
         */
        fun fromStorage(value: String?, fallback: MediaBadgeCorner): MediaBadgeCorner = when (value) {
            TOP_START.name -> TOP_START
            TOP_END.name -> TOP_END
            BOTTOM_START.name -> BOTTOM_START
            BOTTOM_END.name -> BOTTOM_END
            else -> fallback
        }
    }
}

/**
 * Configuracion compuesta e inmutable de estilo, escala uniforme y ubicacion de insignias multimedia.
 * Agrupa las preferencias en una sola estructura para evitar propagar multiples argumentos por capa.
 */
@Immutable
data class MediaBadgeDisplay(
    val style: MediaBadgeStyle = MediaBadgeStyle.BLUR,
    val size: MediaBadgeSize = MediaBadgeSize.SMALL,
    val mediaTypeCorner: MediaBadgeCorner = MediaBadgeCorner.BOTTOM_START,
    val favoriteCorner: MediaBadgeCorner = MediaBadgeCorner.BOTTOM_END,
    val trashDaysCorner: MediaBadgeCorner = MediaBadgeCorner.TOP_END
)
