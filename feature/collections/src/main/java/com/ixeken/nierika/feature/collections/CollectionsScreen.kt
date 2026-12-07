package com.ixeken.nierika.feature.collections

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ixeken.nierika.core.designsystem.util.nierikaContinuousAngle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaShadowedIcon
import com.ixeken.nierika.core.designsystem.component.NierikaTopAppBar
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.lazyGridDragReorder
import com.ixeken.nierika.core.designsystem.util.rememberLazyGridDragReorderState
import com.ixeken.nierika.core.designsystem.util.rememberTopProgressiveGradient
import com.ixeken.nierika.core.designsystem.util.reorderableGridItem
import com.ixeken.nierika.core.designsystem.util.nierikaGlassScrim
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.AlbumButtonsLocation
import com.ixeken.nierika.core.domain.model.CollectionsAlbumLayout
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.QuickFilter
import dev.chrisbanes.haze.HazePerformanceMode
import com.ixeken.nierika.feature.collections.components.AlbumCard
import com.ixeken.nierika.feature.collections.components.CategoryGridSection
import com.ixeken.nierika.feature.collections.components.CollectionsAlbumsHeader
import com.ixeken.nierika.feature.collections.components.CollectionsOverlays
import com.ixeken.nierika.feature.collections.components.EmptyAlbumsState

/**
 * Pantalla principal de la pestaña Collections.
 * Muestra el TopAppBar flotante y transparente con gradiente de sombra,
 * la retícula de álbumes en tarjetas M3 Expressive, cápsulas de categorías y estados completos.
 */
@Composable
fun CollectionsScreen(
    onOpenSettings: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onDetailVisibilityChange: (Boolean) -> Unit = {},
    onPickMedia: ((List<MediaItem>) -> Unit)? = null,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val collectionsTitle = stringResource(R.string.nav_tab_collections)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val trashMedia by viewModel.trashMedia.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val importState by viewModel.albumImportState.collectAsStateWithLifecycle()
    val zipPreviewInfo by viewModel.zipPreviewInfo.collectAsStateWithLifecycle()

    var isCreateOrImportSheetVisible by remember { mutableStateOf(false) }
    var isDisplayOptionsSheetVisible by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    var activeAlbumFormMode by remember { mutableStateOf<AlbumFormMode?>(null) }
    var displayedAlbumFormMode by remember { mutableStateOf<AlbumFormMode?>(null) }
    if (activeAlbumFormMode != null) {
        displayedAlbumFormMode = activeAlbumFormMode
    }

    var selectedAlbumForDetail by remember { mutableStateOf<Album?>(null) }
    var displayedAlbumForDetail by remember { mutableStateOf<Album?>(null) }
    if (selectedAlbumForDetail != null) {
        val updated = uiState.albums.find { it.id == selectedAlbumForDetail?.id } ?: selectedAlbumForDetail
        displayedAlbumForDetail = updated
    }

    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectZipArchive(context, uri) { preview ->
                if (preview == null) {
                    Toast.makeText(context, context.getString(R.string.import_album_no_media), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(importState.isCompleted, importState.error) {
        if (importState.isCompleted) {
            val createdId = importState.importedAlbumId
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            Toast.makeText(
                context,
                context.getString(R.string.import_album_success, importState.albumName),
                Toast.LENGTH_LONG
            ).show()
            if (createdId != null) {
                val album = uiState.albums.find { it.id == createdId }
                if (album != null) selectedAlbumForDetail = album
            }
            viewModel.resetAlbumImportState()
            viewModel.setZipPreviewInfo(null)
        } else if (importState.error != null) {
            Toast.makeText(
                context,
                context.getString(R.string.import_album_error, importState.error),
                Toast.LENGTH_LONG
            ).show()
            viewModel.resetAlbumImportState()
            viewModel.setZipPreviewInfo(null)
        }
    }

    var isTrashDetailVisible by remember { mutableStateOf(false) }
    var selectedCategoryForDetail by remember { mutableStateOf<QuickFilter?>(null) }
    var displayedCategoryForDetail by remember { mutableStateOf<QuickFilter?>(null) }
    if (selectedCategoryForDetail != null) {
        displayedCategoryForDetail = selectedCategoryForDetail
    }

    val isDetailActive = selectedAlbumForDetail != null || activeAlbumFormMode != null || isTrashDetailVisible || selectedCategoryForDetail != null
    SideEffect { onDetailVisibilityChange(isDetailActive) }
    LaunchedEffect(selectedAlbumForDetail, activeAlbumFormMode, isTrashDetailVisible, selectedCategoryForDetail) {
        onDetailVisibilityChange(isDetailActive)
    }

    BackHandler(enabled = activeAlbumFormMode != null) {
        activeAlbumFormMode = null
        onDetailVisibilityChange(selectedAlbumForDetail != null || isTrashDetailVisible || selectedCategoryForDetail != null)
    }
    BackHandler(enabled = selectedAlbumForDetail != null) {
        selectedAlbumForDetail = null
        onDetailVisibilityChange(activeAlbumFormMode != null || isTrashDetailVisible || selectedCategoryForDetail != null)
    }
    BackHandler(enabled = isTrashDetailVisible) {
        isTrashDetailVisible = false
        onDetailVisibilityChange(selectedAlbumForDetail != null || activeAlbumFormMode != null || selectedCategoryForDetail != null)
    }
    BackHandler(enabled = selectedCategoryForDetail != null) {
        selectedCategoryForDetail = null
        onDetailVisibilityChange(selectedAlbumForDetail != null || activeAlbumFormMode != null || isTrashDetailVisible)
    }

    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingDeleteOnAccepted by remember { mutableStateOf<(() -> Unit)?>(null) }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingDeleteItems.isNotEmpty()) {
                viewModel.deletePermanentlyFromDb(pendingDeleteItems.map { it.id })
                pendingDeleteItems = emptyList()
            } else {
                viewModel.refreshSilent()
            }
            pendingDeleteOnAccepted?.invoke()
        } else {
            pendingDeleteItems = emptyList()
        }
        pendingDeleteOnAccepted = null
    }

    fun requestPermanentDelete(items: List<MediaItem>, onAccepted: (() -> Unit)? = null) {
        pendingDeleteItems = items
        pendingDeleteOnAccepted = onAccepted
        val intentSender = viewModel.createDeleteIntentSender(context, items)
        if (intentSender != null) {
            deleteLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        } else {
            viewModel.deletePermanentlyFromDb(items.map { it.id })
            pendingDeleteItems = emptyList()
            onAccepted?.invoke()
            pendingDeleteOnAccepted = null
        }
    }

    var pendingTrashItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingTrashOnAccepted by remember { mutableStateOf<(() -> Unit)?>(null) }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingTrashItems.isNotEmpty()) {
                viewModel.moveToTrashBatch(pendingTrashItems)
                pendingTrashItems = emptyList()
            } else {
                viewModel.refreshSilent()
            }
            pendingTrashOnAccepted?.invoke()
        } else {
            pendingTrashItems = emptyList()
        }
        pendingTrashOnAccepted = null
    }

    var pendingRestoreItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingRestoreOnAccepted by remember { mutableStateOf<(() -> Unit)?>(null) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingRestoreItems.isNotEmpty()) {
                viewModel.onRestoreBatch(pendingRestoreItems)
                pendingRestoreItems = emptyList()
            } else {
                viewModel.refreshSilent()
            }
            pendingRestoreOnAccepted?.invoke()
        } else {
            pendingRestoreItems = emptyList()
        }
        pendingRestoreOnAccepted = null
    }

    fun requestRestore(items: List<MediaItem>, onAccepted: (() -> Unit)? = null) {
        pendingRestoreItems = items
        pendingRestoreOnAccepted = onAccepted
        val intentSender = viewModel.createTrashIntentSender(context, items, isTrash = false)
        if (intentSender != null) {
            restoreLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        } else {
            viewModel.onRestoreBatch(items)
            pendingRestoreItems = emptyList()
            onAccepted?.invoke()
            pendingRestoreOnAccepted = null
        }
    }

    val handleCategoryClick: (String) -> Unit = { category ->
        when (category) {
            "TRASH" -> {
                isTrashDetailVisible = true
                onDetailVisibilityChange(true)
            }
            "FAVORITES" -> {
                selectedCategoryForDetail = QuickFilter.FAVORITES
                onDetailVisibilityChange(true)
            }
            "VIDEOS" -> {
                selectedCategoryForDetail = QuickFilter.VIDEOS
                onDetailVisibilityChange(true)
            }
            "CAMERA" -> {
                selectedCategoryForDetail = QuickFilter.CAMERA
                onDetailVisibilityChange(true)
            }
            "SCREENSHOTS" -> {
                selectedCategoryForDetail = QuickFilter.SCREENSHOTS
                onDetailVisibilityChange(true)
            }
            "NOT_IN_ALBUM" -> {
                selectedCategoryForDetail = QuickFilter.NOT_IN_ALBUM
                onDetailVisibilityChange(true)
            }
            else -> onCategoryClick(category)
        }
    }

    val isWideScreen = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (isWideScreen) 88.dp else 96.dp
    val topBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 84.dp

    val appBarBgColor = tokens.colors.background
    val topBarScrimBrush = rememberTopProgressiveGradient(appBarBgColor)

    Box(modifier = modifier.fillMaxSize()) {
        val albumColumns = uiState.albumDisplay.layout.resolveColumns(isWideScreen)
        val isListMode = uiState.albumDisplay.layout == CollectionsAlbumLayout.LIST
        val isCompactCards = uiState.albumDisplay.layout == CollectionsAlbumLayout.COLUMNS_3 ||
            uiState.albumDisplay.layout == CollectionsAlbumLayout.COLUMNS_4
        val albumCardShape = when {
            isListMode -> tokens.shapes.medium
            isCompactCards -> tokens.shapes.medium
            else -> tokens.shapes.large
        }

        val workingAlbums = remember {
            mutableStateListOf<Album>().apply { addAll(uiState.albums) }
        }
        val reorderState = rememberLazyGridDragReorderState(
            gridState = gridState,
            onMove = { fromKey, toKey ->
                val fromIndex = workingAlbums.indexOfFirst { it.id == fromKey }
                val toIndex = workingAlbums.indexOfFirst { it.id == toKey }
                if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
                    workingAlbums.add(toIndex, workingAlbums.removeAt(fromIndex))
                }
            },
            onDragEnd = { didMove ->
                if (didMove && workingAlbums.size > 1) {
                    viewModel.onReorderAlbums(workingAlbums.map { it.id })
                }
            }
        )
        // Sincroniza unicamente cuando cambia uiState.albums (no al cambiar isDragging) para no
        // sobrescribir workingAlbums con una emision previa de StateFlow en el cuadro de liberacion.
        LaunchedEffect(uiState.albums) {
            if (!reorderState.isDragging) {
                if (workingAlbums.size != uiState.albums.size || workingAlbums != uiState.albums) {
                    workingAlbums.clear()
                    workingAlbums.addAll(uiState.albums)
                }
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(albumColumns),
            modifier = Modifier
                .fillMaxSize()
                .then(if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier)
                .lazyGridDragReorder(
                    state = reorderState,
                    enabled = workingAlbums.size > 1 && !isDetailActive,
                    startContentPadding = tokens.spacing.screenPadding
                ),
            contentPadding = PaddingValues(
                start = tokens.spacing.screenPadding,
                end = tokens.spacing.screenPadding,
                top = topBarPadding,
                bottom = navBarBottomPadding
            ),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
            verticalArrangement = Arrangement.spacedBy(
                if (isListMode) tokens.spacing.mediumGap else tokens.spacing.screenPadding
            )
        ) {
            if (uiState.albumButtonsLocation == AlbumButtonsLocation.TOP) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = "category_tiles") {
                    CategoryGridSection(
                        onCategoryClick = handleCategoryClick,
                        modifier = Modifier.padding(bottom = tokens.spacing.elementGap)
                    )
                }
            }

            if (workingAlbums.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = "empty_state") {
                    EmptyAlbumsState(
                        onCreateAlbumClick = { isCreateOrImportSheetVisible = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = tokens.spacing.sectionGap)
                    )
                }
            } else {
                item(
                    key = "albums_section_header",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "albums_section_header"
                ) {
                    CollectionsAlbumsHeader(
                        albumLayout = uiState.albumDisplay.layout,
                        onOptionsClick = { isDisplayOptionsSheetVisible = true }
                    )
                }

                itemsIndexed(
                    items = workingAlbums,
                    key = { _, album -> album.id },
                    contentType = { _, _ -> if (isListMode) "album_list_row" else "album_card" }
                ) { index, album ->
                    val isDraggingThis = reorderState.draggingKey == album.id
                    val isSettlingThis = reorderState.settlingKey == album.id

                    AlbumCard(
                        album = album,
                        isCompact = isCompactCards,
                        isListMode = isListMode,
                        isDragging = isDraggingThis,
                        onMoveBefore = if (index > 0) {
                            {
                                val reordered = workingAlbums.toMutableList().apply {
                                    add(index - 1, removeAt(index))
                                }
                                workingAlbums.clear()
                                workingAlbums.addAll(reordered)
                                viewModel.onReorderAlbums(reordered.map { it.id })
                            }
                        } else {
                            null
                        },
                        onMoveAfter = if (index < workingAlbums.lastIndex) {
                            {
                                val reordered = workingAlbums.toMutableList().apply {
                                    add(index + 1, removeAt(index))
                                }
                                workingAlbums.clear()
                                workingAlbums.addAll(reordered)
                                viewModel.onReorderAlbums(reordered.map { it.id })
                            }
                        } else {
                            null
                        },
                        onClick = {
                            if (!reorderState.isDragging) {
                                selectedAlbumForDetail = album
                                onDetailVisibilityChange(true)
                            }
                        },
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = if (isDraggingThis || isSettlingThis) null else motionScheme.defaultSpatialSpec()
                            )
                            .reorderableGridItem(
                                state = reorderState,
                                key = album.id,
                                shape = albumCardShape
                            )
                    )
                }
            }

            if (uiState.albumButtonsLocation == AlbumButtonsLocation.BOTTOM) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
                }

                item(span = { GridItemSpan(maxLineSpan) }, contentType = "category_tiles") {
                    CategoryGridSection(
                        onCategoryClick = handleCategoryClick,
                        modifier = Modifier.padding(top = tokens.spacing.elementGap)
                    )
                }
            }
        }

        // TopBar flotante estilo Timeline con transición simétrica espacial
        AnimatedVisibility(
            visible = selectedAlbumForDetail == null && activeAlbumFormMode == null && !isTrashDetailVisible && selectedCategoryForDetail == null,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val topScrimHeight = statusBarTop + (NierikaPrimitives.space80 * 0.75f)

            val isScrolled by remember {
                derivedStateOf {
                    gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40
                }
            }
            val scrimAlpha by animateFloatAsState(
                targetValue = if (isScrolled) 1f else 0f,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "collectionsTopScrimAlpha"
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                if (userPreferences.progressiveGradientMode.isTopEnabled && scrimAlpha > 0.001f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topScrimHeight)
                            .graphicsLayer { alpha = scrimAlpha }
                            .nierikaGlassScrim(
                                hazeState = hazeState,
                                isTop = true,
                                tokens = tokens.glassScrim,
                                fallbackBrush = topBarScrimBrush,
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = tokens.spacing.screenPadding)
                ) {
                    val totalCollections = uiState.albums.size
                val collectionsSubtitle = stringResource(R.string.album_items_count, totalCollections)
                val isDarkTheme = tokens.colors.background.luminance() <= 0.5f
                val isTopBarWhite = isDarkTheme || isScrolled
                val targetAppBarContentColor = if (isTopBarWhite) Color.White else tokens.colors.onBackground
                val appBarContentColor by animateColorAsState(
                    targetValue = targetAppBarContentColor,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "collectionsAppBarContentColor"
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
                NierikaTopAppBar(
                    title = collectionsTitle,
                    subtitle = collectionsSubtitle,
                    backgroundColor = Color.Transparent,
                    contentColor = appBarContentColor,
                    showAppLogo = userPreferences.showAppLogoInTopBar,
                    appLogoRes = if (userPreferences.appLauncherAlias.iconStyle == com.ixeken.nierika.core.domain.model.AppIconStyle.PHOTO_RAINBOW) {
                        R.drawable.ic_launcher_photo_rainbow
                    } else {
                        R.drawable.nierika_logo
                    },
                    actions = {
                        NierikaPlainTooltipBox(
                            tooltipText = stringResource(R.string.tooltip_create_album)
                        ) {
                            IconButton(
                                onClick = { isCreateOrImportSheetVisible = true }
                            ) {
                                NierikaShadowedIcon(
                                    icon = NierikaIcons.Add,
                                    contentDescription = stringResource(R.string.action_add_album),
                                    contentColor = appBarContentColor,
                                    iconSize = NierikaPrimitives.space24
                                )
                            }
                        }
                        var settingsGearClicks by remember { mutableIntStateOf(0) }
                        NierikaPlainTooltipBox(
                            tooltipText = stringResource(R.string.action_settings)
                        ) {
                            IconButton(
                                onClick = {
                                    settingsGearClicks++
                                    onOpenSettings()
                                }
                            ) {
                                Icon(
                                    painter = painterResource(NierikaIcons.Settings),
                                    contentDescription = stringResource(R.string.action_settings),
                                    tint = appBarContentColor,
                                    modifier = Modifier.nierikaContinuousAngle(
                                        stepCount = settingsGearClicks,
                                        stepDegrees = 60f
                                    )
                                )
                            }
                        }
                    }
                )
            }
        }
    }

        CollectionsOverlays(
            activeAlbumFormMode = activeAlbumFormMode,
            displayedAlbumFormMode = displayedAlbumFormMode,
            onCloseAlbumForm = { activeAlbumFormMode = null },
            onSaveAlbumForm = { title, description, coverUri, photos, tags ->
                viewModel.onCreateAlbumWithPhotos(
                    name = title.ifBlank { "Untitled album" },
                    description = description.orEmpty(),
                    coverUri = coverUri,
                    tags = tags,
                    photos = photos
                )
                activeAlbumFormMode = null
            },
            selectedAlbumForDetail = selectedAlbumForDetail,
            displayedAlbumForDetail = displayedAlbumForDetail,
            onCloseAlbumDetail = { selectedAlbumForDetail = null },
            onDeleteAlbumDetail = { selectedAlbumForDetail = null },
            onPickMedia = onPickMedia,
            isTrashDetailVisible = isTrashDetailVisible,
            trashMedia = trashMedia,
            onCloseTrashDetail = { isTrashDetailVisible = false },
            onRequestPermanentDelete = { items, onAccepted -> requestPermanentDelete(items, onAccepted) },
            onRequestRestore = { items, onAccepted -> requestRestore(items, onAccepted) },
            selectedCategoryForDetail = selectedCategoryForDetail,
            displayedCategoryForDetail = displayedCategoryForDetail,
            onCloseCategoryDetail = { selectedCategoryForDetail = null },
            isCreateOrImportSheetVisible = isCreateOrImportSheetVisible,
            onDismissCreateOrImportSheet = { isCreateOrImportSheetVisible = false },
            onCreateNewAlbumFromSheet = { activeAlbumFormMode = AlbumFormMode.NEW },
            onImportZipClick = {
                openZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "multipart/x-zip"))
            },
            isDisplayOptionsSheetVisible = isDisplayOptionsSheetVisible,
            albumDisplay = uiState.albumDisplay,
            onDismissDisplayOptionsSheet = { isDisplayOptionsSheetVisible = false },
            onAlbumDisplayChange = viewModel::onAlbumDisplayChange,
            zipPreviewInfo = zipPreviewInfo,
            onDismissZipPreview = { viewModel.setZipPreviewInfo(null) },
            onConfirmZipImport = { albumName ->
                val uri = zipPreviewInfo?.zipUri
                if (uri != null) viewModel.importAlbumFromZip(context, uri, albumName)
            },
            importState = importState,
            onCancelImport = {
                viewModel.cancelAlbumImport()
                viewModel.setZipPreviewInfo(null)
            }
        )
    }
}
