package com.ixeken.nierika.feature.editor.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import kotlin.math.abs

/**
 * Identifica los controladores tactiles interactivos del marco de recorte.
 */
enum class CropDragHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
    CENTER
}

/**
 * Resuelve la relacion de aspecto numerica efectiva combinando presets fijos y proporcion custom X:Y.
 */
fun resolveAspectRatio(
    aspectRatio: CropAspectRatio,
    customAspectRatioPair: Pair<Float, Float>?
): Float? = when {
    aspectRatio == CropAspectRatio.OTHER && customAspectRatioPair != null && customAspectRatioPair.second > 0f ->
        (customAspectRatioPair.first / customAspectRatioPair.second).takeIf { it > 0f }
    else -> aspectRatio.ratio
}

/**
 * Calcula el factor de ajuste al girar 90 o 270 grados para que el medio llene el contenedor sin recorte.
 */
fun computeRotationFitScale(
    intrinsicSize: Size?,
    rotationDegrees: Float,
    containerWidth: Float,
    containerHeight: Float
): Float {
    if (intrinsicSize == null || intrinsicSize.width <= 0f || intrinsicSize.height <= 0f) return 1f
    if (containerWidth <= 0f || containerHeight <= 0f) return 1f
    val isRotated90 = (abs(rotationDegrees.toInt() / 90) % 2) == 1
    if (!isRotated90) return 1f
    val s0 = minOf(containerWidth / intrinsicSize.width, containerHeight / intrinsicSize.height)
    val dw = intrinsicSize.width * s0
    val dh = intrinsicSize.height * s0
    return minOf(containerWidth / dh, containerHeight / dw)
}

/**
 * Calcula los limites exactos en pantalla del medio ajustado al contenedor considerando rotacion.
 */
fun computeFittedMediaBounds(
    intrinsicSize: Size?,
    rotationDegrees: Float,
    rotationFitScale: Float,
    containerWidth: Float,
    containerHeight: Float
): Rect {
    if (intrinsicSize == null || intrinsicSize.width <= 0f || intrinsicSize.height <= 0f) {
        return Rect(0f, 0f, containerWidth, containerHeight)
    }
    val isRotated90 = (abs(rotationDegrees.toInt() / 90) % 2) == 1
    val s0 = minOf(containerWidth / intrinsicSize.width, containerHeight / intrinsicSize.height)
    val dw = intrinsicSize.width * s0
    val dh = intrinsicSize.height * s0
    val dispW = if (isRotated90) dh * rotationFitScale else dw
    val dispH = if (isRotated90) dw * rotationFitScale else dh
    val left = (containerWidth - dispW) / 2f
    val top = (containerHeight - dispH) / 2f
    return Rect(left, top, left + dispW, top + dispH)
}

/**
 * Normaliza un rectangulo de recorte en pantalla al rango [0f..1f] relativo a [mediaBounds].
 */
fun normalizeCropRect(cropRect: Rect, mediaBounds: Rect): Rect {
    if (mediaBounds.width <= 0f || mediaBounds.height <= 0f) return Rect(0f, 0f, 1f, 1f)
    val l = ((cropRect.left - mediaBounds.left) / mediaBounds.width).coerceIn(0f, 1f)
    val t = ((cropRect.top - mediaBounds.top) / mediaBounds.height).coerceIn(0f, 1f)
    val r = ((cropRect.right - mediaBounds.left) / mediaBounds.width).coerceIn(l, 1f)
    val b = ((cropRect.bottom - mediaBounds.top) / mediaBounds.height).coerceIn(t, 1f)
    return Rect(l, t, r, b)
}

/**
 * Detecta que controlador del marco de recorte fue presionado por el usuario en base a su proximidad.
 */
fun detectCropDragHandle(
    downPos: Offset,
    cropRect: Rect,
    handleRadius: Float,
    edgeThreshold: Float = 0f
): CropDragHandle {
    val distTL = (downPos - cropRect.topLeft).getDistance()
    val distTR = (downPos - cropRect.topRight).getDistance()
    val distBL = (downPos - cropRect.bottomLeft).getDistance()
    val distBR = (downPos - cropRect.bottomRight).getDistance()

    return when {
        distTL <= handleRadius -> CropDragHandle.TOP_LEFT
        distTR <= handleRadius -> CropDragHandle.TOP_RIGHT
        distBL <= handleRadius -> CropDragHandle.BOTTOM_LEFT
        distBR <= handleRadius -> CropDragHandle.BOTTOM_RIGHT
        edgeThreshold > 0f && downPos.x in cropRect.left..cropRect.right && abs(downPos.y - cropRect.top) <= edgeThreshold -> CropDragHandle.TOP
        edgeThreshold > 0f && downPos.x in cropRect.left..cropRect.right && abs(downPos.y - cropRect.bottom) <= edgeThreshold -> CropDragHandle.BOTTOM
        edgeThreshold > 0f && downPos.y in cropRect.top..cropRect.bottom && abs(downPos.x - cropRect.left) <= edgeThreshold -> CropDragHandle.LEFT
        edgeThreshold > 0f && downPos.y in cropRect.top..cropRect.bottom && abs(downPos.x - cropRect.right) <= edgeThreshold -> CropDragHandle.RIGHT
        cropRect.contains(downPos) -> CropDragHandle.CENTER
        else -> CropDragHandle.NONE
    }
}

/**
 * Recalcula el rectangulo de recorte al manipular esquinas, bordes o desplazar el marco central,
 * respetando la relacion de aspecto fijada y los limites de la imagen o video.
 */
fun calculateNewCropRect(
    current: Rect,
    dragAmount: Offset,
    handle: CropDragHandle,
    aspectRatio: Float?,
    bounds: Rect,
    minSize: Float = 100f
): Rect {
    val safeMin = minOf(minSize, bounds.width * 0.5f, bounds.height * 0.5f).coerceAtLeast(16f)
    return when (handle) {
        CropDragHandle.CENTER -> {
            val newLeft = (current.left + dragAmount.x).coerceIn(bounds.left, (bounds.right - current.width).coerceAtLeast(bounds.left))
            val newTop = (current.top + dragAmount.y).coerceIn(bounds.top, (bounds.bottom - current.height).coerceAtLeast(bounds.top))
            Rect(newLeft, newTop, newLeft + current.width, newTop + current.height)
        }

        CropDragHandle.TOP_LEFT -> {
            var newLeft = (current.left + dragAmount.x).coerceIn(bounds.left, (current.right - safeMin).coerceAtLeast(bounds.left))
            var newTop = (current.top + dragAmount.y).coerceIn(bounds.top, (current.bottom - safeMin).coerceAtLeast(bounds.top))
            if (aspectRatio != null) {
                val newW = current.right - newLeft
                val newH = newW / aspectRatio
                newTop = (current.bottom - newH).coerceIn(bounds.top, (current.bottom - safeMin).coerceAtLeast(bounds.top))
                newLeft = (current.right - (current.bottom - newTop) * aspectRatio).coerceAtLeast(bounds.left)
            }
            Rect(newLeft, newTop, current.right, current.bottom)
        }

        CropDragHandle.TOP_RIGHT -> {
            var newRight = (current.right + dragAmount.x).coerceIn((current.left + safeMin).coerceAtMost(bounds.right), bounds.right)
            var newTop = (current.top + dragAmount.y).coerceIn(bounds.top, (current.bottom - safeMin).coerceAtLeast(bounds.top))
            if (aspectRatio != null) {
                val newW = newRight - current.left
                val newH = newW / aspectRatio
                newTop = (current.bottom - newH).coerceIn(bounds.top, (current.bottom - safeMin).coerceAtLeast(bounds.top))
                newRight = (current.left + (current.bottom - newTop) * aspectRatio).coerceAtMost(bounds.right)
            }
            Rect(current.left, newTop, newRight, current.bottom)
        }

        CropDragHandle.BOTTOM_LEFT -> {
            var newLeft = (current.left + dragAmount.x).coerceIn(bounds.left, (current.right - safeMin).coerceAtLeast(bounds.left))
            var newBottom = (current.bottom + dragAmount.y).coerceIn((current.top + safeMin).coerceAtMost(bounds.bottom), bounds.bottom)
            if (aspectRatio != null) {
                val newW = current.right - newLeft
                val newH = newW / aspectRatio
                newBottom = (current.top + newH).coerceIn((current.top + safeMin).coerceAtMost(bounds.bottom), bounds.bottom)
                newLeft = (current.right - (newBottom - current.top) * aspectRatio).coerceAtLeast(bounds.left)
            }
            Rect(newLeft, current.top, current.right, newBottom)
        }

        CropDragHandle.BOTTOM_RIGHT -> {
            var newRight = (current.right + dragAmount.x).coerceIn((current.left + safeMin).coerceAtMost(bounds.right), bounds.right)
            var newBottom = (current.bottom + dragAmount.y).coerceIn((current.top + safeMin).coerceAtMost(bounds.bottom), bounds.bottom)
            if (aspectRatio != null) {
                val newW = newRight - current.left
                val newH = newW / aspectRatio
                newBottom = (current.top + newH).coerceIn((current.top + safeMin).coerceAtMost(bounds.bottom), bounds.bottom)
                newRight = (current.left + (newBottom - current.top) * aspectRatio).coerceAtMost(bounds.right)
            }
            Rect(current.left, current.top, newRight, newBottom)
        }

        CropDragHandle.TOP -> {
            val newTop = (current.top + dragAmount.y).coerceIn(bounds.top, (current.bottom - safeMin).coerceAtLeast(bounds.top))
            var newLeft = current.left
            var newRight = current.right
            if (aspectRatio != null) {
                val newH = current.bottom - newTop
                val newW = (newH * aspectRatio).coerceAtMost(bounds.width)
                val center = (current.left + current.right) / 2f
                newLeft = (center - newW / 2f).coerceIn(bounds.left, (bounds.right - newW).coerceAtLeast(bounds.left))
                newRight = newLeft + newW
            }
            Rect(newLeft, newTop, newRight, current.bottom)
        }

        CropDragHandle.BOTTOM -> {
            val newBottom = (current.bottom + dragAmount.y).coerceIn((current.top + safeMin).coerceAtMost(bounds.bottom), bounds.bottom)
            var newLeft = current.left
            var newRight = current.right
            if (aspectRatio != null) {
                val newH = newBottom - current.top
                val newW = (newH * aspectRatio).coerceAtMost(bounds.width)
                val center = (current.left + current.right) / 2f
                newLeft = (center - newW / 2f).coerceIn(bounds.left, (bounds.right - newW).coerceAtLeast(bounds.left))
                newRight = newLeft + newW
            }
            Rect(newLeft, current.top, newRight, newBottom)
        }

        CropDragHandle.LEFT -> {
            val newLeft = (current.left + dragAmount.x).coerceIn(bounds.left, (current.right - safeMin).coerceAtLeast(bounds.left))
            var newTop = current.top
            var newBottom = current.bottom
            if (aspectRatio != null) {
                val newW = current.right - newLeft
                val newH = (newW / aspectRatio).coerceAtMost(bounds.height)
                val center = (current.top + current.bottom) / 2f
                newTop = (center - newH / 2f).coerceIn(bounds.top, (bounds.bottom - newH).coerceAtLeast(bounds.top))
                newBottom = newTop + newH
            }
            Rect(newLeft, newTop, current.right, newBottom)
        }

        CropDragHandle.RIGHT -> {
            val newRight = (current.right + dragAmount.x).coerceIn((current.left + safeMin).coerceAtMost(bounds.right), bounds.right)
            var newTop = current.top
            var newBottom = current.bottom
            if (aspectRatio != null) {
                val newW = newRight - current.left
                val newH = (newW / aspectRatio).coerceAtMost(bounds.height)
                val center = (current.top + current.bottom) / 2f
                newTop = (center - newH / 2f).coerceIn(bounds.top, (bounds.bottom - newH).coerceAtLeast(bounds.top))
                newBottom = newTop + newH
            }
            Rect(current.left, newTop, newRight, newBottom)
        }

        CropDragHandle.NONE -> current
    }
}
