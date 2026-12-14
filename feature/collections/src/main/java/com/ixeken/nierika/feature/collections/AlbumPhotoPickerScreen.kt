package com.ixeken.nierika.feature.collections

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.HorizontalFloatingToolbar
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.LocalMediaBadgeSpec
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedToolbarButton
import com.ixeken.nierika.core.designsystem.component.NierikaFastScroller
import com.ixeken.nierika.core.designsystem.component.NierikaLoadingIndicator
import com.ixeken.nierika.core.designsystem.component.NierikaPhotoGridItem
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSelectionTopBar
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.ProvideMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.getGridItemShape
import com.ixeken.nierika.core.designsystem.util.nierikaGlassScrim
import com.ixeken.nierika.core.designsystem.util.photoGridDragSelect
import com.ixeken.nierika.core.designsystem.util.rememberBottomProgressiveGradient
import com.ixeken.nierika.core.designsystem.util.rememberTopProgressiveGradient
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.util.MediaDateGroupingEngine
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
private enum class PickerMediaFilter {
    ALL,
    PHOTOS,
    VIDEOS,
    FAVORITES
}

@Immutable
private data class PickerGridData(
    val filteredItems: List<MediaItem> = emptyList(),
    val groupedItems: List<Pair<String, List<MediaItem>>> = emptyList()
)

/**
 * Selector de fotos unificado con el modo seleccion de la libreria bajo Material 3 Expressive.
 * Combina cabecera flotante con contador odometrico, desenfoque progresivo Haze, filtros rapidos
 * conectados sin bordes, agrupamiento cronologico con NierikaFastScroller y barra inferior al alcance del pulgar.
 */
@Composable
fun AlbumPhotoPickerScreen(
    albumTitle: String,
    initialSelectedPhotos: List<MediaItem>,
    mediaPagingFlow: Flow<PagingData<MediaItem>>,
    onDismiss: () -> Unit,
    onPhotosSelected: (List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
    alreadyIncludedIds: Set<Long> = emptySet(),
    initialLayoutMode: LayoutMode = LayoutMode.GRID_3,
    showDatesInGrid: Boolean = true,
    groupPeriod: DateGroupPeriod = DateGroupPeriod.DAY,
    hazePerformanceMode: HazePerformanceMode = LocalMediaBadgeSpec.current.hazePerformanceMode,
    isGlass: Boolean = false,
    isGlassClear: Boolean = false
) {
    BackHandler(onBack = onDismiss)

    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    val pagingItems = mediaPagingFlow.collectAsLazyPagingItems()

    val selectedPhotos = remember(initialSelectedPhotos, alreadyIncludedIds) {
        mutableStateListOf<MediaItem>().apply {
            addAll(
                initialSelectedPhotos.filter {
                    !it.isTrash && it.uri.isNotBlank() && it.id !in alreadyIncludedIds
                }
            )
        }
    }

    var activeFilter by remember { mutableStateOf(PickerMediaFilter.ALL) }
    var currentLayoutMode by remember(initialLayoutMode) {
        mutableStateOf(
            if (initialLayoutMode == LayoutMode.COMFORTABLE) LayoutMode.GRID_3 else initialLayoutMode
        )
    }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val columnsCount = currentLayoutMode.resolveColumns(isWideScreen)

    val gridState = rememberLazyGridState()
    val hazeState = remember { HazeState() }

    val snapshotItems = remember(pagingItems.itemSnapshotList) {
        pagingItems.itemSnapshotList.items.filterNotNull()
    }

    val todayLabel = stringResource(R.string.date_today)
    val yesterdayLabel = stringResource(R.string.date_yesterday)
    val weekFormatLabel = stringResource(R.string.grouping_week_format)

    // ponytail: filtrado y agrupacion sobre el snapshot paginado cargado en Dispatchers.Default sin consultas extra
    val processedGridData by produceState(
        initialValue = PickerGridData(),
        snapshotItems,
        activeFilter,
        showDatesInGrid,
        groupPeriod,
        todayLabel,
        yesterdayLabel,
        weekFormatLabel
    ) {
        value = withContext(Dispatchers.Default) {
            val filtered = when (activeFilter) {
                PickerMediaFilter.ALL -> snapshotItems
                PickerMediaFilter.PHOTOS -> snapshotItems.filter { !it.isVideo }
                PickerMediaFilter.VIDEOS -> snapshotItems.filter { it.isVideo }
                PickerMediaFilter.FAVORITES -> snapshotItems.filter { it.isFavorite }
            }
            val grouped = if (showDatesInGrid) {
                MediaDateGroupingEngine.groupMediaItems(
                    items = filtered,
                    groupPeriod = groupPeriod,
                    todayLabel = todayLabel,
                    yesterdayLabel = yesterdayLabel,
                    weekFormatLabel = weekFormatLabel
                )
            } else {
                emptyList()
            }
            PickerGridData(filteredItems = filtered, groupedItems = grouped)
        }
    }

    val filteredItems = processedGridData.filteredItems
    val groupedItems = processedGridData.groupedItems

    val selectedOrderById = remember(selectedPhotos.toList()) {
        buildMap(selectedPhotos.size) {
            selectedPhotos.forEachIndexed { index, media ->
                put(media.id, index + 1)
            }
        }
    }

    val indexById = remember(snapshotItems) {
        snapshotItems.withIndex().associate { (idx, item) -> item.id to idx }
    }

    val mediaById = remember(filteredItems) {
        filteredItems.associateBy { it.id }
    }

    val allKnownMediaById = remember(snapshotItems, initialSelectedPhotos) {
        (initialSelectedPhotos + snapshotItems).associateBy { it.id }
    }

    val orderedPickerIds = remember(showDatesInGrid, groupedItems, filteredItems) {
        if (showDatesInGrid) {
            buildList(filteredItems.size) {
                for ((_, groupPhotos) in groupedItems) {
                    for (item in groupPhotos) add(item.id)
                }
            }
        } else {
            filteredItems.map { it.id }
        }
    }

    // Vista viva sobre selectedPhotos para evitar copias desfasadas por recomposicion entre toques y arrastres rapidos
    val liveSelectedPhotoIds = remember(selectedPhotos) {
        object : AbstractList<Long>() {
            override val size: Int get() = selectedPhotos.size
            override fun get(index: Int): Long = selectedPhotos[index].id
        }
    }

    val selectableItems = remember(filteredItems, alreadyIncludedIds) {
        if (alreadyIncludedIds.isEmpty()) filteredItems
        else filteredItems.filter { it.id !in alreadyIncludedIds }
    }

    val isAllSelected by remember(selectableItems, selectedOrderById) {
        derivedStateOf {
            selectableItems.isNotEmpty() && selectableItems.all { it.id in selectedOrderById }
        }
    }

    val isScrolled by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40
        }
    }

    var isScrollActive by remember { mutableStateOf(false) }
    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) {
            isScrollActive = true
        } else {
            delay(1800)
            isScrollActive = false
        }
    }

    val isFastScrollerVisible by remember(currentLayoutMode) {
        derivedStateOf {
            val minRowThreshold = if (currentLayoutMode == LayoutMode.GRID_4 || currentLayoutMode == LayoutMode.GRID_5) 12 else 8
            gridState.firstVisibleItemIndex >= minRowThreshold && isScrollActive
        }
    }

    val dateFormatter = remember(groupPeriod) {
        val pattern = when (groupPeriod) {
            DateGroupPeriod.DAY -> "EEE, MMM d, yyyy"
            DateGroupPeriod.WEEK -> "EEE, MMM d"
            DateGroupPeriod.MONTH -> "MMMM yyyy"
            DateGroupPeriod.YEAR -> "yyyy"
        }
        SimpleDateFormat(pattern, Locale.getDefault())
    }

    val visibleDateText by remember(filteredItems, mediaById, dateFormatter) {
        derivedStateOf {
            if (filteredItems.isEmpty()) {
                ""
            } else {
                val visibleItem = gridState.layoutInfo.visibleItemsInfo
                    .asSequence()
                    .mapNotNull { info -> (info.key as? Long)?.let { id -> mediaById[id] } }
                    .firstOrNull()
                    ?: filteredItems.getOrNull(
                        gridState.firstVisibleItemIndex.coerceIn(0, filteredItems.lastIndex)
                    )
                if (visibleItem != null) {
                    val timestamp = visibleItem.dateTakenMillis.takeIf { it > 0 } ?: visibleItem.dateModifiedMillis
                    dateFormatter.format(Date(timestamp))
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                } else {
                    ""
                }
            }
        }
    }

    val rowStartIndices = remember(showDatesInGrid, groupedItems, filteredItems.size, columnsCount) {
        val cols = columnsCount.coerceAtLeast(1)
        if (showDatesInGrid) {
            buildList {
                var cursor = 0
                for ((_, groupPhotos) in groupedItems) {
                    add(cursor)
                    cursor++
                    var i = 0
                    while (i < groupPhotos.size) {
                        add(cursor + i)
                        i += cols
                    }
                    cursor += groupPhotos.size
                }
            }.toIntArray()
        } else {
            val total = filteredItems.size
            val rows = (total + cols - 1) / cols
            IntArray(rows) { row -> row * cols }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerBlockHeight = NierikaPrimitives.space80 + NierikaPrimitives.space48
    val topScrimHeight = statusBarTop + headerBlockHeight
    val bottomScrimHeight = navBarsBottom + NierikaPrimitives.space80

    val topScrimBrush = rememberTopProgressiveGradient(tokens.colors.background)
    val bottomScrimBrush = rememberBottomProgressiveGradient(tokens.colors.background)
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "pickerTopScrimAlpha"
    )

    val filterAllLabel = stringResource(R.string.search_filter_all)
    val filterPhotosLabel = stringResource(R.string.search_filter_photos)
    val filterVideosLabel = stringResource(R.string.search_filter_videos)
    val filterFavoritesLabel = stringResource(R.string.search_filter_favorites)
    val filterOptions = remember { PickerMediaFilter.entries }

    val destinationSubtitle = if (albumTitle.isNotBlank()) {
        stringResource(R.string.album_form_add_to_album, albumTitle)
    } else {
        stringResource(R.string.album_form_add_to_album, stringResource(R.string.album_form_album_title))
    }

    val densityIcon = when (currentLayoutMode) {
        LayoutMode.GRID_3 -> NierikaIcons.ViewCozy
        LayoutMode.GRID_4 -> NierikaIcons.ViewComfy
        LayoutMode.GRID_5, LayoutMode.COMFORTABLE -> NierikaIcons.ViewCompact
    }

    // Aisla el rastreador de transiciones para evitar que la celda activa del visor abierto se oculte en la cuadricula del selector
    ProvideMediaTransitionTracker {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.colors.background)
                .pointerInput(Unit) {}
        ) {
        // Capa base de reticula capturada por Haze
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            when {
                pagingItems.loadState.refresh is LoadState.Loading && snapshotItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        NierikaLoadingIndicator(
                            size = NierikaPrimitives.space48,
                            color = tokens.colors.primary
                        )
                    }
                }
                filteredItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(tokens.spacing.sectionGap),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.PhotoLibrary),
                            contentDescription = null,
                            tint = tokens.colors.onSurfaceVariant,
                            modifier = Modifier.size(NierikaPrimitives.space48)
                        )
                        Text(
                            text = stringResource(R.string.search_no_results_title),
                            style = tokens.typography.title,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columnsCount),
                        modifier = Modifier
                            .fillMaxSize()
                            .photoGridDragSelect(
                                gridState = gridState,
                                orderedIds = orderedPickerIds,
                                selectedIds = liveSelectedPhotoIds,
                                isSelectionModeActive = true,
                                onSelectionChange = { updatedIds ->
                                    val updatedSet = updatedIds.toHashSet()
                                    selectedPhotos.removeAll { it.id !in updatedSet }
                                    val survivingIds = selectedPhotos.map { it.id }.toHashSet()
                                    for (id in updatedIds) {
                                        if (survivingIds.add(id)) {
                                            val media = allKnownMediaById[id]
                                            if (media != null) selectedPhotos.add(media)
                                        }
                                    }
                                },
                                startContentPadding = tokens.spacing.inlineGap,
                                excludedIds = alreadyIncludedIds
                            ),
                        contentPadding = PaddingValues(
                            start = tokens.spacing.inlineGap,
                            end = tokens.spacing.inlineGap,
                            top = statusBarTop + headerBlockHeight + NierikaPrimitives.space8,
                            bottom = navBarsBottom + NierikaPrimitives.space80 + NierikaPrimitives.space24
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
                                            .padding(
                                                top = NierikaPrimitives.space20,
                                                bottom = tokens.spacing.mediumGap
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dateHeader,
                                            color = tokens.colors.onSurface,
                                            style = tokens.typography.title,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                items(
                                    count = groupPhotos.size,
                                    key = { photoIndex -> groupPhotos[photoIndex].id },
                                    contentType = { "picker_item" },
                                    span = { GridItemSpan(1) }
                                ) { photoIndex ->
                                    val item = groupPhotos[photoIndex]
                                    val globalIndex = indexById[item.id]
                                    if (globalIndex != null && globalIndex in 0 until pagingItems.itemCount) {
                                        pagingItems[globalIndex]
                                    }
                                    val cellShape = getGridItemShape(
                                        index = photoIndex,
                                        totalCount = groupPhotos.size,
                                        columnsCount = columnsCount,
                                        cornerRadius = NierikaPrimitives.space16
                                    )
                                    val isAlreadyIncluded = item.id in alreadyIncludedIds
                                    val selectionIndex = selectedOrderById[item.id]
                                    val isSelected = selectionIndex != null

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.0f)
                                    ) {
                                        NierikaPhotoGridItem(
                                            uri = item.uri,
                                            displayName = item.displayName,
                                            isVideo = item.isVideo,
                                            isGif = item.isGif,
                                            durationMillis = item.durationMillis,
                                            isFavorite = item.isFavorite,
                                            isSelected = isSelected,
                                            isAlreadyIncluded = isAlreadyIncluded,
                                            selectionIndex = selectionIndex,
                                            isSelectionModeActive = true,
                                            cellShape = cellShape,
                                            targetRatio = 1.0f,
                                            onClick = {
                                                if (!isAlreadyIncluded) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                    if (selectedPhotos.any { it.id == item.id }) {
                                                        selectedPhotos.removeAll { it.id == item.id }
                                                    } else {
                                                        selectedPhotos.add(item)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                count = filteredItems.size,
                                key = { index -> filteredItems[index].id },
                                contentType = { "picker_item" },
                                span = { GridItemSpan(1) }
                            ) { index ->
                                val item = filteredItems[index]
                                val globalIndex = indexById[item.id]
                                if (globalIndex != null && globalIndex in 0 until pagingItems.itemCount) {
                                    pagingItems[globalIndex]
                                }
                                val cellShape = getGridItemShape(
                                    index = index,
                                    totalCount = filteredItems.size,
                                    columnsCount = columnsCount,
                                    cornerRadius = NierikaPrimitives.space16
                                )
                                val isAlreadyIncluded = item.id in alreadyIncludedIds
                                val selectionIndex = selectedOrderById[item.id]
                                val isSelected = selectionIndex != null

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.0f)
                                ) {
                                    NierikaPhotoGridItem(
                                        uri = item.uri,
                                        displayName = item.displayName,
                                        isVideo = item.isVideo,
                                        isGif = item.isGif,
                                        durationMillis = item.durationMillis,
                                        isFavorite = item.isFavorite,
                                        isSelected = isSelected,
                                        isAlreadyIncluded = isAlreadyIncluded,
                                        selectionIndex = selectionIndex,
                                        isSelectionModeActive = true,
                                        cellShape = cellShape,
                                        targetRatio = 1.0f,
                                        onClick = {
                                            if (!isAlreadyIncluded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                if (selectedPhotos.any { it.id == item.id }) {
                                                    selectedPhotos.removeAll { it.id == item.id }
                                                } else {
                                                    selectedPhotos.add(item)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Deslizador cronologico lateral
        NierikaFastScroller(
            gridState = gridState,
            totalItemCount = filteredItems.size,
            currentDateLabel = visibleDateText,
            rowStartIndices = rowStartIndices,
            isVisible = isFastScrollerVisible,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(
                    top = topScrimHeight + NierikaPrimitives.space16,
                    bottom = bottomScrimHeight + NierikaPrimitives.space16
                )
        )

        // Cabecera flotante con velo Haze progresivo y filtros rapidos conectados
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            if (scrimAlpha > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topScrimHeight)
                        .graphicsLayer { alpha = scrimAlpha }
                        .nierikaGlassScrim(
                            hazeState = hazeState,
                            isTop = true,
                            tokens = tokens.glassScrim,
                            fallbackBrush = topScrimBrush,
                            isGlass = isGlass,
                            isGlassClear = isGlassClear,
                            performanceMode = hazePerformanceMode
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                NierikaSelectionTopBar(
                    selectedCount = selectedPhotos.size,
                    isAllSelected = isAllSelected,
                    subtitle = destinationSubtitle,
                    onClearSelection = onDismiss,
                    onToggleSelectAll = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        if (isAllSelected) {
                            val visibleSelectableIds = selectableItems.map { it.id }.toSet()
                            selectedPhotos.removeAll { it.id in visibleSelectableIds }
                        } else {
                            val currentIds = selectedPhotos.map { it.id }.toHashSet()
                            selectableItems.forEach { media ->
                                if (media.id !in currentIds) {
                                    selectedPhotos.add(media)
                                    currentIds.add(media.id)
                                }
                            }
                        }
                    },
                    extraActions = {
                        NierikaPlainTooltipBox(
                            tooltipText = stringResource(R.string.tooltip_grid_density)
                        ) {
                            IconButtonWithAnimatedShape(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    currentLayoutMode = when (currentLayoutMode) {
                                        LayoutMode.GRID_3 -> LayoutMode.GRID_4
                                        LayoutMode.GRID_4 -> LayoutMode.GRID_5
                                        LayoutMode.GRID_5, LayoutMode.COMFORTABLE -> LayoutMode.GRID_3
                                    }
                                },
                                buttonSize = NierikaPrimitives.space32 + NierikaPrimitives.space8,
                                containerColor = tokens.colors.surfaceContainerHigh,
                                contentColor = tokens.colors.onSurface
                            ) {
                                Icon(
                                    painter = painterResource(densityIcon),
                                    contentDescription = stringResource(R.string.tooltip_grid_density),
                                    modifier = Modifier.size(NierikaPrimitives.space20)
                                )
                            }
                        }
                    }
                )

                NierikaConnectedButtonGroup(
                    items = filterOptions,
                    selectedItem = activeFilter,
                    onItemSelected = { selected ->
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        activeFilter = selected
                    },
                    labelProvider = { filter ->
                        when (filter) {
                            PickerMediaFilter.ALL -> filterAllLabel
                            PickerMediaFilter.PHOTOS -> filterPhotosLabel
                            PickerMediaFilter.VIDEOS -> filterVideosLabel
                            PickerMediaFilter.FAVORITES -> filterFavoritesLabel
                        }
                    },
                    iconProvider = { filter ->
                        when (filter) {
                            PickerMediaFilter.ALL -> NierikaIcons.Apps
                            PickerMediaFilter.PHOTOS -> NierikaIcons.Photo
                            PickerMediaFilter.VIDEOS -> NierikaIcons.Videocam
                            PickerMediaFilter.FAVORITES -> NierikaIcons.Favorite
                        }
                    },
                    selectedContainerColor = tokens.colors.primary,
                    selectedContentColor = tokens.colors.onPrimary,
                    unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                    unselectedContentColor = tokens.colors.onSurface,
                    modifier = Modifier.padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.inlineGap
                    )
                )
            }
        }

        // Velo progresivo inferior bajo la barra flotante
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomScrimHeight)
                .background(bottomScrimBrush)
        )

        // Barra inferior flotante al alcance del pulgar
        val hasNewSelection = selectedPhotos.isNotEmpty()
        val isAdditiveMode = alreadyIncludedIds.isNotEmpty()
        val canSubmit = !isAdditiveMode || hasNewSelection
        val confirmLabel = if (isAdditiveMode && hasNewSelection) {
            stringResource(R.string.action_add_count, selectedPhotos.size)
        } else {
            stringResource(R.string.action_save)
        }
        val leadingLabel = if (hasNewSelection) {
            stringResource(R.string.action_clear)
        } else {
            stringResource(R.string.action_close)
        }

        HorizontalFloatingToolbar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    horizontal = tokens.spacing.screenPadding,
                    vertical = tokens.spacing.screenPadding
                ),
            containerColor = tokens.colors.surfaceContainerHigh,
            shape = tokens.shapes.pill,
            contentPadding = PaddingValues(tokens.spacing.elementGap),
            horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
        ) {
            NierikaConnectedToolbarButton(
                icon = NierikaIcons.Close,
                label = leadingLabel,
                tooltipText = leadingLabel,
                isLeading = true,
                containerColor = tokens.colors.surfaceContainerHighest,
                contentColor = tokens.colors.onSurface,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    if (hasNewSelection) {
                        selectedPhotos.clear()
                    } else {
                        onDismiss()
                    }
                }
            )

            NierikaConnectedToolbarButton(
                icon = NierikaIcons.Check,
                label = confirmLabel,
                tooltipText = confirmLabel,
                isLeading = false,
                containerColor = if (canSubmit) {
                    tokens.colors.primary
                } else {
                    tokens.colors.surfaceContainerHighest
                },
                contentColor = if (canSubmit) {
                    tokens.colors.onPrimary
                } else {
                    tokens.colors.onSurfaceVariant
                },
                onClick = {
                    if (canSubmit) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onPhotosSelected(selectedPhotos.toList())
                        onDismiss()
                    }
                }
            )
        }
    }
    }
}
