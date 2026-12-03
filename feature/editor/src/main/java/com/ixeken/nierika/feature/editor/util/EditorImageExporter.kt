package com.ixeken.nierika.feature.editor.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.HardwareRenderer
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.toArgb
import androidx.exifinterface.media.ExifInterface
import com.ixeken.nierika.core.mediastore.copyExifMetadata
import com.ixeken.nierika.feature.editor.EditorUiState
import com.ixeken.nierika.feature.editor.model.CanvasBackgroundMode
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DeviceFrameFitMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.DeviceScreenGlassColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Utilitario de exportacion y renderizado de imagenes editadas en segundo plano.
 * Aplica recorte no destructivo por coordenadas normalizadas, matriz de color, expansion de lienzo
 * con desenfoque GPU via [RenderEffect] y estampado unificado de anotaciones conservando EXIF.
 */
object EditorImageExporter {

    suspend fun saveEditedImage(
        context: Context,
        state: EditorUiState
    ): Result<String> = withContext(Dispatchers.IO) {
        var originalBitmap: Bitmap? = null
        var transformedBitmap: Bitmap? = null
        var croppedBitmap: Bitmap? = null
        var colorAdjustedBitmap: Bitmap? = null
        var expandedBitmap: Bitmap? = null
        var finalOutputBitmap: Bitmap? = null

        try {
            val sourceUri = Uri.parse(state.mediaUri)
            val exifOrientation = try {
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val exifRotation = when (exifOrientation) {
                ExifInterface.ORIENTATION_ROTATE_90,
                ExifInterface.ORIENTATION_TRANSPOSE -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270,
                ExifInterface.ORIENTATION_TRANSVERSE -> 270f
                else -> 0f
            }
            val exifFlipHorizontal = exifOrientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
            val exifFlipVertical = exifOrientation == ExifInterface.ORIENTATION_FLIP_VERTICAL

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            val maxDimension = 4096
            var sampleSize = 1
            if (boundsOptions.outWidth > maxDimension || boundsOptions.outHeight > maxDimension) {
                val halfW = boundsOptions.outWidth / 2
                val halfH = boundsOptions.outHeight / 2
                while ((halfW / sampleSize) >= maxDimension || (halfH / sampleSize) >= maxDimension) {
                    sampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            originalBitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext Result.failure(Exception("No se pudo decodificar la imagen de origen"))

            // 1. Aplicar orientacion EXIF + rotacion y reflejo elegidos por el usuario
            val totalRotation = (exifRotation + state.rotationDegrees) % 360f
            val finalFlipH = state.isFlippedHorizontally xor exifFlipHorizontal
            val finalFlipV = state.isFlippedVertically xor exifFlipVertical
            transformedBitmap = if (totalRotation != 0f || finalFlipH || finalFlipV) {
                val matrix = Matrix().apply {
                    postRotate(totalRotation)
                    postScale(
                        if (finalFlipH) -1f else 1f,
                        if (finalFlipV) -1f else 1f,
                        originalBitmap.width / 2f,
                        originalBitmap.height / 2f
                    )
                }
                Bitmap.createBitmap(
                    originalBitmap,
                    0,
                    0,
                    originalBitmap.width,
                    originalBitmap.height,
                    matrix,
                    true
                )
            } else {
                originalBitmap
            }

            // 2. Aplicar recorte normalizado no destructivo o proporcion fija de respaldo
            val cropBounds = state.photoCropBounds?.takeIf {
                it.left > 0.002f || it.top > 0.002f || it.right < 0.998f || it.bottom < 0.998f
            }
            croppedBitmap = if (cropBounds != null) {
                val cropX = (cropBounds.left * transformedBitmap.width).roundToInt()
                    .coerceIn(0, (transformedBitmap.width - 1).coerceAtLeast(0))
                val cropY = (cropBounds.top * transformedBitmap.height).roundToInt()
                    .coerceIn(0, (transformedBitmap.height - 1).coerceAtLeast(0))
                val cropW = (cropBounds.width * transformedBitmap.width).roundToInt()
                    .coerceIn(1, (transformedBitmap.width - cropX).coerceAtLeast(1))
                val cropH = (cropBounds.height * transformedBitmap.height).roundToInt()
                    .coerceIn(1, (transformedBitmap.height - cropY).coerceAtLeast(1))
                Bitmap.createBitmap(transformedBitmap, cropX, cropY, cropW, cropH)
            } else {
                val targetCropRatio = when {
                    state.selectedAspectRatio == CropAspectRatio.OTHER && state.customAspectRatioPair != null ->
                        state.customAspectRatioPair.first / state.customAspectRatioPair.second
                    state.selectedAspectRatio.ratio != null -> state.selectedAspectRatio.ratio
                    else -> null
                }
                if (targetCropRatio != null) {
                    val currentRatio = transformedBitmap.width.toFloat() / transformedBitmap.height.toFloat()
                    val (cropW, cropH) = if (currentRatio > targetCropRatio) {
                        Pair((transformedBitmap.height * targetCropRatio).toInt(), transformedBitmap.height)
                    } else {
                        Pair(transformedBitmap.width, (transformedBitmap.width / targetCropRatio).toInt())
                    }
                    val cropX = ((transformedBitmap.width - cropW) / 2).coerceAtLeast(0)
                    val cropY = ((transformedBitmap.height - cropH) / 2).coerceAtLeast(0)
                    val validW = cropW.coerceIn(1, transformedBitmap.width - cropX)
                    val validH = cropH.coerceIn(1, transformedBitmap.height - cropY)
                    Bitmap.createBitmap(transformedBitmap, cropX, cropY, validW, validH)
                } else {
                    transformedBitmap
                }
            }

            // Liberar bitmaps previos que ya no son referenciados para reducir pico de memoria
            if (originalBitmap !== transformedBitmap && originalBitmap !== croppedBitmap) {
                originalBitmap.recycle()
                originalBitmap = null
            }
            if (transformedBitmap !== croppedBitmap) {
                transformedBitmap.recycle()
                transformedBitmap = null
            }

            // 3. Aplicar matriz de color solo cuando existen ajustes no neutros
            val activeMatrix = state.colorMatrixOrNull
            colorAdjustedBitmap = if (activeMatrix != null) {
                Bitmap.createBitmap(croppedBitmap.width, croppedBitmap.height, Bitmap.Config.ARGB_8888).also { dst ->
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = ColorMatrixColorFilter(activeMatrix.values)
                    }
                    Canvas(dst).drawBitmap(croppedBitmap, 0f, 0f, paint)
                }
            } else {
                croppedBitmap
            }

            if (croppedBitmap !== colorAdjustedBitmap) {
                croppedBitmap.recycle()
                croppedBitmap = null
            }

            // 4. Expansion de lienzo y marco de dispositivo con fondo transparente, solido o desenfoque GPU
            val hasDeviceFrame = state.deviceFrameType != DeviceFrameType.NONE
            val hasPadding = state.canvasPaddingX > 0f || state.canvasPaddingY > 0f
            val isCanvasActive = hasDeviceFrame || (state.isCanvasEnabled && hasPadding)

            expandedBitmap = if (hasDeviceFrame) {
                val baseW = colorAdjustedBitmap.width.toFloat()
                val baseH = colorAdjustedBitmap.height.toFloat()
                val layout = DeviceFrameRenderer.computeLayout(
                    sourceWidth = baseW,
                    sourceHeight = baseH,
                    frameType = state.deviceFrameType,
                    orientation = state.deviceFrameOrientation,
                    paddingX = state.canvasPaddingX,
                    paddingY = state.canvasPaddingY
                )

                Bitmap.createBitmap(layout.canvasWidth, layout.canvasHeight, Bitmap.Config.ARGB_8888).also { dst ->
                    val expandedCanvas = Canvas(dst)
                    drawCanvasBackdrop(
                        canvas = expandedCanvas,
                        source = colorAdjustedBitmap,
                        targetW = layout.canvasWidth,
                        targetH = layout.canvasHeight,
                        state = state
                    )

                    DeviceFrameRenderer.drawShadowAndChassis(
                        canvas = expandedCanvas,
                        layout = layout,
                        finish = state.deviceFrameFinish
                    )

                    val clipSave = expandedCanvas.save()
                    try {
                        expandedCanvas.clipPath(DeviceFrameRenderer.buildScreenClipPath(layout))
                        if (state.deviceFrameFitMode == DeviceFrameFitMode.FIT) {
                            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = DeviceScreenGlassColor.toArgb()
                            }
                            expandedCanvas.drawRect(layout.screenRect.toAndroidRectF(), fillPaint)
                        }
                        val dstRect = DeviceFrameRenderer.computeMediaDestinationRect(
                            sourceWidth = baseW,
                            sourceHeight = baseH,
                            screenRect = layout.screenRect,
                            fitMode = state.deviceFrameFitMode
                        ).toAndroidRectF()
                        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        expandedCanvas.drawBitmap(colorAdjustedBitmap, null, dstRect, imagePaint)
                    } finally {
                        expandedCanvas.restoreToCount(clipSave)
                    }
                }
            } else if (isCanvasActive) {
                val baseW = colorAdjustedBitmap.width
                val baseH = colorAdjustedBitmap.height
                val targetW = (baseW * (1f + state.canvasPaddingX)).toInt().coerceAtLeast(1)
                val targetH = (baseH * (1f + state.canvasPaddingY)).toInt().coerceAtLeast(1)

                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).also { dst ->
                    val expandedCanvas = Canvas(dst)
                    drawCanvasBackdrop(
                        canvas = expandedCanvas,
                        source = colorAdjustedBitmap,
                        targetW = targetW,
                        targetH = targetH,
                        state = state
                    )
                    val imgLeft = (targetW - baseW) / 2f
                    val imgTop = (targetH - baseH) / 2f
                    expandedCanvas.drawBitmap(colorAdjustedBitmap, imgLeft, imgTop, null)
                }
            } else {
                colorAdjustedBitmap
            }

            if (colorAdjustedBitmap !== expandedBitmap) {
                colorAdjustedBitmap.recycle()
                colorAdjustedBitmap = null
            }

            // 5. Estampado unificado de trazos y stickers con aislamiento saveLayer para el borrador
            val hasMarkup = state.drawingPaths.isNotEmpty() || state.textStickers.isNotEmpty()
            finalOutputBitmap = if (hasMarkup) {
                val mutableTarget = if (expandedBitmap.isMutable) {
                    expandedBitmap
                } else {
                    expandedBitmap.copy(Bitmap.Config.ARGB_8888, true)
                }
                EditorMarkupRenderer.drawMarkup(
                    canvas = Canvas(mutableTarget),
                    outW = mutableTarget.width.toFloat(),
                    outH = mutableTarget.height.toFloat(),
                    drawingPaths = state.drawingPaths,
                    textStickers = state.textStickers,
                    pixelSourceBitmap = mutableTarget
                )
                mutableTarget
            } else {
                expandedBitmap
            }

            if (expandedBitmap !== finalOutputBitmap) {
                expandedBitmap.recycle()
                expandedBitmap = null
            }

            // 6. Guardar en MediaStore como PNG cuando existe canal alfa sin fondo o JPEG en caso contrario
            val exportTransparentPng = isCanvasActive && state.canvasBgMode == CanvasBackgroundMode.NONE
            val extension = if (exportTransparentPng) "png" else "jpg"
            val mimeType = if (exportTransparentPng) "image/png" else "image/jpeg"
            val compressFormat = if (exportTransparentPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val compressQuality = if (exportTransparentPng) 100 else 95

            val fileName = "Nierika_Edit_${System.currentTimeMillis()}.$extension"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Nierika")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val outputUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext Result.failure(Exception("No se pudo crear entrada en MediaStore"))

            resolver.openOutputStream(outputUri)?.use { outputStream ->
                finalOutputBitmap.compress(compressFormat, compressQuality, outputStream)
                outputStream.flush()
            } ?: return@withContext Result.failure(Exception("No se pudo abrir flujo de salida"))

            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(outputUri, contentValues, null, null)

            context.copyExifMetadata(sourceUri, outputUri)

            Result.success(outputUri.toString())
        } catch (oom: OutOfMemoryError) {
            Result.failure(Exception("Memoria insuficiente para exportar la imagen a maxima resolucion"))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            val recycled = HashSet<Bitmap>(6)
            listOf(originalBitmap, transformedBitmap, croppedBitmap, colorAdjustedBitmap, expandedBitmap, finalOutputBitmap)
                .forEach { bmp ->
                    if (bmp != null && recycled.add(bmp) && !bmp.isRecycled) {
                        bmp.recycle()
                    }
                }
        }
    }

    private fun drawCanvasBackdrop(
        canvas: Canvas,
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        state: EditorUiState
    ) {
        when (state.canvasBgMode) {
            CanvasBackgroundMode.NONE -> Unit
            CanvasBackgroundMode.SOLID -> canvas.drawColor(state.canvasSolidColor.toArgb())
            CanvasBackgroundMode.BLUR -> {
                val blurredBg = createGpuBlurredBackground(
                    source = source,
                    targetW = targetW,
                    targetH = targetH,
                    radius = state.canvasBlurRadius
                )
                try {
                    canvas.drawBitmap(blurredBg, 0f, 0f, null)
                } finally {
                    if (blurredBg !== source) blurredBg.recycle()
                }
            }
        }
    }

    /**
     * Genera el fondo desenfocado en GPU mediante [RenderEffect.createBlurEffect] y [HardwareRenderer]
     * disponible de forma nativa desde API 31, reemplazando el StackBlur por CPU.
     */
    private fun createGpuBlurredBackground(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        radius: Float
    ): Bitmap {
        val sampleW = 400
        val srcRatio = source.height.toFloat() / source.width.toFloat().coerceAtLeast(0.01f)
        val sampleH = (sampleW * srcRatio).toInt().coerceIn(50, 1000)
        val sampleBitmap = Bitmap.createScaledBitmap(source, sampleW, sampleH, true)
        val blurPx = ((radius / 50f).coerceIn(0.02f, 1f) * 28f).coerceIn(1f, 32f)

        var imageReader: ImageReader? = null
        var renderer: HardwareRenderer? = null
        var blurredSample: Bitmap? = null

        try {
            imageReader = ImageReader.newInstance(
                sampleW,
                sampleH,
                PixelFormat.RGBA_8888,
                1,
                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
            )
            val renderNode = RenderNode("nierika_canvas_blur").apply {
                setPosition(0, 0, sampleW, sampleH)
                setRenderEffect(
                    RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                )
            }
            val canvas = renderNode.beginRecording()
            canvas.drawBitmap(sampleBitmap, 0f, 0f, null)
            renderNode.endRecording()

            renderer = HardwareRenderer().apply {
                setSurface(imageReader.surface)
                setContentRoot(renderNode)
                createRenderRequest().setWaitForPresent(true).syncAndDraw()
            }

            imageReader.acquireNextImage()?.use { image ->
                image.hardwareBuffer?.use { buffer ->
                    val hwBmp = Bitmap.wrapHardwareBuffer(buffer, null)
                    try {
                        blurredSample = hwBmp?.copy(Bitmap.Config.ARGB_8888, false)
                    } finally {
                        hwBmp?.recycle()
                    }
                }
            }
        } catch (_: Throwable) {
            // Respaldo seguro si el dispositivo no soporta HardwareRenderer fuera de pantalla
        } finally {
            runCatching { renderer?.destroy() }
            runCatching { imageReader?.close() }
        }

        val readySample = blurredSample ?: sampleBitmap
        return try {
            Bitmap.createScaledBitmap(readySample, targetW, targetH, true)
        } finally {
            val copy = blurredSample
            if (copy != null && copy !== sampleBitmap) copy.recycle()
            if (sampleBitmap !== source) sampleBitmap.recycle()
        }
    }
}
