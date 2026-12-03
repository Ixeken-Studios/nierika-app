package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Deslizador rapido cronologico estilo Material 3 Expressive para LazyGridState.
 * Ancla las coordenadas tactiles al carril fijo padre para erradicar el desfase del hitbox
 * durante el desplazamiento vertical del mango e interpola continuamente ambos bordes
 * del viewport para garantizar un progreso lineal monotono sin saltos entre filas.
 */
@Composable
fun NierikaFastScroller(
    gridState: LazyGridState,
    totalItemCount: Int,
    currentDateLabel: String,
    modifier: Modifier = Modifier,
    rowStartIndices: IntArray? = null,
    isVisible: Boolean = true,
    containerColor: Color = MaterialTheme.tokens.fastScroller.handleContainerColor,
    contentColor: Color = MaterialTheme.tokens.fastScroller.handleContentColor,
    badgeContainerColor: Color = MaterialTheme.tokens.fastScroller.badgeContainerColor,
    badgeContentColor: Color = MaterialTheme.tokens.fastScroller.badgeContentColor
) {
    if (totalItemCount <= 0) return

    val currentTotalItemCount by rememberUpdatedState(totalItemCount)
    val currentRowStartIndices by rememberUpdatedState(rowStartIndices)

    NierikaFastScrollerCore(
        passiveFractionProvider = {
            val layoutInfo = gridState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            val totalCount = layoutInfo.totalItemsCount
            when {
                visibleItems.isEmpty() || totalCount <= 0 -> 0f
                !gridState.canScrollBackward -> 0f
                !gridState.canScrollForward -> 1f
                else -> {
                    val spacing = layoutInfo.mainAxisItemSpacing
                    val contentEndOffset = (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding).coerceAtLeast(1)

                    var topItem = visibleItems[0]
                    for (i in 0 until visibleItems.size) {
                        val candidate = visibleItems[i]
                        if (candidate.offset.y + candidate.size.height + spacing > 0) {
                            topItem = candidate
                            break
                        }
                    }
                    val topStep = (topItem.size.height + spacing).coerceAtLeast(1)
                    val topFraction = ((-topItem.offset.y).toFloat() / topStep).coerceIn(0f, 1f)

                    var bottomItem = visibleItems[visibleItems.size - 1]
                    for (i in visibleItems.size - 1 downTo 0) {
                        val candidate = visibleItems[i]
                        if (candidate.offset.y < contentEndOffset) {
                            bottomItem = candidate
                            break
                        }
                    }

                    val totalRowCount = currentRowStartIndices?.size ?: 0
                    if (totalRowCount > 0 && topItem.row >= 0 && bottomItem.row >= 0) {
                        val isLastRow = bottomItem.row >= totalRowCount - 1 || bottomItem.index >= totalCount - 1
                        val bottomStep = (if (isLastRow) bottomItem.size.height else bottomItem.size.height + spacing).coerceAtLeast(1)
                        val bottomFraction = ((contentEndOffset - bottomItem.offset.y).toFloat() / bottomStep).coerceIn(0f, 1f)

                        val topRowContinuous = topItem.row + topFraction
                        val bottomRowContinuous = (bottomItem.row + bottomFraction).coerceAtLeast(topRowContinuous)
                        val totalRows = maxOf(totalRowCount.toFloat(), bottomRowContinuous)
                        val remainingRows = (totalRows - bottomRowContinuous).coerceAtLeast(0f)
                        val denom = topRowContinuous + remainingRows
                        if (denom > 0f) (topRowContinuous / denom).coerceIn(0f, 1f) else 0f
                    } else {
                        var topRowCount = 0
                        val topRowY = topItem.offset.y
                        for (i in 0 until visibleItems.size) {
                            if (visibleItems[i].offset.y == topRowY) topRowCount++
                        }
                        val bottomRowY = bottomItem.offset.y
                        var bottomRowFirstIndex = bottomItem.index
                        var bottomRowCount = 0
                        for (i in 0 until visibleItems.size) {
                            val item = visibleItems[i]
                            if (item.offset.y == bottomRowY) {
                                if (bottomRowCount == 0) bottomRowFirstIndex = item.index
                                bottomRowCount++
                            }
                        }
                        val isLastRow = bottomRowFirstIndex + bottomRowCount >= totalCount
                        val bottomStep = (if (isLastRow) bottomItem.size.height else bottomItem.size.height + spacing).coerceAtLeast(1)
                        val bottomFraction = ((contentEndOffset - bottomItem.offset.y).toFloat() / bottomStep).coerceIn(0f, 1f)

                        val topContinuous = topItem.index + topFraction * topRowCount.coerceAtLeast(1)
                        val bottomContinuous = (bottomRowFirstIndex + bottomFraction * bottomRowCount.coerceAtLeast(1)).coerceAtLeast(topContinuous)
                        val totalItems = maxOf(totalCount.toFloat(), bottomContinuous)
                        val remainingItems = (totalItems - bottomContinuous).coerceAtLeast(0f)
                        val denom = topContinuous + remainingItems
                        if (denom > 0f) (topContinuous / denom).coerceIn(0f, 1f) else 0f
                    }
                }
            }
        },
        targetIndexProvider = { fraction ->
            val layoutInfo = gridState.layoutInfo
            val totalCount = layoutInfo.totalItemsCount.takeIf { it > 0 } ?: currentTotalItemCount
            val rowIndices = currentRowStartIndices
            if (rowIndices != null && rowIndices.isNotEmpty()) {
                val visibleItems = layoutInfo.visibleItemsInfo
                val visibleRows = if (visibleItems.isNotEmpty() && visibleItems.first().row >= 0 && visibleItems.last().row >= 0) {
                    (visibleItems.last().row - visibleItems.first().row).coerceAtLeast(1)
                } else {
                    1
                }
                val maxFirstRow = (rowIndices.size - visibleRows).coerceAtLeast(1)
                val targetRow = when {
                    fraction <= 0.005f -> 0
                    fraction >= 0.995f -> rowIndices.size - 1
                    else -> (fraction * maxFirstRow).roundToInt().coerceIn(0, rowIndices.size - 1)
                }
                rowIndices[targetRow].coerceIn(0, (totalCount - 1).coerceAtLeast(0))
            } else {
                val visibleCount = layoutInfo.visibleItemsInfo.size
                val maxFirstIndex = (totalCount - visibleCount).coerceAtLeast(1)
                when {
                    fraction <= 0.005f -> 0
                    fraction >= 0.995f -> (totalCount - 1).coerceAtLeast(0)
                    else -> (fraction * maxFirstIndex).roundToInt().coerceIn(0, (totalCount - 1).coerceAtLeast(0))
                }
            }
        },
        onScrollToIndex = { targetIndex ->
            gridState.scrollToItem(targetIndex)
        },
        currentDateLabel = currentDateLabel,
        isVisible = isVisible,
        containerColor = containerColor,
        contentColor = contentColor,
        badgeContainerColor = badgeContainerColor,
        badgeContentColor = badgeContentColor,
        modifier = modifier
    )
}

/**
 * Deslizador rapido cronologico estilo Material 3 Expressive para LazyListState.
 * Sincroniza el progreso sobre las filas justificadas reales interpolando ambos extremos
 * del viewport para evitar saltos por alturas variables.
 */
@Composable
fun NierikaFastScroller(
    listState: LazyListState,
    totalItemCount: Int,
    currentDateLabel: String,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    containerColor: Color = MaterialTheme.tokens.fastScroller.handleContainerColor,
    contentColor: Color = MaterialTheme.tokens.fastScroller.handleContentColor,
    badgeContainerColor: Color = MaterialTheme.tokens.fastScroller.badgeContainerColor,
    badgeContentColor: Color = MaterialTheme.tokens.fastScroller.badgeContentColor
) {
    if (totalItemCount <= 0) return

    val currentTotalItemCount by rememberUpdatedState(totalItemCount)

    NierikaFastScrollerCore(
        passiveFractionProvider = {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            val totalCount = layoutInfo.totalItemsCount
            when {
                visibleItems.isEmpty() || totalCount <= 0 -> 0f
                !listState.canScrollBackward -> 0f
                !listState.canScrollForward -> 1f
                else -> {
                    val spacing = layoutInfo.mainAxisItemSpacing
                    val contentEndOffset = (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding).coerceAtLeast(1)

                    var topItem = visibleItems[0]
                    for (i in 0 until visibleItems.size) {
                        val candidate = visibleItems[i]
                        if (candidate.offset + candidate.size + spacing > 0) {
                            topItem = candidate
                            break
                        }
                    }
                    val topStep = (topItem.size + spacing).coerceAtLeast(1)
                    val topFraction = ((-topItem.offset).toFloat() / topStep).coerceIn(0f, 1f)

                    var bottomItem = visibleItems[visibleItems.size - 1]
                    for (i in visibleItems.size - 1 downTo 0) {
                        val candidate = visibleItems[i]
                        if (candidate.offset < contentEndOffset) {
                            bottomItem = candidate
                            break
                        }
                    }
                    val isLastRow = bottomItem.index >= totalCount - 1
                    val bottomStep = (if (isLastRow) bottomItem.size else bottomItem.size + spacing).coerceAtLeast(1)
                    val bottomFraction = ((contentEndOffset - bottomItem.offset).toFloat() / bottomStep).coerceIn(0f, 1f)

                    val topContinuous = topItem.index + topFraction
                    val bottomContinuous = (bottomItem.index + bottomFraction).coerceAtLeast(topContinuous)
                    val totalRows = maxOf(totalCount.toFloat(), bottomContinuous)
                    val remainingRows = (totalRows - bottomContinuous).coerceAtLeast(0f)
                    val denom = topContinuous + remainingRows
                    if (denom > 0f) (topContinuous / denom).coerceIn(0f, 1f) else 0f
                }
            }
        },
        targetIndexProvider = { fraction ->
            val layoutInfo = listState.layoutInfo
            val totalCount = layoutInfo.totalItemsCount.takeIf { it > 0 } ?: currentTotalItemCount
            val visibleCount = layoutInfo.visibleItemsInfo.size
            val maxFirstIndex = (totalCount - visibleCount).coerceAtLeast(1)
            when {
                fraction <= 0.005f -> 0
                fraction >= 0.995f -> (totalCount - 1).coerceAtLeast(0)
                else -> (fraction * maxFirstIndex).roundToInt().coerceIn(0, (totalCount - 1).coerceAtLeast(0))
            }
        },
        onScrollToIndex = { targetIndex ->
            listState.scrollToItem(targetIndex)
        },
        currentDateLabel = currentDateLabel,
        isVisible = isVisible,
        containerColor = containerColor,
        contentColor = contentColor,
        badgeContainerColor = badgeContainerColor,
        badgeContentColor = badgeContentColor,
        modifier = modifier
    )
}

@Composable
private fun NierikaFastScrollerCore(
    passiveFractionProvider: () -> Float,
    targetIndexProvider: (Float) -> Int,
    onScrollToIndex: suspend (Int) -> Unit,
    currentDateLabel: String,
    isVisible: Boolean,
    containerColor: Color,
    contentColor: Color,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val scrollerTokens = tokens.fastScroller
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val handleHeightPx = remember(density, scrollerTokens.handleHeight) {
        with(density) { scrollerTokens.handleHeight.toPx() }
    }

    var isDragging by remember { mutableStateOf(false) }
    var keepVisibleAfterDrag by remember { mutableStateOf(false) }
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var dragYPx by remember { mutableFloatStateOf(0f) }

    var trackCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var handleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    var displayedDateLabel by remember { mutableStateOf(currentDateLabel) }
    if (currentDateLabel.isNotBlank()) {
        displayedDateLabel = currentDateLabel
    }

    var lastHapticDate by remember { mutableStateOf("") }
    LaunchedEffect(currentDateLabel, isDragging) {
        if (isDragging && currentDateLabel.isNotBlank()) {
            if (lastHapticDate.isNotEmpty() && lastHapticDate != currentDateLabel) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastHapticDate = currentDateLabel
        } else if (!isDragging) {
            lastHapticDate = ""
        }
    }

    LaunchedEffect(isDragging) {
        if (isDragging) {
            keepVisibleAfterDrag = true
        } else if (keepVisibleAfterDrag) {
            delay(1500)
            keepVisibleAfterDrag = false
        }
    }

    val currentTargetIndexProvider by rememberUpdatedState(targetIndexProvider)
    val currentOnScrollToIndex by rememberUpdatedState(onScrollToIndex)

    val scrollFraction by remember {
        derivedStateOf {
            if (isDragging) {
                val maxOffset = (trackHeightPx - handleHeightPx).coerceAtLeast(1f)
                (dragYPx / maxOffset).coerceIn(0f, 1f)
            } else {
                passiveFractionProvider()
            }
        }
    }

    val rightEdgeOrigin = remember { TransformOrigin(1f, 0.5f) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .onGloballyPositioned { coordinates ->
                trackCoordinates = coordinates
                trackHeightPx = coordinates.size.height.toFloat()
            }
    ) {
        AnimatedVisibility(
            visible = isVisible || isDragging || keepVisibleAfterDrag,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = motionScheme.fastSpatialSpec()
            ) + scaleIn(
                initialScale = 0.8f,
                transformOrigin = rightEdgeOrigin,
                animationSpec = motionScheme.fastSpatialSpec()
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.fastSpatialSpec()
            ) + scaleOut(
                targetScale = 0.8f,
                transformOrigin = rightEdgeOrigin,
                animationSpec = motionScheme.fastSpatialSpec()
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset {
                    val maxOffset = (trackHeightPx - handleHeightPx).coerceAtLeast(0f)
                    val yOffset = (scrollFraction * maxOffset).roundToInt()
                    IntOffset(0, yOffset)
                }
        ) {
            Box(contentAlignment = Alignment.CenterEnd) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    AnimatedVisibility(
                        visible = isDragging && currentDateLabel.isNotBlank(),
                        enter = scaleIn(
                            initialScale = 0.6f,
                            transformOrigin = rightEdgeOrigin,
                            animationSpec = motionScheme.fastSpatialSpec()
                        ) + slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = motionScheme.fastSpatialSpec()
                        ),
                        exit = scaleOut(
                            targetScale = 0.6f,
                            transformOrigin = rightEdgeOrigin,
                            animationSpec = motionScheme.fastSpatialSpec()
                        ) + slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = motionScheme.fastSpatialSpec()
                        ),
                        modifier = Modifier.clipToBounds()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(end = scrollerTokens.badgeEndGap)
                                .clip(scrollerTokens.badgeShape)
                                .background(badgeContainerColor)
                                .padding(
                                    horizontal = scrollerTokens.badgeHorizontalPadding,
                                    vertical = scrollerTokens.badgeVerticalPadding
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayedDateLabel,
                                color = badgeContentColor,
                                style = tokens.typography.label,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(end = scrollerTokens.handleEndMargin)
                            .size(
                                width = scrollerTokens.handleWidth,
                                height = scrollerTokens.handleHeight
                            )
                            .clip(scrollerTokens.handleShape)
                            .background(
                                if (isDragging) scrollerTokens.activeHandleContainerColor else containerColor
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.UnfoldMore),
                            contentDescription = null,
                            tint = if (isDragging) scrollerTokens.activeHandleContentColor else contentColor,
                            modifier = Modifier.size(scrollerTokens.iconSize)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(scrollerTokens.touchTargetSize)
                        .align(Alignment.CenterEnd)
                        .onGloballyPositioned { coordinates ->
                            handleCoordinates = coordinates
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val currentMaxOffset = (trackHeightPx - handleHeightPx).coerceAtLeast(1f)
                                val startHandleY = scrollFraction * currentMaxOffset
                                val tCoordsStart = trackCoordinates
                                val hCoordsStart = handleCoordinates
                                val startFingerY = if (
                                    tCoordsStart != null &&
                                    hCoordsStart != null &&
                                    tCoordsStart.isAttached &&
                                    hCoordsStart.isAttached
                                ) {
                                    tCoordsStart.localPositionOf(hCoordsStart, down.position).y
                                } else {
                                    startHandleY + down.position.y
                                }
                                val grabOffsetY = (startFingerY - startHandleY).coerceIn(0f, handleHeightPx)
                                dragYPx = startHandleY
                                isDragging = true

                                try {
                                    var lastTargetIndex = -1
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                            ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()

                                        val tCoords = trackCoordinates
                                        val hCoords = handleCoordinates
                                        val maxOffset = (trackHeightPx - handleHeightPx).coerceAtLeast(1f)
                                        val fingerYInTrack = if (
                                            tCoords != null &&
                                            hCoords != null &&
                                            tCoords.isAttached &&
                                            hCoords.isAttached
                                        ) {
                                            tCoords.localPositionOf(hCoords, change.position).y
                                        } else {
                                            dragYPx + change.position.y
                                        }

                                        dragYPx = (fingerYInTrack - grabOffsetY).coerceIn(0f, maxOffset)
                                        val fraction = (dragYPx / maxOffset).coerceIn(0f, 1f)
                                        val targetIndex = currentTargetIndexProvider(fraction)
                                        if (targetIndex != lastTargetIndex) {
                                            lastTargetIndex = targetIndex
                                            coroutineScope.launch {
                                                currentOnScrollToIndex(targetIndex)
                                            }
                                        }
                                    }
                                } finally {
                                    isDragging = false
                                }
                            }
                        }
                )
            }
        }
    }
}
