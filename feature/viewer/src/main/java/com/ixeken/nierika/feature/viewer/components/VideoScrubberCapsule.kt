package com.ixeken.nierika.feature.viewer.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.M3ExpressiveWavySlider
import com.ixeken.nierika.core.designsystem.component.MetrolistSquigglySlider
import com.ixeken.nierika.core.designsystem.component.SlimLinearSlider
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import com.ixeken.nierika.core.domain.model.ScrubbingPrecisionTier
import com.ixeken.nierika.core.domain.model.formatHighPrecisionTime
import com.ixeken.nierika.core.domain.model.resolveScrubbingTier
import java.util.Locale

/**
 * Deslizador de video con velocidad variable, amortiguacion vertical y pildora flotante M3 Expressive.
 * Para no contaminar la interfaz ni cubrir el fotograma con tarjetas oscuras invasivas, mantiene
 * siempre visible el estilo nativo de slider (Squiggly, Wavy o Slim) sobre fondo 100% transparente,
 * proyectando una pildora flotante compacta superior unicamente durante el arrastre para otorgar
 * lectura de alta precision en centesimas y nivel de sensibilidad sin sacrificar la estetica limpia.
 */
@Composable
fun VideoScrubberCapsule(
    currentPositionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.SQUIGGLY,
    isCompact: Boolean = false,
    currentPositionProvider: () -> Long = { currentPositionMs },
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubbingDetailChanged: ((isScrubbing: Boolean, isFine: Boolean) -> Unit)? = null
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val primary = tokens.colors.primary
    val isAchromaticDark = kotlin.math.abs(primary.red - primary.green) < 0.03f &&
        kotlin.math.abs(primary.green - primary.blue) < 0.03f &&
        primary.luminance() < 0.25f

    val effectiveActiveColor = if (isAchromaticDark) {
        Color.White
    } else {
        primary
    }

    val dynamicActiveColor = effectiveActiveColor.copy(alpha = 1.0f)
    val dynamicInactiveColor = effectiveActiveColor.copy(alpha = 0.28f)
    val dynamicStrokeOutlineColor = (if (isAchromaticDark) Color.White else tokens.colors.onSurface).copy(alpha = 0.15f)

    var isScrubbing by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var currentTier by remember { mutableStateOf(ScrubbingPrecisionTier.HI_SPEED) }
    var scrubbedPositionMs by remember { mutableLongStateOf(0L) }

    val progressFraction = if (durationMs > 0L) {
        (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val activeFraction = if (isScrubbing) dragFraction else progressFraction

    val activeFractionProvider = remember(durationMs, currentPositionProvider) {
        {
            if (isScrubbing) {
                dragFraction
            } else if (durationMs > 0L) {
                (currentPositionProvider().toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    }

    val tierLabel = when (currentTier) {
        ScrubbingPrecisionTier.HI_SPEED -> stringResource(R.string.scrubber_speed_hi)
        ScrubbingPrecisionTier.HALF_SPEED -> stringResource(R.string.scrubber_speed_half)
        ScrubbingPrecisionTier.QUARTER_SPEED -> stringResource(R.string.scrubber_speed_quarter)
        ScrubbingPrecisionTier.FINE -> stringResource(R.string.scrubber_speed_fine)
    }

    val remainingTimeText = remember(scrubbedPositionMs, durationMs, isScrubbing, currentPositionMs) {
        val effectivePos = if (isScrubbing) scrubbedPositionMs else currentPositionMs
        val remainingMs = (durationMs - effectivePos).coerceAtLeast(0L)
        val totalSec = remainingMs / 1000L
        val sec = totalSec % 60L
        val min = (totalSec / 60L) % 60L
        val hours = totalSec / 3600L
        if (hours > 0L) {
            String.format(Locale.US, "-%02d:%02d:%02d", hours, min, sec)
        } else {
            String.format(Locale.US, "-%02d:%02d", min, sec)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Pildora Flotante M3 Expressive para lectura de precision durante el arrastre
        AnimatedVisibility(
            visible = isScrubbing,
            enter = expandVertically(animationSpec = motionScheme.fastSpatialSpec()) + slideInVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                initialOffsetY = { -it }
            ),
            exit = shrinkVertically(animationSpec = motionScheme.fastSpatialSpec()) + slideOutVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                targetOffsetY = { -it }
            ),
            modifier = Modifier.clipToBounds()
        ) {
            ScrubbingPrecisionPill(
                positionMs = scrubbedPositionMs,
                remainingTimeText = remainingTimeText,
                tierLabel = tierLabel
            )
        }

        // Pista nativa del reproductor con deteccion de gestos horizontal y vertical
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 32.dp else 40.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (size.width > 0 && durationMs > 0L) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeek((fraction * durationMs).toLong())
                        }
                    }
                }
                .pointerInput(durationMs, density.density) {
                    var accumulatedVerticalOffset = 0f
                    detectDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            accumulatedVerticalOffset = 0f
                            currentTier = ScrubbingPrecisionTier.HI_SPEED
                            onScrubbingChanged(true)
                            onScrubbingDetailChanged?.invoke(true, false)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (size.width > 0) {
                                dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                scrubbedPositionMs = (dragFraction * durationMs).toLong()
                                onSeek(scrubbedPositionMs)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumulatedVerticalOffset += dragAmount.y
                            val newTier = resolveScrubbingTier(accumulatedVerticalOffset, density.density)
                            if (newTier != currentTier) {
                                currentTier = newTier
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onScrubbingDetailChanged?.invoke(true, newTier == ScrubbingPrecisionTier.FINE)
                            }

                            if (size.width > 0) {
                                val dampedDelta = dragAmount.x * newTier.multiplier
                                val deltaFraction = dampedDelta / size.width
                                dragFraction = (dragFraction + deltaFraction).coerceIn(0f, 1f)
                                val newPositionMs = (dragFraction * durationMs).toLong()
                                if (newPositionMs != scrubbedPositionMs) {
                                    scrubbedPositionMs = newPositionMs
                                    onSeek(newPositionMs)
                                }
                            }
                        },
                        onDragEnd = {
                            isScrubbing = false
                            onScrubbingChanged(false)
                            if (durationMs > 0L) {
                                val finalPos = (dragFraction * durationMs).toLong()
                                onSeek(finalPos)
                            }
                            onScrubbingDetailChanged?.invoke(false, false)
                        },
                        onDragCancel = {
                            isScrubbing = false
                            onScrubbingChanged(false)
                            onScrubbingDetailChanged?.invoke(false, false)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            when (sliderStyle) {
                PlayerSliderStyle.SQUIGGLY -> {
                    MetrolistSquigglySlider(
                        activeFraction = activeFraction,
                        isPlaying = isPlaying,
                        isScrubbing = isScrubbing,
                        isCompact = isCompact,
                        activeColor = dynamicActiveColor,
                        inactiveColor = dynamicInactiveColor,
                        strokeOutlineColor = dynamicStrokeOutlineColor,
                        activeFractionProvider = activeFractionProvider
                    )
                }
                PlayerSliderStyle.WAVY -> {
                    M3ExpressiveWavySlider(
                        activeFraction = activeFraction,
                        isPlaying = isPlaying,
                        isScrubbing = isScrubbing,
                        isCompact = isCompact,
                        activeColor = dynamicActiveColor,
                        inactiveColor = dynamicInactiveColor,
                        strokeOutlineColor = dynamicStrokeOutlineColor,
                        activeFractionProvider = activeFractionProvider
                    )
                }
                PlayerSliderStyle.SLIM -> {
                    SlimLinearSlider(
                        activeFraction = activeFraction,
                        isPlaying = isPlaying,
                        isScrubbing = isScrubbing,
                        isCompact = isCompact,
                        activeColor = dynamicActiveColor,
                        inactiveColor = dynamicInactiveColor,
                        strokeOutlineColor = dynamicStrokeOutlineColor,
                        activeFractionProvider = activeFractionProvider
                    )
                }
            }
        }
    }
}

/**
 * Pildora flotante compacta de precision temporal bajo Material 3 Expressive.
 * Despliega el timestamp de alta resolucion con centesimas de segundo, el distintivo tonal
 * de la velocidad de arrastre y el tiempo restante de reproduccion sin oscurecer el lienzo de video.
 */
@Composable
private fun ScrubbingPrecisionPill(
    positionMs: Long,
    remainingTimeText: String,
    tierLabel: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    Surface(
        shape = CircleShape,
        color = tokens.colors.surfaceContainerHigh,
        shadowElevation = 3.dp,
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formatHighPrecisionTime(positionMs),
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.onSurface,
                    fontFeatureSettings = "tnum"
                )
            )

            Surface(
                shape = CircleShape,
                color = tokens.colors.primary.copy(alpha = 0.16f),
                modifier = Modifier.clip(CircleShape)
            ) {
                Text(
                    text = tierLabel,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.primary
                    ),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Text(
                text = remainingTimeText,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.colors.onSurfaceVariant,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
