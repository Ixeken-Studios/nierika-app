package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Deslizador expresivo escala M de Material 3 Expressive unificado para el editor.
 * Soporta orientacion horizontal y vertical con rangos unidireccionales o bipolares centrados,
 * tirador reactivo de 4dp a 2dp, lectura tabular en vivo y callback unico `onGestureStart` para Undo.
 */
@Composable
fun EditorExpressiveSlider(
    label: String,
    formattedValue: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    originValue: Float = valueRange.start,
    isCentered: Boolean = false,
    orientation: Orientation = Orientation.Horizontal,
    onGestureStart: () -> Unit = {}
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnGestureStart by rememberUpdatedState(onGestureStart)

    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val originFraction = ((originValue - valueRange.start) / rangeSpan).coerceIn(0f, 1f)
    val currentFraction = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

    var isInteracting by remember { mutableStateOf(false) }
    var detentPopTrigger by remember { mutableIntStateOf(0) }
    val detentThreshold = rangeSpan * 0.025f
    val isAtOrigin = isCentered && abs(value - originValue) <= (rangeSpan * 0.004f)

    fun resolveWithCenterDetent(previous: Float, rawNext: Float): Float {
        if (!isCentered) return rawNext
        val prevDelta = previous - originValue
        val nextDelta = rawNext - originValue
        val crossedOrigin = (prevDelta < 0f && nextDelta >= 0f) || (prevDelta > 0f && nextDelta <= 0f)
        val enteredMagnet = abs(nextDelta) <= detentThreshold && abs(prevDelta) > detentThreshold
        return if (crossedOrigin || enteredMagnet) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            detentPopTrigger++
            originValue
        } else {
            rawNext
        }
    }

    val thumbThickness by animateDpAsState(
        targetValue = if (isInteracting) 2.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "editorSliderThumbThickness"
    )

    val activeColor = tokens.colors.primary
    val inactiveColor = tokens.colors.secondaryContainer
    val centerTickColor = if (isAtOrigin) {
        tokens.microMotion.detentTickColor
    } else {
        tokens.colors.onSecondaryContainer.copy(alpha = 0.55f)
    }
    val thumbBorderColor = tokens.colors.background

    if (orientation == Orientation.Vertical) {
        Column(
            modifier = modifier
                .width(tokens.button.minHeight)
                .semantics { contentDescription = "$label: $formattedValue" },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
        ) {
            Text(
                text = formattedValue,
                style = tokens.editor.compactLabelStyle.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = tokens.colors.primary,
                maxLines = 1,
                modifier = Modifier.nierikaPopScale(trigger = detentPopTrigger, initialScale = 1.24f)
            )

            BoxWithConstraints(
                modifier = Modifier
                    .width(tokens.button.minHeight)
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val trackWidth = tokens.editor.verticalSliderTrackWidth
                val trackShape = tokens.shapes.medium

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(trackWidth)
                        .clip(trackShape)
                        .background(inactiveColor)
                        .pointerInput(valueRange) {
                            detectTapGestures(
                                onPress = { offset ->
                                    currentOnGestureStart()
                                    isInteracting = true
                                    val fraction = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                                    val raw = valueRange.start + fraction * rangeSpan
                                    currentOnValueChange(resolveWithCenterDetent(currentValue, raw))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tryAwaitRelease()
                                    isInteracting = false
                                }
                            )
                        }
                        .draggable(
                            state = rememberDraggableState { delta ->
                                val deltaFraction = -delta / totalHeightPx
                                val rawNext = (currentValue + deltaFraction * rangeSpan)
                                    .coerceIn(valueRange.start, valueRange.endInclusive)
                                currentOnValueChange(resolveWithCenterDetent(currentValue, rawNext))
                            },
                            orientation = Orientation.Vertical,
                            onDragStarted = {
                                currentOnGestureStart()
                                isInteracting = true
                            },
                            onDragStopped = {
                                isInteracting = false
                            }
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val originY = (1f - originFraction) * size.height
                        val currentY = (1f - currentFraction) * size.height

                        val topY = if (isCentered) minOf(originY, currentY) else currentY
                        val bottomY = if (isCentered) maxOf(originY, currentY) else size.height
                        val activeH = (bottomY - topY).coerceAtLeast(0f)

                        if (activeH > 0f) {
                            drawRect(
                                color = activeColor,
                                topLeft = Offset(0f, topY),
                                size = Size(size.width, activeH)
                            )
                        }

                        if (isCentered) {
                            val tickW = 14.dp.toPx()
                            val tickH = 2.dp.toPx()
                            drawRoundRect(
                                color = centerTickColor,
                                topLeft = Offset((size.width - tickW) / 2f, originY - tickH / 2f),
                                size = Size(tickW, tickH),
                                cornerRadius = CornerRadius(tickH / 2f, tickH / 2f)
                            )
                        }
                    }
                }

                val thumbYPx = ((1f - currentFraction) * totalHeightPx).roundToInt()
                val halfThumbPx = with(density) { (thumbThickness / 2).roundToPx() }
                val maxThumbY = (constraints.maxHeight - with(density) { (thumbThickness + 4.dp).roundToPx() }).coerceAtLeast(0)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, (thumbYPx - halfThumbPx).coerceIn(0, maxThumbY)) }
                        .size(width = trackWidth + 6.dp, height = thumbThickness + 4.dp)
                        .clip(tokens.shapes.pill)
                        .background(thumbBorderColor)
                        .padding(2.dp)
                        .clip(tokens.shapes.pill)
                        .background(activeColor)
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .height(tokens.button.minHeight)
            .semantics { contentDescription = "$label: $formattedValue" },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val trackHeight = tokens.editor.sliderTrackHeight
        val trackShape = tokens.shapes.medium

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(trackShape)
                .background(inactiveColor)
                .pointerInput(valueRange) {
                    detectTapGestures(
                        onPress = { offset ->
                            currentOnGestureStart()
                            isInteracting = true
                            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val raw = valueRange.start + fraction * rangeSpan
                            currentOnValueChange(resolveWithCenterDetent(currentValue, raw))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tryAwaitRelease()
                            isInteracting = false
                        }
                    )
                }
                .draggable(
                    state = rememberDraggableState { delta ->
                        val deltaFraction = delta / totalWidthPx
                        val rawNext = (currentValue + deltaFraction * rangeSpan)
                            .coerceIn(valueRange.start, valueRange.endInclusive)
                        currentOnValueChange(resolveWithCenterDetent(currentValue, rawNext))
                    },
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        currentOnGestureStart()
                        isInteracting = true
                    },
                    onDragStopped = {
                        isInteracting = false
                    }
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val originX = originFraction * size.width
                val currentX = currentFraction * size.width

                val leftX = if (isCentered) minOf(originX, currentX) else 0f
                val rightX = if (isCentered) maxOf(originX, currentX) else currentX
                val activeW = (rightX - leftX).coerceAtLeast(0f)

                if (activeW > 0f) {
                    drawRect(
                        color = activeColor,
                        topLeft = Offset(leftX, 0f),
                        size = Size(activeW, size.height)
                    )
                }

                if (isCentered) {
                    val tickW = 2.dp.toPx()
                    val tickH = 14.dp.toPx()
                    drawRoundRect(
                        color = centerTickColor,
                        topLeft = Offset(originX - tickW / 2f, (size.height - tickH) / 2f),
                        size = Size(tickW, tickH),
                        cornerRadius = CornerRadius(tickW / 2f, tickW / 2f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.surface.copy(alpha = 0.88f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = label,
                        style = tokens.editor.tabularLabelStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.onSurface,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .nierikaPopScale(trigger = detentPopTrigger, initialScale = 1.20f)
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.surface.copy(alpha = 0.88f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = formattedValue,
                        style = tokens.editor.tabularLabelStyle,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.primary,
                        maxLines = 1
                    )
                }
            }
        }

        val thumbXPx = (currentFraction * totalWidthPx).roundToInt()
        val halfThumbPx = with(density) { (thumbThickness / 2).roundToPx() }
        val maxThumbX = (constraints.maxWidth - with(density) { (thumbThickness + 4.dp).roundToPx() }).coerceAtLeast(0)
        Box(
            modifier = Modifier
                .offset { IntOffset((thumbXPx - halfThumbPx).coerceIn(0, maxThumbX), 0) }
                .size(width = thumbThickness + 4.dp, height = 44.dp)
                .clip(tokens.shapes.pill)
                .background(thumbBorderColor)
                .padding(2.dp)
                .clip(tokens.shapes.pill)
                .background(activeColor)
        )
    }
}
