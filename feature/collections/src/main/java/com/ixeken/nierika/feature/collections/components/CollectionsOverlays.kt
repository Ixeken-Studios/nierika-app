package com.ixeken.nierika.feature.collections.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.CollectionsAlbumDisplay
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.QuickFilter
import com.ixeken.nierika.feature.collections.AlbumDetailScreen
import com.ixeken.nierika.feature.collections.AlbumFormMode
import com.ixeken.nierika.feature.collections.AlbumFormScreen
import com.ixeken.nierika.feature.collections.AlbumImportState
import com.ixeken.nierika.feature.collections.CreateOrImportBottomSheet
import com.ixeken.nierika.feature.collections.ImportAlbumPreviewDialog
import com.ixeken.nierika.feature.collections.ImportAlbumProgressDialog
import com.ixeken.nierika.feature.collections.PredefinedCategoryDetailScreen
import com.ixeken.nierika.feature.collections.TrashCategoryDetailScreen
import com.ixeken.nierika.feature.collections.ZipPreviewInfo

/**
 * Capa modular de superposición para vistas de detalle en pantalla completa,
 * hojas modales inferiores y diálogos de importación en Colecciones.
 * Aplica transiciones espaciales simétricas M3 Expressive.
 */
@Composable
fun CollectionsOverlays(
    activeAlbumFormMode: AlbumFormMode?,
    displayedAlbumFormMode: AlbumFormMode?,
    onCloseAlbumForm: () -> Unit,
    onSaveAlbumForm: (String, String?, String?, List<MediaItem>, List<String>) -> Unit,
    selectedAlbumForDetail: Album?,
    displayedAlbumForDetail: Album?,
    onCloseAlbumDetail: () -> Unit,
    onDeleteAlbumDetail: () -> Unit,
    onPickMedia: ((List<MediaItem>) -> Unit)?,
    isTrashDetailVisible: Boolean,
    trashMedia: List<MediaItem>,
    onCloseTrashDetail: () -> Unit,
    onRequestPermanentDelete: (List<MediaItem>, (() -> Unit)?) -> Unit,
    onRequestRestore: (List<MediaItem>, (() -> Unit)?) -> Unit,
    selectedCategoryForDetail: QuickFilter?,
    displayedCategoryForDetail: QuickFilter?,
    onCloseCategoryDetail: () -> Unit,
    isCreateOrImportSheetVisible: Boolean,
    onDismissCreateOrImportSheet: () -> Unit,
    onCreateNewAlbumFromSheet: () -> Unit,
    onImportZipClick: () -> Unit,
    isDisplayOptionsSheetVisible: Boolean,
    albumDisplay: CollectionsAlbumDisplay,
    onDismissDisplayOptionsSheet: () -> Unit,
    onAlbumDisplayChange: (CollectionsAlbumDisplay) -> Unit,
    zipPreviewInfo: ZipPreviewInfo?,
    onDismissZipPreview: () -> Unit,
    onConfirmZipImport: (String) -> Unit,
    importState: AlbumImportState,
    onCancelImport: () -> Unit
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme

    // Formulario de Crear/Editar Álbum con física espacial vertical simétrica
    AnimatedVisibility(
        visible = activeAlbumFormMode != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = Modifier.fillMaxSize().zIndex(150f)
    ) {
        displayedAlbumFormMode?.let { mode ->
            AlbumFormScreen(
                mode = mode,
                onCloseClick = onCloseAlbumForm,
                onSaveClick = onSaveAlbumForm
            )
        }
    }

    // Detalle del Álbum Mini-Timeline
    AnimatedVisibility(
        visible = selectedAlbumForDetail != null,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = Modifier.fillMaxSize().zIndex(150f)
    ) {
        displayedAlbumForDetail?.let { currentAlbum ->
            AlbumDetailScreen(
                album = currentAlbum,
                enabled = selectedAlbumForDetail != null,
                onBackClick = onCloseAlbumDetail,
                onDeleteAlbumClick = onDeleteAlbumDetail,
                onPickMedia = onPickMedia
            )
        }
    }

    // Detalle de la Papelera
    AnimatedVisibility(
        visible = isTrashDetailVisible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = Modifier.fillMaxSize().zIndex(150f)
    ) {
        TrashCategoryDetailScreen(
            trashItems = trashMedia,
            enabled = isTrashDetailVisible,
            isDeleteConfirmationEnabled = true,
            onBackClick = onCloseTrashDetail,
            onEmptyTrashClick = {
                if (trashMedia.isNotEmpty()) {
                    onRequestPermanentDelete(trashMedia, null)
                }
            },
            onRestoreAllClick = { onRequestRestore(trashMedia, null) },
            onRestoreItem = { item, onAccepted -> onRequestRestore(listOf(item), onAccepted) },
            onRestoreBatch = { items -> onRequestRestore(items, null) },
            onDeleteItemPermanently = { item, onAccepted -> onRequestPermanentDelete(listOf(item), onAccepted) },
            onDeleteBatchPermanently = { items -> onRequestPermanentDelete(items, null) }
        )
    }

    // Detalle de Categorías del Sistema (Favoritos, Vídeos, Cámara, Capturas)
    AnimatedVisibility(
        visible = selectedCategoryForDetail != null,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = Modifier.fillMaxSize().zIndex(150f)
    ) {
        displayedCategoryForDetail?.let { category ->
            PredefinedCategoryDetailScreen(
                category = category,
                enabled = selectedCategoryForDetail != null,
                onBackClick = onCloseCategoryDetail,
                onPickMedia = onPickMedia
            )
        }
    }

    // BottomSheet para crear nuevo álbum o importar desde .ZIP
    CreateOrImportBottomSheet(
        isVisible = isCreateOrImportSheetVisible,
        onDismiss = onDismissCreateOrImportSheet,
        onCreateNewAlbumClick = onCreateNewAlbumFromSheet,
        onImportZipClick = onImportZipClick
    )

    // BottomSheet M3 Expressive para columnas y orden de albumes
    CollectionsDisplayOptionsBottomSheet(
        isVisible = isDisplayOptionsSheetVisible,
        albumDisplay = albumDisplay,
        onDisplayChange = onAlbumDisplayChange,
        onDismiss = onDismissDisplayOptionsSheet
    )

    // Diálogo modal de previsualización para confirmar o editar el nombre del álbum antes de importar
    ImportAlbumPreviewDialog(
        previewInfo = zipPreviewInfo,
        onDismiss = onDismissZipPreview,
        onConfirmImport = onConfirmZipImport
    )

    // Diálogo modal de progreso de importación
    ImportAlbumProgressDialog(
        importState = importState,
        onCancel = onCancelImport
    )
}
