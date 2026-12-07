package com.ixeken.nierika.feature.collections.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.FloatingToolbarDefaults
import com.ixeken.nierika.core.designsystem.component.HorizontalFloatingToolbar
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedToolbarButton
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSelectionBottomBar
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.MediaItem

/**
 * Barras inferiores desacopladas para el detalle de álbum:
 * - Barra flotante Material 3 Expressive con grupo conectado de edición y selección junto a un FAB satélite para agregar fotos.
 * - Barra contextual M3 de selección múltiple (compartir, favorito, añadir, remover, papelera).
 */
@Composable
fun AlbumDetailBottomBar(
    isSelectionModeActive: Boolean,
    isViewerActive: Boolean,
    selectedPhotosList: List<MediaItem>,
    allSelectedAreFavorites: Boolean,
    onAddPhotosClick: () -> Unit,
    onEditAlbumClick: () -> Unit,
    onStartSelectionClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onAddToAlbumClick: () -> Unit,
    onRemoveFromAlbumClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onPickMedia: ((List<MediaItem>) -> Unit)?,
    modifier: Modifier = Modifier,
    hasPhotos: Boolean = true,
    isToolbarVisible: Boolean = true
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxWidth()) {
        // Barra inferior de Selección Múltiple
        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = slideInVertically(
                initialOffsetY = { it * 2 },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { it * 2 },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(20f)
        ) {
            NierikaSelectionBottomBar(
                onShareClick = {
                    if (selectedPhotosList.isNotEmpty()) {
                        shareMediaItems(context, selectedPhotosList)
                    }
                },
                onFavoriteClick = onFavoriteClick,
                isAllFavorites = allSelectedAreFavorites,
                onAddToAlbumClick = onAddToAlbumClick,
                onRemoveFromAlbumClick = onRemoveFromAlbumClick,
                onDeleteClick = onDeleteClick,
                onSelectClick = if (onPickMedia != null) { { onPickMedia(selectedPhotosList) } } else null,
                deleteLabel = stringResource(R.string.selection_action_trash)
            )
        }

        // Barra Flotante Inferior M3 Expressive con FAB Satélite desacoplado
        AnimatedVisibility(
            visible = !isSelectionModeActive && !isViewerActive && isToolbarVisible,
            enter = slideInVertically(
                initialOffsetY = { it * 3 },
                animationSpec = motionScheme.fastSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { it * 3 },
                animationSpec = motionScheme.fastSpatialSpec()
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = tokens.spacing.screenPadding)
                .padding(bottom = tokens.spacing.screenPadding)
                .zIndex(10f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
            ) {
                HorizontalFloatingToolbar(
                    modifier = Modifier.weight(1f, fill = false),
                    containerColor = tokens.colors.surfaceContainerHigh,
                    shape = tokens.shapes.pill,
                    contentPadding = PaddingValues(tokens.spacing.elementGap),
                    horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
                ) {
                    NierikaConnectedToolbarButton(
                        icon = NierikaIcons.Edit,
                        label = stringResource(R.string.action_edit),
                        tooltipText = stringResource(R.string.album_form_edit_title),
                        isLeading = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onEditAlbumClick()
                        }
                    )

                    NierikaConnectedToolbarButton(
                        icon = NierikaIcons.CheckCircle,
                        label = stringResource(R.string.action_select),
                        tooltipText = stringResource(R.string.action_select_photos),
                        isLeading = false,
                        enabled = hasPhotos,
                        containerColor = tokens.colors.surfaceContainerHighest,
                        contentColor = if (hasPhotos) tokens.colors.onSurface else tokens.colors.onSurfaceVariant,
                        onClick = {
                            if (hasPhotos) {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onStartSelectionClick()
                            }
                        }
                    )
                }

                NierikaPlainTooltipBox(
                    tooltipText = stringResource(R.string.album_form_add_photo)
                ) {
                    IconButtonWithAnimatedShape(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onAddPhotosClick()
                        },
                        modifier = Modifier.semantics { role = Role.Button },
                        buttonSize = NierikaPrimitives.space56,
                        restCornerPercent = 50,
                        pressedCornerPercent = 24,
                        containerColor = tokens.colors.primary,
                        contentColor = tokens.colors.onPrimary,
                        shadowElevation = FloatingToolbarDefaults.ShadowElevation
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.AddPhotoAlternate),
                            contentDescription = stringResource(R.string.album_form_add_photo),
                            modifier = Modifier.size(NierikaPrimitives.space24)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Despacha el intent de compartir fotos o videos seleccionados al sistema Android.
 */
private fun shareMediaItems(context: Context, items: List<MediaItem>) {
    val uris = ArrayList<Uri>(items.map { Uri.parse(it.uri) })
    var hasImage = false
    var hasVideo = false
    items.forEach { item ->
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
}
