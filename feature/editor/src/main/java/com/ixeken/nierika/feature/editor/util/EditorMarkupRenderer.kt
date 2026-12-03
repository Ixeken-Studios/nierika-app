package com.ixeken.nierika.feature.editor.util

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.ixeken.nierika.feature.editor.model.DrawPathData
import com.ixeken.nierika.feature.editor.model.TextBackgroundStyle
import com.ixeken.nierika.feature.editor.model.TextStickerData

/**
 * Renderizador unificado de trazos a mano alzada y stickers de texto sobre un [Canvas] nativo.
 * Comparte la misma logica exacta entre exportacion de fotos, video, GIF y captura de fotogramas,
 * aislando los trazos en una capa `saveLayer` para que el borrador nunca perfore la imagen base.
 */
object EditorMarkupRenderer {

    /**
     * Dibuja trazos y capas de texto normalizadas sobre [canvas] usando las dimensiones [outW] x [outH].
     * Si [pixelSourceBitmap] se proporciona y existen trazos de pixelado, construye el shader
     * mosaico una sola vez y recicla sus bitmaps temporales antes de retornar.
     */
    fun drawMarkup(
        canvas: Canvas,
        outW: Float,
        outH: Float,
        drawingPaths: List<DrawPathData>,
        textStickers: List<TextStickerData>,
        pixelSourceBitmap: Bitmap? = null
    ) {
        if (drawingPaths.isEmpty() && textStickers.isEmpty()) return

        if (drawingPaths.isNotEmpty()) {
            var pixelatedBitmap: Bitmap? = null
            val pixelShader = if (pixelSourceBitmap != null && drawingPaths.any { it.isPixelate }) {
                val block = (pixelSourceBitmap.width / 80).coerceIn(6, 18)
                val smallW = (pixelSourceBitmap.width / block).coerceAtLeast(1)
                val smallH = (pixelSourceBitmap.height / block).coerceAtLeast(1)
                val small = Bitmap.createScaledBitmap(pixelSourceBitmap, smallW, smallH, false)
                val scaled = Bitmap.createScaledBitmap(small, pixelSourceBitmap.width, pixelSourceBitmap.height, false)
                if (small !== scaled) small.recycle()
                pixelatedBitmap = scaled
                BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            } else {
                null
            }

            // Aisla los trazos en una capa fuera de pantalla para que PorterDuff.Mode.CLEAR borre solo trazos
            val layerId = canvas.saveLayer(0f, 0f, outW, outH, null)
            try {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                }
                val clearXfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                val path = Path()

                drawingPaths.forEach { drawPath ->
                    if (drawPath.points.isEmpty()) return@forEach
                    val baseWidth = (drawPath.strokeWidth * (outW / 400f)).coerceAtLeast(1f)
                    val effectiveWidth = if (drawPath.isEraser) baseWidth * 1.5f else baseWidth

                    if (drawPath.points.size > 1) {
                        strokePaint.strokeWidth = effectiveWidth
                        configureBrushPaint(strokePaint, drawPath, pixelShader, clearXfermode)
                        path.rewind()
                        val first = drawPath.points[0]
                        path.moveTo(first.x * outW, first.y * outH)
                        for (i in 1 until drawPath.points.size) {
                            val prev = drawPath.points[i - 1]
                            val curr = drawPath.points[i]
                            val midX = ((prev.x + curr.x) * 0.5f) * outW
                            val midY = ((prev.y + curr.y) * 0.5f) * outH
                            path.quadTo(prev.x * outW, prev.y * outH, midX, midY)
                        }
                        val last = drawPath.points.last()
                        path.lineTo(last.x * outW, last.y * outH)
                        canvas.drawPath(path, strokePaint)
                    } else {
                        val first = drawPath.points[0]
                        configureBrushPaint(dotPaint, drawPath, pixelShader, clearXfermode)
                        canvas.drawCircle(first.x * outW, first.y * outH, effectiveWidth / 2f, dotPaint)
                    }
                }
            } finally {
                canvas.restoreToCount(layerId)
                pixelatedBitmap?.recycle()
            }
        }

        if (textStickers.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            val textBounds = Rect()
            val bgRect = RectF()

            textStickers.forEach { sticker ->
                val posX = sticker.positionNorm.x * outW
                val posY = sticker.positionNorm.y * outH
                val scaleFactor = sticker.scale * (outW / 400f)
                textPaint.textSize = sticker.fontSize * scaleFactor
                textPaint.color = when (sticker.bgStyle) {
                    TextBackgroundStyle.SOLID -> if (sticker.color == Color.White) {
                        android.graphics.Color.BLACK
                    } else {
                        android.graphics.Color.WHITE
                    }
                    TextBackgroundStyle.TRANSPARENT,
                    TextBackgroundStyle.SEMI_TRANSPARENT -> sticker.color.toArgb()
                }

                textPaint.getTextBounds(sticker.text, 0, sticker.text.length, textBounds)
                val textWidth = textPaint.measureText(sticker.text)
                val textHeight = textBounds.height().toFloat()
                val padX = 14f * scaleFactor
                val padY = 8f * scaleFactor

                canvas.save()
                canvas.translate(posX, posY)
                canvas.rotate(sticker.rotationDegrees)

                if (sticker.bgStyle != TextBackgroundStyle.TRANSPARENT) {
                    bgPaint.color = when (sticker.bgStyle) {
                        TextBackgroundStyle.TRANSPARENT -> android.graphics.Color.TRANSPARENT
                        TextBackgroundStyle.SEMI_TRANSPARENT -> android.graphics.Color.argb(165, 0, 0, 0)
                        TextBackgroundStyle.SOLID -> if (sticker.color == Color.White) {
                            android.graphics.Color.WHITE
                        } else {
                            sticker.color.toArgb()
                        }
                    }
                    bgRect.set(
                        -textWidth / 2f - padX,
                        -textHeight / 2f - padY,
                        textWidth / 2f + padX,
                        textHeight / 2f + padY
                    )
                    val cornerRadius = 12f * scaleFactor
                    canvas.drawRoundRect(bgRect, cornerRadius, cornerRadius, bgPaint)
                }

                canvas.drawText(sticker.text, 0f, -textBounds.exactCenterY(), textPaint)
                canvas.restore()
            }
        }
    }

    private fun configureBrushPaint(
        paint: Paint,
        drawPath: DrawPathData,
        pixelShader: BitmapShader?,
        clearXfermode: PorterDuffXfermode
    ) {
        paint.xfermode = null
        paint.shader = null
        when {
            drawPath.isEraser -> {
                paint.color = android.graphics.Color.BLACK
                paint.xfermode = clearXfermode
            }
            drawPath.isPixelate && pixelShader != null -> {
                paint.shader = pixelShader
            }
            else -> {
                paint.color = drawPath.color.toArgb()
            }
        }
    }
}
