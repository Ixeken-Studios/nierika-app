package com.ixeken.nierika.feature.collections

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.rememberToolbarScrollVisibility
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.ProvideMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.syncSelectionStateList
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.SortOrder
import com.ixeken.nierika.core.domain.util.MediaDateGroupingEngine
import com.ixeken.nierika.feature.collections.components.AlbumDetailBottomBar
import com.ixeken.nierika.feature.collections.components.AlbumDetailGrid
import com.ixeken.nierika.feature.collections.components.AlbumDetailOverlays
import com.ixeken.nierika.feature.collections.components.AlbumDetailTopBar

enum class AlbumSortBy {
    DATE,
    DATE_ADDED
}

enum class AlbumSorting {
    TOP_TO_BOTTOM,
    BOTTOM_TO_TOP
}

/**
 * Pantalla de Detalle de Álbum tipo Mini-Timeline.
 * Muestra las fotos pertenecientes al álbum con menú de opciones, selector de fotos y edición.
 * Descompuesta en componentes modulares puros para optimizar rendimiento y ciclo de vida.
 */
@Composable
fun AlbumDetailScreen(
    album: Album,
    onBackClick: () -> Unit,
    onDeleteAlbumClick: () -> Unit = {},
    onPickMedia: ((List<MediaItem>) -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val albumMediaFlow = remember(album.id) { viewModel.getMediaForAlbum(album.id) }
    val rawAlbumPhotos by albumMediaFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val pendingTrashIds by viewModel.pendingTrashIds.collectAsStateWithLifecycle()
    val albumPhotos = remember(rawAlbumPhotos, pendingTrashIds) {
        if (pendingTrashIds.isEmpty()) rawAlbumPhotos else rawAlbumPhotos.filter { it.id !in pendingTrashIds }
    }
    val albumByIdFlow = remember(album.id) { viewModel.getAlbumById(album.id) }
    val currentAlbumState by albumByIdFlow.collectAsStateWithLifecycle(initialValue = album)
    val activeAlbum = currentAlbumState ?: album

    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val exportState by viewModel.albumExportState.collectAsStateWithLifecycle()

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { destinationUri ->
        if (destinationUri != null) viewModel.exportAlbumToZip(context, activeAlbum, destinationUri)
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

    fun requestTrash(items: List<MediaItem>, onAccepted: (() -> Unit)? = null) {
        pendingTrashItems = items
        pendingTrashOnAccepted = onAccepted
        val intentSender = viewModel.createTrashIntentSender(context, items, isTrash = true)
        if (intentSender != null) {
            trashLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        } else {
            viewModel.moveToTrashBatch(items)
            pendingTrashItems = emptyList()
            onAccepted?.invoke()
            pendingTrashOnAccepted = null
        }
    }

    LaunchedEffect(exportState.isCompleted, exportState.error) {
        if (exportState.isCompleted) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            Toast.makeText(context, context.getString(R.string.export_album_success, exportState.albumName), Toast.LENGTH_LONG).show()
            viewModel.resetAlbumExportState()
        } else if (exportState.error != null) {
            Toast.makeText(context, context.getString(R.string.export_album_error, exportState.error), Toast.LENGTH_LONG).show()
            viewModel.resetAlbumExportState()
        }
    }

    var isOptionsVisible by remember { mutableStateOf(false) }
    var isAddToOtherAlbumVisible by remember { mutableStateOf(false) }
    var isAddPhotosVisible by remember { mutableStateOf(false) }
    var isEditFormVisible by remember { mutableStateOf(false) }
    var isDeleteConfirmDialogVisible by remember { mutableStateOf(false) }

    var sortBy by remember { mutableStateOf(AlbumSortBy.DATE) }
    var sortingMode by remember { mutableStateOf(AlbumSorting.TOP_TO_BOTTOM) }
    var layoutMode by remember { mutableStateOf(LayoutMode.GRID_3) }
    var dateGroupPeriod by remember { mutableStateOf(DateGroupPeriod.DAY) }
    var showDatesInGrid by remember(userPreferences.showDatesInCollectionsGrid) { mutableStateOf(userPreferences.showDatesInCollectionsGrid) }

    val todayStr = stringResource(R.string.date_today)
    val yesterdayStr = stringResource(R.string.date_yesterday)
    val weekFormatLabel = stringResource(R.string.grouping_week_format)

    val selectedMediaIds = remember { mutableStateListOf<Long>() }
    val isSelectionModeActive = selectedMediaIds.isNotEmpty()
    var selectedMediaIndex by remember { mutableStateOf<Int?>(null) }
    var selectedMediaId by remember { mutableStateOf<Long?>(null) }

    val scrollVisibility = rememberToolbarScrollVisibility(
        resetKey = isSelectionModeActive || albumPhotos.isEmpty()
    )

    val displayedPhotos = remember(albumPhotos, sortBy, sortingMode) {
        when (sortBy) {
            AlbumSortBy.DATE -> {
                if (sortingMode == AlbumSorting.BOTTOM_TO_TOP) {
                    albumPhotos.sortedBy { it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis }
                } else {
                    albumPhotos.sortedByDescending { it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis }
                }
            }
            AlbumSortBy.DATE_ADDED -> {
                if (sortingMode == AlbumSorting.BOTTOM_TO_TOP) {
                    albumPhotos.sortedBy { it.addedToAlbumMillis.takeIf { t -> t > 0 } ?: (it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis) }
                } else {
                    albumPhotos.sortedByDescending { it.addedToAlbumMillis.takeIf { t -> t > 0 } ?: (it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis) }
                }
            }
        }
    }

    val groupedItems = remember(displayedPhotos, showDatesInGrid, dateGroupPeriod, sortingMode, sortBy, todayStr, yesterdayStr, weekFormatLabel) {
        if (showDatesInGrid) {
            MediaDateGroupingEngine.groupMediaItems(
                items = displayedPhotos,
                groupPeriod = dateGroupPeriod,
                todayLabel = todayStr,
                yesterdayLabel = yesterdayStr,
                weekFormatLabel = weekFormatLabel,
                sortOrder = if (sortingMode == AlbumSorting.BOTTOM_TO_TOP) SortOrder.ASCENDING else SortOrder.DESCENDING,
                sortByDateAdded = sortBy == AlbumSortBy.DATE_ADDED
            )
        } else {
            emptyList()
        }
    }

    val isAnySubStateActive = selectedMediaIndex != null ||
            isSelectionModeActive ||
            isOptionsVisible ||
            isAddPhotosVisible ||
            isEditFormVisible

    BackHandler(enabled = isAnySubStateActive, onBack = {
        when {
            selectedMediaIndex != null -> {
                selectedMediaIndex = null
                selectedMediaId = null
            }
            isSelectionModeActive -> selectedMediaIds.clear()
            isOptionsVisible -> isOptionsVisible = false
            isAddPhotosVisible -> isAddPhotosVisible = false
            isEditFormVisible -> isEditFormVisible = false
            else -> onBackClick()
        }
    })

    LaunchedEffect(displayedPhotos) {
        if (selectedMediaIds.isNotEmpty()) {
            val validIds = displayedPhotos.mapTo(HashSet(displayedPhotos.size)) { it.id }
            selectedMediaIds.removeAll { it !in validIds }
        }
        if (displayedPhotos.isEmpty() && selectedMediaIndex != null) {
            selectedMediaIndex = null
            selectedMediaId = null
        }
    }

    val selectedPhotosList = remember(displayedPhotos, selectedMediaIds.toList()) {
        displayedPhotos.filter { selectedMediaIds.contains(it.id) }
    }
    val allSelectedAreFavorites = selectedPhotosList.isNotEmpty() && selectedPhotosList.all { it.isFavorite }

    ProvideMediaTransitionTracker {
        Box(
            modifier = modifier
                .fillMaxSize()
                .predictiveBackSlide(
                    enabled = enabled && !isAnySubStateActive,
                    onBack = onBackClick
                )
                .background(tokens.colors.background)
                .pointerInput(Unit) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AlbumDetailTopBar(
                    isSelectionModeActive = isSelectionModeActive,
                    selectedCount = selectedMediaIds.size,
                    allSelected = selectedMediaIds.size == displayedPhotos.size && displayedPhotos.isNotEmpty(),
                    hasPhotos = displayedPhotos.isNotEmpty(),
                    albumName = activeAlbum.name,
                    photosCount = displayedPhotos.size,
                    tags = activeAlbum.tags,
                    onBackClick = onBackClick,
                    onCancelSelection = { selectedMediaIds.clear() },
                    onToggleSelectAll = {
                        if (selectedMediaIds.size == displayedPhotos.size) {
                            selectedMediaIds.clear()
                        } else {
                            selectedMediaIds.clear()
                            selectedMediaIds.addAll(displayedPhotos.map { it.id })
                        }
                    },
                    onOptionsClick = { isOptionsVisible = true }
                )

                AlbumDetailGrid(
                    displayedPhotos = displayedPhotos,
                    groupedItems = groupedItems,
                    showDatesInGrid = showDatesInGrid,
                    layoutMode = layoutMode,
                    selectedMediaIds = selectedMediaIds,
                    isSelectionModeActive = isSelectionModeActive,
                    onAddPhotosClick = { isAddPhotosVisible = true },
                    onPhotoClick = { index, photo ->
                        if (isSelectionModeActive) {
                            if (selectedMediaIds.contains(photo.id)) selectedMediaIds.remove(photo.id)
                            else selectedMediaIds.add(photo.id)
                        } else {
                            selectedMediaIndex = index
                            selectedMediaId = photo.id
                        }
                    },
                    onPhotoLongClick = { photo ->
                        if (!isSelectionModeActive) {
                            if (!selectedMediaIds.contains(photo.id)) selectedMediaIds.add(photo.id)
                        } else {
                            if (selectedMediaIds.contains(photo.id)) selectedMediaIds.remove(photo.id)
                            else selectedMediaIds.add(photo.id)
                        }
                    },
                    onSelectionChange = { updated -> syncSelectionStateList(selectedMediaIds, updated) },
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(scrollVisibility.nestedScrollConnection)
                )
            }

            AlbumDetailBottomBar(
                isSelectionModeActive = isSelectionModeActive,
                isViewerActive = selectedMediaIndex != null,
                hasPhotos = displayedPhotos.isNotEmpty(),
                isToolbarVisible = scrollVisibility.isVisible,
                selectedPhotosList = selectedPhotosList,
                allSelectedAreFavorites = allSelectedAreFavorites,
                onAddPhotosClick = { isAddPhotosVisible = true },
                onEditAlbumClick = { isEditFormVisible = true },
                onStartSelectionClick = {
                    if (displayedPhotos.isNotEmpty()) selectedMediaIds.add(displayedPhotos.first().id)
                },
                onFavoriteClick = {
                    val newFavState = !allSelectedAreFavorites
                    selectedPhotosList.forEach { photo -> viewModel.onToggleFavorite(photo.id, newFavState) }
                    selectedMediaIds.clear()
                },
                onAddToAlbumClick = { isAddToOtherAlbumVisible = true },
                onRemoveFromAlbumClick = {
                    viewModel.onRemoveMediaBatchFromAlbum(activeAlbum, selectedPhotosList)
                    Toast.makeText(context, context.getString(R.string.removed_from_album_success, activeAlbum.name), Toast.LENGTH_SHORT).show()
                    selectedMediaIds.clear()
                },
                onDeleteClick = {
                    requestTrash(selectedPhotosList)
                    selectedMediaIds.clear()
                },
                onPickMedia = onPickMedia,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            AlbumDetailOverlays(
                viewModel = viewModel,
                activeAlbum = activeAlbum,
                displayedPhotos = displayedPhotos,
                selectedMediaIds = selectedMediaIds,
                selectedMediaIndex = selectedMediaIndex,
                selectedMediaId = selectedMediaId,
                onCloseViewer = {
                    selectedMediaIndex = null
                    selectedMediaId = null
                },
                onViewerPageChange = { page, itemId ->
                    if (selectedMediaIndex != null) {
                        selectedMediaId = itemId
                        val found = displayedPhotos.indexOfFirst { it.id == itemId }
                        selectedMediaIndex = if (found != -1) found else page
                    }
                },
                onRequestTrash = { items, onAccepted -> requestTrash(items, onAccepted) },
                onDeleteAlbumSuccess = onDeleteAlbumClick,
                onPickMedia = onPickMedia,
                isOptionsVisible = isOptionsVisible,
                onCloseOptions = { isOptionsVisible = false },
                sortBy = sortBy,
                onSortByChange = { sortBy = it },
                sortingMode = sortingMode,
                onSortingChange = { sortingMode = it },
                layoutMode = layoutMode,
                onLayoutChange = { layoutMode = it },
                groupPeriod = dateGroupPeriod,
                onGroupPeriodChange = { dateGroupPeriod = it },
                showDatesInGrid = showDatesInGrid,
                onShowDatesChange = { showDatesInGrid = it },
                onExportAlbumClick = {
                    isOptionsVisible = false
                    if (albumPhotos.isEmpty()) {
                        Toast.makeText(context, context.getString(R.string.export_album_empty), Toast.LENGTH_SHORT).show()
                    } else {
                        val cleanName = activeAlbum.name.trim().ifEmpty { "Album" }
                        createZipLauncher.launch("$cleanName.zip")
                    }
                },
                isAddPhotosVisible = isAddPhotosVisible,
                onCloseAddPhotos = { isAddPhotosVisible = false },
                isEditFormVisible = isEditFormVisible,
                onCloseEditForm = { isEditFormVisible = false },
                onOpenDeleteConfirmDialog = { isDeleteConfirmDialogVisible = true },
                isAddToOtherAlbumVisible = isAddToOtherAlbumVisible,
                onCloseAddToOtherAlbum = { isAddToOtherAlbumVisible = false },
                isDeleteConfirmDialogVisible = isDeleteConfirmDialogVisible,
                onDismissDeleteConfirmDialog = { isDeleteConfirmDialogVisible = false },
                onConfirmDeleteAlbum = { isDeleteConfirmDialogVisible = false }
            )
        }
    }
}
