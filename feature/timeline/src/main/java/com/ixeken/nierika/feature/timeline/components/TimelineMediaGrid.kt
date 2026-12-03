package com.ixeken.nierika.feature.timeline.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.ixeken.nierika.core.designsystem.component.NierikaFastScroller
import com.ixeken.nierika.core.designsystem.component.NierikaLoadingIndicator
import com.ixeken.nierika.core.designsystem.component.NierikaPhotoGridItem
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.getGridItemShape
import com.ixeken.nierika.core.designsystem.util.photoGridDragSelect
import com.ixeken.nierika.core.designsystem.util.syncSelectionStateList
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.QuickFilter
import kotlinx.coroutines.delay

/**
 * Contenedor maestro de la reticula multimedia para la pantalla de Timeline.
 * Centraliza la orquestacion del desplazamiento fluido en modos Day, Month y Comfy,
 * el gesto de pellizco para alternar niveles de agrupacion y el refresco elastico
 * consumiendo de forma estricta los tokens de diseno de 3 niveles y optimizaciones de Compose.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineMediaGrid(
    pagingItems: LazyPagingItems<MediaItem>,
    snapshotItems: List<MediaItem>,
    groupedItems: List<Pair<String, List<MediaItem>>>,
    selectedLayoutMode: LayoutMode,
    selectedFilter: QuickFilter,
    showDatesInGrid: Boolean,
    gridState: LazyGridState,
    comfyListState: LazyListState,
    selectedMediaIds: SnapshotStateList<Long>,
    isSelectionModeActive: Boolean,
    isWideScreen: Boolean,
    columnsCount: Int,
    visibleDateText: String,
    isFastScrollerVisible: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onLayoutModeChange: (LayoutMode) -> Unit,
    onMediaClick: (MediaItem, Int) -> Unit,
    onToggleSelect: (MediaItem) -> Unit,
    isPickerMode: Boolean = false,
    allowMultiplePick: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val pullRefreshState = rememberPullToRefreshState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var hasTriggeredHaptic by remember { mutableStateOf(false) }
    var isPullInProgress by remember { mutableStateOf(false) }
    var hasCompletedRefresh by remember { mutableStateOf(false) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarBottom = statusBarTop + NierikaPrimitives.space80

    var zoomScale by remember { mutableFloatStateOf(1f) }
    val animatedGridZoomScale by animateFloatAsState(
        targetValue = zoomScale,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "gridPinchZoom"
    )

    LaunchedEffect(zoomScale) {
        if (zoomScale != 1f) {
            delay(250)
            zoomScale = 1f
        }
    }

    LaunchedEffect(pullRefreshState.distanceFraction) {
        if (pullRefreshState.distanceFraction >= 1.0f && !hasTriggeredHaptic) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            hasTriggeredHaptic = true
        } else if (pullRefreshState.distanceFraction < 1.0f) {
            hasTriggeredHaptic = false
        }

        if (pullRefreshState.distanceFraction > 0.15f && !isRefreshing && !hasCompletedRefresh) {
            isPullInProgress = true
        } else if (pullRefreshState.distanceFraction <= 0.05f) {
            isPullInProgress = false
            hasCompletedRefresh = false
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            hasCompletedRefresh = true
            isPullInProgress = false
        } else {
            isPullInProgress = false
            if (pullRefreshState.distanceFraction > 0f) {
                pullRefreshState.animateToHidden()
            }
        }
    }

    val refreshStretchPx = with(density) { (NierikaPrimitives.space80 + NierikaPrimitives.space32).toPx() }
    val maxStretchPx = with(density) { (NierikaPrimitives.space80 + NierikaPrimitives.space64).toPx() }

    val animatedStretchY by animateFloatAsState(
        targetValue = if (isRefreshing) {
            refreshStretchPx
        } else if (isPullInProgress) {
            (pullRefreshState.distanceFraction * maxStretchPx).coerceAtMost(maxStretchPx)
        } else {
            0f
        },
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "pullToRefreshElasticStretch"
    )

    val isComfortableMode = selectedLayoutMode == LayoutMode.COMFORTABLE

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullRefreshState,
        indicator = {
            val showIndicator = isRefreshing || (isPullInProgress && !hasCompletedRefresh)

            AnimatedVisibility(
                visible = showIndicator,
                enter = scaleIn(initialScale = 0.5f, animationSpec = motionScheme.fastSpatialSpec()) + slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = motionScheme.fastSpatialSpec()
                ),
                exit = scaleOut(targetScale = 0.5f, animationSpec = motionScheme.fastSpatialSpec()) + slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = motionScheme.fastSpatialSpec()
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topBarBottom + tokens.spacing.inlineGap)
                    .graphicsLayer {
                        translationY = animatedStretchY * 0.15f
                    }
            ) {
                Surface(
                    shape = CircleShape,
                    color = tokens.colors.surfaceContainerHigh,
                    tonalElevation = tokens.spacing.elementGap,
                    shadowElevation = tokens.spacing.inlineGap
                ) {
                    Box(
                        modifier = Modifier.padding(tokens.spacing.elementGap),
                        contentAlignment = Alignment.Center
                    ) {
                        NierikaLoadingIndicator(
                            size = NierikaPrimitives.space32 + tokens.spacing.inlineGap,
                            color = tokens.colors.primary
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = animatedStretchY
                    scaleX = animatedGridZoomScale
                    scaleY = animatedGridZoomScale
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .pointerInput(selectedLayoutMode) {
                    detectTransformGestures { _, _, zoom, _ ->
                        zoomScale = (zoomScale * zoom).coerceIn(0.65f, 1.65f)
                        when {
                            zoomScale > 1.25f -> {
                                zoomScale = 1f
                                val nextMode = when (selectedLayoutMode) {
                                    LayoutMode.GRID_5 -> LayoutMode.GRID_4
                                    LayoutMode.GRID_4 -> LayoutMode.GRID_3
                                    LayoutMode.GRID_3 -> LayoutMode.COMFORTABLE
                                    LayoutMode.COMFORTABLE -> LayoutMode.COMFORTABLE
                                }
                                if (nextMode != selectedLayoutMode) {
                                    onLayoutModeChange(nextMode)
                                }
                            }
                            zoomScale < 0.75f -> {
                                zoomScale = 1f
                                val nextMode = when (selectedLayoutMode) {
                                    LayoutMode.COMFORTABLE -> LayoutMode.GRID_3
                                    LayoutMode.GRID_3 -> LayoutMode.GRID_4
                                    LayoutMode.GRID_4 -> LayoutMode.GRID_5
                                    LayoutMode.GRID_5 -> LayoutMode.GRID_5
                                }
                                if (nextMode != selectedLayoutMode) {
                                    onLayoutModeChange(nextMode)
                                }
                            }
                        }
                    }
                }
        ) {
            if (isComfortableMode) {
                TimelineComfyJustifiedGrid(
                    showDatesInGrid = showDatesInGrid,
                    groupedItems = groupedItems,
                    selectedMediaIds = selectedMediaIds,
                    isSelectionModeActive = isSelectionModeActive,
                    snapshotItems = snapshotItems,
                    comfyListState = comfyListState,
                    onSelectIndex = { index ->
                        val item = snapshotItems.getOrNull(index)
                        if (item != null) {
                            onMediaClick(item, index)
                        }
                    },
                    isPickerMode = isPickerMode,
                    allowMultiplePick = allowMultiplePick
                )
            } else {
                val gridTopPadding = topBarBottom + NierikaPrimitives.space8
                val gridBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (isWideScreen) (NierikaPrimitives.space80 + NierikaPrimitives.space8) else (NierikaPrimitives.space80 + NierikaPrimitives.space16)
                val indexById = remember(snapshotItems) {
                    snapshotItems.withIndex().associate { (idx, it) -> it.id to idx }
                }
                val orderedMediaIds = remember(showDatesInGrid, groupedItems, snapshotItems) {
                    if (showDatesInGrid) {
                        buildList(snapshotItems.size) {
                            for ((_, groupPhotos) in groupedItems) {
                                for (item in groupPhotos) add(item.id)
                            }
                        }
                    } else {
                        snapshotItems.map { it.id }
                    }
                }

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columnsCount),
                    modifier = Modifier
                        .fillMaxSize()
                        .photoGridDragSelect(
                            gridState = gridState,
                            orderedIds = orderedMediaIds,
                            selectedIds = selectedMediaIds,
                            isSelectionModeActive = isSelectionModeActive || (isPickerMode && allowMultiplePick),
                            onSelectionChange = { updated -> syncSelectionStateList(selectedMediaIds, updated) },
                            enabled = !isPickerMode || allowMultiplePick,
                            startContentPadding = tokens.spacing.inlineGap
                        ),
                    contentPadding = PaddingValues(
                        start = tokens.spacing.inlineGap,
                        end = tokens.spacing.inlineGap,
                        top = gridTopPadding,
                        bottom = gridBottomPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2),
                    verticalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
                ) {
                    if (showDatesInGrid) {
                        groupedItems.forEach { (dateHeader, groupPhotos) ->
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "header_$dateHeader",
                                contentType = "date_header"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = NierikaPrimitives.space20, bottom = tokens.spacing.mediumGap),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dateHeader,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        style = tokens.typography.title,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            items(
                                count = groupPhotos.size,
                                key = { photoIndex -> groupPhotos[photoIndex].id },
                                contentType = { "photo_item" },
                                span = { GridItemSpan(1) }
                            ) { photoIndex ->
                                val item = groupPhotos[photoIndex]
                                val cellShape = getGridItemShape(
                                    index = photoIndex,
                                    totalCount = groupPhotos.size,
                                    columnsCount = columnsCount,
                                    cornerRadius = NierikaPrimitives.space16
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.0f)
                                ) {
                                    val isSelected = item.id in selectedMediaIds
                                    val selectionIndex = if (isSelected) selectedMediaIds.indexOf(item.id) + 1 else null
                                    val globalIndex = indexById[item.id] ?: photoIndex
                                    if (globalIndex in 0 until pagingItems.itemCount) {
                                        pagingItems[globalIndex]
                                    }

                                    NierikaPhotoGridItem(
                                        uri = item.uri,
                                        displayName = item.displayName,
                                        isVideo = item.isVideo,
                                        isGif = item.isGif,
                                        durationMillis = item.durationMillis,
                                        isFavorite = item.isFavorite,
                                        isSelected = isSelected,
                                        selectionIndex = selectionIndex,
                                        isSelectionModeActive = isSelectionModeActive,
                                        cellShape = cellShape,
                                        targetRatio = 1.0f,
                                        onClick = {
                                            if (isSelectionModeActive || (isPickerMode && allowMultiplePick)) {
                                                onToggleSelect(item)
                                            } else {
                                                onMediaClick(item, globalIndex)
                                            }
                                        },
                                        onLongClick = {
                                            onToggleSelect(item)
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            count = pagingItems.itemCount,
                            key = { photoIndex -> pagingItems.peek(photoIndex)?.id ?: photoIndex },
                            contentType = { "photo_item" },
                            span = { GridItemSpan(1) }
                        ) { photoIndex ->
                            val item = pagingItems[photoIndex]
                            val cellShape = getGridItemShape(
                                index = photoIndex,
                                totalCount = pagingItems.itemCount,
                                columnsCount = columnsCount,
                                cornerRadius = NierikaPrimitives.space16
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.0f)
                            ) {
                                if (item != null) {
                                    val isSelected = item.id in selectedMediaIds
                                    val selectionIndex = if (isSelected) selectedMediaIds.indexOf(item.id) + 1 else null

                                    NierikaPhotoGridItem(
                                        uri = item.uri,
                                        displayName = item.displayName,
                                        isVideo = item.isVideo,
                                        isGif = item.isGif,
                                        durationMillis = item.durationMillis,
                                        isFavorite = item.isFavorite,
                                        isSelected = isSelected,
                                        selectionIndex = selectionIndex,
                                        isSelectionModeActive = isSelectionModeActive,
                                        cellShape = cellShape,
                                        targetRatio = 1.0f,
                                        onClick = {
                                            if (isSelectionModeActive || (isPickerMode && allowMultiplePick)) {
                                                onToggleSelect(item)
                                            } else {
                                                onMediaClick(item, photoIndex)
                                            }
                                        },
                                        onLongClick = {
                                            onToggleSelect(item)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pagingItems.loadState.refresh is LoadState.NotLoading && pagingItems.itemCount == 0) {
                TimelineEmptyState(
                    quickFilter = selectedFilter,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            val fastScrollerTopPadding = topBarBottom + NierikaPrimitives.space16
            val fastScrollerBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (isWideScreen) NierikaPrimitives.space16 else (NierikaPrimitives.space80 + NierikaPrimitives.space16)

            if (isComfortableMode) {
                NierikaFastScroller(
                    listState = comfyListState,
                    totalItemCount = pagingItems.itemCount,
                    currentDateLabel = visibleDateText,
                    isVisible = isFastScrollerVisible && !isSelectionModeActive,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = fastScrollerTopPadding, bottom = fastScrollerBottomPadding)
                )
            } else {
                val rowStartIndices = remember(showDatesInGrid, groupedItems, pagingItems.itemCount, columnsCount) {
                    val cols = columnsCount.coerceAtLeast(1)
                    if (showDatesInGrid) {
                        buildList {
                            var itemCursor = 0
                            for ((_, groupPhotos) in groupedItems) {
                                add(itemCursor)
                                itemCursor++
                                var i = 0
                                while (i < groupPhotos.size) {
                                    add(itemCursor + i)
                                    i += cols
                                }
                                itemCursor += groupPhotos.size
                            }
                        }.toIntArray()
                    } else {
                        val total = pagingItems.itemCount
                        val rows = (total + cols - 1) / cols
                        IntArray(rows) { row -> row * cols }
                    }
                }
                NierikaFastScroller(
                    gridState = gridState,
                    totalItemCount = pagingItems.itemCount,
                    currentDateLabel = visibleDateText,
                    rowStartIndices = rowStartIndices,
                    isVisible = isFastScrollerVisible && !isSelectionModeActive,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = fastScrollerTopPadding, bottom = fastScrollerBottomPadding)
                )
            }
        }
    }
}
