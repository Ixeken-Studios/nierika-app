package com.ixeken.nierika.feature.editor.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.percentCornerSize
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.core.designsystem.util.NierikaVerticalAnimatedContent
import com.ixeken.nierika.feature.editor.EditorUiState
import com.ixeken.nierika.feature.editor.EditorViewModel
import com.ixeken.nierika.feature.editor.model.CanvasBackgroundMode
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.EditorTool
import com.ixeken.nierika.feature.editor.model.MarkupSubTool
import com.ixeken.nierika.feature.editor.model.TextStickerData
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Niveles adaptativos del editor basados en clases de ventana Material 3 1.5.0.
 */
enum class EditorLayoutTier {
    COMPACT_PORTRAIT,
    SLIM_EDGE,
    EXPANDED_TABLET,
    LARGE_DESKTOP
}

/**
 * Resuelve el nivel de layout adaptativo evaluando ancho y alto de forma conjunta
 * para que telefonos grandes en apaisado y plegables abiertos reciban el diseno de bordes delgados.
 */
fun resolveEditorLayoutTier(maxWidth: Dp, maxHeight: Dp): EditorLayoutTier = when {
    maxWidth < 600.dp -> EditorLayoutTier.COMPACT_PORTRAIT
    maxHeight < 500.dp || maxWidth < 840.dp -> EditorLayoutTier.SLIM_EDGE
    maxWidth < 1200.dp -> EditorLayoutTier.EXPANDED_TABLET
    else -> EditorLayoutTier.LARGE_DESKTOP
}

internal enum class SlimEditRightMode {
    AUDIO,
    SPEED
}

/**
 * Estado local estable compartido entre el borde derecho vertical y la tira inferior horizontal
 * en el modo `SLIM_EDGE` para sincronizar selecciones sin re-renderizar el lienzo.
 */
@Stable
class EditorAdaptiveToolState {
    var selectedAdjustOption by mutableStateOf(AdjustmentOption.BRIGHTNESS)
    internal var activeCanvasOption by mutableStateOf(CanvasSubOption.DEVICE)
    internal var editRightMode by mutableStateOf(SlimEditRightMode.AUDIO)
}

/**
 * Borde derecho vertical ultra-delgado para telefono horizontal y plegable abierto.
 * Reutiliza `EditorExpressiveSlider(Orientation.Vertical)`, `VideoSpeedToolbar(isVertical = true)`
 * y `percentCornerSize` para maximizar el area libre del preview de foto o video.
 */
@Composable
fun EditorSlimRightEdge(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    adaptiveState: EditorAdaptiveToolState,
    onOpenNewTextDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.nierikaMotionScheme

    Box(
        modifier = modifier
            .width(editorTokens.slimRightEdgeWidth)
            .fillMaxHeight()
            .padding(end = tokens.spacing.elementGap, top = 4.dp, bottom = 4.dp)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        NierikaVerticalAnimatedContent(
            targetState = uiState.activeTool,
            isForward = { initial, target -> target.ordinal >= initial.ordinal },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
            label = "slimRightEdgeToolAnim"
        ) { tool ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (tool) {
                    EditorTool.EDIT -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            val isAudioMode = adaptiveState.editRightMode == SlimEditRightMode.AUDIO
                            SlimCircularActionButton(
                                iconRes = if (isAudioMode) NierikaIcons.Speed else NierikaIcons.VolumeUp,
                                tooltipText = stringResource(
                                    if (isAudioMode) R.string.video_cd_speed else R.string.video_tool_audio
                                ),
                                isPrimary = !isAudioMode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    adaptiveState.editRightMode = if (isAudioMode) {
                                        SlimEditRightMode.SPEED
                                    } else {
                                        SlimEditRightMode.AUDIO
                                    }
                                }
                            )

                            NierikaVerticalAnimatedContent(
                                targetState = adaptiveState.editRightMode,
                                isForward = { initial, target -> target.ordinal >= initial.ordinal },
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                label = "slimEditRightModeAnim"
                            ) { editMode ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (editMode) {
                                        SlimEditRightMode.AUDIO -> {
                                            val effectiveVol = if (uiState.isVideoMuted) 0f else uiState.videoVolume
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                            ) {
                                                EditorExpressiveSlider(
                                                    label = stringResource(R.string.video_volume),
                                                    formattedValue = "${(effectiveVol * 100f).roundToInt()}%",
                                                    value = effectiveVol,
                                                    onValueChange = { next ->
                                                        if (uiState.isVideoMuted) viewModel.setVideoMuted(false)
                                                        viewModel.setVideoVolume(next)
                                                    },
                                                    valueRange = 0f..1f,
                                                    orientation = Orientation.Vertical,
                                                    onGestureStart = viewModel::saveHistoryCheckpoint,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                SlimCircularActionButton(
                                                    iconRes = if (uiState.isVideoMuted) NierikaIcons.VolumeOff else NierikaIcons.VolumeUp,
                                                    tooltipText = stringResource(if (uiState.isVideoMuted) R.string.video_unmute else R.string.video_mute),
                                                    isDestructive = uiState.isVideoMuted,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        viewModel.setVideoMuted(!uiState.isVideoMuted)
                                                    }
                                                )
                                            }
                                        }

                                        SlimEditRightMode.SPEED -> {
                                            VideoSpeedToolbar(
                                                speed = uiState.videoSpeed,
                                                onSpeedChange = viewModel::setVideoSpeed,
                                                isVertical = true,
                                                modifier = Modifier
                                                    .width(tokens.button.minHeight)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    EditorTool.CROP -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(editorTokens.connectedGap, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            VerticalConnectedIconButton(
                                iconRes = NierikaIcons.RotateRight,
                                tooltipText = stringResource(R.string.action_rotate),
                                position = 0,
                                totalCount = 3,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.rotate90Degrees()
                                }
                            )
                            VerticalConnectedIconButton(
                                iconRes = NierikaIcons.Flip,
                                tooltipText = stringResource(R.string.action_flip_horizontal),
                                position = 1,
                                totalCount = 3,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleFlipHorizontal()
                                }
                            )
                            VerticalConnectedIconButton(
                                iconRes = NierikaIcons.SwapVert,
                                tooltipText = stringResource(R.string.action_flip_vertical),
                                position = 2,
                                totalCount = 3,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleFlipVertical()
                                }
                            )
                        }
                    }

                    EditorTool.ADJUST -> {
                        val opt = adaptiveState.selectedAdjustOption
                        val currentValue = adjustmentValueFor(
                            option = opt,
                            brightness = uiState.brightness,
                            contrast = uiState.contrast,
                            saturation = uiState.saturation,
                            highlights = uiState.highlights,
                            shadows = uiState.shadows,
                            temperature = uiState.temperature
                        )
                        val deltaPercent = ((currentValue - opt.defaultValue) * 100f).roundToInt()
                        val formatted = if (deltaPercent > 0) "+$deltaPercent" else deltaPercent.toString()

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            EditorExpressiveSlider(
                                label = stringResource(opt.titleResId),
                                formattedValue = formatted,
                                value = currentValue,
                                onValueChange = { v -> applyAdjustmentValue(viewModel, opt, v) },
                                valueRange = opt.valueRange,
                                originValue = opt.defaultValue,
                                isCentered = true,
                                orientation = Orientation.Vertical,
                                onGestureStart = viewModel::saveHistoryCheckpoint,
                                modifier = Modifier.weight(1f)
                            )
                            SlimCircularActionButton(
                                iconRes = NierikaIcons.RestartAlt,
                                tooltipText = stringResource(R.string.tooltip_reset_adjustment),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.saveHistoryCheckpoint()
                                    applyAdjustmentValue(viewModel, opt, opt.defaultValue)
                                }
                            )
                        }
                    }

                    EditorTool.CANVAS -> {
                        val canvasOpt = adaptiveState.activeCanvasOption
                        val showVerticalSlider = canvasOpt == CanvasSubOption.AXIS_X ||
                            canvasOpt == CanvasSubOption.AXIS_Y ||
                            (canvasOpt == CanvasSubOption.BACKDROP && uiState.canvasBgMode == CanvasBackgroundMode.BLUR)
                        AnimatedVisibility(
                            visible = showVerticalSlider,
                            enter = scaleIn(motionScheme.fastSpatialSpec()),
                            exit = scaleOut(motionScheme.fastEffectsSpec())
                        ) {
                            val (lbl, fmt, value, range, setter) = when (canvasOpt) {
                                CanvasSubOption.AXIS_X -> CanvasSliderSpec(
                                    R.string.canvas_axis_x,
                                    "${(uiState.canvasPaddingX * 100).roundToInt()}%",
                                    uiState.canvasPaddingX,
                                    0f..1f,
                                    viewModel::setCanvasPaddingX
                                )
                                CanvasSubOption.AXIS_Y -> CanvasSliderSpec(
                                    R.string.canvas_axis_y,
                                    "${(uiState.canvasPaddingY * 100).roundToInt()}%",
                                    uiState.canvasPaddingY,
                                    0f..1f,
                                    viewModel::setCanvasPaddingY
                                )
                                CanvasSubOption.DEVICE,
                                CanvasSubOption.BACKDROP -> CanvasSliderSpec(
                                    R.string.canvas_blur_radius,
                                    "${uiState.canvasBlurRadius.roundToInt()}px",
                                    uiState.canvasBlurRadius,
                                    1f..50f,
                                    viewModel::setCanvasBlurRadius
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                            ) {
                                EditorExpressiveSlider(
                                    label = stringResource(lbl),
                                    formattedValue = fmt,
                                    value = value,
                                    onValueChange = setter,
                                    valueRange = range,
                                    orientation = Orientation.Vertical,
                                    onGestureStart = viewModel::saveHistoryCheckpoint,
                                    modifier = Modifier.weight(1f)
                                )
                                SlimCircularActionButton(
                                    iconRes = NierikaIcons.RestartAlt,
                                    tooltipText = stringResource(R.string.action_reset),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.resetCanvas()
                                    }
                                )
                            }
                        }
                    }

                    EditorTool.MARKUP -> {
                        NierikaVerticalAnimatedContent(
                            targetState = uiState.markupSubTool,
                            isForward = { initial, target -> target.ordinal >= initial.ordinal },
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                            label = "slimMarkupRightModeAnim"
                        ) { subTool ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                when (subTool) {
                                    MarkupSubTool.DRAW -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                        ) {
                                            EditorExpressiveSlider(
                                                label = stringResource(R.string.draw_stroke_width),
                                                formattedValue = "${uiState.strokeWidth.roundToInt()}px",
                                                value = uiState.strokeWidth,
                                                onValueChange = viewModel::setStrokeWidth,
                                                valueRange = 4f..40f,
                                                orientation = Orientation.Vertical,
                                                onGestureStart = viewModel::saveHistoryCheckpoint,
                                                modifier = Modifier.weight(1f)
                                            )
                                            SlimCircularActionButton(
                                                iconRes = NierikaIcons.DeleteSweep,
                                                tooltipText = stringResource(R.string.tooltip_clear_canvas_title),
                                                enabled = uiState.drawingPaths.isNotEmpty(),
                                                isDestructive = uiState.drawingPaths.isNotEmpty(),
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.clearDrawing()
                                                }
                                            )
                                        }
                                    }

                                    MarkupSubTool.TEXT -> {
                                        SlimCircularActionButton(
                                            iconRes = NierikaIcons.Add,
                                            tooltipText = stringResource(R.string.text_add_button),
                                            isPrimary = true,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onOpenNewTextDialog()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tira horizontal inferior de ancho completo para telefono horizontal y plegable abierto.
 * Expone en un solo toque el `VideoTimelineTrimmer` horizontal, proporciones de recorte, los 6
 * parametros de ajuste, selector de lienzo o controles de marcado sin submenus profundos.
 */
@Composable
fun EditorSlimBottomStrip(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    adaptiveState: EditorAdaptiveToolState,
    filmstripThumbnails: List<ImageBitmap>,
    currentPositionMsProvider: () -> Long,
    onSeekVideoTo: (Long) -> Unit,
    onScrubStart: (Boolean) -> Unit,
    onScrubEnd: (Boolean) -> Unit,
    onOpenNewTextDialog: () -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var isCustomRatioDialogVisible by remember { mutableStateOf(false) }

    if (isCustomRatioDialogVisible) {
        CustomAspectRatioDialog(
            initialPair = uiState.customAspectRatioPair,
            onDismiss = { isCustomRatioDialogVisible = false },
            onConfirm = { pair ->
                isCustomRatioDialogVisible = false
                viewModel.setCustomAspectRatio(pair)
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.inlineGap)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        NierikaHorizontalAnimatedContent(
            targetState = uiState.activeTool,
            isForward = { initial, target -> target.ordinal >= initial.ordinal },
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(editorTokens.compactTrimmerHeight),
            label = "slimBottomStripAnim"
        ) { tool ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (tool) {
                    EditorTool.EDIT -> {
                        VideoTimelineTrimmer(
                            thumbnails = filmstripThumbnails,
                            durationMs = uiState.videoDurationMs,
                            trimStartMs = uiState.trimStartMs,
                            trimEndMs = uiState.trimEndMs,
                            currentPositionMsProvider = currentPositionMsProvider,
                            onTrimRangeChange = viewModel::setTrimRange,
                            onSeekTo = onSeekVideoTo,
                            onScrubStart = { isTrimHandle ->
                                if (isTrimHandle) viewModel.saveHistoryCheckpoint()
                                onScrubStart(isTrimHandle)
                            },
                            onScrubEnd = onScrubEnd,
                            isCompact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                EditorTool.CROP -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CropAspectRatio.entries.forEach { ratio ->
                            key(ratio) {
                                val isSelected = uiState.selectedAspectRatio == ratio
                                val bgColor by animateColorAsState(
                                    targetValue = if (isSelected) tokens.colors.primary else tokens.colors.surfaceContainerHigh,
                                    animationSpec = MaterialTheme.nierikaMotionScheme.fastEffectsSpec(),
                                    label = "slimCropRatioBg"
                                )
                                val fgColor by animateColorAsState(
                                    targetValue = if (isSelected) tokens.colors.onPrimary else tokens.colors.onSurface,
                                    animationSpec = MaterialTheme.nierikaMotionScheme.fastEffectsSpec(),
                                    label = "slimCropRatioFg"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(tokens.button.minHeight)
                                        .clip(if (isSelected) tokens.shapes.pill else tokens.shapes.medium)
                                        .clickable(role = Role.RadioButton) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (ratio == CropAspectRatio.OTHER) {
                                                isCustomRatioDialogVisible = true
                                            } else {
                                                viewModel.setAspectRatio(ratio)
                                            }
                                        }
                                        .background(bgColor)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(ratio.labelResId),
                                        style = editorTokens.compactLabelStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = fgColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                EditorTool.ADJUST -> {
                    Grid(
                        config = {
                            repeat(AdjustmentOption.entries.size) { column(1.fr) }
                            flow = GridFlow.Row
                            gap(tokens.spacing.inlineGap)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AdjustmentOption.entries.forEach { item ->
                            key(item) {
                                val value = adjustmentValueFor(
                                    option = item,
                                    brightness = uiState.brightness,
                                    contrast = uiState.contrast,
                                    saturation = uiState.saturation,
                                    highlights = uiState.highlights,
                                    shadows = uiState.shadows,
                                    temperature = uiState.temperature
                                )
                                val isSelected = adaptiveState.selectedAdjustOption == item
                                val isModified = abs(value - item.defaultValue) > 0.01f
                                val bgColor by animateColorAsState(
                                    targetValue = when {
                                        isSelected -> tokens.colors.primary
                                        isModified -> tokens.colors.primaryContainer
                                        else -> tokens.colors.surfaceContainerHigh
                                    },
                                    animationSpec = MaterialTheme.nierikaMotionScheme.fastEffectsSpec(),
                                    label = "slimAdjustChipBg"
                                )
                                val fgColor = when {
                                    isSelected -> tokens.colors.onPrimary
                                    isModified -> tokens.colors.onPrimaryContainer
                                    else -> tokens.colors.onSurface
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(tokens.button.minHeight)
                                        .clip(if (isSelected) tokens.shapes.pill else tokens.shapes.medium)
                                        .clickable(role = Role.RadioButton) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            adaptiveState.selectedAdjustOption = item
                                        }
                                        .background(bgColor)
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        painter = painterResource(item.icon),
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(item.titleResId),
                                        style = editorTokens.compactLabelStyle,
                                        fontWeight = if (isSelected || isModified) FontWeight.Bold else FontWeight.Medium,
                                        color = fgColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                EditorTool.CANVAS -> {
                    val hasRightDetail = adaptiveState.activeCanvasOption == CanvasSubOption.DEVICE ||
                        adaptiveState.activeCanvasOption == CanvasSubOption.BACKDROP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                    ) {
                        NierikaConnectedButtonGroup(
                            items = CanvasSubOption.entries,
                            selectedItem = adaptiveState.activeCanvasOption,
                            onItemSelected = { next ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                adaptiveState.activeCanvasOption = next
                            },
                            labelProvider = { context.getString(it.labelResId) },
                            iconProvider = { it.iconRes },
                            unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                            unselectedContentColor = tokens.colors.onSurfaceVariant,
                            modifier = if (hasRightDetail) {
                                Modifier
                                    .width(276.dp)
                                    .height(tokens.button.minHeight)
                            } else {
                                Modifier
                                    .weight(1f)
                                    .height(tokens.button.minHeight)
                            }
                        )
                        AnimatedVisibility(
                            visible = hasRightDetail,
                            enter = expandHorizontally(MaterialTheme.nierikaMotionScheme.fastSpatialSpec()),
                            exit = shrinkHorizontally(MaterialTheme.nierikaMotionScheme.fastEffectsSpec()),
                            modifier = Modifier
                                .weight(1f)
                                .clipToBounds()
                        ) {
                            when (adaptiveState.activeCanvasOption) {
                                CanvasSubOption.DEVICE -> {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        DeviceFrameTypeRow(
                                            selectedType = uiState.deviceFrameType,
                                            onSelectType = viewModel::setDeviceFrameType,
                                            modifier = Modifier.width(268.dp)
                                        )
                                        if (uiState.deviceFrameType != DeviceFrameType.NONE) {
                                            DeviceFrameOptionsRow(
                                                orientation = uiState.deviceFrameOrientation,
                                                fitMode = uiState.deviceFrameFitMode,
                                                finish = uiState.deviceFrameFinish,
                                                onToggleOrientation = viewModel::toggleDeviceFrameOrientation,
                                                onToggleFitMode = viewModel::toggleDeviceFrameFitMode,
                                                onSelectFinish = viewModel::setDeviceFrameFinish
                                            )
                                        }
                                    }
                                }

                                CanvasSubOption.BACKDROP -> {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CanvasBackdropSelectorRow(
                                            selectedMode = uiState.canvasBgMode,
                                            onSelectMode = viewModel::setCanvasBgMode,
                                            modifier = Modifier.width(268.dp)
                                        )
                                        if (uiState.canvasBgMode == CanvasBackgroundMode.SOLID) {
                                            solidColorPalette.forEach { color ->
                                                key(color.value) {
                                                    SlimColorSwatch(
                                                        color = color,
                                                        isSelected = uiState.canvasSolidColor == color,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            viewModel.setCanvasSolidColor(color)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                CanvasSubOption.AXIS_X,
                                CanvasSubOption.AXIS_Y -> Unit
                            }
                        }
                    }
                }

                EditorTool.MARKUP -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                    ) {
                        NierikaConnectedButtonGroup(
                            items = MarkupSubTool.entries,
                            selectedItem = uiState.markupSubTool,
                            onItemSelected = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.setMarkupSubTool(it)
                            },
                            labelProvider = { sub ->
                                when (sub) {
                                    MarkupSubTool.DRAW -> context.getString(R.string.editor_tool_draw)
                                    MarkupSubTool.TEXT -> context.getString(R.string.editor_tool_text)
                                }
                            },
                            iconProvider = { it.icon },
                            unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                            unselectedContentColor = tokens.colors.onSurfaceVariant,
                            modifier = Modifier
                                .width(196.dp)
                                .height(tokens.button.minHeight)
                        )

                        NierikaHorizontalAnimatedContent(
                            targetState = uiState.markupSubTool,
                            isForward = { initial, target -> target.ordinal >= initial.ordinal },
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            label = "slimMarkupBottomSubAnim"
                        ) { subTool ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                when (subTool) {
                                    MarkupSubTool.DRAW -> {
                                        val activeBrush = if (uiState.isVideo && uiState.brushMode == DrawBrushMode.PIXELATE) {
                                            DrawBrushMode.PEN
                                        } else {
                                            uiState.brushMode
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                                        ) {
                                            SlimCircularActionButton(
                                                iconRes = NierikaIcons.Brush,
                                                tooltipText = stringResource(R.string.draw_tool_brush),
                                                isPrimary = activeBrush == DrawBrushMode.PEN,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.setBrushMode(DrawBrushMode.PEN)
                                                }
                                            )
                                            if (!uiState.isVideo) {
                                                SlimCircularActionButton(
                                                    iconRes = NierikaIcons.BlurOn,
                                                    tooltipText = stringResource(R.string.draw_tool_pixelate),
                                                    isPrimary = activeBrush == DrawBrushMode.PIXELATE,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        viewModel.setBrushMode(DrawBrushMode.PIXELATE)
                                                    }
                                                )
                                            }
                                            SlimCircularActionButton(
                                                iconRes = NierikaIcons.AutoFixHigh,
                                                tooltipText = stringResource(R.string.draw_tool_eraser),
                                                isDestructive = activeBrush == DrawBrushMode.ERASER,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.setBrushMode(DrawBrushMode.ERASER)
                                                }
                                            )
                                            drawColorPalette.forEach { color ->
                                                key(color.value) {
                                                    SlimColorSwatch(
                                                        color = color,
                                                        isSelected = activeBrush == DrawBrushMode.PEN && uiState.brushColor == color,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            viewModel.setBrushColor(color)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    MarkupSubTool.TEXT -> {
                                        TextToolbar(
                                            textStickers = uiState.textStickers,
                                            onAddNewTextClick = onOpenNewTextDialog,
                                            onEditTextSticker = onEditTextSticker,
                                            onDeleteTextSticker = viewModel::removeTextSticker
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

/**
 * Inspector lateral sin submenus para Tablet y Monitor reutilizando los mismos componentes del editor
 * apilados en columna desplazable mientras el Timeline de video corre abajo de extremo a extremo.
 */
@Composable
fun EditorWideInspectorPane(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    onOpenNewTextDialog: () -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    var isCustomRatioDialogVisible by remember { mutableStateOf(false) }

    if (isCustomRatioDialogVisible) {
        CustomAspectRatioDialog(
            initialPair = uiState.customAspectRatioPair,
            onDismiss = { isCustomRatioDialogVisible = false },
            onConfirm = { pair ->
                isCustomRatioDialogVisible = false
                viewModel.setCustomAspectRatio(pair)
            }
        )
    }

    NierikaVerticalAnimatedContent(
        targetState = uiState.activeTool,
        isForward = { initial, target -> target.ordinal >= initial.ordinal },
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
        label = "wideInspectorToolAnim"
    ) { tool ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(tokens.spacing.mediumGap),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
        ) {
            when (tool) {
            EditorTool.EDIT -> {
                VideoVolumeToolbar(
                    volume = uiState.videoVolume,
                    isMuted = uiState.isVideoMuted,
                    onVolumeChange = viewModel::setVideoVolume,
                    onMuteToggle = viewModel::setVideoMuted,
                    onGestureStart = viewModel::saveHistoryCheckpoint
                )
                VideoSpeedToolbar(
                    speed = uiState.videoSpeed,
                    onSpeedChange = viewModel::setVideoSpeed
                )
            }

            EditorTool.CROP -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.editor.connectedGap)
                ) {
                    SlimCircularActionButton(
                        iconRes = NierikaIcons.RotateRight,
                        tooltipText = stringResource(R.string.action_rotate),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.rotate90Degrees()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SlimCircularActionButton(
                        iconRes = NierikaIcons.Flip,
                        tooltipText = stringResource(R.string.action_flip_horizontal),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleFlipHorizontal()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SlimCircularActionButton(
                        iconRes = NierikaIcons.SwapVert,
                        tooltipText = stringResource(R.string.action_flip_vertical),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleFlipVertical()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Grid(
                    config = {
                        repeat(3) { column(1.fr) }
                        flow = GridFlow.Row
                        gap(tokens.spacing.inlineGap)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CropAspectRatio.entries.forEach { ratio ->
                        key(ratio) {
                            val isSelected = uiState.selectedAspectRatio == ratio
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(tokens.button.minHeight)
                                    .clip(if (isSelected) tokens.shapes.pill else tokens.shapes.medium)
                                    .clickable(role = Role.RadioButton) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (ratio == CropAspectRatio.OTHER) {
                                            isCustomRatioDialogVisible = true
                                        } else {
                                            viewModel.setAspectRatio(ratio)
                                        }
                                    }
                                    .background(if (isSelected) tokens.colors.primary else tokens.colors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(ratio.labelResId),
                                    style = tokens.editor.compactLabelStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) tokens.colors.onPrimary else tokens.colors.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            EditorTool.ADJUST -> {
                AdjustmentOption.entries.forEach { opt ->
                    key(opt) {
                        val value = adjustmentValueFor(
                            option = opt,
                            brightness = uiState.brightness,
                            contrast = uiState.contrast,
                            saturation = uiState.saturation,
                            highlights = uiState.highlights,
                            shadows = uiState.shadows,
                            temperature = uiState.temperature
                        )
                        val deltaPercent = ((value - opt.defaultValue) * 100f).roundToInt()
                        EditorExpressiveSlider(
                            label = stringResource(opt.titleResId),
                            formattedValue = if (deltaPercent > 0) "+$deltaPercent" else deltaPercent.toString(),
                            value = value,
                            onValueChange = { v -> applyAdjustmentValue(viewModel, opt, v) },
                            valueRange = opt.valueRange,
                            originValue = opt.defaultValue,
                            isCentered = true,
                            onGestureStart = viewModel::saveHistoryCheckpoint,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (uiState.hasColorAdjustments) {
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.resetAdjustments()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = stringResource(R.string.adjust_reset_all),
                            style = tokens.typography.label,
                            color = tokens.colors.primary
                        )
                    }
                }
            }

            EditorTool.CANVAS -> {
                DeviceFrameTypeRow(
                    selectedType = uiState.deviceFrameType,
                    onSelectType = viewModel::setDeviceFrameType,
                    modifier = Modifier.fillMaxWidth()
                )
                AnimatedVisibility(visible = uiState.deviceFrameType != DeviceFrameType.NONE) {
                    DeviceFrameOptionsRow(
                        orientation = uiState.deviceFrameOrientation,
                        fitMode = uiState.deviceFrameFitMode,
                        finish = uiState.deviceFrameFinish,
                        onToggleOrientation = viewModel::toggleDeviceFrameOrientation,
                        onToggleFitMode = viewModel::toggleDeviceFrameFitMode,
                        onSelectFinish = viewModel::setDeviceFrameFinish
                    )
                }
                CanvasBackdropSelectorRow(
                    selectedMode = uiState.canvasBgMode,
                    onSelectMode = viewModel::setCanvasBgMode,
                    modifier = Modifier.fillMaxWidth()
                )
                EditorExpressiveSlider(
                    label = stringResource(R.string.canvas_axis_x),
                    formattedValue = "${(uiState.canvasPaddingX * 100).roundToInt()}%",
                    value = uiState.canvasPaddingX,
                    onValueChange = viewModel::setCanvasPaddingX,
                    valueRange = 0f..1f,
                    onGestureStart = viewModel::saveHistoryCheckpoint,
                    modifier = Modifier.fillMaxWidth()
                )
                EditorExpressiveSlider(
                    label = stringResource(R.string.canvas_axis_y),
                    formattedValue = "${(uiState.canvasPaddingY * 100).roundToInt()}%",
                    value = uiState.canvasPaddingY,
                    onValueChange = viewModel::setCanvasPaddingY,
                    valueRange = 0f..1f,
                    onGestureStart = viewModel::saveHistoryCheckpoint,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.canvasBgMode == CanvasBackgroundMode.BLUR) {
                    EditorExpressiveSlider(
                        label = stringResource(R.string.canvas_blur_radius),
                        formattedValue = "${uiState.canvasBlurRadius.roundToInt()} px",
                        value = uiState.canvasBlurRadius,
                        onValueChange = viewModel::setCanvasBlurRadius,
                        valueRange = 1f..50f,
                        onGestureStart = viewModel::saveHistoryCheckpoint,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (uiState.canvasBgMode == CanvasBackgroundMode.SOLID) {
                    Grid(
                        config = {
                            repeat(5) { column(1.fr) }
                            flow = GridFlow.Row
                            gap(tokens.spacing.inlineGap)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        solidColorPalette.forEach { color ->
                            key(color.value) {
                                SlimColorSwatch(
                                    color = color,
                                    isSelected = uiState.canvasSolidColor == color,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.setCanvasSolidColor(color)
                                    }
                                )
                            }
                        }
                    }
                }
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

private data class CanvasSliderSpec(
    val labelResId: Int,
    val formatted: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val setter: (Float) -> Unit
)

private fun applyAdjustmentValue(viewModel: EditorViewModel, option: AdjustmentOption, value: Float) {
    when (option) {
        AdjustmentOption.BRIGHTNESS -> viewModel.setBrightness(value)
        AdjustmentOption.CONTRAST -> viewModel.setContrast(value)
        AdjustmentOption.SATURATION -> viewModel.setSaturation(value)
        AdjustmentOption.HIGHLIGHTS -> viewModel.setHighlights(value)
        AdjustmentOption.SHADOWS -> viewModel.setShadows(value)
        AdjustmentOption.TEMPERATURE -> viewModel.setTemperature(value)
    }
}

@Composable
private fun SlimCircularActionButton(
    @DrawableRes iconRes: Int,
    tooltipText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = false,
    isDestructive: Boolean = false
) {
    val tokens = MaterialTheme.tokens
    val bgColor = when {
        !enabled -> tokens.colors.surfaceContainerHigh.copy(alpha = 0.45f)
        isDestructive -> tokens.colors.errorContainer
        isPrimary -> tokens.colors.primaryContainer
        else -> tokens.colors.surfaceContainerHigh
    }
    val fgColor = when {
        !enabled -> tokens.colors.onSurfaceVariant.copy(alpha = 0.38f)
        isDestructive -> tokens.colors.onErrorContainer
        isPrimary -> tokens.colors.onPrimaryContainer
        else -> tokens.colors.onSurface
    }
    NierikaPlainTooltipBox(tooltipText = tooltipText) {
        Box(
            modifier = modifier
                .size(tokens.button.minHeight)
                .clip(tokens.shapes.pill)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = tooltipText,
                tint = fgColor,
                modifier = Modifier.size(tokens.editor.iconSizeStandard)
            )
        }
    }
}

@Composable
private fun VerticalConnectedIconButton(
    @DrawableRes iconRes: Int,
    tooltipText: String,
    position: Int,
    totalCount: Int,
    onClick: () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val outerPercent = animateIntAsState(
        targetValue = if (isPressed) 32 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "vertConnOuter"
    )
    val innerPercent = animateIntAsState(
        targetValue = if (isPressed) 10 else 18,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "vertConnInner"
    )
    val shape = remember(position, totalCount, outerPercent, innerPercent) {
        val outer = percentCornerSize(outerPercent)
        val inner = percentCornerSize(innerPercent)
        when (position) {
            0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
            totalCount - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
            else -> RoundedCornerShape(inner)
        }
    }

    NierikaPlainTooltipBox(tooltipText = tooltipText) {
        Box(
            modifier = Modifier
                .size(tokens.button.minHeight)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
                .background(tokens.colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = tooltipText,
                tint = tokens.colors.onSurface,
                modifier = Modifier.size(tokens.editor.iconSizeStandard)
            )
        }
    }
}

@Composable
private fun SlimColorSwatch(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val tickColor = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = Modifier
            .size(tokens.button.minHeight)
            .clip(tokens.shapes.pill)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) 32.dp else 26.dp)
                .clip(tokens.shapes.pill)
                .background(color)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) tokens.colors.primary else tokens.colors.outlineVariant,
                    shape = tokens.shapes.pill
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(NierikaIcons.Check),
                    contentDescription = null,
                    tint = tickColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
