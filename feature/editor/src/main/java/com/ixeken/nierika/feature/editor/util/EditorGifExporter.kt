package com.ixeken.nierika.feature.editor.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import com.ixeken.nierika.feature.editor.EditorUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.OutputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Configuracion inmutable para la exportacion de un clip de video a GIF89a animado.
 */
@Immutable
data class GifExportConfig(
    val startMs: Long,
    val endMs: Long,
    val fps: Int = 15,
    val maxDimensionPx: Int = 480
)

/**
 * Exportador de video a GIF89a puro en Kotlin sin dependencias nativas externas.
 * Extrae cuadros pre-escalados via [MediaMetadataRetriever.getScaledFrameAtTime], aplica las
 * ediciones activas del editor sobre un unico bitmap reutilizable, cuantiza cada cuadro a
 * 256 colores con median-cut rapido + tabla 5-5-5 y comprime con LZW estandar y bucle infinito.
 */
object EditorGifExporter {

    const val MAX_GIF_DURATION_MS = 10_000L
    const val QUICK_CLIP_DURATION_MS = 5_000L

    suspend fun exportVideoToGif(
        context: Context,
        state: EditorUiState,
        config: GifExportConfig,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.Default) {
        val retriever = MediaMetadataRetriever()
        var workBitmap: Bitmap? = null
        var overlayBitmap: Bitmap? = null
        var outputUri: Uri? = null

        try {
            val sourceUri = Uri.parse(state.mediaUri)
            retriever.setDataSource(context, sourceUri)

            val safeStartMs = config.startMs.coerceAtLeast(0L)
            val maxEndMs = if (state.videoDurationMs > 0L) {
                min(config.endMs, state.videoDurationMs)
            } else {
                config.endMs
            }
            val rawDurationMs = (maxEndMs - safeStartMs).coerceIn(500L, MAX_GIF_DURATION_MS)
            val speed = state.videoSpeed.coerceIn(0.25f, 4.0f)
            val outputDurationMs = (rawDurationMs / speed).toLong().coerceIn(400L, MAX_GIF_DURATION_MS)
            val fps = config.fps.coerceIn(6, 20)
            val frameCount = ((outputDurationMs * fps) / 1000L).toInt().coerceIn(2, 160)
            val delayCs = (100f / fps).roundToInt().coerceAtLeast(2)

            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
            val videoRot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val orientedW = if (videoRot == 90 || videoRot == 270) rawH else rawW
            val orientedH = if (videoRot == 90 || videoRot == 270) rawW else rawH
            val userRot90 = (kotlin.math.abs(state.rotationDegrees.toInt() / 90) % 2) == 1
            val postRotW = if (userRot90) orientedH else orientedW
            val postRotH = if (userRot90) orientedW else orientedH

            val crop = state.videoCropBounds?.takeIf {
                it.left > 0.005f || it.top > 0.005f || it.right < 0.995f || it.bottom < 0.995f
            }
            val croppedRatioW = (postRotW * (crop?.width ?: 1f)).coerceAtLeast(16f)
            val croppedRatioH = (postRotH * (crop?.height ?: 1f)).coerceAtLeast(16f)
            val maxDim = config.maxDimensionPx.coerceIn(240, 640)
            val scaleToTarget = min(maxDim / croppedRatioW, maxDim / croppedRatioH).coerceAtMost(1f)
            val outW = (croppedRatioW * scaleToTarget).roundToInt().coerceAtLeast(16)
            val outH = (croppedRatioH * scaleToTarget).roundToInt().coerceAtLeast(16)

            // Escala de decodificacion suficiente para cubrir el recorte sin decodificar 4K completos
            val decodeMaxDim = (maxDim / min(crop?.width ?: 1f, crop?.height ?: 1f))
                .roundToInt()
                .coerceIn(maxDim, 960)

            workBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val workCanvas = Canvas(workBitmap)
            val framePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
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

            val fileName = "Nierika_GIF_${System.currentTimeMillis()}.gif"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Nierika")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            outputUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext Result.failure(Exception("No se pudo crear el archivo GIF en MediaStore"))

            val pixels = IntArray(outW * outH)
            val encoder = Gif89aStreamEncoder(outW, outH)

            resolver.openOutputStream(outputUri)?.use { rawOut ->
                BufferedOutputStream(rawOut, 65536).use { buffered ->
                    encoder.writeHeader(buffered)

                    val stepMs = rawDurationMs.toFloat() / frameCount.toFloat()
                    for (index in 0 until frameCount) {
                        coroutineContext.ensureActive()
                        val sampleMs = (safeStartMs + (index * stepMs).toLong()).coerceAtMost(maxEndMs)
                        val rawFrame = retriever.getScaledFrameAtTime(
                            sampleMs * 1000L,
                            MediaMetadataRetriever.OPTION_CLOSEST,
                            decodeMaxDim,
                            decodeMaxDim
                        ) ?: retriever.getScaledFrameAtTime(
                            sampleMs * 1000L,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            decodeMaxDim,
                            decodeMaxDim
                        )

                        if (rawFrame != null) {
                            try {
                                renderFrameToCanvas(
                                    source = rawFrame,
                                    targetCanvas = workCanvas,
                                    outW = outW,
                                    outH = outH,
                                    rotationDegrees = state.rotationDegrees,
                                    flipH = state.isFlippedHorizontally,
                                    flipV = state.isFlippedVertically,
                                    crop = crop,
                                    framePaint = framePaint,
                                    overlayBitmap = overlayBitmap
                                )
                                workBitmap.getPixels(pixels, 0, outW, 0, 0, outW, outH)
                                encoder.writeFrame(buffered, pixels, delayCs)
                            } finally {
                                rawFrame.recycle()
                            }
                        }

                        onProgress(((index + 1).toFloat() / frameCount.toFloat()).coerceIn(0f, 1f))
                    }

                    encoder.writeTrailer(buffered)
                    buffered.flush()
                }
            } ?: return@withContext Result.failure(Exception("No se pudo abrir flujo de salida para GIF"))

            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(outputUri, contentValues, null, null)

            Result.success(outputUri.toString())
        } catch (ce: kotlinx.coroutines.CancellationException) {
            outputUri?.let { uri ->
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
            throw ce
        } catch (e: Exception) {
            outputUri?.let { uri ->
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
            workBitmap?.recycle()
            overlayBitmap?.recycle()
        }
    }

    internal fun renderFrameToCanvas(
        source: Bitmap,
        targetCanvas: Canvas,
        outW: Int,
        outH: Int,
        rotationDegrees: Float,
        flipH: Boolean,
        flipV: Boolean,
        crop: Rect?,
        framePaint: Paint,
        overlayBitmap: Bitmap?
    ) {
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val isRot90 = (kotlin.math.abs(rotationDegrees.toInt() / 90) % 2) == 1
        val rotW = if (isRot90) srcH else srcW
        val rotH = if (isRot90) srcW else srcH

        val cropL = (crop?.left ?: 0f) * rotW
        val cropT = (crop?.top ?: 0f) * rotH
        val cropW = ((crop?.width ?: 1f) * rotW).coerceAtLeast(1f)
        val cropH = ((crop?.height ?: 1f) * rotH).coerceAtLeast(1f)

        val matrix = Matrix().apply {
            postTranslate(-srcW / 2f, -srcH / 2f)
            postRotate(rotationDegrees)
            postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
            postTranslate(rotW / 2f - cropL, rotH / 2f - cropT)
            postScale(outW / cropW, outH / cropH)
        }

        targetCanvas.drawColor(android.graphics.Color.BLACK)
        targetCanvas.drawBitmap(source, matrix, framePaint)
        if (overlayBitmap != null) {
            targetCanvas.drawBitmap(overlayBitmap, 0f, 0f, null)
        }
    }
}

/**
 * Codificador GIF89a ligero con cuantizacion median-cut sobre histograma RGB 5-5-5 y compresion LZW.
 * Se mantiene autocontenido para evitar agregar librerias nativas o dependencias externas al APK.
 */
internal class Gif89aStreamEncoder(
    private val width: Int,
    private val height: Int
) {
    private val histogram = IntArray(32768)
    private val colorLut = ByteArray(32768)
    private val palette = ByteArray(256 * 3)
    private val indexedPixels = ByteArray(width * height)

    fun writeHeader(out: OutputStream) {
        // Firma GIF89a
        out.write(byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61))
        // Logical Screen Descriptor sin tabla global porque cada cuadro usa paleta local optima
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0x70) // 8-bit color resolution, sin GCT
        out.write(0x00)
        out.write(0x00)
        // Extension Netscape 2.0 para bucle infinito
        out.write(
            byteArrayOf(
                0x21, 0xFF.toByte(), 0x0B,
                'N'.code.toByte(), 'E'.code.toByte(), 'T'.code.toByte(),
                'S'.code.toByte(), 'C'.code.toByte(), 'A'.code.toByte(),
                'P'.code.toByte(), 'E'.code.toByte(), '2'.code.toByte(),
                '.'.code.toByte(), '0'.code.toByte(),
                0x03, 0x01, 0x00, 0x00, 0x00
            )
        )
    }

    fun writeFrame(out: OutputStream, argbPixels: IntArray, delayCs: Int) {
        quantizeFrame(argbPixels)

        // Graphic Control Extension
        out.write(0x21)
        out.write(0xF9)
        out.write(0x04)
        out.write(0x00)
        writeShortLE(out, delayCs)
        out.write(0x00)
        out.write(0x00)

        // Image Descriptor con tabla de color local de 256 colores
        out.write(0x2C)
        writeShortLE(out, 0)
        writeShortLE(out, 0)
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0x87) // LCT presente + tamano 2^(7+1) = 256

        out.write(palette)
        writeLzwCompressed(out, indexedPixels)
    }

    fun writeTrailer(out: OutputStream) {
        out.write(0x3B)
    }

    private fun quantizeFrame(argbPixels: IntArray) {
        histogram.fill(0)
        for (i in argbPixels.indices) {
            val px = argbPixels[i]
            val key = (((px shr 19) and 0x1F) shl 10) or
                (((px shr 11) and 0x1F) shl 5) or
                ((px shr 3) and 0x1F)
            histogram[key]++
        }

        val activeColors = ArrayList<Int>(1024)
        for (k in 0 until 32768) {
            if (histogram[k] > 0) activeColors.add(k)
        }
        if (activeColors.isEmpty()) {
            palette.fill(0)
            indexedPixels.fill(0)
            return
        }

        val boxes = ArrayList<ColorBox>(256)
        boxes.add(ColorBox(activeColors, 0, activeColors.size, histogram))

        while (boxes.size < 256) {
            var bestIdx = -1
            var bestScore = -1L
            for (i in boxes.indices) {
                val b = boxes[i]
                if (b.count > 1 && b.splitScore > bestScore) {
                    bestScore = b.splitScore
                    bestIdx = i
                }
            }
            if (bestIdx < 0) break
            val target = boxes.removeAt(bestIdx)
            val (left, right) = target.split(activeColors, histogram)
            boxes.add(left)
            boxes.add(right)
        }

        palette.fill(0)
        for (i in boxes.indices) {
            val b = boxes[i]
            val (r, g, bl) = b.averageRgb(activeColors, histogram)
            val base = i * 3
            palette[base] = r.toByte()
            palette[base + 1] = g.toByte()
            palette[base + 2] = bl.toByte()
            for (idx in b.start until b.end) {
                colorLut[activeColors[idx]] = i.toByte()
            }
        }

        for (i in argbPixels.indices) {
            val px = argbPixels[i]
            val key = (((px shr 19) and 0x1F) shl 10) or
                (((px shr 11) and 0x1F) shl 5) or
                ((px shr 3) and 0x1F)
            indexedPixels[i] = colorLut[key]
        }
    }

    private fun writeLzwCompressed(out: OutputStream, pixels: ByteArray) {
        val minCodeSize = 8
        out.write(minCodeSize)

        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        val maxTableSize = 4096
        val hashSize = 5003
        val hashKeys = IntArray(hashSize) { -1 }
        val hashVals = IntArray(hashSize)

        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        var bitBuffer = 0
        var bitCount = 0
        val block = ByteArray(256)
        var blockLen = 0

        fun flushBlock() {
            if (blockLen > 0) {
                out.write(blockLen)
                out.write(block, 0, blockLen)
                blockLen = 0
            }
        }

        fun emitCode(code: Int) {
            bitBuffer = bitBuffer or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                block[blockLen++] = (bitBuffer and 0xFF).toByte()
                bitBuffer = bitBuffer ushr 8
                bitCount -= 8
                if (blockLen == 255) flushBlock()
            }
        }

        emitCode(clearCode)
        var prefix = pixels[0].toInt() and 0xFF

        for (i in 1 until pixels.size) {
            val suffix = pixels[i].toInt() and 0xFF
            val combined = (prefix shl 8) or suffix
            var slot = (combined * 2654435761L).toInt().ushr(1) % hashSize
            var found = -1
            while (hashKeys[slot] != -1) {
                if (hashKeys[slot] == combined) {
                    found = hashVals[slot]
                    break
                }
                slot = if (slot + 1 >= hashSize) 0 else slot + 1
            }

            if (found != -1) {
                prefix = found
            } else {
                emitCode(prefix)
                if (nextCode < maxTableSize) {
                    hashKeys[slot] = combined
                    hashVals[slot] = nextCode
                    if (nextCode == (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                    nextCode++
                } else {
                    emitCode(clearCode)
                    hashKeys.fill(-1)
                    codeSize = minCodeSize + 1
                    nextCode = eoiCode + 1
                }
                prefix = suffix
            }
        }

        emitCode(prefix)
        emitCode(eoiCode)
        if (bitCount > 0) {
            block[blockLen++] = (bitBuffer and 0xFF).toByte()
        }
        flushBlock()
        out.write(0x00) // Fin de sub-bloques
    }

    private fun writeShortLE(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private class ColorBox(
        colors: List<Int>,
        val start: Int,
        val end: Int,
        histogram: IntArray
    ) {
        val count: Int = end - start
        private val minR: Int
        private val maxR: Int
        private val minG: Int
        private val maxG: Int
        private val minB: Int
        private val maxB: Int
        val splitScore: Long

        init {
            var loR = 31
            var hiR = 0
            var loG = 31
            var hiG = 0
            var loB = 31
            var hiB = 0
            var population = 0L
            for (i in start until end) {
                val c = colors[i]
                val r = (c ushr 10) and 0x1F
                val g = (c ushr 5) and 0x1F
                val b = c and 0x1F
                if (r < loR) loR = r
                if (r > hiR) hiR = r
                if (g < loG) loG = g
                if (g > hiG) hiG = g
                if (b < loB) loB = b
                if (b > hiB) hiB = b
                population += histogram[c]
            }
            minR = loR
            maxR = hiR
            minG = loG
            maxG = hiG
            minB = loB
            maxB = hiB
            val maxRange = max(maxR - minR, max(maxG - minG, maxB - minB))
            splitScore = population * maxRange.toLong()
        }

        fun split(colors: MutableList<Int>, histogram: IntArray): Pair<ColorBox, ColorBox> {
            val rRange = maxR - minR
            val gRange = maxG - minG
            val bRange = maxB - minB
            val channel = when {
                rRange >= gRange && rRange >= bRange -> 0
                gRange >= bRange -> 1
                else -> 2
            }

            val sub = colors.subList(start, end)
            sub.sortWith { a, b ->
                val ca = when (channel) {
                    0 -> (a ushr 10) and 0x1F
                    1 -> (a ushr 5) and 0x1F
                    else -> a and 0x1F
                }
                val cb = when (channel) {
                    0 -> (b ushr 10) and 0x1F
                    1 -> (b ushr 5) and 0x1F
                    else -> b and 0x1F
                }
                ca.compareTo(cb)
            }

            var totalPop = 0L
            for (i in start until end) totalPop += histogram[colors[i]]
            val halfPop = totalPop / 2L
            var acc = 0L
            var mid = start + 1
            for (i in start until end - 1) {
                acc += histogram[colors[i]]
                if (acc >= halfPop) {
                    mid = i + 1
                    break
                }
            }
            val safeMid = mid.coerceIn(start + 1, end - 1)
            return Pair(
                ColorBox(colors, start, safeMid, histogram),
                ColorBox(colors, safeMid, end, histogram)
            )
        }

        fun averageRgb(colors: List<Int>, histogram: IntArray): Triple<Int, Int, Int> {
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var total = 0L
            for (i in start until end) {
                val c = colors[i]
                val w = histogram[c].toLong()
                rSum += (((c ushr 10) and 0x1F) * 255 / 31) * w
                gSum += (((c ushr 5) and 0x1F) * 255 / 31) * w
                bSum += ((c and 0x1F) * 255 / 31) * w
                total += w
            }
            if (total <= 0L) return Triple(0, 0, 0)
            return Triple(
                (rSum / total).toInt().coerceIn(0, 255),
                (gSum / total).toInt().coerceIn(0, 255),
                (bSum / total).toInt().coerceIn(0, 255)
            )
        }
    }
}
