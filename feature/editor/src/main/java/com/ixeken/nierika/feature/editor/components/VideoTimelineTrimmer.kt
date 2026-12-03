package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class TrimmerTouchTarget {
    NONE, START_HANDLE, END_HANDLE, PLAYHEAD, TIMELINE_SEEK
}

/**
 * Linea de tiempo interactiva y recortador de video Material 3 Expressive.
 * Dibuja los velos exteriores y barras de seleccion en fase Draw dentro de un unico [Canvas]
 * para sostener 120 FPS sin recalcular layouts de scrim al arrastrar manijas.
 */
@Composable
fun VideoTimelineTrimmer(
    thumbnails: List<ImageBitmap>,
    durationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    currentPositionMsProvider: () -> Long,
    onTrimRangeChange: (startMs: Long, endMs: Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onScrubStart: (isTrimHandle: Boolean) -> Unit = {},
    onScrubEnd: (isTrimHandle: Boolean) -> Unit = {},
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val maxDuration = if (durationMs > 0) durationMs.toFloat() else 1f
    val safeTrimEnd = if (trimEndMs > 0 && trimEndMs <= durationMs) trimEndMs else durationMs

    val currentTrimStartMsState by rememberUpdatedState(trimStartMs)
    val currentTrimEndMsState by rememberUpdatedState(safeTrimEnd)
    val currentDurationMsState by rememberUpdatedState(durationMs)
    val currentPosProviderState by rememberUpdatedState(currentPositionMsProvider)
    val currentOnTrimRangeChange by rememberUpdatedState(onTrimRangeChange)
    val currentOnSeekTo by rememberUpdatedState(onSeekTo)
    val currentOnScrubStart by rememberUpdatedState(onScrubStart)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    var activeTouchTarget by remember { mutableStateOf(TrimmerTouchTarget.NONE) }
    val isPlayheadActive = activeTouchTarget == TrimmerTouchTarget.PLAYHEAD ||
        activeTouchTarget == TrimmerTouchTarget.TIMELINE_SEEK
    val playheadScale by animateFloatAsState(
        targetValue = if (isPlayheadActive) 1.18f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "playheadScale"
    )

    val totalTrimmerHeight = if (isCompact) editorTokens.compactTrimmerHeight else editorTokens.trimmerHeight
    val filmstripBandHeight = if (isCompact) 40.dp else editorTokens.filmstripHeight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isCompact) 0.dp else tokens.spacing.screenPadding,
                vertical = if (isCompact) 0.dp else tokens.spacing.inlineGap
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalTrimmerHeight)
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val handleWidthDp = editorTokens.trimmerHandleWidth
            val handleWidthPx = with(density) { handleWidthDp.toPx() }
            val usableWidth = (totalWidthPx - 2f * handleWidthPx).coerceAtLeast(1f)
            val touchThresholdPx = with(density) { 28.dp.toPx() }
            val playheadThresholdPx = with(density) { 24.dp.toPx() }
            val stripTopPx = with(density) { 12.dp.toPx() }
            val playheadBandExtraPx = with(density) { 8.dp.toPx() }
            val handleInnerMarginPx = with(density) { 6.dp.toPx() }
            val playheadHalfWidthPx = with(density) { 8.dp.toPx() }

            val startRatio = (trimStartMs.toFloat() / maxDuration).coerceIn(0f, 1f)
            val endRatio = (safeTrimEnd.toFloat() / maxDuration).coerceIn(startRatio, 1f)
            val startInnerPx = handleWidthPx + startRatio * usableWidth
            val endInnerPx = handleWidthPx + endRatio * usableWidth

            val primaryColor = tokens.colors.primary
            val onPrimaryColor = tokens.colors.onPrimary
            val scrimColor = editorTokens.trimmerScrim

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(filmstripBandHeight)
                    .clip(tokens.shapes.medium)
            ) {
                VideoThumbnailFilmstrip(
                    thumbnails = thumbnails,
                    handleWidthDp = handleWidthDp
                )

                // Velos exteriores y barras superior/inferior en fase Draw sin relayout de cajas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = startInnerPx.coerceIn(0f, size.width)
                    val right = endInnerPx.coerceIn(left, size.width)
                    val strokeW = 3.dp.toPx()

                    if (left > 0f) {
                        drawRect(
                            color = scrimColor,
                            topLeft = Offset.Zero,
                            size = Size(left, size.height)
                        )
                    }
                    if (right < size.width) {
                        drawRect(
                            color = scrimColor,
                            topLeft = Offset(right, 0f),
                            size = Size(size.width - right, size.height)
                        )
                    }

                    drawLine(
                        color = primaryColor,
                        start = Offset(left, 0f),
                        end = Offset(right, 0f),
                        strokeWidth = strokeW
                    )
                    drawLine(
                        color = primaryColor,
                        start = Offset(left, size.height),
                        end = Offset(right, size.height),
                        strokeWidth = strokeW
                    )
                }

                // Manija izquierda alineada con startInnerPx
                Box(
                    modifier = Modifier
                        .offset {
                            val leftHandleX = (startInnerPx - handleWidthPx)
                                .coerceIn(0f, (endInnerPx - handleWidthPx).coerceAtLeast(0f))
                            IntOffset(leftHandleX.roundToInt(), 0)
                        }
                        .width(handleWidthDp)
                        .fillMaxHeight()
                        .clip(editorTokens.trimmerLeftHandleShape)
                        .background(primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(editorTokens.connectedGap)
                            .height(editorTokens.iconSizeCompact)
                            .clip(tokens.shapes.pill)
                            .background(onPrimaryColor)
                    )
                }

                // Manija derecha alineada con endInnerPx
                Box(
                    modifier = Modifier
                        .offset {
                            val rightHandleX = endInnerPx
                                .coerceIn(startInnerPx, (totalWidthPx - handleWidthPx).coerceAtLeast(startInnerPx))
                            IntOffset(rightHandleX.roundToInt(), 0)
                        }
                        .width(handleWidthDp)
                        .fillMaxHeight()
                        .clip(editorTokens.trimmerRightHandleShape)
                        .background(primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(editorTokens.connectedGap)
                            .height(editorTokens.iconSizeCompact)
                            .clip(tokens.shapes.pill)
                            .background(onPrimaryColor)
                    )
                }
            }

            // Indicador de cabezal con escala espacial aislada en graphicsLayer
            Column(
                modifier = Modifier
                    .offset {
                        val curPos = currentPositionMsProvider()
                        val ratio = (curPos.toFloat() / maxDuration).coerceIn(0f, 1f)
                        val px = handleWidthPx + ratio * usableWidth
                        IntOffset((px - playheadHalfWidthPx).roundToInt(), 0)
                    }
                    .width(tokens.spacing.screenPadding)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = playheadScale
                        scaleY = playheadScale
                        transformOrigin = TransformOrigin(0.5f, 0.15f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = tokens.spacing.screenPadding, height = 11.dp)
                        .clip(tokens.shapes.pill)
                        .background(primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 6.dp, height = 2.dp)
                            .clip(tokens.shapes.pill)
                            .background(onPrimaryColor)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .weight(1f)
                        .clip(tokens.shapes.pill)
                        .background(primaryColor)
                )
            }

            // Capa unificada de gestos tactiles
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(totalWidthPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTouchX = down.position.x
                            val downTouchY = down.position.y

                            val totalDuration = currentDurationMsState
                            if (totalDuration <= 0L || totalWidthPx <= 0f) return@awaitEachGesture

                            val startMsAtDown = currentTrimStartMsState
                            val endMsAtDown = currentTrimEndMsState
                            val posAtDown = currentPosProviderState()

                            val startRatioAtDown = (startMsAtDown.toFloat() / totalDuration).coerceIn(0f, 1f)
                            val endRatioAtDown = (endMsAtDown.toFloat() / totalDuration).coerceIn(startRatioAtDown, 1f)
                            val playheadRatioAtDown = (posAtDown.toFloat() / totalDuration).coerceIn(0f, 1f)

                            val startInnerPxAtDown = handleWidthPx + startRatioAtDown * usableWidth
                            val endInnerPxAtDown = handleWidthPx + endRatioAtDown * usableWidth
                            val playheadXAtDown = handleWidthPx + playheadRatioAtDown * usableWidth

                            val startHandleCenter = startInnerPxAtDown - handleWidthPx / 2f
                            val endHandleCenter = endInnerPxAtDown + handleWidthPx / 2f

                            val distStart = abs(downTouchX - startHandleCenter)
                            val distEnd = abs(downTouchX - endHandleCenter)
                            val distPlayhead = abs(downTouchX - playheadXAtDown)

                            val isInTopPlayheadBand = downTouchY < stripTopPx + playheadBandExtraPx
                            val isPlayheadPriority = (isInTopPlayheadBand && distPlayhead <= playheadThresholdPx) ||
                                (distPlayhead <= playheadThresholdPx &&
                                    downTouchX > startInnerPxAtDown + handleInnerMarginPx &&
                                    downTouchX < endInnerPxAtDown - handleInnerMarginPx)

                            val activeTarget = when {
                                isPlayheadPriority -> TrimmerTouchTarget.PLAYHEAD
                                distStart <= touchThresholdPx && distStart <= distEnd -> TrimmerTouchTarget.START_HANDLE
                                distEnd <= touchThresholdPx -> TrimmerTouchTarget.END_HANDLE
                                else -> TrimmerTouchTarget.TIMELINE_SEEK
                            }

                            val isTrimHandle = activeTarget == TrimmerTouchTarget.START_HANDLE ||
                                activeTarget == TrimmerTouchTarget.END_HANDLE

                            activeTouchTarget = activeTarget
                            currentOnScrubStart(isTrimHandle)

                            val offsetFromTarget = when (activeTarget) {
                                TrimmerTouchTarget.START_HANDLE -> downTouchX - startInnerPxAtDown
                                TrimmerTouchTarget.END_HANDLE -> downTouchX - endInnerPxAtDown
                                TrimmerTouchTarget.PLAYHEAD -> downTouchX - playheadXAtDown
                                else -> 0f
                            }

                            var currentStartMs: Long
                            var currentEndMs: Long
                            var lastSeekMs = -1L
                            var lastHapticMs = -1000L
                            val minDistanceMs = 500L

                            fun dispatchSeek(targetMs: Long) {
                                if (targetMs != lastSeekMs) {
                                    lastSeekMs = targetMs
                                    currentOnSeekTo(targetMs)
                                }
                            }

                            fun maybeHaptic(targetMs: Long) {
                                if (abs(targetMs - lastHapticMs) >= 100L) {
                                    lastHapticMs = targetMs
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            when (activeTarget) {
                                TrimmerTouchTarget.START_HANDLE -> {
                                    dispatchSeek(startMsAtDown)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                TrimmerTouchTarget.END_HANDLE -> {
                                    dispatchSeek(endMsAtDown)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                TrimmerTouchTarget.PLAYHEAD -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                TrimmerTouchTarget.TIMELINE_SEEK -> {
                                    val seekRatio = ((downTouchX - handleWidthPx) / usableWidth).coerceIn(0f, 1f)
                                    val seekMs = (seekRatio * totalDuration).toLong()
                                        .coerceIn(startMsAtDown, endMsAtDown)
                                    dispatchSeek(seekMs)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastHapticMs = seekMs
                                }
                                TrimmerTouchTarget.NONE -> Unit
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break

                                    val posChange = change.positionChange()
                                    if (posChange.x != 0f) {
                                        change.consume()
                                        val currentTouchX = change.position.x

                                        when (activeTarget) {
                                            TrimmerTouchTarget.START_HANDLE -> {
                                                val targetInnerPx = currentTouchX - offsetFromTarget
                                                val targetRatio = ((targetInnerPx - handleWidthPx) / usableWidth).coerceIn(0f, 1f)
                                                val targetMs = (targetRatio * totalDuration).toLong()
                                                val maxStartMs = (endMsAtDown - minDistanceMs).coerceAtLeast(0L)
                                                currentStartMs = targetMs.coerceIn(0L, maxStartMs)
                                                currentEndMs = endMsAtDown
                                                currentOnTrimRangeChange(currentStartMs, currentEndMs)
                                                dispatchSeek(currentStartMs)
                                                maybeHaptic(currentStartMs)
                                            }

                                            TrimmerTouchTarget.END_HANDLE -> {
                                                val targetInnerPx = currentTouchX - offsetFromTarget
                                                val targetRatio = ((targetInnerPx - handleWidthPx) / usableWidth).coerceIn(0f, 1f)
                                                val targetMs = (targetRatio * totalDuration).toLong()
                                                val minEndMs = (startMsAtDown + minDistanceMs).coerceAtMost(totalDuration)
                                                currentStartMs = startMsAtDown
                                                currentEndMs = targetMs.coerceIn(minEndMs, totalDuration)
                                                currentOnTrimRangeChange(currentStartMs, currentEndMs)
                                                dispatchSeek(currentEndMs)
                                                maybeHaptic(currentEndMs)
                                            }

                                            TrimmerTouchTarget.PLAYHEAD,
                                            TrimmerTouchTarget.TIMELINE_SEEK -> {
                                                val targetPx = currentTouchX - offsetFromTarget
                                                val currentRatio = ((targetPx - handleWidthPx) / usableWidth).coerceIn(0f, 1f)
                                                val seekMs = (currentRatio * totalDuration).toLong()
                                                    .coerceIn(currentTrimStartMsState, currentTrimEndMsState)
                                                dispatchSeek(seekMs)
                                                maybeHaptic(seekMs)
                                            }

                                            TrimmerTouchTarget.NONE -> Unit
                                        }
                                    }
                                }
                            } finally {
                                activeTouchTarget = TrimmerTouchTarget.NONE
                                currentOnScrubEnd(isTrimHandle)
                            }
                        }
                    }
            )
        }
    }
}

/**
 * Convierte una duracion en milisegundos al formato mm:ss compartido con el escenario del reproductor.
 */
internal fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
