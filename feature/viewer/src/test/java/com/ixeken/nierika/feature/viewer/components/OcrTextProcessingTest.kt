package com.ixeken.nierika.feature.viewer.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias puras para fusion de bloques OCR, orden natural de lectura,
 * normalizacion de dimensiones EXIF y proyeccion ContentScale.Fit.
 */
class OcrTextProcessingTest {

    @Test
    fun mergeOcrBlocks_mergesAdjacentParagraphLinesInReadingOrder() {
        val raw = listOf(
            OcrRawBlock("Linea 2", left = 100, top = 152, right = 420, bottom = 188, avgLineHeight = 36f),
            OcrRawBlock("Linea 1", left = 100, top = 100, right = 450, bottom = 136, avgLineHeight = 36f),
            OcrRawBlock("Linea 3", left = 100, top = 204, right = 390, bottom = 240, avgLineHeight = 36f)
        )

        val result = OcrTextEngine.mergeBlocks(raw)

        assertEquals(1, result.size)
        assertEquals("Linea 1\nLinea 2\nLinea 3", result[0].text)
        assertEquals(100, result[0].left)
        assertEquals(100, result[0].top)
        assertEquals(450, result[0].right)
        assertEquals(240, result[0].bottom)
    }

    @Test
    fun mergeOcrBlocks_preventsSnowballMergeWithDistantFooter() {
        val raw = listOf(
            OcrRawBlock("Parrafo largo", left = 80, top = 100, right = 600, bottom = 580, avgLineHeight = 36f),
            OcrRawBlock("Pie de pagina", left = 80, top = 700, right = 420, bottom = 736, avgLineHeight = 36f)
        )

        val result = OcrTextEngine.mergeBlocks(raw)

        assertEquals(2, result.size)
        assertEquals("Parrafo largo", result[0].text)
        assertEquals("Pie de pagina", result[1].text)
    }

    @Test
    fun mergeOcrBlocks_keepsParallelColumnsSeparateAndOrdered() {
        val raw = listOf(
            OcrRawBlock("Columna B", left = 520, top = 120, right = 880, bottom = 160, avgLineHeight = 40f),
            OcrRawBlock("Columna A", left = 60, top = 120, right = 420, bottom = 160, avgLineHeight = 40f)
        )

        val result = OcrTextEngine.mergeBlocks(raw)

        assertEquals(2, result.size)
        assertEquals("Columna A", result[0].text)
        assertEquals("Columna B", result[1].text)
    }

    @Test
    fun resolveUprightDimensions_swapsOnlyOnQuarterTurns() {
        assertEquals(4000 to 3000, resolveUprightDimensions(4000, 3000, 0))
        assertEquals(3000 to 4000, resolveUprightDimensions(4000, 3000, 90))
        assertEquals(4000 to 3000, resolveUprightDimensions(4000, 3000, 180))
        assertEquals(3000 to 4000, resolveUprightDimensions(4000, 3000, 270))
        assertEquals(3000 to 4000, resolveUprightDimensions(4000, 3000, -90))
    }

    @Test
    fun projectOcrRect_mapsLetterboxedLandscapeImageAccurately() {
        val block = MergedTextBlock("b1", "Hola", left = 100, top = 50, right = 300, bottom = 150)

        val projected = OcrTextEngine.projectRect(
            block = block,
            imageWidth = 1000,
            imageHeight = 500,
            containerWidthPx = 1000f,
            containerHeightPx = 2000f
        )

        assertNotNull(projected)
        assertEquals(100f, projected!!.leftPx, 0.01f)
        assertEquals(800f, projected.topPx, 0.01f)
        assertEquals(200f, projected.widthPx, 0.01f)
        assertEquals(100f, projected.heightPx, 0.01f)
    }

    @Test
    fun projectOcrRect_mapsPillarboxedPortraitImageAndRejectsZeroDimensions() {
        val block = MergedTextBlock("b2", "Texto", left = 50, top = 100, right = 250, bottom = 300)

        val projected = OcrTextEngine.projectRect(
            block = block,
            imageWidth = 500,
            imageHeight = 1000,
            containerWidthPx = 2000f,
            containerHeightPx = 1000f
        )

        assertNotNull(projected)
        assertEquals(800f, projected!!.leftPx, 0.01f)
        assertEquals(100f, projected.topPx, 0.01f)
        assertEquals(200f, projected.widthPx, 0.01f)
        assertEquals(200f, projected.heightPx, 0.01f)
        assertNull(OcrTextEngine.projectRect(block, 0, 1000, 2000f, 1000f))
    }
}
