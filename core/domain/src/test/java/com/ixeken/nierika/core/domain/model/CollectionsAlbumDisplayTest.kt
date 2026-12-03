package com.ixeken.nierika.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionsAlbumDisplayTest {

    private val sampleAlbums = listOf(
        Album(id = 1L, name = "beta", itemCount = 10, createdAtMillis = 200L, sortOrder = 2),
        Album(id = 2L, name = "Alpha", itemCount = 25, createdAtMillis = 100L, sortOrder = 0),
        Album(id = 3L, name = "gamma", itemCount = 5, createdAtMillis = 300L, sortOrder = 1)
    )

    @Test
    fun `resolveColumns adapts between compact and wide screens`() {
        assertEquals(1, CollectionsAlbumLayout.LIST.resolveColumns(isWideScreen = false))
        assertEquals(2, CollectionsAlbumLayout.LIST.resolveColumns(isWideScreen = true))
        assertEquals(2, CollectionsAlbumLayout.COLUMNS_2.resolveColumns(isWideScreen = false))
        assertEquals(4, CollectionsAlbumLayout.COLUMNS_2.resolveColumns(isWideScreen = true))
        assertEquals(3, CollectionsAlbumLayout.COLUMNS_3.resolveColumns(isWideScreen = false))
        assertEquals(5, CollectionsAlbumLayout.COLUMNS_3.resolveColumns(isWideScreen = true))
        assertEquals(4, CollectionsAlbumLayout.COLUMNS_4.resolveColumns(isWideScreen = false))
        assertEquals(6, CollectionsAlbumLayout.COLUMNS_4.resolveColumns(isWideScreen = true))
    }

    @Test
    fun `fromStorage falls back safely on unknown values`() {
        assertEquals(CollectionsAlbumLayout.COLUMNS_2, CollectionsAlbumLayout.fromStorage(null))
        assertEquals(CollectionsAlbumLayout.LIST, CollectionsAlbumLayout.fromStorage("LIST"))
        assertEquals(CollectionsAlbumLayout.COLUMNS_3, CollectionsAlbumLayout.fromStorage("COLUMNS_3"))
        assertEquals(CollectionsAlbumSortBy.DATE, CollectionsAlbumSortBy.fromStorage("INVALID"))
        assertEquals(CollectionsAlbumSortBy.CUSTOM, CollectionsAlbumSortBy.fromStorage("CUSTOM"))
        assertEquals(CollectionsAlbumSortBy.ITEM_COUNT, CollectionsAlbumSortBy.fromStorage("ITEM_COUNT"))
    }

    @Test
    fun `sort orders albums by custom sortOrder ignoring sort direction`() {
        val customDesc = CollectionsAlbumDisplay(
            sortBy = CollectionsAlbumSortBy.CUSTOM,
            sortOrder = SortOrder.DESCENDING
        ).sort(sampleAlbums)
        val customAsc = CollectionsAlbumDisplay(
            sortBy = CollectionsAlbumSortBy.CUSTOM,
            sortOrder = SortOrder.ASCENDING
        ).sort(sampleAlbums)

        assertEquals(listOf(2L, 3L, 1L), customDesc.map { it.id })
        assertEquals(listOf(2L, 3L, 1L), customAsc.map { it.id })
    }

    @Test
    fun `sort orders albums by date count and name in both directions`() {
        val byDateDesc = CollectionsAlbumDisplay(
            sortBy = CollectionsAlbumSortBy.DATE,
            sortOrder = SortOrder.DESCENDING
        ).sort(sampleAlbums)
        assertEquals(listOf(3L, 1L, 2L), byDateDesc.map { it.id })

        val byCountAsc = CollectionsAlbumDisplay(
            sortBy = CollectionsAlbumSortBy.ITEM_COUNT,
            sortOrder = SortOrder.ASCENDING
        ).sort(sampleAlbums)
        assertEquals(listOf(3L, 1L, 2L), byCountAsc.map { it.id })

        val byNameAsc = CollectionsAlbumDisplay(
            sortBy = CollectionsAlbumSortBy.NAME,
            sortOrder = SortOrder.ASCENDING
        ).sort(sampleAlbums)
        assertEquals(listOf(2L, 1L, 3L), byNameAsc.map { it.id })
    }
}
