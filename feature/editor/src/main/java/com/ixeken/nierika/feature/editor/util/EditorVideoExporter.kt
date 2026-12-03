package com.ixeken.nierika.feature.editor.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.ixeken.nierika.feature.editor.EditorUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Utilitario de exportacion de video con Media3 Transformer y captura de fotograma en alta resolucion.
 * Aplica recorte temporal, velocidad sincronizada de audio y video, volumen de audio, matriz de color
 * OpenGL via [RgbMatrix], transformaciones geometricas, recorte espacial y overlays con cancelacion real.
 */
@OptIn(UnstableApi::class)
object EditorVideoExporter {

    suspend fun exportVideo(
        context: Context,
        state: EditorUiState,
        onProgress: (Float) -> Unit
    ): Result<String> {
        val cacheFile = File(context.cacheAreaDir(), "temp_export_${System.currentTimeMillis()}.mp4")
        var overlayBitmap: Bitmap? = null

        return try {
            val sourceUri = Uri.parse(state.mediaUri)

            var videoWidth = 1280
            var videoHeight = 720
            var videoRotation = 0

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, sourceUri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                    ?.takeIf { it > 0 }?.let { videoWidth = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                    ?.takeIf { it > 0 }?.let { videoHeight = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()
                    ?.let { videoRotation = it }
            } catch (_: Exception) {
                // Conserva dimensiones seguras por defecto si falla la lectura de metadatos
            } finally {
                runCatching { retriever.release() }
            }

            val isRotated90or270 = videoRotation == 90 || videoRotation == 270
            val baseEffectiveW = if (isRotated90or270) videoHeight else videoWidth
            val baseEffectiveH = if (isRotated90or270) videoWidth else videoHeight
            val isUserRotated90 = (abs(state.rotationDegrees.toInt() / 90) % 2) == 1
            val effectiveW = if (isUserRotated90) baseEffectiveH else baseEffectiveW
            val effectiveH = if (isUserRotated90) baseEffectiveW else baseEffectiveH

            // 1. Recorte temporal exacto
            val clippingConfig = MediaItem.ClippingConfiguration.Builder().apply {
                if (state.trimStartMs > 0L) {
                    setStartPositionMs(state.trimStartMs)
                }
                if (state.trimEndMs > 0L && (state.videoDurationMs <= 0L || state.trimEndMs < state.videoDurationMs)) {
                    setEndPositionMs(state.trimEndMs)
                }
                setStartsAtKeyFrame(false)
            }.build()

            val mediaItem = MediaItem.Builder()
                .setUri(sourceUri)
                .setClippingConfiguration(clippingConfig)
                .build()

            // 2. Efectos de video y audio
            val videoEffects = mutableListOf<Effect>()
            val audioProcessors = mutableListOf<AudioProcessor>()

            // 2a. Matriz de color en GPU OpenGL si existen ajustes no neutros
            state.colorMatrixOrNull?.let { cm ->
                val glMatrix = ColorMatrixUtils.toOpenGlRgbMatrix4x4(cm)
                videoEffects.add(RgbMatrix { _, _ -> glMatrix })
            }

            // 2b. Rotacion y volteo
            if (state.rotationDegrees != 0f || state.isFlippedHorizontally || state.isFlippedVertically) {
                val scaleX = if (state.isFlippedHorizontally) -1f else 1f
                val scaleY = if (state.isFlippedVertically) -1f else 1f
                videoEffects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees(-state.rotationDegrees)
                        .setScale(scaleX, scaleY)
                        .build()
                )
            }

            // 2c. Recorte espacial en NDC [-1f..1f]
            val crop = state.videoCropBounds
            val isCropped = crop != null &&
                (crop.left > 0.001f || crop.top > 0.001f || crop.right < 0.999f || crop.bottom < 0.999f)
            if (crop != null && isCropped) {
                val ndcLeft = -1f + 2f * crop.left
                val ndcRight = -1f + 2f * crop.right
                val ndcBottom = 1f - 2f * crop.bottom
                val ndcTop = 1f - 2f * crop.top
                videoEffects.add(Crop(ndcLeft, ndcRight, ndcBottom, ndcTop))
            }

            // 2d. Overlay unificado de trazos y stickers de texto
            if (state.textStickers.isNotEmpty() || state.drawingPaths.isNotEmpty()) {
                val overlayW = if (crop != null && isCropped) (effectiveW * crop.width).toInt().coerceAtLeast(16) else effectiveW
                val overlayH = if (crop != null && isCropped) (effectiveH * crop.height).toInt().coerceAtLeast(16) else effectiveH
                overlayBitmap = Bitmap.createBitmap(overlayW, overlayH, Bitmap.Config.ARGB_8888).also { bmp ->
                    EditorMarkupRenderer.drawMarkup(
                        canvas = Canvas(bmp),
                        outW = overlayW.toFloat(),
                        outH = overlayH.toFloat(),
                        drawingPaths = state.drawingPaths,
                        textStickers = state.textStickers
                    )
                }
                val bitmapOverlay = BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)
                videoEffects.add(OverlayEffect(listOf(bitmapOverlay)))
            }

            // 2e. Volumen de audio cuando no esta silenciado ni en 100%
            val removeAudio = state.isVideoMuted || state.videoVolume <= 0.001f
            if (!removeAudio && abs(state.videoVolume - 1.0f) > 0.005f) {
                audioProcessors.add(VolumeGainAudioProcessor(state.videoVolume))
            }

            // 2f. Velocidad sincronizada de video y audio mediante setSpeed(SpeedProvider) de Media3 1.11
            val hasSpeedChange = abs(state.videoSpeed - 1.0f) > 0.01f
            val editedMediaItemBuilder = EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(removeAudio)

            if (hasSpeedChange) {
                val factor = state.videoSpeed.coerceIn(0.25f, 4.0f)
                val constantSpeed = object : SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = factor
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                }
                editedMediaItemBuilder.setSpeed(constantSpeed)
            }

            if (audioProcessors.isNotEmpty() || videoEffects.isNotEmpty()) {
                editedMediaItemBuilder.setEffects(Effects(audioProcessors, videoEffects))
            }

            val editedMediaItem = editedMediaItemBuilder.build()

            if (cacheFile.exists()) cacheFile.delete()

            var isCompleted = false
            var exportError: Throwable? = null

            // 3. Ejecutar Media3 Transformer en Main Looper con soporte real de cancelacion
            withContext(Dispatchers.Main) {
                val transformer = Transformer.Builder(context)
                    .experimentalSetTrimOptimizationEnabled(
                        !hasSpeedChange && videoEffects.isEmpty() && audioProcessors.isEmpty()
                    )
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            isCompleted = true
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            exportError = exportException
                            isCompleted = true
                        }
                    })
                    .build()

                transformer.start(editedMediaItem, cacheFile.absolutePath)

                try {
                    val progressHolder = ProgressHolder()
                    while (!isCompleted) {
                        val stateResult = transformer.getProgress(progressHolder)
                        if (stateResult == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(progressHolder.progress / 100f)
                        }
                        delay(100)
                    }
                } catch (ce: CancellationException) {
                    transformer.cancel()
                    throw ce
                }
            }

            exportError?.let {
                return Result.failure(it)
            }

            // 4. Registrar MP4 resultante en MediaStore
            withContext(Dispatchers.IO) {
                val fileName = "Nierika_Video_${System.currentTimeMillis()}.mp4"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Nierika")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val outputUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext Result.failure(Exception("No se pudo crear entrada de video en MediaStore"))

                resolver.openOutputStream(outputUri)?.use { outStream ->
                    cacheFile.inputStream().use { inStream ->
                        inStream.copyTo(outStream)
                    }
                } ?: return@withContext Result.failure(Exception("No se pudo escribir el video en MediaStore"))

                contentValues.clear()
                contentValues.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(outputUri, contentValues, null, null)

                Result.success(outputUri.toString())
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            if (cacheFile.exists()) cacheFile.delete()
            overlayBitmap?.recycle()
        }
    }

    /**
     * Captura el fotograma exacto del video en [positionMs] aplicando rotacion, reflejo,
     * recorte espacial, matriz de color y markup, y lo guarda como JPEG en `Pictures/Nierika`.
     */
    suspend fun captureCurrentFrame(
        context: Context,
        state: EditorUiState,
        positionMs: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var rawFrame: Bitmap? = null
        var outputBitmap: Bitmap? = null
        var overlayBitmap: Bitmap? = null

        try {
            val sourceUri = Uri.parse(state.mediaUri)
            retriever.setDataSource(context, sourceUri)
            val timeUs = positionMs.coerceAtLeast(0L) * 1000L
            rawFrame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext Result.failure(Exception("No se pudo extraer el fotograma del video"))

            val isRot90 = (abs(state.rotationDegrees.toInt() / 90) % 2) == 1
            val postRotW = if (isRot90) rawFrame.height else rawFrame.width
            val postRotH = if (isRot90) rawFrame.width else rawFrame.height
            val crop = state.videoCropBounds?.takeIf {
                it.left > 0.005f || it.top > 0.005f || it.right < 0.995f || it.bottom < 0.995f
            }
            val outW = (postRotW * (crop?.width ?: 1f)).roundToInt().coerceAtLeast(16)
            val outH = (postRotH * (crop?.height ?: 1f)).roundToInt().coerceAtLeast(16)

            outputBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val framePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                state.colorMatrixOrNull?.let { cm ->
                    colorFilter = ColorMatrixColorFilter(cm.values)
                }
            }
            if (state.drawingPaths.isNotEmpty() || state.textStickers.isNotEmpty()) {
                overlayBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888).also { bmp ->
                    EditorMarkupRenderer.drawMarkup(
                        canvas = Canvas(bmp),
                        outW = outW.toFloat(),
                        outH = outH.toFloat(),
                        drawingPaths = state.drawingPaths,
                        textStickers = state.textStickers
                    )
                }
            }

            EditorGifExporter.renderFrameToCanvas(
                source = rawFrame,
                targetCanvas = Canvas(outputBitmap),
                outW = outW,
                outH = outH,
                rotationDegrees = state.rotationDegrees,
                flipH = state.isFlippedHorizontally,
                flipV = state.isFlippedVertically,
                crop = crop,
                framePaint = framePaint,
                overlayBitmap = overlayBitmap
            )

            val fileName = "Nierika_Frame_${System.currentTimeMillis()}.jpg"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Nierika")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val outputUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext Result.failure(Exception("No se pudo crear archivo de fotograma"))

            resolver.openOutputStream(outputUri)?.use { out ->
                outputBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                out.flush()
            } ?: return@withContext Result.failure(Exception("No se pudo guardar el fotograma"))

            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(outputUri, contentValues, null, null)

            Result.success(outputUri.toString())
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
            rawFrame?.recycle()
            outputBitmap?.recycle()
            overlayBitmap?.recycle()
        }
    }

    private fun Context.cacheAreaDir(): File = externalCacheDir ?: cacheDir
}

/**
 * Procesador de audio PCM-16 lineal ligero sobre [BaseAudioProcessor] de Media3 para aplicar
 * el nivel de volumen configurado en `VideoVolumeToolbar` durante la exportacion MP4.
 */
@UnstableApi
private class VolumeGainAudioProcessor(
    gain: Float
) : BaseAudioProcessor() {

    private val clampedGain = gain.coerceIn(0f, 1f)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short.toInt()
            val scaled = (sample * clampedGain).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            out.putShort(scaled)
        }
        out.flip()
    }
}
