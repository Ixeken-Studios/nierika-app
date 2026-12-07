package com.ixeken.nierika.core.data.repository

import com.ixeken.nierika.core.mediastore.RawMediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias para validar el respaldo seguro de portadas de album cuando
 * se eliminan todas las fotografias o la foto asignada como portada deja de existir.
 */
class AlbumCoverFallbackTest {

    private fun rawItem(
        id: Long,
        dateTakenMillis: Long,
        dateModifiedMillis: Long = dateTakenMillis
    ) = RawMediaItem(
        id = id,
        uriString = "content://media/external/images/media/$id",
        displayName = "img_$id.jpg",
        mimeType = "image/jpeg",
        dateTakenMillis = dateTakenMillis,
        dateModifiedMillis = dateModifiedMillis,
        sizeBytes = 1024L,
        width = 1080,
        height = 1920,
        bucketName = "Camera"
    )

    @Test
    fun resolveValidAlbumCover_whenAlbumHasNoValidItems_returnsNullEvenIfSavedCoverExists() {
        val staleCover = "content://media/external/images/media/999"

        val resolved = resolveValidAlbumCover(
            savedCoverUri = staleCover,
            validItems = emptyList()
        )

        assertNull(resolved)
    }

    @Test
    fun resolveValidAlbumCover_whenSavedCoverWasDeleted_fallsBackToOldestValidItem() {
        val staleCover = "content://media/external/images/media/999"
        val newer = rawItem(id = 20L, dateTakenMillis = 5000L)
        val oldest = rawItem(id = 10L, dateTakenMillis = 1000L)

        val resolved = resolveValidAlbumCover(
            savedCoverUri = staleCover,
            validItems = listOf(newer, oldest)
        )

        assertEquals(oldest.uriString, resolved)
    }

    @Test
    fun resolveValidAlbumCover_whenSavedCoverStillExists_preservesSavedCover() {
        val first = rawItem(id = 10L, dateTakenMillis = 1000L)
        val customCover = rawItem(id = 20L, dateTakenMillis = 5000L)

        val resolved = resolveValidAlbumCover(
            savedCoverUri = customCover.uriString,
            validItems = listOf(first, customCover)
        )

        assertEquals(customCover.uriString, resolved)
    }
}
