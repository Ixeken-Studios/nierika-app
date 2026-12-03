package com.ixeken.nierika.feature.timeline

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaWideResponsiveNavRail
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.rememberBottomProgressiveGradient
import com.ixeken.nierika.core.designsystem.util.nierikaGlassScrim
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import com.ixeken.nierika.core.domain.model.AppIconStyle
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.NavigationBarStyle
import com.ixeken.nierika.core.domain.model.QuickFilter
import com.ixeken.nierika.core.domain.model.SortOrder
import dev.chrisbanes.haze.HazePerformanceMode
import com.ixeken.nierika.feature.collections.CollectionsScreen
import com.ixeken.nierika.feature.timeline.components.TimelineMediaGrid
import com.ixeken.nierika.feature.timeline.components.TimelineNavigationBarSection
import com.ixeken.nierika.feature.timeline.components.TimelineOverlays
import com.ixeken.nierika.feature.timeline.components.TimelineSelectionBar
import com.ixeken.nierika.feature.timeline.components.TimelineTopBarSection
import com.ixeken.nierika.feature.timeline.components.TimelineTrashBottomBar
import com.ixeken.nierika.feature.timeline.components.rememberTimelineScreenState

enum class GalleryTab {
    LIBRARY,
    COLLECTIONS
}

/**
 * Pantalla principal orquestadora de Nierika con diseno desacoplado y arquitectura modular.
 * Coordina la reticula cronologica, colecciones y capas superpuestas consumiendo
 * tokens de 3 niveles y manteniendo responsabilidades unicas menores a 300 lineas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    pagingItems: LazyPagingItems<MediaItem>,
    uiState: TimelineUiState,
    timelineViewModel: TimelineViewModel = hiltViewModel(),
    onMediaClick: (MediaItem) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onNavigateTab: (GalleryTab) -> Unit = {},
    onSortOrderChange: (SortOrder) -> Unit = {},
    onFilterChange: (QuickFilter) -> Unit = {},
    onLayoutModeChange: (LayoutMode) -> Unit = {},
    onGroupPeriodChange: (DateGroupPeriod) -> Unit = timelineViewModel::onGroupPeriodSelected,
    onShowDatesInGridChange: (Boolean) -> Unit = {},
    onToggleSideSheet: (Boolean) -> Unit = {},
    onRequestPermission: () -> Unit = {},
    isPickerMode: Boolean = false,
    allowMultiplePick: Boolean = false,
    onPickMedia: ((List<MediaItem>) -> Unit)? = null,
    initialViewUri: Uri? = null,
    isAppUnlocked: Boolean = true,
    onDismissExternalView: (() -> Unit)? = null,
    onStartupModalVisibilityChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current
    val userPreferences by timelineViewModel.userPreferences.collectAsStateWithLifecycle()
    val state = rememberTimelineScreenState(pagingItems, uiState, timelineViewModel, initialViewUri)

    val currentVersionCode = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        }.getOrDefault(0L)
    }
    val canShowOnboardingModal = userPreferences.arePreferencesLoaded &&
        uiState.permissionGranted &&
        !isPickerMode &&
        initialViewUri == null &&
        isAppUnlocked
    val showWalkthrough = canShowOnboardingModal && !userPreferences.hasCompletedWalkthrough
    val shouldTriggerReleaseNotes = canShowOnboardingModal &&
        userPreferences.hasCompletedWalkthrough &&
        currentVersionCode > 0L &&
        userPreferences.lastSeenVersionCode < currentVersionCode

    var isWhatsNewVisible by rememberSaveable { mutableStateOf(false) }
    var isReleaseNotesHistoryVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(shouldTriggerReleaseNotes) {
        if (shouldTriggerReleaseNotes) {
            isWhatsNewVisible = true
            timelineViewModel.markReleaseNotesSeen(currentVersionCode)
        }
    }

    val isStartupModalOpen = showWalkthrough || isWhatsNewVisible || isReleaseNotesHistoryVisible
    LaunchedEffect(isStartupModalOpen) {
        onStartupModalVisibilityChange(isStartupModalOpen)
    }

    val canSwipeTabs = !state.overlayState.hasActiveOverlay &&
        !state.isSelectionModeActive &&
        !state.isCollectionsDetailActive &&
        !uiState.isSideSheetVisible

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val minSwipeDistancePx = remember(density) { with(density) { 56.dp.toPx() } }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    val tabDraggableState = rememberDraggableState { delta ->
        dragAccumulator += delta
    }

    BackHandler(enabled = state.overlayState.hasActiveOverlay) { state.overlayState.dismissTopOverlay(onDismissExternalView) }
    BackHandler(enabled = state.isSelectionModeActive) { state.selectedMediaIds.clear() }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = tokens.colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (!uiState.permissionGranted) {
                    PermissionRationaleScreen(onRequestPermission = onRequestPermission, modifier = Modifier.fillMaxSize())
                } else {
                    val isDockedWide = state.isWideScreen &&
                        uiState.arePreferencesLoaded &&
                        uiState.navigationBarStyle == NavigationBarStyle.DOCKED_BAR

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isDockedWide) {
                            this@Row.AnimatedVisibility(
                                visible = state.isNavBarVisible,
                                enter = slideInHorizontally(initialOffsetX = { -it }, animationSpec = motionScheme.defaultSpatialSpec()) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = motionScheme.defaultSpatialSpec()),
                                exit = slideOutHorizontally(targetOffsetX = { -it }, animationSpec = motionScheme.defaultSpatialSpec()) + shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = motionScheme.defaultSpatialSpec()),
                                modifier = Modifier.zIndex(if (state.isCollectionsDetailActive) 0f else 100f)
                            ) {
                                NierikaWideResponsiveNavRail(
                                    items = state.navItems,
                                    selectedDestination = state.selectedTab,
                                    onItemSelect = { state.selectedTab = it },
                                    onSearchClick = { state.overlayState.isSearchVisible = true }
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            val hazeState = rememberHazeState()
                            AnimatedContent(
                                targetState = state.selectedTab,
                                transitionSpec = {
                                    val isToCollections = targetState == GalleryTab.COLLECTIONS
                                    slideInHorizontally(
                                        animationSpec = motionScheme.defaultSpatialSpec(),
                                        initialOffsetX = { if (isToCollections) it else -it }
                                    ) togetherWith slideOutHorizontally(
                                        animationSpec = motionScheme.defaultSpatialSpec(),
                                        targetOffsetX = { if (isToCollections) -it else it }
                                    )
                                },
                                label = "tabAnimatedContent",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (state.isCollectionsDetailActive) 50f else 0f)
                                    .nestedScroll(state.navBarScrollConnection)
                                    .draggable(
                                        state = tabDraggableState,
                                        orientation = Orientation.Horizontal,
                                        enabled = canSwipeTabs,
                                        onDragStarted = { dragAccumulator = 0f },
                                        onDragStopped = { velocity ->
                                            val isSwipeLeft = (dragAccumulator < -minSwipeDistancePx && velocity <= 0f) || velocity < -400f
                                            val isSwipeRight = (dragAccumulator > minSwipeDistancePx && velocity >= 0f) || velocity > 400f
                                            when {
                                                isSwipeLeft && state.selectedTab == GalleryTab.LIBRARY -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    state.selectedTab = GalleryTab.COLLECTIONS
                                                    onNavigateTab(GalleryTab.COLLECTIONS)
                                                }
                                                isSwipeRight && state.selectedTab == GalleryTab.COLLECTIONS -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    state.selectedTab = GalleryTab.LIBRARY
                                                    onNavigateTab(GalleryTab.LIBRARY)
                                                }
                                            }
                                            dragAccumulator = 0f
                                        }
                                    )
                            ) { currentTab ->
                                if (currentTab == GalleryTab.LIBRARY) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        TimelineMediaGrid(
                                            pagingItems = pagingItems,
                                            snapshotItems = state.snapshotItems,
                                            groupedItems = state.groupedItems,
                                            selectedLayoutMode = uiState.selectedLayoutMode,
                                            selectedFilter = uiState.selectedFilter,
                                            showDatesInGrid = uiState.showDatesInGrid,
                                            gridState = state.gridState,
                                            comfyListState = state.comfyListState,
                                            selectedMediaIds = state.selectedMediaIds,
                                            isSelectionModeActive = state.isSelectionModeActive,
                                            isWideScreen = state.isWideScreen,
                                            columnsCount = state.columnsCount,
                                            visibleDateText = state.visibleDateText,
                                            isFastScrollerVisible = state.isFastScrollerVisible,
                                            isRefreshing = state.isRefreshing,
                                            onRefresh = {
                                                state.isRefreshing = true
                                                timelineViewModel.refreshSilent()
                                                pagingItems.refresh()
                                            },
                                            onLayoutModeChange = onLayoutModeChange,
                                            onMediaClick = { mediaItem, index ->
                                                state.overlayState.openViewer(mediaItem, index)
                                                onMediaClick(mediaItem)
                                            },
                                            onToggleSelect = { mediaItem ->
                                                if (mediaItem.id in state.selectedMediaIds) state.selectedMediaIds.remove(mediaItem.id) else state.selectedMediaIds.add(mediaItem.id)
                                            },
                                            isPickerMode = isPickerMode,
                                            allowMultiplePick = allowMultiplePick,
                                            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)
                                        )

                                        val isDarkTheme = tokens.colors.background.luminance() <= 0.5f
                                        val isTopBarWhite = isDarkTheme || state.isScrolled || state.isSelectionModeActive
                                        val targetTopBarContentColor = if (isTopBarWhite) {
                                            Color.White
                                        } else {
                                            tokens.colors.onBackground
                                        }
                                        val topBarContentColor by animateColorAsState(
                                            targetValue = targetTopBarContentColor,
                                            animationSpec = motionScheme.fastEffectsSpec(),
                                            label = "timelineTopBarContentColor"
                                        )

                                        val view = LocalView.current
                                        DisposableEffect(isTopBarWhite, isDarkTheme) {
                                            val window = (view.context as? Activity)?.window
                                            if (window != null) {
                                                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                                                insetsController.isAppearanceLightStatusBars = !isTopBarWhite
                                            }
                                            onDispose {
                                                val window = (view.context as? Activity)?.window
                                                if (window != null) {
                                                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                                                    insetsController.isAppearanceLightStatusBars = !isDarkTheme
                                                }
                                            }
                                        }

                                        TimelineTopBarSection(
                                            isSelectionModeActive = state.isSelectionModeActive,
                                            libraryTitle = stringResource(R.string.nav_tab_library),
                                            currentSubtitle = state.currentSubtitle,
                                            splitCountContent = state.splitCountContent,
                                            appBarContentColor = topBarContentColor,
                                            showAppLogo = userPreferences.showAppLogoInTopBar,
                                            appLogoRes = if (userPreferences.appLauncherAlias.iconStyle == AppIconStyle.PHOTO_RAINBOW) R.drawable.ic_launcher_photo_rainbow else R.drawable.nierika_logo,
                                            onToggleSideSheet = onToggleSideSheet,
                                            onOpenSettings = {
                                                state.overlayState.openSettings()
                                                onOpenSettings()
                                            },
                                            selectedCount = state.selectedMediaIds.size,
                                            isAllSelected = state.selectedMediaIds.size == state.snapshotItems.size && state.snapshotItems.isNotEmpty(),
                                            onClearSelection = { state.selectedMediaIds.clear() },
                                            onToggleSelectAll = {
                                                if (state.selectedMediaIds.size == state.snapshotItems.size) state.selectedMediaIds.clear()
                                                else { state.selectedMediaIds.clear(); state.selectedMediaIds.addAll(state.snapshotItems.map { it.id }) }
                                            },
                                            isTopGradientEnabled = userPreferences.progressiveGradientMode.isTopEnabled,
                                            isScrolled = state.isScrolled,
                                            hazeState = hazeState,
                                            isGlass = false,
                                            isGlassClear = false,
                                            performanceMode = when (userPreferences.hazePerformanceProfile) {
                                                HazePerformanceProfile.DEFAULT -> HazePerformanceMode.Default
                                                HazePerformanceProfile.BALANCED -> HazePerformanceMode.Balanced
                                                HazePerformanceProfile.PERFORMANCE -> HazePerformanceMode.Performance
                                                HazePerformanceProfile.QUALITY -> HazePerformanceMode.Quality
                                            },
                                            modifier = Modifier.align(Alignment.TopCenter)
                                        )
                                    }
                                } else {
                                    CollectionsScreen(
                                        onOpenSettings = { state.overlayState.openSettings() },
                                        onCategoryClick = { category ->
                                            when (category) {
                                                "FAVORITES" -> onFilterChange(QuickFilter.FAVORITES)
                                                "VIDEOS" -> onFilterChange(QuickFilter.VIDEOS)
                                                else -> onFilterChange(QuickFilter.ALL)
                                            }
                                            state.selectedTab = GalleryTab.LIBRARY
                                            onNavigateTab(GalleryTab.LIBRARY)
                                        },
                                        onDetailVisibilityChange = { active -> state.isCollectionsDetailActive = active },
                                        onPickMedia = onPickMedia,
                                        hazeState = hazeState,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            TimelineSelectionBar(
                                isSelectionModeActive = state.isSelectionModeActive,
                                selectedMediaIds = state.selectedMediaIds,
                                snapshotItems = state.snapshotItems,
                                isTrashFilter = uiState.selectedFilter == QuickFilter.TRASH,
                                isDeleteConfirmationEnabled = userPreferences.isDeleteConfirmationEnabled,
                                onClearSelection = { state.selectedMediaIds.clear() },
                                onToggleFavoriteBatch = { items, newState -> items.forEach { state.favoriteOverrides[it.id] = newState }; timelineViewModel.toggleFavoriteBatch(items, newState) },
                                onAddToAlbumClick = { state.overlayState.isAddToAlbumVisible = true },
                                onRestoreBatch = { items -> state.operations.requestRestore(items, null) },
                                onRequestTrash = { items -> state.operations.requestTrash(items, null) },
                                onRequestPermanentDelete = { items -> state.operations.requestPermanentDelete(items, null) },
                                onShowDeleteConfirmDialog = { state.overlayState.isDeleteConfirmVisible = true },
                                onPickMedia = onPickMedia,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )

                            TimelineTrashBottomBar(
                                isVisible = uiState.selectedFilter == QuickFilter.TRASH && !state.isSelectionModeActive && state.snapshotItems.isNotEmpty(),
                                onRestoreAll = { val trash = state.snapshotItems.toList(); if (trash.isNotEmpty()) timelineViewModel.restoreBatch(trash) },
                                onEmptyTrash = { val trash = state.snapshotItems.toList(); if (trash.isNotEmpty()) state.operations.requestPermanentDelete(trash, null) },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )

                            val bottomProgressiveGradient = rememberBottomProgressiveGradient(tokens.colors.background)
                            val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            val bottomScrimHeight = navBarsBottom + (NierikaPrimitives.space80 * 0.50f)

                            androidx.compose.animation.AnimatedVisibility(
                                visible = state.isNavBarVisible &&
                                    uiState.arePreferencesLoaded &&
                                    userPreferences.progressiveGradientMode.isBottomEnabled &&
                                    uiState.navigationBarStyle.isFloating,
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = motionScheme.defaultSpatialSpec()
                                ),
                                exit = slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = motionScheme.defaultSpatialSpec()
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(bottomScrimHeight)
                                    .clipToBounds()
                                    .zIndex(if (state.isCollectionsDetailActive) 0f else 5f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nierikaGlassScrim(
                                            hazeState = hazeState,
                                            isTop = false,
                                            tokens = tokens.glassScrim,
                                            fallbackBrush = bottomProgressiveGradient,
                                            isGlass = false,
                                            isGlassClear = false,
                                            performanceMode = when (userPreferences.hazePerformanceProfile) {
                                                HazePerformanceProfile.DEFAULT -> HazePerformanceMode.Default
                                                HazePerformanceProfile.BALANCED -> HazePerformanceMode.Balanced
                                                HazePerformanceProfile.PERFORMANCE -> HazePerformanceMode.Performance
                                                HazePerformanceProfile.QUALITY -> HazePerformanceMode.Quality
                                            }
                                        )
                                )
                            }

                            TimelineNavigationBarSection(
                                isVisible = state.isNavBarVisible && uiState.arePreferencesLoaded,
                                isWideScreen = state.isWideScreen,
                                isCollectionsDetailActive = state.isCollectionsDetailActive,
                                navigationBarStyle = uiState.navigationBarStyle,
                                navItems = state.navItems,
                                selectedTab = state.selectedTab,
                                onTabSelect = { state.selectedTab = it },
                                onSearchClick = { state.overlayState.isSearchVisible = true },
                                isCollapsed = state.isNavBarCollapsed,
                                onExpandNavBar = { state.isNavBarCollapsed = false }
                            )
                        }
                    }
                }

                LibraryOptionsSideSheet(
                    isVisible = uiState.isSideSheetVisible,
                    onDismiss = { onToggleSideSheet(false) },
                    selectedLayoutMode = uiState.selectedLayoutMode,
                    onLayoutModeChange = onLayoutModeChange,
                    selectedGroupPeriod = uiState.selectedGroupPeriod,
                    onGroupPeriodChange = onGroupPeriodChange,
                    showDatesInGrid = uiState.showDatesInGrid,
                    onShowDatesInGridChange = onShowDatesInGridChange,
                    selectedSortOrder = uiState.selectedSortOrder,
                    onSortOrderChange = onSortOrderChange,
                    selectedFilter = uiState.selectedFilter,
                    onFilterChange = onFilterChange,
                    onOpenSettings = { state.overlayState.openSettings() }
                )

                TimelineOverlays(
                    state = state.overlayState,
                    viewModel = timelineViewModel,
                    operations = state.operations,
                    snapshotItems = state.snapshotItems,
                    selectedMediaIds = state.selectedMediaIds,
                    favoriteOverrides = state.favoriteOverrides,
                    columnsCount = state.columnsCount,
                    showWalkthrough = showWalkthrough,
                    currentVersionCode = currentVersionCode,
                    showWhatsNew = isWhatsNewVisible,
                    onDismissWhatsNew = { isWhatsNewVisible = false },
                    onViewFullReleaseNotes = {
                        isWhatsNewVisible = false
                        isReleaseNotesHistoryVisible = true
                    },
                    showReleaseNotesHistory = isReleaseNotesHistoryVisible,
                    onDismissReleaseNotesHistory = { isReleaseNotesHistoryVisible = false },
                    onNavigateToCollections = { state.selectedTab = GalleryTab.COLLECTIONS },
                    onRequestPermissions = onRequestPermission,
                    isAppUnlocked = isAppUnlocked,
                    onDismissExternalView = onDismissExternalView,
                    isPickerMode = isPickerMode,
                    onPickMedia = onPickMedia
                )
            }
        }
    }
}
