package com.ixeken.nierika.feature.collections.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaPhotoGridItem
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.SyncLazyGridWithTransitionTracker
import com.ixeken.nierika.core.designsystem.util.getGridItemShape
import com.ixeken.nierika.core.designsystem.util.photoGridDragSelect
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem

/**
 * Retícula de medios para el detalle de álbum con soporte para agrupación por fechas
 * y niveles de densidad visual (Día, Mes, Cómodo) con claves estables y contentType explícito.
 */
@Composable
fun AlbumDetailGrid(
    displayedPhotos: List<MediaItem>,
    groupedItems: List<Pair<String, List<MediaItem>>>,
    showDatesInGrid: Boolean,
    layoutMode: LayoutMode,
    selectedMediaIds: List<Long>,
    isSelectionModeActive: Boolean,
    onAddPhotosClick: () -> Unit,
    onPhotoClick: (Int, MediaItem) -> Unit,
    onPhotoLongClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    onSelectionChange: (List<Long>) -> Unit = {}
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    if (displayedPhotos.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding),
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(tokens.colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.FolderOpen),
                        contentDescription = null,
                        tint = tokens.colors.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.empty_timeline_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.onSurface
                )

                ButtonWithAnimatedShape(
                    onClick = onAddPhotosClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.colors.primary,
                        contentColor = tokens.colors.onPrimary
                    )
                ) {
                    Icon(painter = painterResource(NierikaIcons.Add), contentDescription = null)
                    Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                    Text(text = stringResource(R.string.album_form_add_photo))
                }
            }
        }
    } else {
        val configuration = LocalConfiguration.current
        val isWideScreen = configuration.screenWidthDp >= 600
        val columnsCount = layoutMode.resolveColumns(isWideScreen)
        val indexById = remember(displayedPhotos) {
            displayedPhotos.withIndex().associate { (idx, item) -> item.id to idx }
        }
        val orderedPhotoIds = remember(showDatesInGrid, groupedItems, displayedPhotos) {
            if (showDatesInGrid) {
                buildList(displayedPhotos.size) {
                    for ((_, groupPhotos) in groupedItems) {
                        for (item in groupPhotos) add(item.id)
                    }
                }
            } else {
                displayedPhotos.map { it.id }
            }
        }
        val gridState = rememberLazyGridState()
        SyncLazyGridWithTransitionTracker(gridState = gridState) { activeKey ->
            if (showDatesInGrid) {
                var cursor = 0
                var found = -1
                for ((_, groupPhotos) in groupedItems) {
                    cursor++
                    val idxInGroup = groupPhotos.indexOfFirst { it.uri == activeKey }
                    if (idxInGroup != -1) {
                        found = cursor + idxInGroup
                        break
                    }
                    cursor += groupPhotos.size
                }
                found
            } else {
                displayedPhotos.indexOfFirst { it.uri == activeKey }
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columnsCount),
            modifier = modifier
                .fillMaxWidth()
                .photoGridDragSelect(
                    gridState = gridState,
                    orderedIds = orderedPhotoIds,
                    selectedIds = selectedMediaIds,
                    isSelectionModeActive = isSelectionModeActive,
                    onSelectionChange = onSelectionChange,
                    startContentPadding = 4.dp
                ),
            contentPadding = PaddingValues(
                start = 4.dp,
                end = 4.dp,
                top = 4.dp,
                bottom = 110.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                .padding(top = 20.dp, bottom = tokens.spacing.mediumGap),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dateHeader,
                                color = tokens.colors.onBackground,
                                fontSize = 18.sp,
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
                        val photo = groupPhotos[photoIndex]
                        val isSelected = selectedMediaIds.contains(photo.id)
                        val selectionIndex = if (isSelected) selectedMediaIds.indexOf(photo.id) + 1 else null
                        val globalIndex = indexById[photo.id] ?: photoIndex
                        val cellShape = getGridItemShape(
                            index = photoIndex,
                            totalCount = groupPhotos.size,
                            columnsCount = columnsCount,
                            cornerRadius = tokens.spacing.screenPadding
                        )

                        NierikaPhotoGridItem(
                            uri = photo.uri,
                            displayName = photo.displayName,
                            isVideo = photo.isVideo,
                            isGif = photo.isGif,
                            durationMillis = photo.durationMillis,
                            isFavorite = photo.isFavorite,
                            isSelected = isSelected,
                            selectionIndex = selectionIndex,
                            isSelectionModeActive = isSelectionModeActive,
                            cellShape = cellShape,
                            targetRatio = 1.0f,
                            onClick = {
                                if (isSelectionModeActive) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                onPhotoClick(globalIndex, photo)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPhotoLongClick(photo)
                            }
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = displayedPhotos,
                    key = { _, photo -> photo.id },
                    contentType = { _, _ -> "photo_item" }
                ) { index, photo ->
                    val isSelected = selectedMediaIds.contains(photo.id)
                    val selectionIndex = if (isSelected) selectedMediaIds.indexOf(photo.id) + 1 else null
                    val cellShape = getGridItemShape(
                        index = index,
                        totalCount = displayedPhotos.size,
                        columnsCount = columnsCount,
                        cornerRadius = tokens.spacing.screenPadding
                    )

                    NierikaPhotoGridItem(
                        uri = photo.uri,
                        displayName = photo.displayName,
                        isVideo = photo.isVideo,
                        isGif = photo.isGif,
                        durationMillis = photo.durationMillis,
                        isFavorite = photo.isFavorite,
                        isSelected = isSelected,
                        selectionIndex = selectionIndex,
                        isSelectionModeActive = isSelectionModeActive,
                        cellShape = cellShape,
                        targetRatio = 1.0f,
                        onClick = {
                            if (isSelectionModeActive) {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                            onPhotoClick(index, photo)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPhotoLongClick(photo)
                        }
                    )
                }
            }
        }
    }
}
