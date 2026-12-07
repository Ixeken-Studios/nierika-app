package com.ixeken.nierika.feature.collections.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaFloatingToast
import com.ixeken.nierika.core.designsystem.component.TextButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.rememberMediaCellMorphProgress
import com.ixeken.nierika.core.designsystem.util.rememberMediaViewerTransition
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.HazeEffectMode
import com.ixeken.nierika.core.domain.model.HazeGlassStylePreference
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.feature.collections.AddToAlbumBottomSheet
import com.ixeken.nierika.feature.collections.AlbumFormMode
import com.ixeken.nierika.feature.collections.AlbumFormScreen
import com.ixeken.nierika.feature.collections.AlbumPhotoPickerScreen
import com.ixeken.nierika.feature.collections.AlbumSortBy
import com.ixeken.nierika.feature.collections.AlbumSorting
import com.ixeken.nierika.feature.collections.CollectionsViewModel
import com.ixeken.nierika.feature.collections.ExportAlbumProgressDialog
import com.ixeken.nierika.feature.viewer.MediaDetailScreen

/**
 * Capa desacoplada para los modales, visor inmersivo a pantalla completa, selector de fotos,
 * formularios de edición/creación, panel lateral de opciones y diálogos del detalle de álbum.
 * Encapsula la orquestación con el ViewModel y gestiona transiciones simétricas M3 Expressive.
 */
@Composable
fun AlbumDetailOverlays(
    viewModel: CollectionsViewModel,
    activeAlbum: Album,
    displayedPhotos: List<MediaItem>,
    selectedMediaIds: SnapshotStateList<Long>,
    selectedMediaIndex: Int?,
    selectedMediaId: Long?,
    onCloseViewer: () -> Unit,
    onViewerPageChange: (Int, Long) -> Unit,
    onRequestTrash: (List<MediaItem>, (() -> Unit)?) -> Unit,
    onDeleteAlbumSuccess: () -> Unit,
    onPickMedia: ((List<MediaItem>) -> Unit)?,
    isOptionsVisible: Boolean,
    onCloseOptions: () -> Unit,
    sortBy: AlbumSortBy,
    onSortByChange: (AlbumSortBy) -> Unit,
    sortingMode: AlbumSorting,
    onSortingChange: (AlbumSorting) -> Unit,
    layoutMode: LayoutMode,
    onLayoutChange: (LayoutMode) -> Unit,
    groupPeriod: DateGroupPeriod,
    onGroupPeriodChange: (DateGroupPeriod) -> Unit,
    showDatesInGrid: Boolean,
    onShowDatesChange: (Boolean) -> Unit,
    onExportAlbumClick: () -> Unit,
    isAddPhotosVisible: Boolean,
    onCloseAddPhotos: () -> Unit,
    isEditFormVisible: Boolean,
    onCloseEditForm: () -> Unit,
    onOpenDeleteConfirmDialog: () -> Unit,
    isAddToOtherAlbumVisible: Boolean,
    onCloseAddToOtherAlbum: () -> Unit,
    isDeleteConfirmDialogVisible: Boolean,
    onDismissDeleteConfirmDialog: () -> Unit,
    onConfirmDeleteAlbum: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val exportState by viewModel.albumExportState.collectAsStateWithLifecycle()
    val allAlbums = uiState.albums
    val alreadyIncludedIds = remember(displayedPhotos) {
        displayedPhotos.mapTo(HashSet(displayedPhotos.size)) { it.id }
    }

    var isCreateNewAlbumFromViewerVisible by remember { mutableStateOf(false) }
    var viewerPreselectedPhotos by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val selectedPhotosList = remember(displayedPhotos, selectedMediaIds.toList()) {
        displayedPhotos.filter { selectedMediaIds.contains(it.id) }
    }

    // BottomSheet para Agregar Fotos a otro Álbum
    AddToAlbumBottomSheet(
        isVisible = isAddToOtherAlbumVisible,
        albums = allAlbums.filter { it.id != activeAlbum.id },
        onDismiss = onCloseAddToOtherAlbum,
        onCreateNewAlbumClick = {
            viewerPreselectedPhotos = selectedPhotosList
            onCloseAddToOtherAlbum()
            isCreateNewAlbumFromViewerVisible = true
        },
        onAlbumSelected = { targetAlbum ->
            viewModel.onAddMediaBatchToAlbum(targetAlbum, selectedPhotosList) { result ->
                val msg = when {
                    result.addedCount == 0 -> {
                        if (selectedPhotosList.size == 1) context.getString(R.string.photo_already_in_album, targetAlbum.name)
                        else context.getString(R.string.items_already_in_album, targetAlbum.name)
                    }
                    result.alreadyPresentCount > 0 -> {
                        context.getString(R.string.added_to_album_partial_success, result.addedCount, targetAlbum.name, result.alreadyPresentCount)
                    }
                    else -> context.getString(R.string.added_to_album_success, result.addedCount, targetAlbum.name)
                }
                toastMessage = msg
            }
            onCloseAddToOtherAlbum()
            selectedMediaIds.clear()
        }
    )

    // Retención del último estado válido durante la transición espacial de salida del visor
    var displayedMediaIndex by remember { mutableStateOf<Int?>(null) }
    var displayedMediaId by remember { mutableStateOf<Long?>(null) }
    var displayedViewerItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    if (selectedMediaIndex != null && displayedPhotos.isNotEmpty()) {
        displayedMediaIndex = selectedMediaIndex
        displayedMediaId = selectedMediaId
        displayedViewerItems = displayedPhotos
    }

    val viewerItems = displayedViewerItems.ifEmpty { displayedPhotos }

    // Cálculo del índice resuelto para el visor inmersivo
    val resolvedViewerIndex = remember(viewerItems, displayedMediaId, displayedMediaIndex) {
        if (displayedMediaId != null) {
            val found = viewerItems.indexOfFirst { it.id == displayedMediaId }
            if (found != -1) found else (displayedMediaIndex ?: 0)
        } else {
            (displayedMediaIndex ?: 0)
        }.coerceIn(0, viewerItems.lastIndex.coerceAtLeast(0))
    }

    val isViewerVisible = selectedMediaIndex != null && displayedPhotos.isNotEmpty()
    val activeViewerKey = viewerItems.getOrNull(resolvedViewerIndex)?.uri
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val columnsCount = layoutMode.resolveColumns(isWideScreen)
    val (viewerEnter, viewerExit) = rememberMediaViewerTransition(
        isVisible = isViewerVisible,
        activeMediaKey = activeViewerKey,
        activeMediaIndex = resolvedViewerIndex,
        columnsCount = columnsCount
    )

    // Visor de Medios a pantalla completa cuando se pulsa una foto
    AnimatedVisibility(
        visible = isViewerVisible,
        enter = viewerEnter,
        exit = viewerExit,
        modifier = modifier.fillMaxSize().zIndex(100f)
    ) {
        val morphProgress = rememberMediaCellMorphProgress()
        MediaDetailScreen(
            items = viewerItems,
            initialIndex = resolvedViewerIndex,
            isTransitionRunning = transition.isRunning,
            isPlaybackPaused = !isViewerVisible || isCreateNewAlbumFromViewerVisible || isAddPhotosVisible || isEditFormVisible,
            cellMorphProgressProvider = { morphProgress.value },
            onBackClick = onCloseViewer,
            onDeleteConfirm = { item, onAccepted -> onRequestTrash(listOf(item), onAccepted) },
            onDeletePermanentlyConfirm = { item, onAccepted ->
                viewModel.deletePermanently(listOf(item))
                onAccepted()
            },
            onToggleFavorite = { item -> viewModel.onToggleFavorite(item.id, item.isFavorite) },
            onEditSuccess = {
                viewModel.refreshSilent()
                toastMessage = context.getString(R.string.toast_edit_success)
            },
            onRefreshSilent = { viewModel.refreshSilent() },
            onPickMedia = if (onPickMedia != null) { { item -> onPickMedia(listOf(item)) } } else null,
            onPageChange = { page, item -> onViewerPageChange(page, item.id) },
            customAlbums = allAlbums,
            onCreateAlbumClick = { photo ->
                viewerPreselectedPhotos = listOf(photo)
                isCreateNewAlbumFromViewerVisible = true
            },
            onAddToAlbumClick = { item, targetAlbum ->
                viewModel.onAddMediaBatchToAlbum(targetAlbum, listOf(item)) { result ->
                    val msg = if (result.addedCount > 0) {
                        context.getString(R.string.added_to_album_success, result.addedCount, targetAlbum.name)
                    } else {
                        context.getString(R.string.photo_already_in_album, targetAlbum.name)
                    }
                    toastMessage = msg
                }
            },
            onRemoveFromAlbumClick = { item, onAccepted ->
                viewModel.onRemoveMediaBatchFromAlbum(activeAlbum, listOf(item))
                onAccepted()
                toastMessage = context.getString(R.string.removed_from_album_success, activeAlbum.name)
            }
        )
    }

    // Selector de Fotos para agregar al Álbum
    AnimatedVisibility(
        visible = isAddPhotosVisible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = modifier.fillMaxSize().zIndex(110f)
    ) {
        AlbumPhotoPickerScreen(
            albumTitle = activeAlbum.name,
            initialSelectedPhotos = emptyList(),
            mediaPagingFlow = viewModel.mediaPagingData,
            alreadyIncludedIds = alreadyIncludedIds,
            initialLayoutMode = layoutMode,
            showDatesInGrid = showDatesInGrid,
            groupPeriod = groupPeriod,
            isGlass = userPreferences.hazeEffectMode == HazeEffectMode.GLASS,
            isGlassClear = userPreferences.hazeGlassStyle == HazeGlassStylePreference.CLEAR,
            onDismiss = onCloseAddPhotos,
            onPhotosSelected = { selectedItems ->
                viewModel.onAddMediaBatchToAlbum(activeAlbum, selectedItems) { result ->
                    val msg = when {
                        result.addedCount == 0 -> {
                            if (selectedItems.size == 1) context.getString(R.string.photo_already_in_album, activeAlbum.name)
                            else context.getString(R.string.items_already_in_album, activeAlbum.name)
                        }
                        result.alreadyPresentCount > 0 -> {
                            context.getString(R.string.added_to_album_partial_success, result.addedCount, activeAlbum.name, result.alreadyPresentCount)
                        }
                        else -> context.getString(R.string.added_to_album_success, result.addedCount, activeAlbum.name)
                    }
                    toastMessage = msg
                }
                onCloseAddPhotos()
            }
        )
    }

    // Formulario de Editar Álbum con física espacial vertical
    AnimatedVisibility(
        visible = isEditFormVisible,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = modifier.fillMaxSize().zIndex(110f)
    ) {
        AlbumFormScreen(
            mode = AlbumFormMode.EDIT,
            initialTitle = activeAlbum.name,
            initialDescription = activeAlbum.description,
            initialCoverUri = activeAlbum.coverUri,
            initialTags = activeAlbum.tags,
            initialPhotos = displayedPhotos,
            onCloseClick = onCloseEditForm,
            onDeleteAlbumClick = {
                onCloseEditForm()
                onOpenDeleteConfirmDialog()
            },
            onSaveClick = { title, description, coverUri, photos, tags ->
                viewModel.onUpdateAlbum(
                    albumId = activeAlbum.id,
                    name = title.ifBlank { activeAlbum.name },
                    description = description.orEmpty(),
                    coverUri = coverUri,
                    tags = tags,
                    photos = photos
                )
                onCloseEditForm()
            }
        )
    }

    // Formulario de Crear Nuevo Álbum desde el Visor
    AnimatedVisibility(
        visible = isCreateNewAlbumFromViewerVisible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = modifier.fillMaxSize().zIndex(150f)
    ) {
        AlbumFormScreen(
            mode = AlbumFormMode.NEW,
            initialPhotos = viewerPreselectedPhotos,
            initialCoverUri = viewerPreselectedPhotos.firstOrNull()?.uri,
            onCloseClick = { isCreateNewAlbumFromViewerVisible = false },
            onSaveClick = { title, description, coverUri, photos, tags ->
                val albumName = title.ifBlank { "Untitled album" }
                viewModel.onCreateAlbumWithPhotos(
                    name = albumName,
                    description = description.orEmpty(),
                    coverUri = coverUri ?: photos.firstOrNull()?.uri,
                    tags = tags,
                    photos = photos
                )
                toastMessage = context.getString(R.string.album_created_success, albumName)
                selectedMediaIds.clear()
                isCreateNewAlbumFromViewerVisible = false
            }
        )
    }

    // Panel lateral de Opciones del Álbum
    AlbumOptionsSideSheet(
        isVisible = isOptionsVisible,
        onDismiss = onCloseOptions,
        sortBy = sortBy,
        onSortByChange = onSortByChange,
        sortingMode = sortingMode,
        onSortingChange = onSortingChange,
        layoutMode = layoutMode,
        onLayoutChange = onLayoutChange,
        groupPeriod = groupPeriod,
        onGroupPeriodChange = onGroupPeriodChange,
        showDatesInGrid = showDatesInGrid,
        onShowDatesChange = {
            onShowDatesChange(it)
            viewModel.onShowDatesInGridChange(it)
        },
        onExportAlbumClick = onExportAlbumClick,
        onDeleteAlbumClick = {
            onCloseOptions()
            onOpenDeleteConfirmDialog()
        }
    )

    // Diálogo de progreso de exportación a .ZIP
    ExportAlbumProgressDialog(
        exportState = exportState,
        onCancel = { viewModel.cancelAlbumExport() }
    )

    // Diálogo de confirmación para eliminar álbum
    if (isDeleteConfirmDialogVisible) {
        AlertDialog(
            onDismissRequest = onDismissDeleteConfirmDialog,
            icon = {
                Icon(
                    painter = painterResource(NierikaIcons.Delete),
                    contentDescription = null,
                    tint = tokens.colors.error
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.album_detail_delete_album),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_permanently_subtitle),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButtonWithAnimatedShape(
                    onClick = {
                        onConfirmDeleteAlbum()
                        viewModel.onDeleteAlbum(activeAlbum.id)
                        onDeleteAlbumSuccess()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = tokens.colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButtonWithAnimatedShape(
                    onClick = onDismissDeleteConfirmDialog
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            shape = tokens.shapes.large,
            containerColor = tokens.colors.surfaceContainerHigh
        )
    }

    NierikaFloatingToast(
        message = toastMessage,
        onDismiss = { toastMessage = null }
    )
}
