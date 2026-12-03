package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.floor

/**
 * Pista de progreso squiggly copiada y optimizada de Metrolist y mpvEx.
 * Presenta onda continua senoidal, aplanamiento suave hacia linea recta en pausa/scrubbing,
 * decaimiento de amplitud hacia el final y tirador en barra vertical.
 * Reutiliza una unica instancia de Path para eliminar asignaciones de memoria a 120 FPS.
 */
@Composable
fun MetrolistSquigglySlider(
    activeFraction: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.32f),
    strokeOutlineColor: Color = Color.Unspecified,
    activeFractionProvider: (() -> Float)? = null
) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val waveLengthDp: Dp = if (isCompact) 26.dp else 32.dp
    val lineAmplitudeDp: Dp = if (isCompact) 3.5.dp else 5.dp
    val strokeWidthDp: Dp = if (isCompact) 3.5.dp else 4.dp

    val waveLength = with(density) { waveLengthDp.toPx() }
    val lineAmplitude = with(density) { lineAmplitudeDp.toPx() }
    val strokeWidth = with(density) { strokeWidthDp.toPx() }

    val phaseSpeed = waveLength * 1.15f
    val transitionPeriods = 1.5f
    val minWaveEndpoint = 0f
    val matchedWaveEndpoint = 1f
    val transitionEnabled = true

    // Metamorfosis de aplanamiento hacia linea recta al pausar o arrastrar
    val shouldFlatten = !isPlaying || isScrubbing
    val targetHeight = if (shouldFlatten) 0f else 1f
    val heightFraction = remember { Animatable(if (isPlaying) 1f else 0f) }

    LaunchedEffect(shouldFlatten, motionScheme) {
        heightFraction.animateTo(
            targetValue = targetHeight,
            animationSpec = motionScheme.fastEffectsSpec()
        )
    }

    // Desplazamiento continuo de fase animado unicamente durante reproduccion activa
    var phaseOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameTime = withFrameMillis { it }
        while (isActive) {
            withFrameMillis { frameTimeMillis ->
                val dt = (frameTimeMillis - lastFrameTime) / 1000f
                phaseOffset = (phaseOffset + dt * phaseSpeed) % waveLength
                lastFrameTime = frameTimeMillis
            }
        }
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isCompact) 30.dp else 38.dp)
    ) {
        if (isPlaying) {
            @Suppress("UNUSED_VARIABLE")
            val framePhase = phaseOffset
        }
        val totalWidth = size.width
        val totalHeight = size.height
        if (totalWidth <= 0f || totalHeight <= 0f) return@Canvas

        val centerY = totalHeight / 2f
        val effectiveFraction = activeFractionProvider?.invoke() ?: activeFraction
        val progress = effectiveFraction.coerceIn(0f, 1f)
        val totalProgressPx = totalWidth * progress

        val waveProgressPx = if (!transitionEnabled || progress > matchedWaveEndpoint) {
            totalWidth * progress
        } else {
            val t = (progress / matchedWaveEndpoint).coerceIn(0f, 1f)
            totalWidth * (minWaveEndpoint + (matchedWaveEndpoint - minWaveEndpoint) * t)
        }

        fun computeAmplitude(x: Float, sign: Float): Float {
            return if (transitionEnabled) {
                val length = transitionPeriods * waveLength
                val coeff = ((waveProgressPx + length / 2f - x) / length).coerceIn(0f, 1f)
                sign * heightFraction.value * lineAmplitude * coeff
            } else {
                sign * heightFraction.value * lineAmplitude
            }
        }

        wavePath.reset()
        val waveStart = -phaseOffset - waveLength / 2f
        val waveEnd = if (transitionEnabled) totalWidth else waveProgressPx

        wavePath.moveTo(waveStart, centerY)

        var currentX = waveStart
        var waveSign = 1f
        var currentAmp = computeAmplitude(currentX, waveSign)
        val dist = waveLength / 2f

        while (currentX < waveEnd) {
            waveSign = -waveSign
            val nextX = currentX + dist
            val midX = currentX + dist / 2f
            val nextAmp = computeAmplitude(nextX, waveSign)

            wavePath.cubicTo(
                midX,
                centerY + currentAmp,
                midX,
                centerY + nextAmp,
                nextX,
                centerY + nextAmp
            )

            currentAmp = nextAmp
            currentX = nextX
        }

        val clipTop = lineAmplitude + strokeWidth
        val capRadius = strokeWidth / 2f
        val outlinePaddingPx = with(density) { 2.5.dp.toPx() }
        val resolvedOutlineColor = if (strokeOutlineColor != Color.Unspecified) {
            strokeOutlineColor
        } else {
            activeColor.copy(alpha = 0.15f)
        }

        fun drawPathSegment(startX: Float, endX: Float, color: Color, extraStrokeWidth: Float = 0f) {
            if (endX <= startX) return
            val totalStrokeWidth = strokeWidth + extraStrokeWidth
            clipRect(
                left = startX,
                top = centerY - clipTop - extraStrokeWidth,
                right = endX,
                bottom = centerY + clipTop + extraStrokeWidth
            ) {
                drawPath(
                    path = wavePath,
                    color = color,
                    style = Stroke(width = totalStrokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // 0. Trazo perimetral exterior protector al 15% de opacidad
        drawPathSegment(0f, totalWidth, resolvedOutlineColor, outlinePaddingPx)

        // 1. Tramo activo reproducido 100% solido
        drawPathSegment(0f, totalProgressPx, activeColor.copy(alpha = 1.0f))

        // 2. Tramo inactivo no reproducido
        drawPathSegment(totalProgressPx, totalWidth, inactiveColor)

        fun getWaveY(x: Float): Float {
            val phase = (x - waveStart) / waveLength
            val waveCycle = phase - floor(phase)
            val waveValue = cos(waveCycle * 2f * Math.PI.toFloat())
            val ampCoeff = if (transitionEnabled) {
                val length = transitionPeriods * waveLength
                ((waveProgressPx + length / 2f - x) / length).coerceIn(0f, 1f)
            } else {
                1f
            }
            return centerY + waveValue * lineAmplitude * heightFraction.value * ampCoeff
        }

        // Tapa redondeada inicial sincronizada
        drawCircle(
            color = resolvedOutlineColor,
            radius = capRadius + outlinePaddingPx / 2f,
            center = Offset(0f, getWaveY(0f))
        )
        drawCircle(
            color = activeColor.copy(alpha = 1.0f),
            radius = capRadius,
            center = Offset(0f, getWaveY(0f))
        )

        // Tapa redondeada final sincronizada
        val endWaveY = getWaveY(totalWidth)
        clipRect(
            left = totalWidth,
            top = centerY - clipTop - outlinePaddingPx,
            right = totalWidth + capRadius + outlinePaddingPx,
            bottom = centerY + clipTop + outlinePaddingPx
        ) {
            drawCircle(
                color = resolvedOutlineColor,
                radius = capRadius + outlinePaddingPx / 2f,
                center = Offset(totalWidth, endWaveY)
            )
            drawCircle(
                color = inactiveColor,
                radius = capRadius,
                center = Offset(totalWidth, endWaveY)
            )
        }

        // Tirador en barra vertical Metrolist style con halo de contraste
        val barHalfHeight = (lineAmplitude + strokeWidth) * (0.85f + 0.15f * (1f - heightFraction.value))
        val barWidth = if (isScrubbing) 6.dp.toPx() else 4.5.dp.toPx()

        if (barHalfHeight > 0.5f) {
            // Sombra envolvente omnidireccional para legibilidad sobre fondo claro
            drawLine(
                color = Color.Black.copy(alpha = 0.45f),
                start = Offset(totalProgressPx, centerY - barHalfHeight - 1.5f),
                end = Offset(totalProgressPx, centerY + barHalfHeight + 1.5f),
                strokeWidth = barWidth + 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Barra principal solida al 100%
            drawLine(
                color = activeColor.copy(alpha = 1.0f),
                start = Offset(totalProgressPx, centerY - barHalfHeight),
                end = Offset(totalProgressPx, centerY + barHalfHeight),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Pista de onda senoidal continua simetrica con tirador circular de alto contraste.
 */
@Composable
fun M3ExpressiveWavySlider(
    activeFraction: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.32f),
    strokeOutlineColor: Color = Color.Unspecified,
    activeFractionProvider: (() -> Float)? = null
) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val wavelengthDp = if (isCompact) 28.dp else 34.dp
    val amplitudeDp = if (isCompact) 3.5.dp else 4.5.dp
    val strokeWidthDp = if (isCompact) 2.5.dp else 3.5.dp
    val thumbRadiusDp = if (isScrubbing) 8.5.dp else 6.5.dp

    val wavelengthPx = with(density) { wavelengthDp.toPx() }
    val amplitudePx = with(density) { amplitudeDp.toPx() }
    val strokeWidthPx = with(density) { strokeWidthDp.toPx() }
    val thumbRadiusPx = with(density) { thumbRadiusDp.toPx() }

    val halfWave = wavelengthPx / 2f
    val bezierHandleOffset = halfWave * 0.3642f
    val phaseSpeedPxPerSec = wavelengthPx * 1.2f

    // Desplazamiento de fase animado en tiempo real durante reproduccion
    var phaseOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameTime = withFrameMillis { it }
        while (isActive) {
            withFrameMillis { frameTimeMillis ->
                val dt = (frameTimeMillis - lastFrameTime) / 1000f
                phaseOffset = (phaseOffset + dt * phaseSpeedPxPerSec) % wavelengthPx
                lastFrameTime = frameTimeMillis
            }
        }
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isCompact) 26.dp else 32.dp)
    ) {
        if (isPlaying) {
            @Suppress("UNUSED_VARIABLE")
            val framePhase = phaseOffset
        }
        val totalWidth = size.width
        val totalHeight = size.height
        if (totalWidth <= 0f || totalHeight <= 0f) return@Canvas

        val centerY = totalHeight / 2f
        val effectiveFraction = activeFractionProvider?.invoke() ?: activeFraction
        val activeX = (effectiveFraction * totalWidth).coerceIn(0f, totalWidth)
        val outlinePaddingPx = with(density) { 2.5.dp.toPx() }
        val resolvedOutlineColor = if (strokeOutlineColor != Color.Unspecified) {
            strokeOutlineColor
        } else {
            activeColor.copy(alpha = 0.15f)
        }

        // 1. Pista inactiva recta con trazo perimetral exterior
        if (activeX < totalWidth) {
            drawLine(
                color = resolvedOutlineColor,
                start = Offset(activeX, centerY),
                end = Offset(totalWidth, centerY),
                strokeWidth = strokeWidthPx + outlinePaddingPx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = inactiveColor,
                start = Offset(activeX, centerY),
                end = Offset(totalWidth, centerY),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round
            )
        }

        // 2. Pista activa continua ondulada
        if (activeX > 0f) {
            wavePath.reset()
            val waveStart = -phaseOffset - wavelengthPx
            val waveEnd = activeX + wavelengthPx

            var currentX = waveStart
            var isTrough = true
            wavePath.moveTo(currentX, centerY - amplitudePx)

            while (currentX < waveEnd) {
                val nextX = currentX + halfWave
                val startY = if (isTrough) centerY - amplitudePx else centerY + amplitudePx
                val endY = if (isTrough) centerY + amplitudePx else centerY - amplitudePx

                wavePath.cubicTo(
                    currentX + bezierHandleOffset,
                    startY,
                    nextX - bezierHandleOffset,
                    endY,
                    nextX,
                    endY
                )

                currentX = nextX
                isTrough = !isTrough
            }

            // Trazo protector perimetral al 15%
            clipRect(
                left = 0f,
                top = centerY - amplitudePx - strokeWidthPx - outlinePaddingPx,
                right = activeX,
                bottom = centerY + amplitudePx + strokeWidthPx + outlinePaddingPx
            ) {
                drawPath(
                    path = wavePath,
                    color = resolvedOutlineColor,
                    style = Stroke(width = strokeWidthPx + outlinePaddingPx, cap = StrokeCap.Round)
                )
            }

            // Pista activa continua 100% solida
            clipRect(
                left = 0f,
                top = centerY - amplitudePx - strokeWidthPx,
                right = activeX,
                bottom = centerY + amplitudePx + strokeWidthPx
            ) {
                drawPath(
                    path = wavePath,
                    color = activeColor.copy(alpha = 1.0f),
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            }
        }

        // 3. Tirador circular blanco con halo de sombra y contorno
        if (activeX in 0f..totalWidth) {
            drawCircle(
                color = resolvedOutlineColor,
                radius = thumbRadiusPx + outlinePaddingPx,
                center = Offset(activeX, centerY)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = thumbRadiusPx + with(density) { 1.5.dp.toPx() },
                center = Offset(activeX, centerY)
            )
            drawCircle(
                color = activeColor.copy(alpha = 1.0f),
                radius = thumbRadiusPx,
                center = Offset(activeX, centerY)
            )
        }
    }
}

/**
 * Pista lineal delgada minimalista sin ondulaciones.
 */
@Composable
fun SlimLinearSlider(
    activeFraction: Float,
    isScrubbing: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.32f),
    strokeOutlineColor: Color = Color.Unspecified,
    isPlaying: Boolean = false,
    activeFractionProvider: (() -> Float)? = null
) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val strokeWidthDp = if (isCompact) 3.dp else 4.dp
    val thumbRadiusDp = if (isScrubbing) 7.5.dp else 5.5.dp

    val strokeWidthPx = with(density) { strokeWidthDp.toPx() }
    val thumbRadiusPx = with(density) { thumbRadiusDp.toPx() }

    var frameTick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (isActive) {
            withFrameMillis { frameTimeMillis ->
                frameTick = frameTimeMillis.toFloat()
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isCompact) 24.dp else 30.dp)
    ) {
        if (isPlaying) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
        }
        val totalWidth = size.width
        val totalHeight = size.height
        if (totalWidth <= 0f || totalHeight <= 0f) return@Canvas

        val centerY = totalHeight / 2f
        val effectiveFraction = activeFractionProvider?.invoke() ?: activeFraction
        val activeX = (effectiveFraction * totalWidth).coerceIn(0f, totalWidth)
        val outlinePaddingPx = with(density) { 2.5.dp.toPx() }
        val resolvedOutlineColor = if (strokeOutlineColor != Color.Unspecified) {
            strokeOutlineColor
        } else {
            activeColor.copy(alpha = 0.15f)
        }

        // Trazo exterior perimetral protector al 15% de opacidad
        drawLine(
            color = resolvedOutlineColor,
            start = Offset(0f, centerY),
            end = Offset(totalWidth, centerY),
            strokeWidth = strokeWidthPx + outlinePaddingPx,
            cap = StrokeCap.Round
        )

        // Pista inactiva
        drawLine(
            color = inactiveColor,
            start = Offset(0f, centerY),
            end = Offset(totalWidth, centerY),
            strokeWidth = strokeWidthPx,
            cap = StrokeCap.Round
        )

        // Pista activa continua 100% solida
        if (activeX > 0f) {
            drawLine(
                color = activeColor.copy(alpha = 1.0f),
                start = Offset(0f, centerY),
                end = Offset(activeX, centerY),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round
            )
        }

        // Halo protector, contorno y tirador circular solido
        drawCircle(
            color = resolvedOutlineColor,
            radius = thumbRadiusPx + outlinePaddingPx,
            center = Offset(activeX, centerY)
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = thumbRadiusPx + with(density) { 1.5.dp.toPx() },
            center = Offset(activeX, centerY)
        )
        drawCircle(
            color = activeColor.copy(alpha = 1.0f),
            radius = thumbRadiusPx,
            center = Offset(activeX, centerY)
        )
    }
}
