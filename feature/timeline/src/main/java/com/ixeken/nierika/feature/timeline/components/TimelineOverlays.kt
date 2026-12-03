package com.ixeken.nierika.feature.timeline.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaFloatingToast
import com.ixeken.nierika.core.designsystem.component.NierikaWalkthroughSheet
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.util.rememberLastNonNull
import com.ixeken.nierika.core.designsystem.util.rememberMediaCellMorphProgress
import com.ixeken.nierika.core.designsystem.util.rememberMediaViewerTransition
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.feature.collections.AddToAlbumBottomSheet
import com.ixeken.nierika.feature.collections.AlbumFormMode
import com.ixeken.nierika.feature.collections.AlbumFormScreen
import com.ixeken.nierika.feature.collections.HiddenVaultScreen
import com.ixeken.nierika.feature.settings.ReleaseNotesBottomSheet
import com.ixeken.nierika.feature.settings.SettingsScreen
import com.ixeken.nierika.feature.settings.WhatsNewDialog
import com.ixeken.nierika.feature.timeline.SearchFullScreen
import com.ixeken.nierika.feature.timeline.TimelineViewModel
import com.ixeken.nierika.feature.viewer.MediaDetailScreen
import com.ixeken.nierika.feature.viewer.components.PhotoDeleteBottomSheet

/**
 * Contenedor orquestador de todas las hojas modales, dialogos y pantallas superpuestas de Timeline.
 * Aisla la logica de despliegue del visor inmersivo, ajustes, busqueda, boveda y creacion de albumes,
 * asegurando transiciones simetricas y manteniendo TimelineScreen concisa y de responsabilidad unica.
 */
@Composable
fun TimelineOverlays(
    state: TimelineOverlayState,
    viewModel: TimelineViewModel,
    operations: TimelineMediaOperations,
    snapshotItems: List<MediaItem>,
    selectedMediaIds: SnapshotStateList<Long>,
    favoriteOverrides: SnapshotStateMap<Long, Boolean>,
    columnsCount: Int = 3,
    showWalkthrough: Boolean,
    currentVersionCode: Long,
    showWhatsNew: Boolean,
    onDismissWhatsNew: () -> Unit,
    onViewFullReleaseNotes: () -> Unit,
    showReleaseNotesHistory: Boolean,
    onDismissReleaseNotesHistory: () -> Unit,
    onNavigateToCollections: () -> Unit,
    onRequestPermissions: () -> Unit,
    isAppUnlocked: Boolean = true,
    onDismissExternalView: (() -> Unit)? = null,
    isPickerMode: Boolean = false,
    onPickMedia: ((List<MediaItem>) -> Unit)? = null
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current
    val albums by viewModel.albums.collectAsStateWithLifecycle()

    val selectedItems = snapshotItems.filter { selectedMediaIds.contains(it.id) }
    var viewerPreselectedPhotos by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    PhotoDeleteBottomSheet(
        isVisible = state.isDeleteConfirmVisible,
        items = selectedItems,
        onDismiss = { state.isDeleteConfirmVisible = false },
        isPermanentDelete = false,
        onConfirmDelete = {
            if (selectedItems.isNotEmpty()) {
                operations.requestTrash(selectedItems, null)
                selectedMediaIds.clear()
            }
            state.isDeleteConfirmVisible = false
        }
    )

    AnimatedVisibility(
        visible = state.isSettingsVisible,
        enter = EnterTransition.None,
        exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier.fillMaxSize().zIndex(150f)
    ) {
        key(state.settingsSessionId) {
            SettingsScreen(
                sessionKey = state.settingsSessionId,
                enabled = state.isSettingsVisible,
                onBackClick = { state.isSettingsVisible = false },
                onRequestPermissions = onRequestPermissions
            )
        }
    }

    val isViewerOpen = state.isViewerVisible && snapshotItems.isNotEmpty()
    val validIndex = remember(snapshotItems, state.activeViewerMediaId, state.activeViewerMediaIndex) {
        if (state.activeViewerMediaId != null) {
            val found = snapshotItems.indexOfFirst { it.id == state.activeViewerMediaId }
            if (found != -1) found else state.activeViewerMediaIndex
        } else {
            state.activeViewerMediaIndex
        }.coerceIn(0, snapshotItems.lastIndex.coerceAtLeast(0))
    }
    val activeViewerItem = snapshotItems.getOrNull(validIndex)
    val viewerTransition = rememberMediaViewerTransition(
        isVisible = isViewerOpen,
        activeMediaKey = activeViewerItem?.uri,
        activeMediaIndex = validIndex,
        columnsCount = columnsCount
    )

    AnimatedVisibility(
        visible = isViewerOpen,
        enter = viewerTransition.enter,
        exit = viewerTransition.exit,
        label = "detailAnimatedScope",
        modifier = Modifier.fillMaxSize().zIndex(180f)
    ) {
        val morphProgress = rememberMediaCellMorphProgress()
        MediaDetailScreen(
            items = snapshotItems,
            initialIndex = validIndex,
            isTransitionRunning = transition.isRunning,
            isPlaybackPaused = !isViewerOpen ||
                !isAppUnlocked ||
                state.isCreateAlbumVisible ||
                state.isAddToAlbumVisible ||
                state.externalMediaItem != null ||
                state.isSettingsVisible ||
                state.isVaultVisible,
            cellMorphProgressProvider = { morphProgress.value },
            onBackClick = {
                state.isViewerVisible = false
                viewModel.refreshSilent()
                onDismissExternalView?.invoke()
            },
            onDeleteConfirm = { item, onAccepted -> operations.requestTrash(listOf(item), onAccepted) },
            onDeletePermanentlyConfirm = { item, onAccepted -> operations.requestPermanentDelete(listOf(item), onAccepted) },
            onRestoreConfirm = { item, onAccepted -> operations.requestRestore(listOf(item), onAccepted) },
            onToggleFavorite = { item ->
                favoriteOverrides[item.id] = item.isFavorite
                viewModel.toggleFavorite(item.id, item.isFavorite)
            },
            onDuplicateClick = { item, onDuplicated ->
                viewModel.duplicateMedia(item) { newUri ->
                    if (newUri != null) {
                        state.showToast(
                            if (item.isVideo) {
                                context.getString(R.string.toast_duplicate_video_success)
                            } else {
                                context.getString(R.string.toast_duplicate_photo_success)
                            }
                        )
                        onDuplicated(newUri)
                    }
                }
            },
            onPageChange = { page, item ->
                if (state.isViewerVisible) {
                    state.activeViewerMediaId = item.id
                    val found = snapshotItems.indexOfFirst { it.id == item.id }
                    state.activeViewerMediaIndex = if (found != -1) found else page
                }
            },
            onEditSuccess = {
                viewModel.refreshSilent()
                state.showToast(context.getString(R.string.toast_edit_success))
            },
            onRefreshSilent = { viewModel.refreshSilent() },
            customAlbums = albums,
            onCreateAlbumClick = { photo ->
                viewerPreselectedPhotos = listOf(photo)
                state.isCreateAlbumVisible = true
            },
            onAddToAlbumClick = { item, album ->
                viewModel.addItemsToAlbum(album, listOf(item)) { result ->
                    state.showToast(
                        if (result.addedCount > 0) {
                            context.getString(R.string.added_to_album_success, result.addedCount, album.name)
                        } else {
                            context.getString(R.string.photo_already_in_album, album.name)
                        }
                    )
                }
            },
            onPickMedia = if (onPickMedia != null) { { onPickMedia(listOf(it)) } } else null
        )
    }

    val displayedExternalMediaItem = rememberLastNonNull(state.externalMediaItem)
    AnimatedVisibility(
        visible = state.externalMediaItem != null,
        enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier.fillMaxSize().zIndex(200f)
    ) {
        displayedExternalMediaItem?.let { item ->
            MediaDetailScreen(
                items = listOf(item),
                initialIndex = 0,
                isPlaybackPaused = state.externalMediaItem == null ||
                    !isAppUnlocked ||
                    state.isCreateAlbumVisible ||
                    state.isAddToAlbumVisible ||
                    state.isSettingsVisible ||
                    state.isVaultVisible,
                onEditSuccess = {
                    viewModel.refreshSilent()
                    state.showToast(context.getString(R.string.toast_edit_success))
                },
                onRefreshSilent = { viewModel.refreshSilent() },
                onBackClick = {
                    state.externalMediaItem = null
                    onDismissExternalView?.invoke()
                },
                onPickMedia = if (onPickMedia != null) { { onPickMedia(listOf(it)) } } else null
            )
        }
    }

    NierikaFloatingToast(
        message = state.toastMessage,
        onDismiss = { state.toastMessage = null }
    )

    AddToAlbumBottomSheet(
        isVisible = state.isAddToAlbumVisible,
        albums = albums,
        onDismiss = { state.isAddToAlbumVisible = false },
        onCreateNewAlbumClick = {
            viewerPreselectedPhotos = emptyList()
            state.isAddToAlbumVisible = false
            state.isCreateAlbumVisible = true
        },
        onAlbumSelected = { album ->
            if (selectedItems.isNotEmpty()) {
                viewModel.addItemsToAlbum(album, selectedItems) { result ->
                    state.showToast(
                        when {
                            result.addedCount == 0 -> {
                                if (selectedItems.size == 1) {
                                    context.getString(R.string.photo_already_in_album, album.name)
                                } else {
                                    context.getString(R.string.items_already_in_album, album.name)
                                }
                            }
                            result.alreadyPresentCount > 0 -> {
                                context.getString(R.string.added_to_album_partial_success, result.addedCount, album.name, result.alreadyPresentCount)
                            }
                            else -> {
                                context.getString(R.string.added_to_album_success, result.addedCount, album.name)
                            }
                        }
                    )
                    selectedMediaIds.clear()
                }
            }
        }
    )

    AnimatedVisibility(
        visible = state.isCreateAlbumVisible,
        enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier.fillMaxSize().zIndex(190f)
    ) {
        AlbumFormScreen(
            mode = AlbumFormMode.NEW,
            initialPhotos = if (viewerPreselectedPhotos.isNotEmpty()) viewerPreselectedPhotos else selectedItems,
            onCloseClick = {
                viewerPreselectedPhotos = emptyList()
                state.isCreateAlbumVisible = false
            },
            onSaveClick = { title, description, coverUri, photos, tags ->
                val albumName = title.ifBlank { "Untitled album" }
                viewModel.createAlbumWithPhotos(
                    name = albumName,
                    description = description,
                    coverUri = coverUri,
                    tags = tags,
                    photos = photos
                ) {
                    state.showToast(context.getString(R.string.album_created_success, albumName))
                    selectedMediaIds.clear()
                }
                viewerPreselectedPhotos = emptyList()
                state.isCreateAlbumVisible = false
            }
        )
    }

    AnimatedVisibility(
        visible = state.isSearchVisible,
        enter = slideInVertically(initialOffsetY = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutVertically(targetOffsetY = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier.fillMaxSize().zIndex(160f)
    ) {
        SearchFullScreen(
            enabled = state.isSearchVisible,
            onCloseClick = { state.isSearchVisible = false },
            onMediaClick = { mediaItem, _ ->
                val index = snapshotItems.indexOfFirst { it.id == mediaItem.id }
                state.openViewer(mediaItem, if (index != -1) index else 0)
            },
            onAlbumClick = { _ ->
                state.isSearchVisible = false
                onNavigateToCollections()
            },
            onNavigateToVault = {
                if (!isPickerMode) {
                    state.isSearchVisible = false
                    state.isVaultVisible = true
                }
            }
        )
    }

    AnimatedVisibility(
        visible = state.isVaultVisible,
        enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier.fillMaxSize().zIndex(170f)
    ) {
        HiddenVaultScreen(
            enabled = state.isVaultVisible,
            mediaPagingFlow = viewModel.mediaPagingData,
            onRefreshSilent = { viewModel.refreshSilent() },
            onBackClick = {
                viewModel.refreshSilent()
                state.isVaultVisible = false
            }
        )
    }

    if (showWalkthrough) {
        NierikaWalkthroughSheet(
            onDismissRequest = { viewModel.completeWalkthrough(currentVersionCode) },
            onComplete = { viewModel.completeWalkthrough(currentVersionCode) },
            onOpenSettings = { state.openSettings() }
        )
    }

    WhatsNewDialog(
        isVisible = showWhatsNew,
        onDismiss = onDismissWhatsNew,
        onViewFullHistory = onViewFullReleaseNotes
    )

    ReleaseNotesBottomSheet(
        isVisible = showReleaseNotesHistory,
        onDismiss = onDismissReleaseNotesHistory
    )
}
