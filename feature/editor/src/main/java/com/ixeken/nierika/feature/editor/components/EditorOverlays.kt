package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.percentCornerSize
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.EditorExportKind
import com.ixeken.nierika.feature.editor.EditorUiState
import com.ixeken.nierika.feature.editor.EditorViewModel
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.EditorTool
import com.ixeken.nierika.feature.editor.model.MarkupSubTool
import com.ixeken.nierika.feature.editor.model.TextStickerData
import com.ixeken.nierika.feature.editor.util.GifExportConfig

/**
 * Escenario central del editor que despacha el lienzo unificado de video o fotografia en Compose puro,
 * eliminando el contenedor legado AndroidView de Crop y usando morphing diferido en Play/Pausa.
 */
@Composable
fun EditorMediaStage(
    mediaUri: String,
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    isVideoPlaying: Boolean,
    onToggleVideoPlayPause: () -> Unit,
    currentPositionMsProvider: () -> Long,
    isTimelineScrubbing: Boolean,
    isComparingOriginal: Boolean,
    onPlayerReady: (ExoPlayer) -> Unit,
    onPositionDiscovered: (Long) -> Unit,
    onPhotoCropBoundsChanged: (Rect?) -> Unit,
    onVideoCropBoundsChanged: (Rect?) -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    showBottomPositionLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current

    val activeColorMatrix = remember(
        uiState.brightness,
        uiState.contrast,
        uiState.saturation,
        uiState.highlights,
        uiState.shadows,
        uiState.temperature,
        isComparingOriginal
    ) {
        if (isComparingOriginal) null else uiState.colorMatrixOrNull
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.elementGap),
        contentAlignment = Alignment.Center
    ) {
        if (uiState.isVideo) {
            val isMarkupActive = !isComparingOriginal && uiState.activeTool == EditorTool.MARKUP
            val canTapCanvasToToggle = !isComparingOriginal &&
                uiState.activeTool != EditorTool.CROP &&
                uiState.activeTool != EditorTool.MARKUP

            VideoEditorCanvas(
                videoUri = uiState.mediaUri,
                isPlaying = isVideoPlaying,
                rotationDegrees = if (isComparingOriginal) 0f else uiState.rotationDegrees,
                isFlippedHorizontally = if (isComparingOriginal) false else uiState.isFlippedHorizontally,
                isFlippedVertically = if (isComparingOriginal) false else uiState.isFlippedVertically,
                aspectRatio = uiState.selectedAspectRatio,
                customAspectRatioPair = uiState.customAspectRatioPair,
                colorMatrix = activeColorMatrix,
                isCropMode = !isComparingOriginal && uiState.activeTool == EditorTool.CROP,
                trimStartMs = uiState.trimStartMs,
                trimEndMs = uiState.trimEndMs,
                volume = uiState.videoVolume,
                isMuted = uiState.isVideoMuted,
                speed = uiState.videoSpeed,
                isScrubbing = isTimelineScrubbing,
                isDrawingMode = isMarkupActive && uiState.markupSubTool == MarkupSubTool.DRAW,
                drawingPaths = if (isComparingOriginal) emptyList() else uiState.drawingPaths,
                brushColor = uiState.brushColor,
                strokeWidth = uiState.strokeWidth,
                brushMode = uiState.brushMode,
                isEraserActive = uiState.isEraserActive,
                onAddDrawingPath = viewModel::addDrawingPath,
                isTextMode = isMarkupActive && uiState.markupSubTool == MarkupSubTool.TEXT,
                textStickers = if (isComparingOriginal) emptyList() else uiState.textStickers,
                onStickerGestureStart = viewModel::saveHistoryCheckpoint,
                onUpdateTextStickerTransient = viewModel::updateTextStickerTransient,
                onEditTextSticker = onEditTextSticker,
                onDeleteTextSticker = viewModel::removeTextSticker,
                onDurationDiscovered = viewModel::setVideoDuration,
                onPositionDiscovered = onPositionDiscovered,
                onPlayerReady = onPlayerReady,
                videoCropBounds = if (isComparingOriginal) null else uiState.videoCropBounds,
                onCropBoundsChanged = onVideoCropBoundsChanged,
                centerOverlay = {
                    val cornerPercentState = animateIntAsState(
                        targetValue = if (isVideoPlaying) 28 else 50,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "videoOverlayPlayCorner"
                    )
                    val buttonShape = remember(cornerPercentState) {
                        RoundedCornerShape(percentCornerSize(cornerPercentState))
                    }

                    Surface(
                        shape = buttonShape,
                        color = tokens.colors.surfaceContainerHigh.copy(alpha = if (isMarkupActive && isVideoPlaying) 0.65f else 0.84f),
                        contentColor = tokens.colors.onSurface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(buttonShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(),
                                role = Role.Button
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleVideoPlayPause()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(if (isVideoPlaying) NierikaIcons.Pause else NierikaIcons.PlayArrow),
                                contentDescription = stringResource(
                                    if (isVideoPlaying) R.string.video_cd_pause else R.string.video_cd_play
                                ),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                },
                bottomPositionLabel = if (showBottomPositionLabel) {
                    {
                        VideoPositionLabel(
                            currentPositionMsProvider = currentPositionMsProvider,
                            durationMs = uiState.videoDurationMs
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (canTapCanvasToToggle) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onToggleVideoPlayPause
                            )
                        } else {
                            Modifier
                        }
                    )
            )
        } else {
            val isMarkupActive = !isComparingOriginal && uiState.activeTool == EditorTool.MARKUP
            NativeCropCanvas(
                mediaUri = mediaUri,
                rotationDegrees = if (isComparingOriginal) 0f else uiState.rotationDegrees,
                isFlippedHorizontally = if (isComparingOriginal) false else uiState.isFlippedHorizontally,
                isFlippedVertically = if (isComparingOriginal) false else uiState.isFlippedVertically,
                aspectRatio = if (isComparingOriginal) CropAspectRatio.FREE else uiState.selectedAspectRatio,
                customAspectRatioPair = if (isComparingOriginal) null else uiState.customAspectRatioPair,
                photoCropBounds = if (isComparingOriginal) null else uiState.photoCropBounds,
                onCropBoundsChanged = onPhotoCropBoundsChanged,
                colorMatrix = activeColorMatrix,
                isCropMode = !isComparingOriginal && uiState.activeTool == EditorTool.CROP,
                isCanvasExpansionMode = !isComparingOriginal && uiState.activeTool == EditorTool.CANVAS,
                isCanvasEnabled = !isComparingOriginal && uiState.isCanvasEnabled,
                canvasPaddingX = if (isComparingOriginal) 0f else uiState.canvasPaddingX,
                canvasPaddingY = if (isComparingOriginal) 0f else uiState.canvasPaddingY,
                canvasBgMode = uiState.canvasBgMode,
                canvasBlurRadius = uiState.canvasBlurRadius,
                canvasSolidColor = uiState.canvasSolidColor,
                deviceFrameType = if (isComparingOriginal) DeviceFrameType.NONE else uiState.deviceFrameType,
                deviceFrameOrientation = uiState.deviceFrameOrientation,
                deviceFrameFitMode = uiState.deviceFrameFitMode,
                deviceFrameFinish = uiState.deviceFrameFinish,
                isDrawingMode = isMarkupActive && uiState.markupSubTool == MarkupSubTool.DRAW,
                drawingPaths = if (isComparingOriginal) emptyList() else uiState.drawingPaths,
                brushColor = uiState.brushColor,
                strokeWidth = uiState.strokeWidth,
                brushMode = uiState.brushMode,
                isEraserActive = uiState.isEraserActive,
                onAddDrawingPath = viewModel::addDrawingPath,
                isTextMode = isMarkupActive && uiState.markupSubTool == MarkupSubTool.TEXT,
                textStickers = if (isComparingOriginal) emptyList() else uiState.textStickers,
                onStickerGestureStart = viewModel::saveHistoryCheckpoint,
                onUpdateTextStickerTransient = viewModel::updateTextStickerTransient,
                onEditTextSticker = onEditTextSticker,
                onDeleteTextSticker = viewModel::removeTextSticker,
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedVisibility(
            visible = isComparingOriginal,
            enter = scaleIn(motionScheme.fastSpatialSpec()),
            exit = scaleOut(motionScheme.fastSpatialSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = tokens.spacing.mediumGap)
        ) {
            Surface(
                shape = tokens.shapes.pill,
                color = tokens.colors.surfaceContainerHigh,
                contentColor = tokens.colors.onSurface
            ) {
                Text(
                    text = stringResource(R.string.editor_original_badge),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Capa desacoplada de dialogos, hojas modales e indicadores del editor multimedia.
 */
@Composable
fun EditorOverlays(
    isTextEditorDialogVisible: Boolean,
    editingTextSticker: TextStickerData?,
    onDismissTextEditor: () -> Unit,
    onConfirmTextSticker: (TextStickerData) -> Unit,
    activeExportKind: EditorExportKind,
    exportProgress: Float,
    onCancelVideoExport: () -> Unit,
    isGifOptionsSheetVisible: Boolean,
    videoDurationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    currentPositionMs: Long,
    onDismissGifSheet: () -> Unit,
    onConfirmGifExport: (GifExportConfig) -> Unit,
    showDiscardDialog: Boolean,
    onDismissDiscardDialog: () -> Unit,
    onConfirmDiscard: () -> Unit
) {
    val tokens = MaterialTheme.tokens

    if (isTextEditorDialogVisible) {
        TextStickerEditorDialog(
            initialSticker = editingTextSticker,
            onDismiss = onDismissTextEditor,
            onConfirm = onConfirmTextSticker
        )
    }

    if (activeExportKind != EditorExportKind.NONE) {
        VideoExportProgressDialog(
            progress = exportProgress,
            exportKind = activeExportKind,
            onCancel = onCancelVideoExport
        )
    }

    GifExportOptionsSheet(
        isVisible = isGifOptionsSheetVisible,
        videoDurationMs = videoDurationMs,
        trimStartMs = trimStartMs,
        trimEndMs = trimEndMs,
        currentPositionMs = currentPositionMs,
        onDismiss = onDismissGifSheet,
        onConfirm = onConfirmGifExport
    )

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscardDialog,
            title = {
                Text(
                    text = stringResource(R.string.editor_discard_dialog_title),
                    style = tokens.typography.title,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.editor_discard_dialog_message),
                    style = tokens.typography.body
                )
            },
            confirmButton = {
                ButtonWithAnimatedShape(
                    onClick = onConfirmDiscard,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.colors.errorContainer,
                        contentColor = tokens.colors.onErrorContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.editor_discard_action_discard),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscardDialog) {
                    Text(
                        text = stringResource(R.string.editor_discard_action_keep_editing),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            shape = tokens.shapes.large,
            containerColor = tokens.colors.surfaceContainerHigh
        )
    }
}

/**
 * Composable hoja aislado para restringir las recomposiciones del reloj de reproduccion
 * unicamente al nodo de texto bajo el reproductor sin contenedor ni velocidad redundante.
 */
@Composable
private fun VideoPositionLabel(
    currentPositionMsProvider: () -> Long,
    durationMs: Long,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    Text(
        text = "${formatDurationMs(currentPositionMsProvider())} / ${formatDurationMs(durationMs)}",
        style = tokens.editor.tabularLabelStyle,
        color = tokens.colors.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = modifier
    )
}
