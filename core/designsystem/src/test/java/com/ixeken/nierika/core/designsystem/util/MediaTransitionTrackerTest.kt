package com.ixeken.nierika.core.designsystem.util

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.geometry.Rect
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.NierikaMotionScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias para la geometria de transicion entre el visor y celdas de cuadricula o Comfy,
 * el adelanto del morph de relacion de aspecto y la homologacion Expresivo a Estandar.
 */
class MediaTransitionTrackerTest {

    @Test
    fun `resolveMediaCellTargetTransform matches exact bounds on square 3x3 cell`() {
        val cellRect = Rect(left = 720f, top = 1600f, right = 1080f, bottom = 1960f)
        val transform = resolveMediaCellTargetTransform(
            rect = cellRect,
            fallbackIndex = 8,
            columnsCount = 3,
            canvasWidthPx = 1080f,
            canvasHeightPx = 2400f
        )

        assertEquals(360f / 1080f, transform.scale, 0.0001f)
        assertEquals(360f, transform.translationX, 0.01f)
        assertEquals(580f, transform.translationY, 0.01f)
        assertEquals(cellRect.width, transform.cellWidthInCanvas * transform.scale, 0.01f)
        assertEquals(cellRect.height, transform.cellHeightInCanvas * transform.scale, 0.01f)
    }

    @Test
    fun `resolveMediaCellTargetTransform preserves full width on wide Comfy row above 88 percent`() {
        val comfyWideRect = Rect(left = 24f, top = 600f, right = 1056f, bottom = 1200f)
        val transform = resolveMediaCellTargetTransform(
            rect = comfyWideRect,
            fallbackIndex = 0,
            columnsCount = 3,
            canvasWidthPx = 1080f,
            canvasHeightPx = 2400f
        )

        assertEquals(1032f / 1080f, transform.scale, 0.0001f)
        assertEquals(0f, transform.translationX, 0.01f)
        assertEquals(-300f, transform.translationY, 0.01f)
        assertEquals(comfyWideRect.width, transform.cellWidthInCanvas * transform.scale, 0.01f)
        assertEquals(comfyWideRect.height, transform.cellHeightInCanvas * transform.scale, 0.01f)
    }

    @Test
    fun `resolveAdvancedCropProgress completes before landing and clamps overshoot`() {
        assertEquals(0f, resolveAdvancedCropProgress(-0.05f), 0.0001f)
        assertEquals(0f, resolveAdvancedCropProgress(0f), 0.0001f)

        val mid = resolveAdvancedCropProgress(0.30f)
        assertTrue("Expected crop morph to be well ahead at 0.30f, got $mid", mid > 0.85f && mid < 1f)

        assertEquals(1f, resolveAdvancedCropProgress(CROP_MORPH_ADVANCE_WINDOW), 0.0001f)
        assertEquals(1f, resolveAdvancedCropProgress(0.85f), 0.0001f)
        assertEquals(1f, resolveAdvancedCropProgress(1.15f), 0.0001f)
    }

    @Test
    fun `resolveMediaViewerMotionScheme maps EXPRESSIVE to STANDARD while preserving STANDARD and REDUCED`() {
        val expressiveScheme = NierikaMotionScheme.expressive<Any>()
        val resolvedFromExpressive = resolveMediaViewerMotionScheme(MotionStyle.EXPRESSIVE, expressiveScheme)
        val expressiveDefault = resolvedFromExpressive.defaultSpatialSpec<Float>() as SpringSpec<Float>
        assertEquals(Spring.DampingRatioLowBouncy, expressiveDefault.dampingRatio, 0.0001f)

        val standardScheme = NierikaMotionScheme.standard<Any>()
        val resolvedFromStandard = resolveMediaViewerMotionScheme(MotionStyle.STANDARD, standardScheme)
        val standardDefault = resolvedFromStandard.defaultSpatialSpec<Float>() as SpringSpec<Float>
        assertEquals(Spring.DampingRatioLowBouncy, standardDefault.dampingRatio, 0.0001f)

        val reducedScheme = NierikaMotionScheme.reduced<Any>()
        val resolvedFromReduced = resolveMediaViewerMotionScheme(MotionStyle.REDUCED, reducedScheme)
        val reducedDefault = resolvedFromReduced.defaultSpatialSpec<Float>() as SpringSpec<Float>
        assertEquals(Spring.DampingRatioNoBouncy, reducedDefault.dampingRatio, 0.0001f)
    }
}
