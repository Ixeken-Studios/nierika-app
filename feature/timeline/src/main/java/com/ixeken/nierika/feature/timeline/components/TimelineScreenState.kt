package com.ixeken.nierika.feature.timeline.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.component.NierikaShadowedIcon
import androidx.paging.compose.LazyPagingItems
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NavItemData
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.QuickFilter
import com.ixeken.nierika.core.domain.util.MediaDateGroupingEngine
import com.ixeken.nierika.feature.timeline.GalleryTab
import com.ixeken.nierika.feature.timeline.TimelineUiState
import com.ixeken.nierika.feature.timeline.TimelineViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Titular de estado de interfaz para TimelineScreen.
 * Agrupa estados de scroll, calculo de columnas responsivas, agrupamiento temporal
 * y sincronizacion reactiva de medios para mantener TimelineScreen menor a 300 lineas.
 */
@Stable
class TimelineScreenState(
    val gridState: LazyGridState,
    val comfyListState: LazyListState,
    val overlayState: TimelineOverlayState,
    val operations: TimelineMediaOperations,
    val selectedMediaIds: SnapshotStateList<Long>,
    val favoriteOverrides: SnapshotStateMap<Long, Boolean>,
    val navItems: List<NavItemData<GalleryTab>>,
    val columnsCount: Int,
    val isWideScreen: Boolean,
    val snapshotItems: List<MediaItem>,
    val groupedItems: List<Pair<String, List<MediaItem>>>,
    val visibleDateText: String,
    val currentSubtitle: String,
    val splitCountContent: (@Composable () -> Unit)?,
    val isFastScrollerVisible: Boolean,
    val isTrashFilter: Boolean,
    val selectedTabState: MutableState<GalleryTab>,
    val isRefreshingState: MutableState<Boolean>,
    val isCollectionsDetailActiveState: MutableState<Boolean>,
    val isNavBarCollapsedState: MutableState<Boolean>,
    val navBarScrollConnection: NestedScrollConnection,
    val isScrolled: Boolean
) {
    var selectedTab: GalleryTab
        get() = selectedTabState.value
        set(value) { selectedTabState.value = value }

    var isRefreshing: Boolean
        get() = isRefreshingState.value
        set(value) { isRefreshingState.value = value }

    var isCollectionsDetailActive: Boolean
        get() = isCollectionsDetailActiveState.value
        set(value) { isCollectionsDetailActiveState.value = value }

    var isNavBarCollapsed: Boolean
        get() = isNavBarCollapsedState.value
        set(value) { isNavBarCollapsedState.value = value }

    val isNavBarVisible: Boolean
        get() = selectedMediaIds.isEmpty() &&
                !overlayState.isViewerVisible &&
                !overlayState.isSettingsVisible &&
                !overlayState.isSearchVisible &&
                !overlayState.isVaultVisible &&
                !isCollectionsDetailActive &&
                !isTrashFilter

    val isSelectionModeActive: Boolean
        get() = selectedMediaIds.isNotEmpty()
}

/**
 * Recuerda y calcula el estado derivado unificado de la pantalla Timeline.
 */
@Composable
fun rememberTimelineScreenState(
    pagingItems: LazyPagingItems<MediaItem>,
    uiState: TimelineUiState,
    timelineViewModel: TimelineViewModel,
    initialViewUri: Uri?
): TimelineScreenState {
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    val selectedTabState = remember { mutableStateOf(GalleryTab.LIBRARY) }
    val isCollectionsDetailActiveState = remember { mutableStateOf(false) }
    val isRefreshingState = remember { mutableStateOf(false) }
    val isNavBarCollapsedState = remember { mutableStateOf(false) }
    val overlayState = rememberTimelineOverlayState()
    val operations = rememberTimelineMediaOperations(timelineViewModel, context)

    LaunchedEffect(selectedTabState.value) {
        isNavBarCollapsedState.value = false
    }

    val userPreferences by timelineViewModel.userPreferences.collectAsStateWithLifecycle()
    val mediaCounts by timelineViewModel.mediaCounts.collectAsStateWithLifecycle()
    val pendingTrashIds by timelineViewModel.pendingTrashIds.collectAsStateWithLifecycle()

    val favoriteOverrides = remember { mutableStateMapOf<Long, Boolean>() }
    val selectedMediaIds = remember { mutableStateListOf<Long>() }

    LaunchedEffect(pagingItems.loadState.refresh) {
        if (pagingItems.loadState.refresh is LoadState.NotLoading) {
            timelineViewModel.clearPendingTrashIds()
        }
    }

    LaunchedEffect(isRefreshingState.value) {
        if (isRefreshingState.value) {
            val startTime = System.currentTimeMillis()
            while (pagingItems.loadState.refresh is LoadState.Loading && (System.currentTimeMillis() - startTime) < 2000) {
                delay(50)
            }
            val elapsedTime = System.currentTimeMillis() - startTime
            if (elapsedTime < 600) {
                delay(600 - elapsedTime)
            }
            isRefreshingState.value = false
        }
    }

    val gridState = rememberLazyGridState()
    val comfyListState = rememberLazyListState()
    val isComfortableMode = uiState.selectedLayoutMode == LayoutMode.COMFORTABLE
    val isScrollInProgress = if (isComfortableMode) comfyListState.isScrollInProgress else gridState.isScrollInProgress

    var isScrollActive by remember { mutableStateOf(false) }
    LaunchedEffect(isScrollInProgress) {
        if (isScrollInProgress) {
            isScrollActive = true
        } else {
            delay(1800)
            isScrollActive = false
        }
    }

    val isScrolled by remember {
        derivedStateOf {
            if (isComfortableMode) {
                comfyListState.firstVisibleItemIndex > 0 || comfyListState.firstVisibleItemScrollOffset > 40
            } else {
                gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40
            }
        }
    }

    val isFastScrollerVisible by remember {
        derivedStateOf {
            val minRowThreshold = if (uiState.selectedLayoutMode == LayoutMode.GRID_4 || uiState.selectedLayoutMode == LayoutMode.GRID_5) 12 else 8
            val hasScrolled = if (isComfortableMode) comfyListState.firstVisibleItemIndex >= 3 else gridState.firstVisibleItemIndex >= minRowThreshold
            hasScrolled && isScrollActive
        }
    }

    val libraryTitle = stringResource(R.string.nav_tab_library)
    val collectionsTitle = stringResource(R.string.nav_tab_collections)
    val todayStr = stringResource(R.string.date_today)
    val yesterdayStr = stringResource(R.string.date_yesterday)
    val weekFormatLabel = stringResource(R.string.grouping_week_format)

    val navItems = remember(libraryTitle, collectionsTitle) {
        listOf(
            NavItemData(GalleryTab.LIBRARY, libraryTitle, NierikaIcons.PhotoLibrary),
            NavItemData(GalleryTab.COLLECTIONS, collectionsTitle, NierikaIcons.CollectionsBookmark)
        )
    }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    val columnsCount = uiState.selectedLayoutMode.resolveColumns(isWideScreen)

    val snapshotItems = remember(pagingItems.itemSnapshotList, pendingTrashIds, favoriteOverrides.toMap()) {
        val raw = pagingItems.itemSnapshotList.items.filterNotNull()
        val filtered = if (pendingTrashIds.isEmpty()) raw else raw.filter { it.id !in pendingTrashIds }
        if (favoriteOverrides.isEmpty()) {
            filtered
        } else {
            filtered.map { item ->
                val override = favoriteOverrides[item.id]
                if (override != null && override != item.isFavorite) item.copy(isFavorite = override) else item
            }
        }
    }

    LaunchedEffect(initialViewUri, snapshotItems) {
        if (initialViewUri != null) {
            val uriStr = initialViewUri.toString()
            val found = snapshotItems.find { it.uri == uriStr }
            if (found != null) {
                overlayState.openViewer(found, snapshotItems.indexOf(found))
            } else if (overlayState.externalMediaItem == null) {
                val mime = context.contentResolver.getType(initialViewUri)
                    ?: if (uriStr.contains("video", ignoreCase = true)) "video/mp4" else "image/jpeg"
                overlayState.externalMediaItem = MediaItem(
                    id = -1L,
                    uri = uriStr,
                    displayName = initialViewUri.lastPathSegment ?: "Media",
                    mimeType = mime,
                    dateTakenMillis = System.currentTimeMillis(),
                    dateModifiedMillis = System.currentTimeMillis(),
                    sizeBytes = 0L,
                    width = 0,
                    height = 0
                )
            }
        }
    }

    val mediaById = remember(snapshotItems) {
        snapshotItems.associateBy { it.id }
    }

    val dateFormatter = remember(uiState.selectedGroupPeriod) {
        val pattern = when (uiState.selectedGroupPeriod) {
            DateGroupPeriod.DAY -> "EEE, MMM d, yyyy"
            DateGroupPeriod.WEEK -> "EEE, MMM d"
            DateGroupPeriod.MONTH -> "MMMM yyyy"
            DateGroupPeriod.YEAR -> "yyyy"
        }
        SimpleDateFormat(pattern, Locale.getDefault())
    }

    val visibleDateText by remember {
        derivedStateOf {
            if (pagingItems.itemCount > 0) {
                val visibleKeys = if (isComfortableMode) {
                    comfyListState.layoutInfo.visibleItemsInfo.asSequence().map { it.key }
                } else {
                    gridState.layoutInfo.visibleItemsInfo.asSequence().map { it.key }
                }
                val item: MediaItem? = visibleKeys.firstNotNullOfOrNull { key ->
                    (key as? Long)?.let { id -> mediaById[id] }
                } ?: if (!isComfortableMode) {
                    val photoIdx = gridState.firstVisibleItemIndex.coerceIn(0, (pagingItems.itemCount - 1).coerceAtLeast(0))
                    pagingItems.peek(photoIdx)
                } else {
                    snapshotItems.firstOrNull()
                }
                if (item != null) {
                    dateFormatter.format(Date(item.dateTakenMillis))
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                } else {
                    ""
                }
            } else {
                ""
            }
        }
    }

    val groupedItems = remember(
        snapshotItems,
        uiState.showDatesInGrid,
        uiState.selectedGroupPeriod,
        uiState.selectedSortOrder,
        todayStr,
        yesterdayStr,
        weekFormatLabel
    ) {
        if (uiState.showDatesInGrid) {
            MediaDateGroupingEngine.groupMediaItems(
                items = snapshotItems,
                groupPeriod = uiState.selectedGroupPeriod,
                todayLabel = todayStr,
                yesterdayLabel = yesterdayStr,
                weekFormatLabel = weekFormatLabel,
                sortOrder = uiState.selectedSortOrder
            )
        } else {
            emptyList()
        }
    }

    LaunchedEffect(overlayState.isViewerVisible, overlayState.activeViewerMediaId) {
        val activeId = overlayState.activeViewerMediaId
        if (overlayState.isViewerVisible && activeId != null && !overlayState.isSearchVisible && !isComfortableMode) {
            val isAlreadyVisible = gridState.layoutInfo.visibleItemsInfo.any { it.key == activeId }
            if (!isAlreadyVisible) {
                val targetGridIndex = if (uiState.showDatesInGrid) {
                    var cursor = 0
                    var found = -1
                    for ((_, groupPhotos) in groupedItems) {
                        cursor++
                        val indexInGroup = groupPhotos.indexOfFirst { it.id == activeId }
                        if (indexInGroup != -1) {
                            found = cursor + indexInGroup
                            break
                        }
                        cursor += groupPhotos.size
                    }
                    found
                } else {
                    snapshotItems.indexOfFirst { it.id == activeId }
                }
                if (targetGridIndex >= 0) {
                    gridState.scrollToItem(targetGridIndex)
                }
            }
        }
    }

    val isShowingDateSubtitle = !uiState.showDatesInGrid && isScrolled && visibleDateText.isNotBlank()
    val currentSubtitle = if (isShowingDateSubtitle) visibleDateText else stringResource(R.string.album_items_count, mediaCounts.totalCount)

    val density = LocalDensity.current
    val isLightSurface = tokens.colors.background.luminance() > 0.5f
    val subtitleShadowColor = if (isLightSurface) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.65f)
    val subtitleTextShadow = remember(density, subtitleShadowColor) {
        with(density) {
            Shadow(
                color = subtitleShadowColor,
                offset = Offset.Zero,
                blurRadius = 3.dp.toPx()
            )
        }
    }

    val splitCountContent: (@Composable () -> Unit)? = if (userPreferences.splitHeaderMediaCount && !isShowingDateSubtitle) {
        {
            val currentContentColor = LocalContentColor.current
            val isSplitLight = currentContentColor.luminance() > 0.5f
            val dynamicShadowColor = if (isSplitLight) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f)
            val dynamicTextShadow = remember(density, dynamicShadowColor) {
                with(density) {
                    Shadow(
                        color = dynamicShadowColor,
                        offset = Offset.Zero,
                        blurRadius = 3.dp.toPx()
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
            ) {
                NierikaShadowedIcon(
                    icon = NierikaIcons.Photo,
                    contentDescription = null,
                    contentColor = currentContentColor,
                    iconSize = NierikaPrimitives.space16
                )
                Text(
                    text = "${mediaCounts.photosCount}",
                    color = currentContentColor,
                    style = tokens.typography.label.copy(shadow = dynamicTextShadow),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "•",
                    color = currentContentColor,
                    style = tokens.typography.label.copy(shadow = dynamicTextShadow),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = NierikaPrimitives.space2)
                )
                NierikaShadowedIcon(
                    icon = NierikaIcons.Videocam,
                    contentDescription = null,
                    contentColor = currentContentColor,
                    iconSize = NierikaPrimitives.space16
                )
                Text(
                    text = "${mediaCounts.videosCount}",
                    color = currentContentColor,
                    style = tokens.typography.label.copy(shadow = dynamicTextShadow),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    } else null

    val isTrashFilter = uiState.selectedFilter == QuickFilter.TRASH

    val collapseThresholdPx = remember(density) { with(density) { 28.dp.toPx() } }
    val expandThresholdPx = remember(density) { with(density) { 20.dp.toPx() } }
    val navBarScrollConnection = remember(collapseThresholdPx, expandThresholdPx) {
        object : NestedScrollConnection {
            private var accumulatedDeltaY = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val dy = consumed.y
                when {
                    dy < 0f -> {
                        if (accumulatedDeltaY > 0f) accumulatedDeltaY = 0f
                        accumulatedDeltaY += dy
                        if (accumulatedDeltaY < -collapseThresholdPx && !isNavBarCollapsedState.value) {
                            isNavBarCollapsedState.value = true
                            accumulatedDeltaY = 0f
                        }
                    }
                    dy > 0f -> {
                        if (accumulatedDeltaY < 0f) accumulatedDeltaY = 0f
                        accumulatedDeltaY += dy
                        if (accumulatedDeltaY > expandThresholdPx && isNavBarCollapsedState.value) {
                            isNavBarCollapsedState.value = false
                            accumulatedDeltaY = 0f
                        }
                    }
                    available.y > 0f && isNavBarCollapsedState.value -> {
                        isNavBarCollapsedState.value = false
                        accumulatedDeltaY = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    return remember(
        gridState, comfyListState, overlayState, operations, selectedMediaIds, favoriteOverrides,
        navItems, columnsCount, isWideScreen, snapshotItems, groupedItems, visibleDateText,
        currentSubtitle, splitCountContent, isFastScrollerVisible, isTrashFilter,
        selectedTabState, isRefreshingState, isCollectionsDetailActiveState,
        isNavBarCollapsedState, navBarScrollConnection, isScrolled
    ) {
        TimelineScreenState(
            gridState = gridState,
            comfyListState = comfyListState,
            overlayState = overlayState,
            operations = operations,
            selectedMediaIds = selectedMediaIds,
            favoriteOverrides = favoriteOverrides,
            navItems = navItems,
            columnsCount = columnsCount,
            isWideScreen = isWideScreen,
            snapshotItems = snapshotItems,
            groupedItems = groupedItems,
            visibleDateText = visibleDateText,
            currentSubtitle = currentSubtitle,
            splitCountContent = splitCountContent,
            isFastScrollerVisible = isFastScrollerVisible,
            isTrashFilter = isTrashFilter,
            selectedTabState = selectedTabState,
            isRefreshingState = isRefreshingState,
            isCollectionsDetailActiveState = isCollectionsDetailActiveState,
            isNavBarCollapsedState = isNavBarCollapsedState,
            navBarScrollConnection = navBarScrollConnection,
            isScrolled = isScrolled
        )
    }
}
