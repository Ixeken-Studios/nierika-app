package com.ixeken.nierika.feature.timeline.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.component.BadgeVisualStyle
import com.ixeken.nierika.core.designsystem.component.LocalMediaBadgeSpec
import com.ixeken.nierika.core.designsystem.component.NierikaMediaBadgesOverlay
import com.ixeken.nierika.core.designsystem.util.ComfyRowCellSpan
import com.ixeken.nierika.core.designsystem.util.LocalMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.comfyListDragSelect
import com.ixeken.nierika.core.designsystem.util.shimmerEffect
import com.ixeken.nierika.core.designsystem.util.syncSelectionStateList
import com.ixeken.nierika.core.designsystem.util.trackMediaBounds
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.designsystem.R
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Vista Comfy implementada con algoritmo de Filas Justificadas Adaptativas (Justified Row Layout Engine).
 * Agrupa las fotos en filas con altura dinámica respetando los aspect ratios reales sin dejar espacios vacíos.
 */
@Composable
fun TimelineComfyJustifiedGrid(
    showDatesInGrid: Boolean,
    groupedItems: List<Pair<String, List<MediaItem>>>,
    selectedMediaIds: SnapshotStateList<Long>,
    isSelectionModeActive: Boolean,
    snapshotItems: List<MediaItem>,
    comfyListState: LazyListState,
    onSelectIndex: (Int) -> Unit,
    isPickerMode: Boolean = false,
    allowMultiplePick: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalWidth = maxWidth - tokens.spacing.mediumGap
        val density = LocalDensity.current
        val totalWidthPx = with(density) { totalWidth.toPx() }
        val spacingPx = with(density) { tokens.spacing.inlineGap.toPx() }

        val groupedJustifiedRows = remember(showDatesInGrid, groupedItems, totalWidthPx, spacingPx) {
            if (showDatesInGrid) {
                groupedItems.map { (dateHeader, groupPhotos) ->
                    dateHeader to partitionIntoJustifiedRows(groupPhotos, totalWidthPx, spacingPx)
                }
            } else {
                emptyList()
            }
        }

        val flatJustifiedRows = remember(showDatesInGrid, snapshotItems, totalWidthPx, spacingPx) {
            if (!showDatesInGrid) {
                partitionIntoJustifiedRows(snapshotItems, totalWidthPx, spacingPx)
            } else {
                emptyList()
            }
        }

        val indexById = remember(snapshotItems) {
            snapshotItems.withIndex().associate { (idx, it) -> it.id to idx }
        }

        val orderedComfyIds = remember(showDatesInGrid, groupedJustifiedRows, flatJustifiedRows) {
            val sourceRows = if (showDatesInGrid) {
                groupedJustifiedRows.flatMap { it.second }
            } else {
                flatJustifiedRows
            }
            buildList {
                for (row in sourceRows) {
                    for (item in row) add(item.id)
                }
            }
        }

        val rowSpansByFirstId = remember(showDatesInGrid, groupedJustifiedRows, flatJustifiedRows, totalWidthPx, spacingPx) {
            val sourceRows = if (showDatesInGrid) {
                groupedJustifiedRows.flatMap { it.second }
            } else {
                flatJustifiedRows
            }
            buildComfyRowSpansMap(sourceRows, totalWidthPx, spacingPx)
        }

        val tracker = LocalMediaTransitionTracker.current
        val activeViewerKey = tracker.activeKey
        LaunchedEffect(activeViewerKey, showDatesInGrid, groupedJustifiedRows, flatJustifiedRows) {
            if (!activeViewerKey.isNullOrEmpty()) {
                var targetListIndex = -1
                if (showDatesInGrid) {
                    var cursor = 0
                    for ((_, rows) in groupedJustifiedRows) {
                        cursor++
                        val rowIdx = rows.indexOfFirst { row -> row.any { it.uri == activeViewerKey } }
                        if (rowIdx != -1) {
                            targetListIndex = cursor + rowIdx
                            break
                        }
                        cursor += rows.size
                    }
                } else {
                    targetListIndex = flatJustifiedRows.indexOfFirst { row -> row.any { it.uri == activeViewerKey } }
                }
                if (targetListIndex >= 0) {
                    val isVisible = comfyListState.layoutInfo.visibleItemsInfo.any { it.index == targetListIndex }
                    if (!isVisible) {
                        comfyListState.scrollToItem(targetListIndex)
                    }
                }
            }
        }

        LazyColumn(
            state = comfyListState,
            modifier = Modifier
                .fillMaxSize()
                .comfyListDragSelect(
                    listState = comfyListState,
                    rowSpansByFirstId = rowSpansByFirstId,
                    orderedIds = orderedComfyIds,
                    selectedIds = selectedMediaIds,
                    isSelectionModeActive = isSelectionModeActive || (isPickerMode && allowMultiplePick),
                    onSelectionChange = { updated -> syncSelectionStateList(selectedMediaIds, updated) },
                    enabled = !isPickerMode || allowMultiplePick,
                    horizontalContentPadding = NierikaPrimitives.space8
                ),
            contentPadding = PaddingValues(
                start = NierikaPrimitives.space8,
                end = NierikaPrimitives.space8,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + NierikaPrimitives.space80 + NierikaPrimitives.space8,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) tokens.spacing.sectionGap else (NierikaPrimitives.space80 + NierikaPrimitives.space16)
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
        ) {
            if (showDatesInGrid) {
                groupedJustifiedRows.forEach { (dateHeader, rows) ->
                    item(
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
                        count = rows.size,
                        key = { rowIndex -> rows[rowIndex].firstOrNull()?.id ?: rowIndex },
                        contentType = { "comfy_row" }
                    ) { rowIndex ->
                        val row = rows[rowIndex]
                        JustifiedRowLayout(
                            rowItems = row,
                            totalWidth = totalWidth,
                            selectedMediaIds = selectedMediaIds,
                            isSelectionModeActive = isSelectionModeActive,
                            indexById = indexById,
                            onSelectIndex = onSelectIndex,
                            isPickerMode = isPickerMode,
                            allowMultiplePick = allowMultiplePick
                        )
                    }
                }
            } else {
                items(
                    count = flatJustifiedRows.size,
                    key = { rowIndex -> flatJustifiedRows[rowIndex].firstOrNull()?.id ?: rowIndex },
                    contentType = { "comfy_row" }
                ) { rowIndex ->
                    val row = flatJustifiedRows[rowIndex]
                    JustifiedRowLayout(
                        rowItems = row,
                        totalWidth = totalWidth,
                        selectedMediaIds = selectedMediaIds,
                        isSelectionModeActive = isSelectionModeActive,
                        indexById = indexById,
                        onSelectIndex = onSelectIndex,
                        isPickerMode = isPickerMode,
                        allowMultiplePick = allowMultiplePick
                    )
                }
            }
        }
    }
}

fun partitionIntoJustifiedRows(
    items: List<MediaItem>,
    containerWidthPx: Float,
    spacingPx: Float,
    targetRowHeightPx: Float = 520f
): List<List<MediaItem>> {
    if (items.isEmpty() || containerWidthPx <= 0f) return emptyList()

    val result = mutableListOf<List<MediaItem>>()
    var currentRow = mutableListOf<MediaItem>()
    var currentAspectSum = 0f

    for (item in items) {
        val rawRatio = if (item.aspectRatio > 0f) item.aspectRatio else 1.0f
        val clampedRatio = rawRatio.coerceIn(0.5f, 2.4f)

        if (clampedRatio > 1.85f) {
            if (currentRow.isNotEmpty()) {
                result.add(currentRow)
                currentRow = mutableListOf()
                currentAspectSum = 0f
            }
            result.add(listOf(item))
            continue
        }

        currentRow.add(item)
        currentAspectSum += clampedRatio

        val totalSpacing = (currentRow.size - 1) * spacingPx
        val estimatedWidth = (currentAspectSum * targetRowHeightPx) + totalSpacing

        if (estimatedWidth >= containerWidthPx || currentRow.size >= 3) {
            result.add(currentRow)
            currentRow = mutableListOf()
            currentAspectSum = 0f
        }
    }

    if (currentRow.isNotEmpty()) {
        result.add(currentRow)
    }

    return result
}

private fun buildComfyRowSpansMap(
    rows: List<List<MediaItem>>,
    totalWidthPx: Float,
    spacingPx: Float
): Map<Long, List<ComfyRowCellSpan>> {
    if (rows.isEmpty()) return emptyMap()
    val safeWidth = totalWidthPx.coerceAtLeast(1f)
    return buildMap(rows.size) {
        for (row in rows) {
            val firstId = row.firstOrNull()?.id ?: continue
            if (row.size == 1) {
                put(firstId, listOf(ComfyRowCellSpan(firstId, 0f, 1f)))
            } else {
                var aspectSum = 0f
                for (item in row) {
                    val raw = if (item.aspectRatio > 0f) item.aspectRatio else 1f
                    aspectSum += raw.coerceIn(0.5f, 2.4f)
                }
                val safeSum = aspectSum.coerceAtLeast(0.01f)
                val availablePx = (safeWidth - spacingPx * (row.size - 1)).coerceAtLeast(1f)
                var cursorPx = 0f
                val spans = ArrayList<ComfyRowCellSpan>(row.size)
                for (item in row) {
                    val ratio = (if (item.aspectRatio > 0f) item.aspectRatio else 1f).coerceIn(0.5f, 2.4f)
                    val wPx = availablePx * (ratio / safeSum)
                    spans.add(
                        ComfyRowCellSpan(
                            mediaId = item.id,
                            startFraction = (cursorPx / safeWidth).coerceIn(0f, 1f),
                            endFraction = ((cursorPx + wPx) / safeWidth).coerceIn(0f, 1f)
                        )
                    )
                    cursorPx += wPx + spacingPx
                }
                put(firstId, spans)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JustifiedRowLayout(
    rowItems: List<MediaItem>,
    totalWidth: Dp,
    selectedMediaIds: SnapshotStateList<Long>,
    isSelectionModeActive: Boolean,
    indexById: Map<Long, Int>,
    onSelectIndex: (Int) -> Unit,
    isPickerMode: Boolean = false,
    allowMultiplePick: Boolean = false
) {
    val tokens = MaterialTheme.tokens
    val spacing = tokens.spacing.inlineGap
    val spacingTotal = spacing * (rowItems.size - 1)
    val availableWidth = totalWidth - spacingTotal

    val aspectSum = rowItems.sumOf { item ->
        val raw = if (item.aspectRatio > 0f) item.aspectRatio else 1.0f
        raw.coerceIn(0.5f, 2.4f).toDouble()
    }.toFloat()

    val computedHeight = when {
        aspectSum > 0f && rowItems.size > 1 -> (availableWidth / aspectSum).coerceIn(112.dp, 320.dp)
        rowItems.size == 1 -> {
            val singleRatio = if (rowItems[0].aspectRatio > 0f) rowItems[0].aspectRatio.coerceIn(0.5f, 2.4f) else 1.0f
            (totalWidth / singleRatio).coerceIn(144.dp, 360.dp)
        }
        else -> 180.dp
    }

    val cellShape = tokens.shapes.medium

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(computedHeight),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowItems.forEach { item ->
            key(item.id) {
                val rawRatio = if (item.aspectRatio > 0f) item.aspectRatio else 1.0f
                val clampedRatio = rawRatio.coerceIn(0.5f, 2.4f)

                val itemWidth = if (rowItems.size == 1) {
                    totalWidth
                } else {
                    availableWidth * (clampedRatio / aspectSum)
                }

                val isSelected = item.id in selectedMediaIds
                val badgeSpec = LocalMediaBadgeSpec.current
                val hasAnyBadge = item.isGif || item.isVideo || item.isFavorite
                val cellHazeState = remember(badgeSpec.style == BadgeVisualStyle.BLUR && hasAnyBadge) {
                    if (badgeSpec.style == BadgeVisualStyle.BLUR && hasAnyBadge) HazeState() else null
                }
                val imageModifier = if (cellHazeState != null) {
                    Modifier
                        .fillMaxSize()
                        .hazeSource(cellHazeState)
                } else {
                    Modifier.fillMaxSize()
                }

                Box(
                    modifier = Modifier
                        .width(itemWidth)
                        .fillMaxHeight()
                        .trackMediaBounds(item.uri)
                        .clip(cellShape)
                        .combinedClickable(
                            onClick = {
                                if (isSelectionModeActive || (isPickerMode && allowMultiplePick)) {
                                    if (isSelected) selectedMediaIds.remove(item.id) else selectedMediaIds.add(item.id)
                                } else {
                                    val globalIndex = indexById[item.id] ?: 0
                                    onSelectIndex(globalIndex)
                                }
                            },
                            onLongClick = {
                                if (isSelected) selectedMediaIds.remove(item.id) else selectedMediaIds.add(item.id)
                            }
                        )
                        .background(tokens.colors.surface)
                ) {
                    if (item.uri.isNotEmpty()) {
                        val context = LocalContext.current
                        val thumbnailRequest = remember(item.uri) {
                            ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(512, 512)
                                .memoryCacheKey("${item.uri}_thumb_512")
                                .crossfade(false)
                                .build()
                        }
                        val painter = rememberAsyncImagePainter(model = thumbnailRequest)
                        val painterState by painter.state.collectAsState()
                        Box(modifier = imageModifier) {
                            if (painterState is AsyncImagePainter.State.Loading || painterState is AsyncImagePainter.State.Empty) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .shimmerEffect()
                                )
                            }
                            Image(
                                painter = painter,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        NierikaMediaBadgesOverlay(
                            isVideo = item.isVideo,
                            isGif = item.isGif,
                            durationMillis = item.durationMillis,
                            isFavorite = item.isFavorite,
                            isSelectionModeActive = isSelectionModeActive,
                            hazeState = cellHazeState,
                            spec = badgeSpec
                        )
                    }

                    if (isSelectionModeActive) {
                        val selectionIndex = if (isSelected) selectedMediaIds.indexOf(item.id) + 1 else null
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(tokens.spacing.elementGap)
                                .size(NierikaPrimitives.space28)
                                .clip(tokens.shapes.pill)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(tokens.colors.primary)
                                            .border(NierikaPrimitives.space2, tokens.colors.surface, tokens.shapes.pill)
                                    } else {
                                        Modifier.border(NierikaPrimitives.space2, Color.White.copy(alpha = 0.85f), tokens.shapes.pill)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected && selectionIndex != null) {
                                Text(
                                    text = selectionIndex.toString(),
                                    style = tokens.typography.label,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.colors.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
