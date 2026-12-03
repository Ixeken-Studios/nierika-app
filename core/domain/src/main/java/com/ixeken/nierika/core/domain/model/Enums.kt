package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Modos de densidad y distribucion para reticulas de fotos.
 * Define la cantidad de columnas segun el tamano de pantalla y el comportamiento visual.
 */
enum class LayoutMode(val defaultColumns: Int, val wideColumns: Int) {
    GRID_3(defaultColumns = 3, wideColumns = 5),
    GRID_4(defaultColumns = 4, wideColumns = 7),
    GRID_5(defaultColumns = 5, wideColumns = 9),
    COMFORTABLE(defaultColumns = 2, wideColumns = 3);

    /**
     * Resuelve el numero de columnas adaptativas para evitar desbordamientos o vacios.
     */
    fun resolveColumns(isWideScreen: Boolean): Int {
        return if (isWideScreen) wideColumns else defaultColumns
    }

    companion object {
        /**
         * Mapea identificadores historicos y modernos asegurando migraciones transparentes.
         */
        fun fromStorage(value: String?): LayoutMode = when (value) {
            "DAY", "GRID_3" -> GRID_3
            "MONTH", "GRID_4" -> GRID_4
            "GRID_5" -> GRID_5
            "COMFORTABLE", "COMFY" -> COMFORTABLE
            else -> GRID_3
        }
    }
}

/**
 * Periodos de agrupamiento cronologico para particionar y rotular secciones de fotos.
 */
enum class DateGroupPeriod {
    DAY,
    WEEK,
    MONTH,
    YEAR;

    companion object {
        /**
         * Recupera el periodo persistido con respaldo seguro en agrupacion diaria.
         */
        fun fromStorage(value: String?): DateGroupPeriod = when (value) {
            "WEEK" -> WEEK
            "MONTH" -> MONTH
            "YEAR" -> YEAR
            else -> DAY
        }
    }
}

/**
 * Orden cronológico de las fotos.
 */
enum class SortOrder {
    DESCENDING,
    ASCENDING
}


/**
 * Filtros rápidos de contenido.
 */
enum class QuickFilter {
    ALL,
    FAVORITES,
    VIDEOS,
    CAMERA,
    SCREENSHOTS,
    TRASH,
    NOT_IN_ALBUM
}

/**
 * Ubicación de los botones de álbumes (categorías) en la pantalla de colecciones.
 */
enum class AlbumButtonsLocation {
    TOP,
    BOTTOM
}



/**
 * Criterios de ordenamiento para la lista de álbumes en el selector y colecciones.
 */
enum class AlbumSortOrder {
    LAST_MODIFIED,
    DATE_CREATED,
    ALPHABETICALLY
}

/**
 * Densidad de columnas para las tarjetas de albumes en la pestana Colecciones.
 * Se separa de LayoutMode para no acoplar la cuadricula de fotos con la densidad de portadas.
 */
enum class CollectionsAlbumLayout(val defaultColumns: Int, val wideColumns: Int) {
    LIST(defaultColumns = 1, wideColumns = 2),
    COLUMNS_2(defaultColumns = 2, wideColumns = 4),
    COLUMNS_3(defaultColumns = 3, wideColumns = 5),
    COLUMNS_4(defaultColumns = 4, wideColumns = 6);

    /**
     * Calcula el total de columnas segun el ancho disponible para evitar tarjetas sobredimensionadas.
     */
    fun resolveColumns(isWideScreen: Boolean): Int {
        return if (isWideScreen) wideColumns else defaultColumns
    }

    companion object {
        /**
         * Recupera la densidad guardada garantizando respaldo seguro ante valores desconocidos.
         */
        fun fromStorage(value: String?): CollectionsAlbumLayout = when (value) {
            "LIST" -> LIST
            "COLUMNS_3" -> COLUMNS_3
            "COLUMNS_4" -> COLUMNS_4
            else -> COLUMNS_2
        }
    }
}

/**
 * Criterios disponibles para ordenar albumes dentro de Colecciones.
 */
enum class CollectionsAlbumSortBy {
    CUSTOM,
    DATE,
    ITEM_COUNT,
    NAME;

    companion object {
        /**
         * Mapea la clave persistida con respaldo en orden cronologico para mantener compatibilidad.
         */
        fun fromStorage(value: String?): CollectionsAlbumSortBy = when (value) {
            "CUSTOM" -> CUSTOM
            "ITEM_COUNT" -> ITEM_COUNT
            "NAME" -> NAME
            else -> DATE
        }
    }
}

/**
 * Configuracion unificada de presentacion y ordenamiento de albumes en Colecciones.
 * Agrupa estas opciones para evitar propagar multiples parametros individuales entre capas.
 */
@Immutable
data class CollectionsAlbumDisplay(
    val layout: CollectionsAlbumLayout = CollectionsAlbumLayout.COLUMNS_2,
    val sortBy: CollectionsAlbumSortBy = CollectionsAlbumSortBy.DATE,
    val sortOrder: SortOrder = SortOrder.DESCENDING
) {
    /**
     * Ordena de forma determinista con desempate por id para mantener llaves estables
     * en la reticula de Colecciones ante empates de orden manual, fecha, cantidad o nombre.
     */
    fun sort(albums: List<Album>): List<Album> {
        if (sortBy == CollectionsAlbumSortBy.CUSTOM) {
            return albums.sortedWith(
                compareBy<Album> { it.sortOrder }
                    .thenByDescending { it.createdAtMillis }
                    .thenBy { it.id }
            )
        }

        val baseComparator = when (sortBy) {
            CollectionsAlbumSortBy.CUSTOM -> compareBy<Album> { it.sortOrder }
            CollectionsAlbumSortBy.DATE -> compareBy<Album> { it.createdAtMillis }
            CollectionsAlbumSortBy.ITEM_COUNT -> compareBy<Album> { it.itemCount }
            CollectionsAlbumSortBy.NAME -> compareBy<Album, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
        }.thenBy { it.id }

        val finalComparator = when (sortOrder) {
            SortOrder.ASCENDING -> baseComparator
            SortOrder.DESCENDING -> baseComparator.reversed()
        }
        return albums.sortedWith(finalComparator)
    }
}



