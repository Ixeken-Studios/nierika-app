package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.tokens.EditorTokens
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Capa tactil unificada de recorte compartida por [NativeCropCanvas] y [VideoEditorCanvas].
 * Soporta arrastre de esquinas, bordes medios y marco central mas gesto multitactil pinch-to-zoom,
 * dibujando el marco sin asignar objetos [androidx.compose.ui.graphics.Path] por fotograma.
 */
@Composable
fun EditorCropOverlay(
    currentCropRect: Rect,
    mediaBounds: Rect,
    targetAspectRatio: Float?,
    onCropRectChange: (Rect) -> Unit,
    onMultiTouchTransform: (zoomDelta: Float, panDelta: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val latestCropRect by rememberUpdatedState(currentCropRect)
    val latestBounds by rememberUpdatedState(mediaBounds)
    val latestRatio by rememberUpdatedState(targetAspectRatio)
    val latestOnCropChange by rememberUpdatedState(onCropRectChange)
    val latestOnTransform by rememberUpdatedState(onMultiTouchTransform)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val rectAtDown = latestCropRect
                    val activeHandle = detectCropDragHandle(
                        downPos = down.position,
                        cropRect = rectAtDown,
                        handleRadius = 48.dp.toPx(),
                        edgeThreshold = 32.dp.toPx()
                    )

                    var isMultiTouch = false
                    var prevCentroid = Offset.Zero
                    var prevDistance = 0f

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        when {
                            pressed.size >= 2 -> {
                                val p1 = pressed[0]
                                val p2 = pressed[1]
                                val centroid = (p1.position + p2.position) / 2f
                                val distance = (p1.position - p2.position).getDistance()

                                if (!isMultiTouch) {
                                    isMultiTouch = true
                                    prevCentroid = centroid
                                    prevDistance = distance
                                } else {
                                    val zoomRatio = if (prevDistance > 0f && distance > 0f) {
                                        distance / prevDistance
                                    } else {
                                        1f
                                    }
                                    latestOnTransform(zoomRatio, centroid - prevCentroid)
                                    prevCentroid = centroid
                                    prevDistance = distance
                                }
                                pressed.forEach { it.consume() }
                            }

                            pressed.size == 1 && !isMultiTouch -> {
                                val pointer = pressed[0]
                                val dragDelta = pointer.positionChange()
                                if (dragDelta != Offset.Zero && activeHandle != CropDragHandle.NONE) {
                                    pointer.consume()
                                    val updated = calculateNewCropRect(
                                        current = latestCropRect,
                                        dragAmount = dragDelta,
                                        handle = activeHandle,
                                        aspectRatio = latestRatio,
                                        bounds = latestBounds
                                    )
                                    latestOnCropChange(updated)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        drawCropOverlay(
            currentCropRect = currentCropRect,
            primaryColor = tokens.colors.primary,
            editorTokens = tokens.editor
        )
    }
}

/**
 * Dibuja el marco de recorte superpuesto sobre el lienzo sin asignar objetos Path por cuadro:
 * emplea clipRect con ClipOp.Difference para el scrim exterior, rejilla 3x3, marcas de borde
 * medio y esquineros en L con drawLine consumiendo tokens de Nivel 3 [EditorTokens].
 */
fun DrawScope.drawCropOverlay(
    currentCropRect: Rect,
    primaryColor: Color,
    editorTokens: EditorTokens
) {
    clipRect(
        left = currentCropRect.left,
        top = currentCropRect.top,
        right = currentCropRect.right,
        bottom = currentCropRect.bottom,
        clipOp = ClipOp.Difference
    ) {
        drawRect(color = editorTokens.cropScrim)
    }

    drawRect(
        color = editorTokens.cropBorder,
        topLeft = currentCropRect.topLeft,
        size = currentCropRect.size,
        style = Stroke(width = 1.5.dp.toPx())
    )

    val thirdW = currentCropRect.width / 3f
    val thirdH = currentCropRect.height / 3f
    val gridColor = editorTokens.cropGridLine
    val gridStroke = 1.dp.toPx()

    drawLine(
        color = gridColor,
        start = Offset(currentCropRect.left + thirdW, currentCropRect.top),
        end = Offset(currentCropRect.left + thirdW, currentCropRect.bottom),
        strokeWidth = gridStroke
    )
    drawLine(
        color = gridColor,
        start = Offset(currentCropRect.left + thirdW * 2, currentCropRect.top),
        end = Offset(currentCropRect.left + thirdW * 2, currentCropRect.bottom),
        strokeWidth = gridStroke
    )
    drawLine(
        color = gridColor,
        start = Offset(currentCropRect.left, currentCropRect.top + thirdH),
        end = Offset(currentCropRect.right, currentCropRect.top + thirdH),
        strokeWidth = gridStroke
    )
    drawLine(
        color = gridColor,
        start = Offset(currentCropRect.left, currentCropRect.top + thirdH * 2),
        end = Offset(currentCropRect.right, currentCropRect.top + thirdH * 2),
        strokeWidth = gridStroke
    )

    val handleLength = 26.dp.toPx().coerceAtMost(minOf(currentCropRect.width, currentCropRect.height) * 0.42f)
    val handleStroke = 5.dp.toPx()
    val shadowStroke = handleStroke + 2.dp.toPx()
    val shadowColor = editorTokens.cropHandleShadow

    drawCornerL(
        corner = currentCropRect.topLeft,
        endX = Offset(currentCropRect.left + handleLength, currentCropRect.top),
        endY = Offset(currentCropRect.left, currentCropRect.top + handleLength),
        shadowColor = shadowColor,
        primaryColor = primaryColor,
        shadowStroke = shadowStroke,
        handleStroke = handleStroke
    )
    drawCornerL(
        corner = Offset(currentCropRect.right, currentCropRect.top),
        endX = Offset(currentCropRect.right - handleLength, currentCropRect.top),
        endY = Offset(currentCropRect.right, currentCropRect.top + handleLength),
        shadowColor = shadowColor,
        primaryColor = primaryColor,
        shadowStroke = shadowStroke,
        handleStroke = handleStroke
    )
    drawCornerL(
        corner = Offset(currentCropRect.left, currentCropRect.bottom),
        endX = Offset(currentCropRect.left + handleLength, currentCropRect.bottom),
        endY = Offset(currentCropRect.left, currentCropRect.bottom - handleLength),
        shadowColor = shadowColor,
        primaryColor = primaryColor,
        shadowStroke = shadowStroke,
        handleStroke = handleStroke
    )
    drawCornerL(
        corner = Offset(currentCropRect.right, currentCropRect.bottom),
        endX = Offset(currentCropRect.right - handleLength, currentCropRect.bottom),
        endY = Offset(currentCropRect.right, currentCropRect.bottom - handleLength),
        shadowColor = shadowColor,
        primaryColor = primaryColor,
        shadowStroke = shadowStroke,
        handleStroke = handleStroke
    )

    // Barras cortas en los bordes medios para indicar soporte de ajuste por lado
    val edgeHalf = (12.dp.toPx()).coerceAtMost(minOf(currentCropRect.width, currentCropRect.height) * 0.16f)
    val edgeStroke = 3.5.dp.toPx()
    val centerX = currentCropRect.center.x
    val centerY = currentCropRect.center.y
    drawLine(primaryColor, Offset(centerX - edgeHalf, currentCropRect.top), Offset(centerX + edgeHalf, currentCropRect.top), edgeStroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(centerX - edgeHalf, currentCropRect.bottom), Offset(centerX + edgeHalf, currentCropRect.bottom), edgeStroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(currentCropRect.left, centerY - edgeHalf), Offset(currentCropRect.left, centerY + edgeHalf), edgeStroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(currentCropRect.right, centerY - edgeHalf), Offset(currentCropRect.right, centerY + edgeHalf), edgeStroke, StrokeCap.Round)
}

private fun DrawScope.drawCornerL(
    corner: Offset,
    endX: Offset,
    endY: Offset,
    shadowColor: Color,
    primaryColor: Color,
    shadowStroke: Float,
    handleStroke: Float
) {
    drawLine(shadowColor, corner, endX, strokeWidth = shadowStroke, cap = StrokeCap.Round)
    drawLine(shadowColor, corner, endY, strokeWidth = shadowStroke, cap = StrokeCap.Round)
    drawLine(primaryColor, corner, endX, strokeWidth = handleStroke, cap = StrokeCap.Round)
    drawLine(primaryColor, corner, endY, strokeWidth = handleStroke, cap = StrokeCap.Round)
}
