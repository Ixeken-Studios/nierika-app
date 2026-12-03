package com.ixeken.nierika.core.designsystem.util

import androidx.compose.runtime.mutableStateListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias para la proyeccion geometrica de hitboxes con relleno superior elevado,
 * la seleccion y deseleccion reversible por rango y la curva de velocidad de autodesplazamiento.
 */
class PhotoGridDragSelectTest {

    private data class FakeCell(
        val id: Long?,
        val offsetX: Int,
        val offsetY: Int,
        val width: Int,
        val height: Int
    )

    @Test
    fun `hitTestIndexedCells compensates beforeContentPadding and startPadding without row shift`() {
        // Simula TimelineMediaGrid con topPadding = 384px (~128.dp) y startPadding = 12px (4.dp):
        // En LazyGridLayoutInfo, la fila 0 tiene offsetY = 0 pero visualmente inicia en y = 384px.
        val cells = listOf(
            FakeCell(id = 101L, offsetX = 0, offsetY = 0, width = 348, height = 348),
            FakeCell(id = 102L, offsetX = 354, offsetY = 0, width = 348, height = 348),
            FakeCell(id = 103L, offsetX = 708, offsetY = 0, width = 348, height = 348),
            FakeCell(id = 104L, offsetX = 0, offsetY = 354, width = 348, height = 348),
            FakeCell(id = 105L, offsetX = 354, offsetY = 354, width = 348, height = 348)
        )

        // Dedo en y = 420px (dentro de la primera fila visual 384..732): debe dar 101L y nunca 104L (fila inferior)
        val hitFirstRow = runHitTest(
            cells = cells,
            pointerX = 180f,
            pointerY = 420f,
            beforeContentPaddingPx = 384,
            startPaddingPx = 12f,
            strictBounds = true
        )
        assertEquals(101L, hitFirstRow)

        // Dedo en segunda fila visual (384 + 354 = 738..1086), columna central (12 + 354 = 366..714)
        val hitSecondRowCol2 = runHitTest(
            cells = cells,
            pointerX = 500f,
            pointerY = 800f,
            beforeContentPaddingPx = 384,
            startPaddingPx = 12f,
            strictBounds = true
        )
        assertEquals(105L, hitSecondRowCol2)
    }

    @Test
    fun `hitTestIndexedCells rejects date headers on strict down and snaps to partial row on active drag`() {
        val cells = listOf(
            FakeCell(id = null, offsetX = 0, offsetY = 0, width = 1056, height = 96),
            FakeCell(id = 201L, offsetX = 0, offsetY = 102, width = 348, height = 348),
            FakeCell(id = 202L, offsetX = 354, offsetY = 102, width = 348, height = 348),
            FakeCell(id = null, offsetX = 0, offsetY = 456, width = 1056, height = 96),
            FakeCell(id = 203L, offsetX = 0, offsetY = 558, width = 348, height = 348)
        )

        // Toque inicial sobre el encabezado de fecha debe ser ignorado
        val headerDownHit = runHitTest(
            cells = cells,
            pointerX = 400f,
            pointerY = 50f,
            beforeContentPaddingPx = 0,
            startPaddingPx = 12f,
            strictBounds = true
        )
        assertNull(headerDownHit)

        // Durante el arrastre activo sobre la columna 3 vacia de una fila parcial [201, 202], selecciona 202L
        val partialRowDragHit = runHitTest(
            cells = cells,
            pointerX = 920f,
            pointerY = 240f,
            beforeContentPaddingPx = 0,
            startPaddingPx = 12f,
            strictBounds = false
        )
        assertEquals(202L, partialRowDragHit)

        // Cuando el dedo rebasa el extremo inferior hacia la barra flotante (y = 1300 > 906), acota a la ultima fila visible
        val clampedBottomDragHit = runHitTest(
            cells = cells,
            pointerX = 180f,
            pointerY = 1300f,
            beforeContentPaddingPx = 0,
            startPaddingPx = 12f,
            strictBounds = false
        )
        assertEquals(203L, clampedBottomDragHit)
    }

    @Test
    fun `computeDragRangeSelection supports reversible select, deselect, exclusions and badge order`() {
        val ordered = listOf(10L, 11L, 12L, 13L, 14L, 15L, 16L)
        val base = listOf(10L)

        // Avance 12 -> 15 omitiendo 14 (ya incluido en album)
        val expanded = computeDragRangeSelection(
            orderedIds = ordered,
            baseSelection = base,
            anchorId = 12L,
            currentId = 15L,
            shouldSelect = true,
            excludedIds = setOf(14L)
        )
        assertEquals(listOf(10L, 12L, 13L, 15L), expanded)

        // Retroceso sin soltar el dedo de 15 -> 13 revierte 15 preservando indices previos
        val retracted = computeDragRangeSelection(
            orderedIds = ordered,
            baseSelection = base,
            anchorId = 12L,
            currentId = 13L,
            shouldSelect = true,
            excludedIds = setOf(14L)
        )
        assertEquals(listOf(10L, 12L, 13L), retracted)

        // Sincronizacion diferencial sobre SnapshotStateList conserva orden exacto
        val stateList = mutableStateListOf(10L, 12L, 13L, 15L)
        syncSelectionStateList(stateList, retracted)
        assertEquals(listOf(10L, 12L, 13L), stateList.toList())

        // Deseleccion iniciando sobre un elemento previamente seleccionado
        val deselected = computeDragRangeSelection(
            orderedIds = ordered,
            baseSelection = listOf(10L, 11L, 12L, 13L, 14L),
            anchorId = 13L,
            currentId = 11L,
            shouldSelect = false
        )
        assertEquals(listOf(10L, 14L), deselected)
    }

    @Test
    fun `computeAutoScrollVelocityPxPerSec respects floating top and bottom content paddings`() {
        val viewportHeight = 2400
        val beforePad = 400
        val afterPad = 300
        val zonePx = 200f
        val maxVel = 2500f

        // Zona central neutral: velocidad exactamente 0
        assertEquals(
            0f,
            computeAutoScrollVelocityPxPerSec(
                pointerY = 1200f,
                viewportHeightPx = viewportHeight,
                beforeContentPaddingPx = beforePad,
                afterContentPaddingPx = afterPad,
                edgeZonePx = zonePx,
                maxVelocityPxPerSec = maxVel
            ),
            0.001f
        )

        // Zona superior util (debajo de beforePad = 400, en y = 450 < 600): scroll hacia arriba negativo
        val upVel = computeAutoScrollVelocityPxPerSec(
            pointerY = 450f,
            viewportHeightPx = viewportHeight,
            beforeContentPaddingPx = beforePad,
            afterContentPaddingPx = afterPad,
            edgeZonePx = zonePx,
            maxVelocityPxPerSec = maxVel
        )
        assertTrue("Expected negative upward velocity, got $upVel", upVel < 0f)

        // Zona inferior util (encima de 2400 - 300 = 2100, en y = 2050 > 1900): scroll hacia abajo positivo
        val downVel = computeAutoScrollVelocityPxPerSec(
            pointerY = 2050f,
            viewportHeightPx = viewportHeight,
            beforeContentPaddingPx = beforePad,
            afterContentPaddingPx = afterPad,
            edgeZonePx = zonePx,
            maxVelocityPxPerSec = maxVel
        )
        assertTrue("Expected positive downward velocity, got $downVel", downVel > 0f)
    }

    private fun runHitTest(
        cells: List<FakeCell>,
        pointerX: Float,
        pointerY: Float,
        beforeContentPaddingPx: Int,
        startPaddingPx: Float,
        strictBounds: Boolean
    ): Long? = hitTestIndexedCells(
        count = cells.size,
        pointerX = pointerX,
        pointerY = pointerY,
        beforeContentPaddingPx = beforeContentPaddingPx,
        startPaddingPx = startPaddingPx,
        mainAxisSpacingPx = 6,
        strictBounds = strictBounds,
        idAt = { cells[it].id },
        offsetXAt = { cells[it].offsetX },
        offsetYAt = { cells[it].offsetY },
        widthAt = { cells[it].width },
        heightAt = { cells[it].height }
    )
}
