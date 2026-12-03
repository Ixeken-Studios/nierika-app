package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.DrawPathData
import com.ixeken.nierika.feature.editor.model.TextStickerData

/**
 * Trazo vectorial precalculado en coordenadas de pantalla para evitar asignaciones de [Path] por cuadro.
 */
private class CompiledStroke(
    val path: Path?,
    val firstPoint: Offset?,
    val strokePx: Float,
    val color: Color,
    val isEraser: Boolean,
    val isPixelate: Boolean
)

/**
 * Capa unificada de dibujo a mano alzada y stickers flotantes compartida entre foto y video.
 * Construye el trazo activo de manera incremental con curvas cuadraticas e invalidacion exclusiva
 * en fase Draw mediante contador entero, soportando toques simples para puntos sin latencia.
 */
@Composable
fun MediaMarkupOverlay(
    targetBounds: Rect,
    isDrawingMode: Boolean,
    isTextMode: Boolean,
    drawingPaths: List<DrawPathData>,
    brushColor: Color,
    strokeWidth: Float,
    brushMode: DrawBrushMode,
    isEraserActive: Boolean,
    pixelShaderBrush: Brush? = null,
    onAddDrawingPath: (DrawPathData) -> Unit,
    textStickers: List<TextStickerData>,
    onStickerGestureStart: () -> Unit,
    onUpdateTextStickerTransient: (TextStickerData) -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    onDeleteTextSticker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePoints = remember { ArrayList<Offset>(128) }
    val livePath = remember { Path() }
    var liveRedrawTick by remember { mutableIntStateOf(0) }

    val latestBounds by rememberUpdatedState(targetBounds)
    val latestBrushMode by rememberUpdatedState(brushMode)
    val latestBrushColor by rememberUpdatedState(brushColor)
    val latestStrokeWidth by rememberUpdatedState(strokeWidth)
    val latestOnAddPath by rememberUpdatedState(onAddDrawingPath)

    val compiledStrokes = remember(drawingPaths, targetBounds) {
        drawingPaths.map { drawPath ->
            val strokePx = (drawPath.strokeWidth * (targetBounds.width / 400f)).coerceAtLeast(1f)
            val path = if (drawPath.points.size > 1) {
                Path().apply {
                    val first = drawPath.points[0]
                    moveTo(
                        targetBounds.left + first.x * targetBounds.width,
                        targetBounds.top + first.y * targetBounds.height
                    )
                    for (i in 1 until drawPath.points.size) {
                        val prev = drawPath.points[i - 1]
                        val curr = drawPath.points[i]
                        val prevX = targetBounds.left + prev.x * targetBounds.width
                        val prevY = targetBounds.top + prev.y * targetBounds.height
                        val currX = targetBounds.left + curr.x * targetBounds.width
                        val currY = targetBounds.top + curr.y * targetBounds.height
                        quadraticTo(prevX, prevY, (prevX + currX) * 0.5f, (prevY + currY) * 0.5f)
                    }
                    val last = drawPath.points.last()
                    lineTo(
                        targetBounds.left + last.x * targetBounds.width,
                        targetBounds.top + last.y * targetBounds.height
                    )
                }
            } else {
                null
            }
            val firstPoint = drawPath.points.firstOrNull()?.let { first ->
                Offset(
                    targetBounds.left + first.x * targetBounds.width,
                    targetBounds.top + first.y * targetBounds.height
                )
            }
            CompiledStroke(
                path = path,
                firstPoint = firstPoint,
                strokePx = strokePx,
                color = drawPath.color,
                isEraser = drawPath.isEraser,
                isPixelate = drawPath.isPixelate
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .then(
                    if (isDrawingMode) {
                        Modifier.pointerInput(isEraserActive) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val bounds = latestBounds
                                if (!bounds.contains(down.position)) return@awaitEachGesture

                                down.consume()
                                activePoints.clear()
                                livePath.rewind()
                                activePoints.add(down.position)
                                livePath.moveTo(down.position.x, down.position.y)
                                liveRedrawTick++

                                var prevPoint = down.position
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        change.consume()

                                        val clamped = Offset(
                                            change.position.x.coerceIn(bounds.left, bounds.right),
                                            change.position.y.coerceIn(bounds.top, bounds.bottom)
                                        )
                                        if ((clamped - prevPoint).getDistanceSquared() >= 2.25f) {
                                            val mid = Offset(
                                                (prevPoint.x + clamped.x) * 0.5f,
                                                (prevPoint.y + clamped.y) * 0.5f
                                            )
                                            livePath.quadraticTo(prevPoint.x, prevPoint.y, mid.x, mid.y)
                                            activePoints.add(clamped)
                                            prevPoint = clamped
                                            liveRedrawTick++
                                        }
                                    }

                                    if (activePoints.isNotEmpty()) {
                                        val w = bounds.width.coerceAtLeast(1f)
                                        val h = bounds.height.coerceAtLeast(1f)
                                        val normPoints = activePoints.map { pt ->
                                            Offset(
                                                x = ((pt.x - bounds.left) / w).coerceIn(0f, 1f),
                                                y = ((pt.y - bounds.top) / h).coerceIn(0f, 1f)
                                            )
                                        }
                                        val mode = latestBrushMode
                                        latestOnAddPath(
                                            DrawPathData(
                                                points = normPoints,
                                                color = if (mode == DrawBrushMode.ERASER) Color.Transparent else latestBrushColor,
                                                strokeWidth = latestStrokeWidth,
                                                brushMode = mode
                                            )
                                        )
                                    }
                                } finally {
                                    activePoints.clear()
                                    livePath.rewind()
                                    liveRedrawTick++
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            // Suscripcion exclusivamente en fase Draw al contador de trazo en vivo
            @Suppress("UNUSED_VARIABLE")
            val tick = liveRedrawTick

            clipRect(
                left = targetBounds.left,
                top = targetBounds.top,
                right = targetBounds.right,
                bottom = targetBounds.bottom
            ) {
                for (i in compiledStrokes.indices) {
                    val stroke = compiledStrokes[i]
                    drawCompiledStroke(
                        path = stroke.path,
                        singlePoint = stroke.firstPoint,
                        strokePx = stroke.strokePx,
                        color = stroke.color,
                        isEraser = stroke.isEraser,
                        isPixelate = stroke.isPixelate,
                        pixelShaderBrush = pixelShaderBrush
                    )
                }

                if (activePoints.isNotEmpty()) {
                    val liveStrokePx = (strokeWidth * (targetBounds.width / 400f)).coerceAtLeast(1f)
                    drawCompiledStroke(
                        path = if (activePoints.size > 1) livePath else null,
                        singlePoint = activePoints.firstOrNull(),
                        strokePx = liveStrokePx,
                        color = brushColor,
                        isEraser = brushMode == DrawBrushMode.ERASER,
                        isPixelate = brushMode == DrawBrushMode.PIXELATE,
                        pixelShaderBrush = pixelShaderBrush
                    )
                }
            }
        }

        if (textStickers.isNotEmpty() || isTextMode) {
            TextStickerOverlay(
                stickers = textStickers,
                bounds = targetBounds,
                isTextMode = isTextMode,
                onGestureStart = onStickerGestureStart,
                onUpdateStickerTransient = onUpdateTextStickerTransient,
                onEditSticker = onEditTextSticker,
                onDeleteSticker = onDeleteTextSticker
            )
        }
    }
}

private fun DrawScope.drawCompiledStroke(
    path: Path?,
    singlePoint: Offset?,
    strokePx: Float,
    color: Color,
    isEraser: Boolean,
    isPixelate: Boolean,
    pixelShaderBrush: Brush?
) {
    when {
        path != null -> {
            when {
                isEraser -> {
                    drawPath(
                        path = path,
                        color = Color.Black,
                        style = Stroke(
                            width = strokePx * 1.5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        ),
                        blendMode = BlendMode.Clear
                    )
                }
                isPixelate && pixelShaderBrush != null -> {
                    drawPath(
                        path = path,
                        brush = pixelShaderBrush,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
                else -> {
                    drawPath(
                        path = path,
                        color = if (isPixelate) Color.Gray.copy(alpha = 0.8f) else color,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
        singlePoint != null -> {
            when {
                isEraser -> {
                    drawCircle(
                        color = Color.Black,
                        radius = (strokePx * 1.5f) / 2f,
                        center = singlePoint,
                        blendMode = BlendMode.Clear
                    )
                }
                isPixelate && pixelShaderBrush != null -> {
                    drawCircle(
                        brush = pixelShaderBrush,
                        radius = strokePx / 2f,
                        center = singlePoint
                    )
                }
                else -> {
                    drawCircle(
                        color = if (isPixelate) Color.Gray.copy(alpha = 0.8f) else color,
                        radius = strokePx / 2f,
                        center = singlePoint
                    )
                }
            }
        }
    }
}
