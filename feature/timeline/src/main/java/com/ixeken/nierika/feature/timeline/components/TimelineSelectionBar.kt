package com.ixeken.nierika.feature.timeline.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaSelectionBottomBar
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.domain.model.MediaItem

/**
 * Barra contextual inferior para operaciones por lote sobre elementos seleccionados.
 * Desacopla la orquestacion de intents de comparticion, borrado, restauracion y favoritos
 * de la vista principal del Timeline manteniendo transiciones espaciales simetricas de entrada y salida.
 */
@Composable
fun TimelineSelectionBar(
    isSelectionModeActive: Boolean,
    selectedMediaIds: SnapshotStateList<Long>,
    snapshotItems: List<MediaItem>,
    isTrashFilter: Boolean,
    isDeleteConfirmationEnabled: Boolean,
    onClearSelection: () -> Unit,
    onToggleFavoriteBatch: (List<MediaItem>, Boolean) -> Unit,
    onAddToAlbumClick: () -> Unit,
    onRestoreBatch: (List<MediaItem>) -> Unit,
    onRequestTrash: (List<MediaItem>) -> Unit,
    onRequestPermanentDelete: (List<MediaItem>) -> Unit,
    onShowDeleteConfirmDialog: () -> Unit,
    onPickMedia: ((List<MediaItem>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current

    AnimatedVisibility(
        visible = isSelectionModeActive,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = modifier
    ) {
        val selectedItems = snapshotItems.filter { selectedMediaIds.contains(it.id) }
        val allSelectedAreFavorites = selectedItems.isNotEmpty() && selectedItems.all { it.isFavorite }

        NierikaSelectionBottomBar(
            onShareClick = {
                if (selectedItems.isNotEmpty()) {
                    val uris = ArrayList<Uri>(selectedItems.map { Uri.parse(it.uri) })
                    var hasImage = false
                    var hasVideo = false
                    selectedItems.forEach { item ->
                        if (item.mimeType.startsWith("video")) {
                            hasVideo = true
                        } else {
                            hasImage = true
                        }
                    }
                    val mimeType = when {
                        hasImage && hasVideo -> "*/*"
                        hasVideo -> "video/*"
                        else -> "image/*"
                    }

                    val shareIntent = if (uris.size == 1) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = mimeType
                            putExtra(Intent.EXTRA_STREAM, uris[0])
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = mimeType
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    }
                    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.action_share)))
                    onClearSelection()
                }
            },
            onFavoriteClick = if (!isTrashFilter) {
                {
                    val newFavState = !allSelectedAreFavorites
                    onToggleFavoriteBatch(selectedItems, newFavState)
                    onClearSelection()
                }
            } else null,
            isAllFavorites = allSelectedAreFavorites,
            onAddToAlbumClick = if (!isTrashFilter) onAddToAlbumClick else null,
            onSelectClick = if (onPickMedia != null) {
                {
                    if (selectedItems.isNotEmpty()) {
                        onPickMedia(selectedItems)
                        onClearSelection()
                    }
                }
            } else null,
            onRestoreClick = if (isTrashFilter) {
                {
                    if (selectedItems.isNotEmpty()) {
                        onRestoreBatch(selectedItems)
                        onClearSelection()
                    }
                }
            } else null,
            onDeleteClick = {
                if (selectedItems.isNotEmpty()) {
                    if (isTrashFilter) {
                        onRequestPermanentDelete(selectedItems)
                        onClearSelection()
                    } else {
                        if (isDeleteConfirmationEnabled) {
                            onShowDeleteConfirmDialog()
                        } else {
                            onRequestTrash(selectedItems)
                            onClearSelection()
                        }
                    }
                }
            },
            deleteLabel = stringResource(if (isTrashFilter) R.string.selection_action_delete else R.string.selection_action_trash),
            deleteIcon = NierikaIcons.Delete
        )
    }
}
