package com.ixeken.nierika.feature.editor.util

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.toArgb
import com.ixeken.nierika.feature.editor.model.DeviceFrameFinish
import com.ixeken.nierika.feature.editor.model.DeviceFrameFitMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameOrientation
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.resolveDeviceFrameColors
import kotlin.math.roundToInt

/**
 * Geometria precalculada del lienzo y la carcasa del dispositivo en coordenadas de pixel.
 * Permite compartir la misma proyeccion exacta entre Compose y el exportador en disco.
 */
@Immutable
data class DeviceFrameLayout(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val deviceRect: Rect,
    val screenRect: Rect,
    val outerCornerRadius: Float,
    val screenCornerRadius: Float,
    val bezelThickness: Float,
    val buttonProtrusion: Float,
    val frameType: DeviceFrameType,
    val orientation: DeviceFrameOrientation
) {
    /**
     * Escala linealmente todas las medidas geometricas para proyectar el dispositivo dentro de
     * un contenedor de vista previa preservando exactamente la relacion de aspecto final.
     */
    fun scaledBy(scale: Float): DeviceFrameLayout = DeviceFrameLayout(
        canvasWidth = (canvasWidth * scale).roundToInt().coerceAtLeast(1),
        canvasHeight = (canvasHeight * scale).roundToInt().coerceAtLeast(1),
        deviceRect = Rect(
            deviceRect.left * scale,
            deviceRect.top * scale,
            deviceRect.right * scale,
            deviceRect.bottom * scale
        ),
        screenRect = Rect(
            screenRect.left * scale,
            screenRect.top * scale,
            screenRect.right * scale,
            screenRect.bottom * scale
        ),
        outerCornerRadius = outerCornerRadius * scale,
        screenCornerRadius = screenCornerRadius * scale,
        bezelThickness = bezelThickness * scale,
        buttonProtrusion = buttonProtrusion * scale,
        frameType = frameType,
        orientation = orientation
    )
}

/**
 * Motor geometrico y de dibujo unificado para marcos realistas estilo Google Pixel y Pixel Fold.
 * Combina marco exterior metalico con gradientes direccionales, sombra multicapa suave, botones
 * laterales biselados y cristal frontal casi negro puro alrededor de la pantalla.
 */
object DeviceFrameRenderer {

    private const val MIN_FRAME_MARGIN_RATIO = 0.09f
    private const val MAX_EXPORT_DIMENSION = 4096f

    /**
     * Calcula las dimensiones del lienzo final, el chasis y el visor interno de pantalla.
     * Reserva un margen minimo alrededor del dispositivo para que la sombra y los botones laterales
     * nunca queden recortados aunque el padding manual del usuario sea cero.
     */
    fun computeLayout(
        sourceWidth: Float,
        sourceHeight: Float,
        frameType: DeviceFrameType,
        orientation: DeviceFrameOrientation,
        paddingX: Float,
        paddingY: Float,
        maxDimension: Float = MAX_EXPORT_DIMENSION
    ): DeviceFrameLayout {
        val safeW = sourceWidth.coerceAtLeast(1f)
        val safeH = sourceHeight.coerceAtLeast(1f)
        val baseLongEdge = maxOf(safeW, safeH).coerceAtLeast(400f)

        val screenAspect = resolveScreenAspect(frameType, orientation)
        val (rawScreenW, rawScreenH) = if (screenAspect >= 1f) {
            baseLongEdge to (baseLongEdge / screenAspect)
        } else {
            (baseLongEdge * screenAspect) to baseLongEdge
        }

        val minScreenDim = minOf(rawScreenW, rawScreenH)
        val bezelRatio = when (frameType) {
            DeviceFrameType.PIXEL_FOLD -> 0.034f
            DeviceFrameType.PIXEL_PHONE,
            DeviceFrameType.NONE -> 0.044f
        }
        val screenCornerRatio = when (frameType) {
            DeviceFrameType.PIXEL_FOLD -> 0.040f
            DeviceFrameType.PIXEL_PHONE,
            DeviceFrameType.NONE -> 0.088f
        }

        val rawBezel = minScreenDim * bezelRatio
        val rawScreenCorner = minScreenDim * screenCornerRatio
        val rawOuterCorner = rawScreenCorner + rawBezel
        val rawButtonProtrusion = rawBezel * 0.22f

        val rawDeviceW = rawScreenW + rawBezel * 2f
        val rawDeviceH = rawScreenH + rawBezel * 2f

        val effectivePadX = maxOf(paddingX.coerceIn(0f, 1f), MIN_FRAME_MARGIN_RATIO)
        val effectivePadY = maxOf(paddingY.coerceIn(0f, 1f), MIN_FRAME_MARGIN_RATIO)

        val rawCanvasW = rawDeviceW * (1f + effectivePadX)
        val rawCanvasH = rawDeviceH * (1f + effectivePadY)
        val rawMax = maxOf(rawCanvasW, rawCanvasH)
        val scale = if (rawMax > maxDimension) maxDimension / rawMax else 1f

        val canvasW = (rawCanvasW * scale).roundToInt().coerceAtLeast(1)
        val canvasH = (rawCanvasH * scale).roundToInt().coerceAtLeast(1)
        val deviceW = rawDeviceW * scale
        val deviceH = rawDeviceH * scale
        val bezel = rawBezel * scale

        val deviceLeft = (canvasW - deviceW) / 2f
        val deviceTop = (canvasH - deviceH) / 2f
        val deviceRect = Rect(deviceLeft, deviceTop, deviceLeft + deviceW, deviceTop + deviceH)
        val screenRect = Rect(
            deviceLeft + bezel,
            deviceTop + bezel,
            deviceLeft + deviceW - bezel,
            deviceTop + deviceH - bezel
        )

        return DeviceFrameLayout(
            canvasWidth = canvasW,
            canvasHeight = canvasH,
            deviceRect = deviceRect,
            screenRect = screenRect,
            outerCornerRadius = rawOuterCorner * scale,
            screenCornerRadius = rawScreenCorner * scale,
            bezelThickness = bezel,
            buttonProtrusion = rawButtonProtrusion * scale,
            frameType = frameType,
            orientation = orientation
        )
    }

    /**
     * Resuelve el rectangulo destino de la imagen dentro de [screenRect] segun [fitMode].
     */
    fun computeMediaDestinationRect(
        sourceWidth: Float,
        sourceHeight: Float,
        screenRect: Rect,
        fitMode: DeviceFrameFitMode
    ): Rect {
        val safeSrcW = sourceWidth.coerceAtLeast(1f)
        val safeSrcH = sourceHeight.coerceAtLeast(1f)
        val srcRatio = safeSrcW / safeSrcH
        val dstW = screenRect.width.coerceAtLeast(1f)
        val dstH = screenRect.height.coerceAtLeast(1f)
        val dstRatio = dstW / dstH

        val (targetW, targetH) = when (fitMode) {
            DeviceFrameFitMode.FIT -> {
                if (srcRatio > dstRatio) dstW to (dstW / srcRatio)
                else (dstH * srcRatio) to dstH
            }

            DeviceFrameFitMode.FILL -> {
                if (srcRatio > dstRatio) (dstH * srcRatio) to dstH
                else dstW to (dstW / srcRatio)
            }
        }

        val left = screenRect.center.x - targetW / 2f
        val top = screenRect.center.y - targetH / 2f
        return Rect(left, top, left + targetW, top + targetH)
    }

    /**
     * Dibuja sombra ambiental + sombra de contacto, botones laterales con gradiente metalico,
     * chasis exterior acabado blanco o negro y el cristal frontal casi negro puro bajo la pantalla.
     */
    fun drawShadowAndChassis(
        canvas: Canvas,
        layout: DeviceFrameLayout,
        finish: DeviceFrameFinish
    ) {
        if (layout.frameType == DeviceFrameType.NONE) return

        val colors = resolveDeviceFrameColors(finish)
        val deviceRect = layout.deviceRect.toAndroidRectF()
        val minDim = minOf(deviceRect.width(), deviceRect.height())

        // 1. Sombra multicapa: halo ambiental amplio + sombra direccional inferior de contacto
        val ambientBlur = (minDim * 0.056f).coerceIn(6f, 80f)
        val ambientOffsetY = minDim * 0.022f
        val ambientRect = android.graphics.RectF(
            deviceRect.left,
            deviceRect.top + ambientOffsetY,
            deviceRect.right,
            deviceRect.bottom + ambientOffsetY
        )
        val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(46, 0, 0, 0)
            maskFilter = BlurMaskFilter(ambientBlur, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawRoundRect(ambientRect, layout.outerCornerRadius, layout.outerCornerRadius, ambientPaint)

        val keyBlur = (minDim * 0.022f).coerceIn(3f, 36f)
        val keyOffsetY = minDim * 0.011f
        val keyRect = android.graphics.RectF(
            deviceRect.left,
            deviceRect.top + keyOffsetY,
            deviceRect.right,
            deviceRect.bottom + keyOffsetY
        )
        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(68, 0, 0, 0)
            maskFilter = BlurMaskFilter(keyBlur, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawRoundRect(keyRect, layout.outerCornerRadius, layout.outerCornerRadius, keyPaint)

        // 2. Botones fisicos con gradiente metalico acorde al marco exterior
        drawSideHardwareButtons(
            canvas = canvas,
            layout = layout,
            startColorArgb = colors.buttonStartColor.toArgb(),
            endColorArgb = colors.buttonEndColor.toArgb()
        )

        // 3. Marco exterior metalico con gradiente diagonal realista
        val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                deviceRect.left,
                deviceRect.top,
                deviceRect.right,
                deviceRect.bottom,
                intArrayOf(
                    colors.railStartColor.toArgb(),
                    colors.railMidColor.toArgb(),
                    colors.railEndColor.toArgb()
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(deviceRect, layout.outerCornerRadius, layout.outerCornerRadius, railPaint)

        // 4. Reflejo especular sutil sobre el bisel exterior para dar volumen de aluminio cepillado
        val specularStroke = (layout.bezelThickness * 0.075f).coerceAtLeast(1f)
        val halfSpec = specularStroke / 2f
        val specularRect = android.graphics.RectF(
            deviceRect.left + halfSpec,
            deviceRect.top + halfSpec,
            deviceRect.right - halfSpec,
            deviceRect.bottom - halfSpec
        )
        val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = specularStroke
            shader = LinearGradient(
                specularRect.left,
                specularRect.top,
                specularRect.right,
                specularRect.bottom,
                intArrayOf(
                    colors.rimHighlightColor.toArgb(),
                    android.graphics.Color.TRANSPARENT,
                    colors.rimShadowColor.toArgb()
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val specCorner = (layout.outerCornerRadius - halfSpec).coerceAtLeast(1f)
        canvas.drawRoundRect(specularRect, specCorner, specCorner, specularPaint)

        // 5. Cristal frontal casi negro puro dentro del marco metalico exterior
        val railThickness = layout.bezelThickness * 0.30f
        val glassRect = android.graphics.RectF(
            deviceRect.left + railThickness,
            deviceRect.top + railThickness,
            deviceRect.right - railThickness,
            deviceRect.bottom - railThickness
        )
        val glassCorner = (layout.outerCornerRadius - railThickness).coerceAtLeast(layout.screenCornerRadius)
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                glassRect.top,
                0f,
                glassRect.bottom,
                colors.glassTopColor.toArgb(),
                colors.glassBottomColor.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(glassRect, glassCorner, glassCorner, glassPaint)
    }

    /**
     * Construye el [Path] redondeado de la pantalla interna para recortar bitmaps en exportacion.
     */
    fun buildScreenClipPath(layout: DeviceFrameLayout): Path = Path().apply {
        addRoundRect(
            layout.screenRect.toAndroidRectF(),
            layout.screenCornerRadius,
            layout.screenCornerRadius,
            Path.Direction.CW
        )
    }

    private fun resolveScreenAspect(
        frameType: DeviceFrameType,
        orientation: DeviceFrameOrientation
    ): Float {
        val portraitAspect = when (frameType) {
            DeviceFrameType.PIXEL_FOLD -> 1840f / 2208f
            DeviceFrameType.PIXEL_PHONE,
            DeviceFrameType.NONE -> 9f / 20f
        }
        return when (orientation) {
            DeviceFrameOrientation.PORTRAIT -> portraitAspect
            DeviceFrameOrientation.LANDSCAPE -> 1f / portraitAspect
        }
    }

    private fun drawSideHardwareButtons(
        canvas: Canvas,
        layout: DeviceFrameLayout,
        startColorArgb: Int,
        endColorArgb: Int
    ) {
        val device = layout.deviceRect.toAndroidRectF()
        val protrusion = layout.buttonProtrusion.coerceAtLeast(1.4f)
        val btnRadius = protrusion * 0.85f

        val useRightEdge = layout.frameType == DeviceFrameType.PIXEL_FOLD ||
            layout.orientation == DeviceFrameOrientation.PORTRAIT

        if (useRightEdge) {
            val h = device.height()
            val powerRect = android.graphics.RectF(
                device.right - protrusion,
                device.top + h * 0.25f,
                device.right + protrusion,
                device.top + h * 0.34f
            )
            val volRect = android.graphics.RectF(
                device.right - protrusion,
                device.top + h * 0.38f,
                device.right + protrusion,
                device.top + h * 0.51f
            )
            drawGradientButton(canvas, powerRect, btnRadius, startColorArgb, endColorArgb, isVertical = true)
            drawGradientButton(canvas, volRect, btnRadius, startColorArgb, endColorArgb, isVertical = true)
        } else {
            val w = device.width()
            val powerRect = android.graphics.RectF(
                device.left + w * 0.25f,
                device.top - protrusion,
                device.left + w * 0.34f,
                device.top + protrusion
            )
            val volRect = android.graphics.RectF(
                device.left + w * 0.38f,
                device.top - protrusion,
                device.left + w * 0.51f,
                device.top + protrusion
            )
            drawGradientButton(canvas, powerRect, btnRadius, startColorArgb, endColorArgb, isVertical = false)
            drawGradientButton(canvas, volRect, btnRadius, startColorArgb, endColorArgb, isVertical = false)
        }
    }

    private fun drawGradientButton(
        canvas: Canvas,
        rect: android.graphics.RectF,
        cornerRadius: Float,
        startColorArgb: Int,
        endColorArgb: Int,
        isVertical: Boolean
    ) {
        val shader = if (isVertical) {
            LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                startColorArgb, endColorArgb, Shader.TileMode.CLAMP
            )
        } else {
            LinearGradient(
                rect.left, 0f, rect.right, 0f,
                startColorArgb, endColorArgb, Shader.TileMode.CLAMP
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.shader = shader
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
    }
}
