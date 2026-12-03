package com.ixeken.nierika.feature.viewer.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaLoadingIndicator
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.MediaItem

@Immutable
private data class OcrOverlayPayload(
    val imageWidth: Int,
    val imageHeight: Int,
    val blocks: List<MergedTextBlock>
)

/**
 * Agrupa y gestiona los modales, hojas inferiores de confirmacion, indicador flotante de escaneo
 * y capa superpuesta de reconocimiento OCR del visor de fotos y videos.
 */
@Composable
fun MediaViewerOverlays(
    currentItem: MediaItem,
    operations: MediaViewerOperations,
    isInfoSheetVisible: Boolean,
    isDeleteSheetVisible: Boolean,
    isRestoreSheetVisible: Boolean,
    isRemoveExifSheetVisible: Boolean,
    tags: List<String>,
    isItemInTrash: Boolean,
    isInVault: Boolean,
    onDismissInfoSheet: () -> Unit,
    onDismissDeleteSheet: () -> Unit,
    onDismissRestoreSheet: () -> Unit,
    onDismissRemoveExifSheet: () -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onRemoveMetadataClick: () -> Unit,
    onConfirmDelete: () -> Unit,
    onConfirmRestore: () -> Unit
) {
    val context = LocalContext.current
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    PhotoInfoBottomSheet(
        isVisible = isInfoSheetVisible,
        mediaItem = currentItem,
        tags = tags,
        onDismiss = onDismissInfoSheet,
        onAddTag = onAddTag,
        onRemoveTag = onRemoveTag,
        onRemoveMetadata = onRemoveMetadataClick,
        onRenameFile = { newFullName ->
            operations.renameFile(Uri.parse(currentItem.uri), newFullName)
        },
        onUpdateDateTime = { newTimestampMillis ->
            operations.updateDateTime(Uri.parse(currentItem.uri), newTimestampMillis, currentItem.id)
        }
    )

    PhotoDeleteBottomSheet(
        isVisible = isDeleteSheetVisible,
        items = listOf(currentItem),
        onDismiss = onDismissDeleteSheet,
        isPermanentDelete = isItemInTrash || isInVault,
        onConfirmDelete = {
            onDismissDeleteSheet()
            onConfirmDelete()
        }
    )

    PhotoRestoreBottomSheet(
        isVisible = isRestoreSheetVisible,
        onDismiss = onDismissRestoreSheet,
        onConfirmRestore = {
            onDismissRestoreSheet()
            onConfirmRestore()
        }
    )

    PhotoRemoveExifBottomSheet(
        isVisible = isRemoveExifSheetVisible,
        onDismiss = onDismissRemoveExifSheet,
        onConfirmRemoveExif = {
            onDismissRemoveExifSheet()
            operations.removeExif(Uri.parse(currentItem.uri))
        }
    )

    // Indicador expresivo acotado a AnimatedVisibility para que NierikaLoadingIndicator no corra en reposo
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(255f),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = operations.isOcrScanning,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = motionScheme.fastSpatialSpec()
            ) + scaleIn(
                initialScale = 0.85f,
                animationSpec = motionScheme.fastSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = motionScheme.fastSpatialSpec()
            ) + scaleOut(
                targetScale = 0.85f,
                animationSpec = motionScheme.fastSpatialSpec()
            )
        ) {
            Surface(
                shape = tokens.floatingBar.corner,
                color = tokens.floatingBar.containerSurface,
                contentColor = tokens.floatingBar.contentColor,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = tokens.spacing.mediumGap)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.elementGap
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    NierikaLoadingIndicator(
                        size = 22.dp,
                        color = tokens.colors.primary
                    )
                    Text(
                        text = stringResource(R.string.ocr_scanning_text),
                        style = tokens.typography.label,
                        color = tokens.floatingBar.contentColor
                    )
                }
            }
        }
    }

    // Retiene el ultimo resultado no vacio para que OcrTextOverlay complete su animacion de salida
    var displayedOcrPayload by remember { mutableStateOf<OcrOverlayPayload?>(null) }
    if (operations.ocrBlocks.isNotEmpty() && operations.ocrImageWidth > 0 && operations.ocrImageHeight > 0) {
        displayedOcrPayload = OcrOverlayPayload(
            imageWidth = operations.ocrImageWidth,
            imageHeight = operations.ocrImageHeight,
            blocks = operations.ocrBlocks
        )
    }

    AnimatedVisibility(
        visible = operations.isOcrActive && displayedOcrPayload != null,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(250f)
    ) {
        val payload = displayedOcrPayload ?: return@AnimatedVisibility
        OcrTextOverlay(
            imageWidth = payload.imageWidth,
            imageHeight = payload.imageHeight,
            mergedBlocks = payload.blocks,
            onClose = { operations.isOcrActive = false },
            onCopyAll = { fullText ->
                copyOcrTextToClipboard(
                    context = context,
                    label = context.getString(R.string.menu_detect_text),
                    text = fullText
                )
            }
        )
    }
}
