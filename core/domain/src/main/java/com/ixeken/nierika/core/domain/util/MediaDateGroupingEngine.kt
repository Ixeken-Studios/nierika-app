package com.ixeken.nierika.core.domain.util

import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.SortOrder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Motor central de particionado temporal para reticulas multimedia.
 * Centraliza el formateo y la agrupacion cronologica en un solo punto para eliminar
 * duplicaciones entre Timeline y Colecciones, evitando instanciaciones ciclicas de formateadores
 * dentro del recorrido de elementos para maximizar la fluidez a 120 FPS.
 */
object MediaDateGroupingEngine {

    /**
     * Agrupa elementos multimedia en pares de encabezado y lista segun el periodo seleccionado.
     * Preserva el ordenamiento relativo respetando la condicion de papelera o fecha de anadido.
     */
    fun groupMediaItems(
        items: List<MediaItem>,
        groupPeriod: DateGroupPeriod,
        todayLabel: String,
        yesterdayLabel: String,
        weekFormatLabel: String,
        sortOrder: SortOrder = SortOrder.DESCENDING,
        sortByDateAdded: Boolean = false
    ): List<Pair<String, List<MediaItem>>> {
        if (items.isEmpty()) return emptyList()

        val isTrash = items.all { it.isTrash }
        val sortedItems = if (isTrash) {
            if (sortOrder == SortOrder.ASCENDING) {
                items.sortedBy { it.effectiveTrashedAtMillis }
            } else {
                items.sortedByDescending { it.effectiveTrashedAtMillis }
            }
        } else if (sortByDateAdded) {
            if (sortOrder == SortOrder.ASCENDING) {
                items.sortedBy { it.addedToAlbumMillis.takeIf { t -> t > 0 } ?: (it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis) }
            } else {
                items.sortedByDescending { it.addedToAlbumMillis.takeIf { t -> t > 0 } ?: (it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis) }
            }
        } else {
            if (sortOrder == SortOrder.ASCENDING) {
                items.sortedBy { it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis }
            } else {
                items.sortedByDescending { it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis }
            }
        }

        val locale = Locale.getDefault()
        val now = Calendar.getInstance()
        val itemCal = Calendar.getInstance()

        val dayOfWeekFormat = SimpleDateFormat("EEEE", locale)
        val fullDateFormat = SimpleDateFormat("EEE, MMM d, yyyy", locale)
        val monthFormat = SimpleDateFormat("MMMM yyyy", locale)
        val yearFormat = SimpleDateFormat("yyyy", locale)

        val groups = LinkedHashMap<String, MutableList<MediaItem>>()

        sortedItems.forEach { item ->
            val timestamp = when {
                isTrash -> item.effectiveTrashedAtMillis
                sortByDateAdded && item.addedToAlbumMillis > 0 -> item.addedToAlbumMillis
                item.dateTakenMillis > 0 -> item.dateTakenMillis
                else -> item.dateModifiedMillis
            }
            itemCal.timeInMillis = timestamp

            val header = when (groupPeriod) {
                DateGroupPeriod.DAY -> {
                    when {
                        isSameDay(now, itemCal) -> todayLabel
                        isYesterday(now, itemCal) -> yesterdayLabel
                        isSameWeek(now, itemCal) -> dayOfWeekFormat.format(itemCal.time)
                            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                        else -> fullDateFormat.format(itemCal.time)
                    }
                }
                DateGroupPeriod.WEEK -> {
                    val weekOfYear = itemCal.get(Calendar.WEEK_OF_YEAR)
                    val year = itemCal.get(Calendar.YEAR)
                    try {
                        String.format(locale, weekFormatLabel, weekOfYear, year)
                    } catch (e: Exception) {
                        "Semana $weekOfYear, $year"
                    }
                }
                DateGroupPeriod.MONTH -> {
                    monthFormat.format(itemCal.time)
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                }
                DateGroupPeriod.YEAR -> {
                    yearFormat.format(itemCal.time)
                }
            }

            groups.getOrPut(header) { mutableListOf() }.add(item)
        }

        return groups.toList()
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun isYesterday(cal1: Calendar, cal2: Calendar): Boolean {
        val clone = cal1.clone() as Calendar
        clone.add(Calendar.DAY_OF_YEAR, -1)
        return isSameDay(clone, cal2)
    }

    private fun isSameWeek(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.WEEK_OF_YEAR) == cal2.get(Calendar.WEEK_OF_YEAR)
    }
}
