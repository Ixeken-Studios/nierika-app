package com.ixeken.nierika.feature.editor

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.ExoPlayer
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.components.EditorAdaptiveToolState
import com.ixeken.nierika.feature.editor.components.EditorFloatingToolbar
import com.ixeken.nierika.feature.editor.components.EditorLayoutTier
import com.ixeken.nierika.feature.editor.components.EditorMediaStage
import com.ixeken.nierika.feature.editor.components.EditorOverlays
import com.ixeken.nierika.feature.editor.components.EditorRailMode
import com.ixeken.nierika.feature.editor.components.EditorSlimBottomStrip
import com.ixeken.nierika.feature.editor.components.EditorSlimRightEdge
import com.ixeken.nierika.feature.editor.components.EditorToolPanelHost
import com.ixeken.nierika.feature.editor.components.EditorTopBar
import com.ixeken.nierika.feature.editor.components.EditorWideInspectorPane
import com.ixeken.nierika.feature.editor.components.VideoTimelineTrimmer
import com.ixeken.nierika.feature.editor.components.formatDurationMs
import com.ixeken.nierika.feature.editor.components.resolveEditorLayoutTier
import com.ixeken.nierika.feature.editor.model.EditorTool
import com.ixeken.nierika.feature.editor.model.TextStickerData

/**
 * Orquestador principal adaptativo del editor Studio Canvas M3 Expressive para fotografia y video.
 * Soporta cuatro niveles de ventana - telefono vertical, telefono horizontal y plegables, tablet
 * y monitor de escritorio - preservando `movableMediaStage` sin reiniciar `ExoPlayer` al rotar.
 */
@Composable
fun EditorScreen(
    mediaUri: String,
    isVideo: Boolean = false,
    onDismiss: () -> Unit,
    onSaveSuccess: (String) -> Unit = {},
    viewModel: EditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filmstripThumbnails by viewModel.filmstripThumbnails.collectAsStateWithLifecycle()
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val view = LocalView.current

    val isLightBackground = tokens.colors.background.luminance() > 0.5f
    DisposableEffect(view, isLightBackground) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = isLightBackground
        onDispose {
            if (previousLightStatusBars != null) {
                controller.isAppearanceLightStatusBars = previousLightStatusBars
            }
        }
    }

    DisposableEffect(mediaUri, isVideo) {
        viewModel.setMediaUri(mediaUri, isVideo)
        onDispose {
            viewModel.resetAllEditorState()
        }
    }

    LaunchedEffect(uiState.isVideo, uiState.mediaUri, uiState.videoDurationMs) {
        if (uiState.isVideo && uiState.videoDurationMs > 0L) {
            viewModel.ensureFilmstripLoaded(context, uiState.mediaUri, uiState.videoDurationMs)
        }
    }

    var showDiscardConfirmationDialog by remember { mutableStateOf(false) }
    var isVideoPlaying by rememberSaveable { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, uiState.isVideo) {
        val observer = LifecycleEventObserver { _, event ->
            if (uiState.isVideo && (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP)) {
                isVideoPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    var isTimelineScrubbing by remember { mutableStateOf(false) }
    var wasPlayingBeforeScrub by remember { mutableStateOf(false) }
    var currentPositionMs by rememberSaveable { mutableLongStateOf(0L) }
    var videoPlayerRef by remember { mutableStateOf<ExoPlayer?>(null) }
    var isTextEditorDialogVisible by remember { mutableStateOf(false) }
    var editingTextSticker by remember { mutableStateOf<TextStickerData?>(null) }
    var isGifOptionsSheetVisible by remember { mutableStateOf(false) }
    var pendingPhotoCropBounds by remember { mutableStateOf<Rect?>(null) }
    var pendingVideoCropBounds by remember { mutableStateOf<Rect?>(null) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    val adaptiveState = remember { EditorAdaptiveToolState() }

    fun commitPendingCropIfNeeded() {
        if (uiState.activeTool != EditorTool.CROP) return
        if (uiState.isVideo) {
            if (pendingVideoCropBounds != uiState.videoCropBounds) {
                viewModel.setVideoCropBounds(pendingVideoCropBounds)
            }
        } else {
            if (pendingPhotoCropBounds != uiState.photoCropBounds) {
                viewModel.setPhotoCropBounds(pendingPhotoCropBounds)
            }
        }
    }

    val handleExit: () -> Unit = {
        commitPendingCropIfNeeded()
        if (viewModel.hasUnsavedChanges) {
            showDiscardConfirmationDialog = true
        } else {
            onDismiss()
        }
    }

    BackHandler { handleExit() }

    val handleSaveClick: () -> Unit = {
        commitPendingCropIfNeeded()
        if (uiState.isVideo) {
            isVideoPlaying = false
            viewModel.exportVideo(
                context = context,
                onSaveSuccess = onSaveSuccess,
                onSaveError = { errorMsg ->
                    Toast.makeText(
                        context,
                        "${context.getString(R.string.video_export_error)}: $errorMsg",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        } else {
            viewModel.saveEditedImage(
                context = context,
                onSaveSuccess = onSaveSuccess,
                onSaveError = { errorMsg ->
                    Toast.makeText(
                        context,
                        "${context.getString(R.string.image_export_error)}: $errorMsg",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    val handleSelectTool: (EditorTool) -> Unit = { nextTool ->
        if (uiState.activeTool == EditorTool.CROP && nextTool != EditorTool.CROP) {
            commitPendingCropIfNeeded()
        }
        viewModel.setActiveTool(nextTool)
    }

    val onSeekVideo: (Long) -> Unit = { pos ->
        currentPositionMs = pos
        videoPlayerRef?.seekTo(pos)
    }

    val onScrubStart: (Boolean) -> Unit = { isTrimHandle ->
        wasPlayingBeforeScrub = isVideoPlaying
        isTimelineScrubbing = true
        videoPlayerRef?.pause()
        if (isTrimHandle) isVideoPlaying = false
    }

    val onScrubEnd: (Boolean) -> Unit = { isTrimHandle ->
        videoPlayerRef?.seekTo(currentPositionMs)
        isTimelineScrubbing = false
        if (!isTrimHandle && wasPlayingBeforeScrub) {
            isVideoPlaying = true
        }
    }

    val movableMediaStage = remember {
        movableContentOf<Modifier, Boolean> { stageModifier, showBottomPos ->
            EditorMediaStage(
                mediaUri = mediaUri,
                uiState = uiState,
                viewModel = viewModel,
                isVideoPlaying = isVideoPlaying,
                onToggleVideoPlayPause = { isVideoPlaying = !isVideoPlaying },
                currentPositionMsProvider = { currentPositionMs },
                isTimelineScrubbing = isTimelineScrubbing,
                isComparingOriginal = isComparingOriginal,
                onPlayerReady = { videoPlayerRef = it },
                onPositionDiscovered = { currentPositionMs = it },
                onPhotoCropBoundsChanged = { pendingPhotoCropBounds = it },
                onVideoCropBoundsChanged = { pendingVideoCropBounds = it },
                onEditTextSticker = {
                    editingTextSticker = it
                    isTextEditorDialogVisible = true
                },
                showBottomPositionLabel = showBottomPos,
                modifier = stageModifier
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || isTextEditorDialogVisible) return@onPreviewKeyEvent false
                when {
                    event.key == Key.Spacebar && uiState.isVideo -> {
                        isVideoPlaying = !isVideoPlaying
                        true
                    }
                    event.isCtrlPressed && event.isShiftPressed && event.key == Key.Z -> {
                        if (uiState.canRedo) viewModel.redo()
                        true
                    }
                    event.isCtrlPressed && event.key == Key.Z -> {
                        if (uiState.canUndo) viewModel.undo()
                        true
                    }
                    event.isCtrlPressed && event.key == Key.S -> {
                        if (!uiState.isLoading && !uiState.isExportingVideo) handleSaveClick()
                        true
                    }
                    else -> false
                }
            }
    ) {
        val layoutTier = resolveEditorLayoutTier(maxWidth, maxHeight)
        val isCompactHeight = maxHeight < 480.dp
        val showHeaderPosition = uiState.isVideo && (isCompactHeight || layoutTier == EditorLayoutTier.EXPANDED_TABLET || layoutTier == EditorLayoutTier.LARGE_DESKTOP)
        val centerStatusProvider: (() -> String)? = if (showHeaderPosition && uiState.videoDurationMs > 0L) {
            { "${formatDurationMs(currentPositionMs)} / ${formatDurationMs(uiState.videoDurationMs)}" }
        } else {
            null
        }

        Column(modifier = Modifier.fillMaxSize()) {
            EditorTopBar(
                isVideo = uiState.isVideo,
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                hasUnsavedChanges = viewModel.hasUnsavedChanges,
                isComparingOriginal = isComparingOriginal,
                isBusy = uiState.isLoading || uiState.isExportingVideo,
                onCloseClick = handleExit,
                onUndoClick = {
                    pendingPhotoCropBounds = null
                    pendingVideoCropBounds = null
                    viewModel.undo()
                },
                onRedoClick = {
                    pendingPhotoCropBounds = null
                    pendingVideoCropBounds = null
                    viewModel.redo()
                },
                onCompareChange = { isComparingOriginal = it },
                onResetClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pendingPhotoCropBounds = null
                    pendingVideoCropBounds = null
                    currentPositionMs = 0L
                    videoPlayerRef?.seekTo(0L)
                    viewModel.resetAllEditorState()
                },
                onSaveClick = handleSaveClick,
                onExportGifClick = {
                    commitPendingCropIfNeeded()
                    isVideoPlaying = false
                    isGifOptionsSheetVisible = true
                },
                onCaptureFrameClick = {
                    commitPendingCropIfNeeded()
                    isVideoPlaying = false
                    viewModel.captureVideoFrame(
                        context = context,
                        positionMs = currentPositionMs,
                        onCaptured = {
                            Toast.makeText(
                                context,
                                context.getString(R.string.editor_capture_frame_saved),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onCaptureError = { err ->
                            Toast.makeText(
                                context,
                                "${context.getString(R.string.editor_capture_frame_error)}: $err",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                },
                isCompactHeight = isCompactHeight,
                centerStatusProvider = centerStatusProvider
            )

            when (layoutTier) {
                EditorLayoutTier.COMPACT_PORTRAIT -> {
                    movableMediaStage(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        true
                    )

                    EditorToolPanelHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        filmstripThumbnails = filmstripThumbnails,
                        currentPositionMsProvider = { currentPositionMs },
                        onSeekVideoTo = onSeekVideo,
                        onScrubStart = onScrubStart,
                        onScrubEnd = onScrubEnd,
                        onOpenNewTextDialog = {
                            editingTextSticker = null
                            isTextEditorDialogVisible = true
                        },
                        onEditTextSticker = { sticker ->
                            editingTextSticker = sticker
                            isTextEditorDialogVisible = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    EditorFloatingToolbar(
                        activeTool = uiState.activeTool,
                        onSelectTool = handleSelectTool,
                        isVideo = uiState.isVideo,
                        railMode = EditorRailMode.BOTTOM_PILL,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                EditorLayoutTier.SLIM_EDGE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .displayCutoutPadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorFloatingToolbar(
                            activeTool = uiState.activeTool,
                            onSelectTool = handleSelectTool,
                            isVideo = uiState.isVideo,
                            railMode = EditorRailMode.VERTICAL_FLOATING
                        )

                        movableMediaStage(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            !showHeaderPosition
                        )

                        EditorSlimRightEdge(
                            uiState = uiState,
                            viewModel = viewModel,
                            adaptiveState = adaptiveState,
                            onOpenNewTextDialog = {
                                editingTextSticker = null
                                isTextEditorDialogVisible = true
                            }
                        )
                    }

                    EditorSlimBottomStrip(
                        uiState = uiState,
                        viewModel = viewModel,
                        adaptiveState = adaptiveState,
                        filmstripThumbnails = filmstripThumbnails,
                        currentPositionMsProvider = { currentPositionMs },
                        onSeekVideoTo = onSeekVideo,
                        onScrubStart = onScrubStart,
                        onScrubEnd = onScrubEnd,
                        onOpenNewTextDialog = {
                            editingTextSticker = null
                            isTextEditorDialogVisible = true
                        },
                        onEditTextSticker = { sticker ->
                            editingTextSticker = sticker
                            isTextEditorDialogVisible = true
                        }
                    )
                }

                EditorLayoutTier.EXPANDED_TABLET,
                EditorLayoutTier.LARGE_DESKTOP -> {
                    val isDesktop = layoutTier == EditorLayoutTier.LARGE_DESKTOP
                    val inspectorWidth = if (isDesktop) {
                        tokens.editor.inspectorDesktopWidth
                    } else {
                        tokens.editor.inspectorTabletWidth
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .navigationBarsPadding()
                            .displayCutoutPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                    ) {
                        EditorFloatingToolbar(
                            activeTool = uiState.activeTool,
                            onSelectTool = handleSelectTool,
                            isVideo = uiState.isVideo,
                            railMode = if (isDesktop) EditorRailMode.VERTICAL_EXPANDED else EditorRailMode.VERTICAL_LABELED
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                        ) {
                            movableMediaStage(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                false
                            )

                            if (uiState.isVideo) {
                                VideoTimelineTrimmer(
                                    thumbnails = filmstripThumbnails,
                                    durationMs = uiState.videoDurationMs,
                                    trimStartMs = uiState.trimStartMs,
                                    trimEndMs = uiState.trimEndMs,
                                    currentPositionMsProvider = { currentPositionMs },
                                    onTrimRangeChange = viewModel::setTrimRange,
                                    onSeekTo = onSeekVideo,
                                    onScrubStart = { isTrimHandle ->
                                        if (isTrimHandle) viewModel.saveHistoryCheckpoint()
                                        onScrubStart(isTrimHandle)
                                    },
                                    onScrubEnd = onScrubEnd,
                                    isCompact = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = tokens.spacing.mediumGap, vertical = tokens.spacing.inlineGap)
                                )
                            }
                        }

                        Surface(
                            shape = tokens.shapes.large,
                            color = tokens.colors.surfaceContainerLow,
                            modifier = Modifier
                                .padding(end = tokens.spacing.screenPadding, bottom = tokens.spacing.elementGap)
                                .width(inspectorWidth)
                                .fillMaxHeight()
                        ) {
                            EditorWideInspectorPane(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenNewTextDialog = {
                                    editingTextSticker = null
                                    isTextEditorDialogVisible = true
                                },
                                onEditTextSticker = { sticker ->
                                    editingTextSticker = sticker
                                    isTextEditorDialogVisible = true
                                }
                            )
                        }
                    }
                }
            }
        }

        EditorOverlays(
            isTextEditorDialogVisible = isTextEditorDialogVisible,
            editingTextSticker = editingTextSticker,
            onDismissTextEditor = {
                isTextEditorDialogVisible = false
                editingTextSticker = null
            },
            onConfirmTextSticker = { sticker ->
                viewModel.addOrUpdateTextSticker(sticker)
                isTextEditorDialogVisible = false
                editingTextSticker = null
            },
            activeExportKind = uiState.activeExportKind,
            exportProgress = uiState.exportProgress,
            onCancelVideoExport = viewModel::cancelVideoExport,
            isGifOptionsSheetVisible = isGifOptionsSheetVisible,
            videoDurationMs = uiState.videoDurationMs,
            trimStartMs = uiState.trimStartMs,
            trimEndMs = uiState.trimEndMs,
            currentPositionMs = currentPositionMs,
            onDismissGifSheet = { isGifOptionsSheetVisible = false },
            onConfirmGifExport = { gifConfig ->
                isGifOptionsSheetVisible = false
                viewModel.exportVideoAsGif(
                    context = context,
                    config = gifConfig,
                    onSaveSuccess = onSaveSuccess,
                    onSaveError = { errorMsg ->
                        Toast.makeText(
                            context,
                            "${context.getString(R.string.editor_export_gif_error)}: $errorMsg",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            },
            showDiscardDialog = showDiscardConfirmationDialog,
            onDismissDiscardDialog = { showDiscardConfirmationDialog = false },
            onConfirmDiscard = {
                showDiscardConfirmationDialog = false
                viewModel.resetAllEditorState()
                onDismiss()
            }
        )
    }
}
