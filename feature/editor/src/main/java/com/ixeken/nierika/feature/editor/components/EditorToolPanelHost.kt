package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.feature.editor.EditorUiState
import com.ixeken.nierika.feature.editor.EditorViewModel
import com.ixeken.nierika.feature.editor.model.EditorTool
import com.ixeken.nierika.feature.editor.model.TextStickerData

/**
 * Despachador de paneles contextuales del editor bajo transicion espacial horizontal simetrica.
 * Delega el ajuste de altura exclusivamente al SizeTransform recortado de NierikaHorizontalAnimatedContent
 * y fuerza ancho uniforme en cada panel para impedir solapamientos durante entradas y salidas.
 */
@Composable
fun EditorToolPanelHost(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    filmstripThumbnails: List<ImageBitmap>,
    currentPositionMsProvider: () -> Long,
    onSeekVideoTo: (Long) -> Unit,
    onScrubStart: (Boolean) -> Unit,
    onScrubEnd: (Boolean) -> Unit,
    onOpenNewTextDialog: () -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    modifier: Modifier = Modifier
) {
    NierikaHorizontalAnimatedContent(
        targetState = uiState.activeTool,
        isForward = { initial, target -> target.ordinal >= initial.ordinal },
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp),
        label = "editorToolPanelAnimation"
    ) { tool ->
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (tool) {
            EditorTool.EDIT -> {
                EditorEditToolbar(
                    thumbnails = filmstripThumbnails,
                    durationMs = uiState.videoDurationMs,
                    trimStartMs = uiState.trimStartMs,
                    trimEndMs = uiState.trimEndMs,
                    currentPositionMsProvider = currentPositionMsProvider,
                    onTrimRangeChange = viewModel::setTrimRange,
                    onSeekVideoTo = onSeekVideoTo,
                    onScrubStart = { isTrimHandle ->
                        if (isTrimHandle) viewModel.saveHistoryCheckpoint()
                        onScrubStart(isTrimHandle)
                    },
                    onScrubEnd = onScrubEnd,
                    volume = uiState.videoVolume,
                    isMuted = uiState.isVideoMuted,
                    onVolumeChange = viewModel::setVideoVolume,
                    onMuteToggle = viewModel::setVideoMuted,
                    speed = uiState.videoSpeed,
                    onSpeedChange = viewModel::setVideoSpeed,
                    onGestureStart = viewModel::saveHistoryCheckpoint
                )
            }

            EditorTool.CROP -> {
                CropToolbar(
                    selectedAspectRatio = uiState.selectedAspectRatio,
                    customAspectRatioPair = uiState.customAspectRatioPair,
                    onSelectAspectRatio = viewModel::setAspectRatio,
                    onSelectCustomAspectRatio = viewModel::setCustomAspectRatio,
                    onRotateClick = viewModel::rotate90Degrees,
                    onFlipHorizontalClick = viewModel::toggleFlipHorizontal,
                    onFlipVerticalClick = viewModel::toggleFlipVertical
                )
            }

            EditorTool.ADJUST -> {
                AdjustmentToolbar(
                    brightness = uiState.brightness,
                    contrast = uiState.contrast,
                    saturation = uiState.saturation,
                    highlights = uiState.highlights,
                    shadows = uiState.shadows,
                    temperature = uiState.temperature,
                    onBrightnessChange = viewModel::setBrightness,
                    onContrastChange = viewModel::setContrast,
                    onSaturationChange = viewModel::setSaturation,
                    onHighlightsChange = viewModel::setHighlights,
                    onShadowsChange = viewModel::setShadows,
                    onTemperatureChange = viewModel::setTemperature,
                    onGestureStart = viewModel::saveHistoryCheckpoint
                )
            }

            EditorTool.CANVAS -> {
                CanvasExpansionToolbar(
                    paddingX = uiState.canvasPaddingX,
                    paddingY = uiState.canvasPaddingY,
                    bgMode = uiState.canvasBgMode,
                    blurRadius = uiState.canvasBlurRadius,
                    selectedSolidColor = uiState.canvasSolidColor,
                    deviceFrameType = uiState.deviceFrameType,
                    deviceFrameOrientation = uiState.deviceFrameOrientation,
                    deviceFrameFitMode = uiState.deviceFrameFitMode,
                    deviceFrameFinish = uiState.deviceFrameFinish,
                    onPaddingXChange = viewModel::setCanvasPaddingX,
                    onPaddingYChange = viewModel::setCanvasPaddingY,
                    onSelectBgMode = viewModel::setCanvasBgMode,
                    onBlurRadiusChange = viewModel::setCanvasBlurRadius,
                    onSolidColorChange = viewModel::setCanvasSolidColor,
                    onSelectDeviceFrameType = viewModel::setDeviceFrameType,
                    onToggleDeviceOrientation = viewModel::toggleDeviceFrameOrientation,
                    onToggleDeviceFitMode = viewModel::toggleDeviceFrameFitMode,
                    onSelectDeviceFinish = viewModel::setDeviceFrameFinish,
                    onGestureStart = viewModel::saveHistoryCheckpoint
                )
            }

            EditorTool.MARKUP -> {
                MarkupToolbar(
                    selectedSubTool = uiState.markupSubTool,
                    onSelectSubTool = viewModel::setMarkupSubTool,
                    isVideo = uiState.isVideo,
                    brushMode = uiState.brushMode,
                    strokeWidth = uiState.strokeWidth,
                    brushColor = uiState.brushColor,
                    hasStrokes = uiState.drawingPaths.isNotEmpty(),
                    onSelectBrushMode = viewModel::setBrushMode,
                    onStrokeWidthChange = viewModel::setStrokeWidth,
                    onSelectColor = viewModel::setBrushColor,
                    onClearClick = viewModel::clearDrawing,
                    textStickers = uiState.textStickers,
                    onAddNewTextClick = onOpenNewTextDialog,
                    onEditTextSticker = onEditTextSticker,
                    onDeleteTextSticker = viewModel::removeTextSticker,
                    onGestureStart = viewModel::saveHistoryCheckpoint
                )
            }
        }
        }
    }
}
