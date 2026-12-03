package com.ixeken.nierika.core.designsystem.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LazyGridDragReorderTest {

    private data class FakeGridCell(
        val key: Any,
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int
    )

    private val gridCells = listOf(
        // Cabecera y categorias no reordenables con llave String
        FakeGridCell(key = "category_tiles", x = 0, y = 0, width = 800, height = 180),
        FakeGridCell(key = "albums_section_header", x = 0, y = 200, width = 800, height = 60),
        // Cuadricula 2x2 de albumes con llaves Long
        FakeGridCell(key = 10L, x = 0, y = 280, width = 380, height = 400),
        FakeGridCell(key = 20L, x = 420, y = 280, width = 380, height = 400),
        FakeGridCell(key = 30L, x = 0, y = 720, width = 380, height = 400),
        FakeGridCell(key = 40L, x = 420, y = 720, width = 380, height = 400)
    )

    private fun resolveTarget(
        draggingKey: Long,
        centerX: Float,
        centerY: Float,
        beforePadding: Int = 200,
        startPadding: Float = 40f
    ): Long? = findReorderTargetKey(
        count = gridCells.size,
        draggingKey = draggingKey,
        draggedCenterX = centerX,
        draggedCenterY = centerY,
        beforeContentPaddingPx = beforePadding,
        startPaddingPx = startPadding,
        idAt = { idx -> gridCells[idx].key as? Long },
        offsetXAt = { idx -> gridCells[idx].x },
        offsetYAt = { idx -> gridCells[idx].y },
        widthAt = { idx -> gridCells[idx].width },
        heightAt = { idx -> gridCells[idx].height }
    )

    @Test
    fun `compensates beforeContentPadding and startPadding when hitting neighbor core`() {
        // Celda 20L ocupa visualmente X=[460..840], Y=[480..880]; centro=(650, 680)
        val hit = resolveTarget(
            draggingKey = 10L,
            centerX = 650f,
            centerY = 680f
        )
        assertEquals(20L, hit)
    }

    @Test
    fun `hysteresis dead zone ignores border grazes on outer 18 percent margin`() {
        // Celda 20L empieza en left=460; margen de 18% de 380px = 68.4px -> borde interior en 528.4px
        val borderGraze = resolveTarget(
            draggingKey = 10L,
            centerX = 490f,
            centerY = 680f
        )
        assertNull(borderGraze)

        // Al cruzar el margen interno de 528.4px dispara el intercambio
        val insideCore = resolveTarget(
            draggingKey = 10L,
            centerX = 535f,
            centerY = 680f
        )
        assertEquals(20L, insideCore)
    }

    @Test
    fun `ignores non-album header keys and dragged item itself`() {
        // Sobre category_tiles y albums_section_header nunca retorna destino
        assertNull(resolveTarget(draggingKey = 10L, centerX = 400f, centerY = 260f))
        assertNull(resolveTarget(draggingKey = 10L, centerX = 400f, centerY = 430f))

        // Sobre su propia celda 10L visual X=[40..420], Y=[480..880] nunca retorna destino
        assertNull(resolveTarget(draggingKey = 10L, centerX = 230f, centerY = 680f))
    }

    @Test
    fun `detects vertical swap across rows in 2D grid`() {
        // Celda 40L visual X=[460..840], Y=[920..1320]; centro=(650, 1120)
        val diagonalHit = resolveTarget(
            draggingKey = 10L,
            centerX = 650f,
            centerY = 1120f
        )
        assertEquals(40L, diagonalHit)
    }
}
