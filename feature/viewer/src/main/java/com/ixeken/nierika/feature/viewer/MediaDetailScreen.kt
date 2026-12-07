package com.ixeken.nierika.feature.viewer

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.activity.compose.BackHandler
import com.ixeken.nierika.core.designsystem.util.rememberPredictiveBackProgress
import kotlin.math.max
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.util.LocalMediaTransitionTracker
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.feature.viewer.components.AutoHideControlsEffect
import com.ixeken.nierika.feature.viewer.components.ManageSystemBarsVisibility
import com.ixeken.nierika.feature.viewer.components.MediaViewerControlsOverlay
import com.ixeken.nierika.feature.viewer.components.MediaViewerGestureContainer
import com.ixeken.nierika.feature.viewer.components.MediaViewerOverlays
import com.ixeken.nierika.feature.viewer.components.rememberFormattedDateLines
import com.ixeken.nierika.feature.viewer.components.rememberMediaViewerOperations
import com.ixeken.nierika.feature.viewer.components.rememberMediaViewerScreenState
import com.ixeken.nierika.feature.viewer.components.rememberPipModeState
import com.ixeken.nierika.feature.viewer.components.rememberVideoPlaybackState
import kotlinx.coroutines.launch

/**
 * Pantalla inmersiva de visualización de fotos y videos en negro puro (#000000).
 * Integra gestos espaciales táctiles, controles flotantes desacoplados y gestión
 * optimista de eliminación en memoria para feedback instantáneo de 0ms.
 */
@Composable
fun MediaDetailScreen(
    items: List<MediaItem>,
    initialIndex: Int,
    onBackClick: () -> Unit,
    onDeleteConfirm: (MediaItem, onAccepted: () -> Unit) -> Unit = { _, onAccepted -> onAccepted() },
    onDeletePermanentlyConfirm: (MediaItem, onAccepted: () -> Unit) -> Unit = { _, onAccepted -> onAccepted() },
    onRestoreConfirm: (MediaItem, onAccepted: () -> Unit) -> Unit = { _, onAccepted -> onAccepted() },
    onToggleFavorite: (MediaItem) -> Unit = {},
    onDuplicateClick: (MediaItem, (String?) -> Unit) -> Unit = { _, _ -> },
    onEditClick: (MediaItem) -> Unit = {},
    onEditSuccess: (String) -> Unit = {},
    onRefreshSilent: () -> Unit = {},
    onPageChange: (Int, MediaItem) -> Unit = { _, _ -> },
    customAlbums: List<Album> = emptyList(),
    onCreateAlbumClick: (MediaItem) -> Unit = {},
    onAddToAlbumClick: (MediaItem, Album) -> Unit = { _, _ -> },
    onRemoveFromAlbumClick: ((MediaItem, onAccepted: () -> Unit) -> Unit)? = null,
    isInTrash: Boolean = false,
    isInVault: Boolean = false,
    onRestoreFromVaultClick: ((MediaItem, onAccepted: () -> Unit) -> Unit)? = null,
    onPickMedia: ((MediaItem) -> Unit)? = null,
    viewerViewModel: MediaViewerViewModel = hiltViewModel(),
    isTransitionRunning: Boolean = false,
    isPlaybackPaused: Boolean = false,
    cellMorphProgressProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onBackClick() }
        return
    }

    val locallyDismissedIds = remember { mutableStateListOf<Long>() }
    val activeItems = remember(items, locallyDismissedIds.toList()) {
        if (locallyDismissedIds.isEmpty()) items else items.filter { it.id !in locallyDismissedIds }
    }

    LaunchedEffect(items) {
        if (locallyDismissedIds.isNotEmpty()) {
            locallyDismissedIds.removeAll { id -> items.none { it.id == id } }
        }
    }

    LaunchedEffect(activeItems.isEmpty()) {
        if (activeItems.isEmpty()) onBackClick()
    }
    if (activeItems.isEmpty()) return

    val operations = rememberMediaViewerOperations(onRefreshSilent = onRefreshSilent, onEditSuccess = onEditSuccess)
    val screenState = rememberMediaViewerScreenState()
    val videoPlaybackState = rememberVideoPlaybackState()
    val transitionTracker = LocalMediaTransitionTracker.current

    DisposableEffect(transitionTracker) {
        onDispose {
            transitionTracker.releaseHiddenKey()
        }
    }

    val userPreferences by viewerViewModel.userPreferences.collectAsStateWithLifecycle()
    val isThumbnailCarouselEnabled = userPreferences.isThumbnailCarouselEnabled
    val isDeleteConfirmationEnabled = userPreferences.isDeleteConfirmationEnabled
    var isVideoMutedOverride by remember { mutableStateOf<Boolean?>(null) }
    val isVideoMuted = isVideoMutedOverride ?: userPreferences.isVideoMuted
    val playerSliderStyle = userPreferences.playerSliderStyle

    LaunchedEffect(userPreferences.isVideoMuted) {
        isVideoMutedOverride = null
    }

    val handleToggleMute: (Boolean) -> Unit = remember(viewerViewModel) {
        { muted ->
            isVideoMutedOverride = muted
            viewerViewModel.setVideoMuted(muted)
        }
    }

    val safeInitialIndex = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val targetInitialId = items.getOrNull(safeInitialIndex)?.id
    val pagerState = rememberPagerState(initialPage = safeInitialIndex) { activeItems.size }
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val coroutineScope = rememberCoroutineScope()

    var currentMediaId by remember { mutableStateOf<Long?>(targetInitialId) }

    LaunchedEffect(targetInitialId) {
        val targetId = targetInitialId ?: return@LaunchedEffect
        if (targetId != currentMediaId) {
            val match = activeItems.indexOfFirst { it.id == targetId }
            if (match != -1 && match != pagerState.currentPage) pagerState.scrollToPage(match)
            currentMediaId = targetId
        }
    }

    LaunchedEffect(pagerState.currentPage, activeItems) {
        val current = activeItems.getOrNull(pagerState.currentPage) ?: activeItems.lastOrNull()
        if (current != null) {
            currentMediaId = current.id
            val resolvedPage = activeItems.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
            onPageChange(resolvedPage, current)
        }
    }

    LaunchedEffect(activeItems) {
        val idToFind = currentMediaId ?: return@LaunchedEffect
        val match = activeItems.indexOfFirst { it.id == idToFind }
        if (match != -1 && match != pagerState.currentPage) pagerState.scrollToPage(match)
    }

    LaunchedEffect(activeItems, operations.targetMediaUriToFocus) {
        val targetUri = operations.targetMediaUriToFocus ?: return@LaunchedEffect
        val match = activeItems.indexOfFirst { it.uri == targetUri }
        if (match != -1) {
            pagerState.animateScrollToPage(page = match, animationSpec = motionScheme.defaultSpatialSpec())
            operations.targetMediaUriToFocus = null
        }
    }

    val currentItem = activeItems.getOrNull(pagerState.currentPage) ?: activeItems.firstOrNull() ?: items.first()
    val resolvedCurrentItem = operations.resolveItemWithOverrides(currentItem)

    LaunchedEffect(currentItem.id) {
        operations.cancelOcr()
    }

    val currentActivity = remember(screenState.context) {
        var ctx = screenState.context
        while (ctx is android.content.ContextWrapper) {
            if (ctx is Activity) return@remember ctx
            ctx = ctx.baseContext
        }
        operations.activity
    }
    var hasOrientationOverride by remember { mutableStateOf(false) }

    DisposableEffect(currentActivity) {
        onDispose { currentActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    var isControlsVisible by remember { mutableStateOf(true) }
    var isZoomedIn by remember { mutableStateOf(false) }
    var currentVideoPositionMs by remember { mutableLongStateOf(0L) }
    val isInPipMode = rememberPipModeState(operations.activity)

    val handleDismissViewer: () -> Unit = {
        val act = operations.activity
        if (!isInPipMode && act?.isInPictureInPictureMode != true) {
            onBackClick()
        }
    }

    val isVideo = currentItem.isVideo
    val act = operations.activity
    var isInfoSheetVisible by remember { mutableStateOf(false) }
    var isDeleteSheetVisible by remember { mutableStateOf(false) }
    var isRestoreSheetVisible by remember { mutableStateOf(false) }
    var isRemoveExifSheetVisible by remember { mutableStateOf(false) }
    var isMoreMenuOpen by remember { mutableStateOf(false) }

    val allowAutoPip = !isPlaybackPaused &&
        !operations.isEditingActive &&
        !operations.isOcrActive &&
        !operations.isOcrScanning &&
        !isInfoSheetVisible &&
        !isDeleteSheetVisible &&
        !isRestoreSheetVisible &&
        !isRemoveExifSheetVisible &&
        !isMoreMenuOpen

    val predictiveBackProgress = rememberPredictiveBackProgress(
        enabled = !isInPipMode && act?.isInPictureInPictureMode != true && !operations.isOcrActive && !isPlaybackPaused,
        onGestureStart = {
            if (isVideo && act != null && !act.isFinishing && !act.isDestroyed) {
                try {
                    act.setPictureInPictureParams(
                        PictureInPictureParams.Builder()
                            .setAutoEnterEnabled(false)
                            .build()
                    )
                } catch (_: Throwable) {}
            }
        },
        onGestureCancel = {
            if (isVideo && videoPlaybackState.isPlaying && allowAutoPip && act != null && !act.isFinishing && !act.isDestroyed) {
                try {
                    act.setPictureInPictureParams(
                        PictureInPictureParams.Builder()
                            .setAutoEnterEnabled(true)
                            .build()
                    )
                } catch (_: Throwable) {}
            }
        },
        onBack = {
            if (hasOrientationOverride) {
                hasOrientationOverride = false
                currentActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else {
                handleDismissViewer()
            }
        }
    )

    BackHandler(enabled = operations.isOcrActive) { operations.isOcrActive = false }

    val favoritesMap = remember { mutableStateMapOf<Long, Boolean>() }
    val isFavorite = favoritesMap[currentItem.id] ?: currentItem.isFavorite
    val isItemInTrash = isInTrash || currentItem.isTrash

    var isUserInteracting by remember { mutableStateOf(false) }
    var isSliderScrubbing by remember { mutableStateOf(false) }
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hasActiveInteraction = isUserInteracting ||
        isSliderScrubbing ||
        isMoreMenuOpen ||
        isInfoSheetVisible ||
        isDeleteSheetVisible ||
        isRestoreSheetVisible ||
        isRemoveExifSheetVisible ||
        operations.isOcrActive ||
        operations.isOcrScanning ||
        operations.isEditingActive ||
        isPlaybackPaused ||
        pagerState.isScrollInProgress

    AutoHideControlsEffect(
        isControlsVisible = isControlsVisible,
        isVideo = currentItem.isVideo,
        hasActiveInteraction = hasActiveInteraction,
        lastInteractionTime = lastInteractionTime,
        onHideControls = { isControlsVisible = false }
    )

    val advanceToNextItemOptimistically: (MediaItem) -> Unit = { dismissedItem ->
        val currentIdx = pagerState.currentPage
        if (currentIdx >= activeItems.size - 1) {
            val prevIdx = (activeItems.size - 2).coerceAtLeast(0)
            coroutineScope.launch { pagerState.scrollToPage(prevIdx) }
            activeItems.getOrNull(prevIdx)?.let { currentMediaId = it.id }
        } else {
            activeItems.getOrNull(currentIdx + 1)?.let { currentMediaId = it.id }
        }
        locallyDismissedIds.add(dismissedItem.id)
    }

    val handleDeleteCurrentItem: () -> Unit = {
        val itemToDelete = currentItem
        val onAccepted: () -> Unit = {
            if (activeItems.size <= 1) onBackClick() else advanceToNextItemOptimistically(itemToDelete)
        }
        if (isItemInTrash || isInVault) onDeletePermanentlyConfirm(itemToDelete, onAccepted) else onDeleteConfirm(itemToDelete, onAccepted)
    }

    val handleRestoreCurrentItem: () -> Unit = {
        val itemToRestore = currentItem
        val onAccepted: () -> Unit = {
            if (activeItems.size <= 1) onBackClick() else advanceToNextItemOptimistically(itemToRestore)
        }
        onRestoreConfirm(itemToRestore, onAccepted)
    }

    val (dateLine1, timeLine2, compactDateTimeLine) = rememberFormattedDateLines(resolvedCurrentItem)

    var isDraggingToDismiss by remember { mutableStateOf(false) }
    var dismissDragFraction by remember { mutableFloatStateOf(0f) }
    val areControlsVisible = isControlsVisible && !operations.isOcrActive && !isInPipMode && !isInfoSheetVisible
    val combinedUiMorphProgressProvider: () -> Float = {
        val morph = cellMorphProgressProvider().coerceIn(0f, 1f)
        val drag = max(dismissDragFraction, predictiveBackProgress).coerceIn(0f, 1f)
        (morph + drag * (1f - morph)).coerceIn(0f, 1f)
    }

    ManageSystemBarsVisibility(view = screenState.view, areControlsVisible = areControlsVisible)

    val handleRotate: () -> Unit = {
        currentActivity?.let { act ->
            hasOrientationOverride = true
            if (screenState.isLandscape) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val anyPressed = event.changes.any { it.pressed }
                        isUserInteracting = anyPressed
                        lastInteractionTime = System.currentTimeMillis()
                    }
                }
            }
    ) {
        MediaViewerGestureContainer(
            pagerState = pagerState,
            items = activeItems,
            isZoomedIn = isZoomedIn,
            isEditingActive = operations.isEditingActive || isPlaybackPaused,
            isOcrActive = operations.isOcrActive || operations.isOcrScanning,
            areControlsVisible = areControlsVisible,
            isVideoMuted = isVideoMuted,
            isThumbnailCarouselEnabled = isThumbnailCarouselEnabled,
            isLandscape = screenState.isLandscape,
            isLandscapeMode = screenState.isLandscape,
            isInPipMode = isInPipMode,
            allowAutoPip = allowAutoPip,
            onBackClick = handleDismissViewer,
            onToggleControls = { isControlsVisible = !isControlsVisible },
            onToggleMute = handleToggleMute,
            onVideoPositionChanged = { pos -> currentVideoPositionMs = pos },
            onZoomStateChanged = { zoomed -> isZoomedIn = zoomed },
            onUserInteraction = { pressed ->
                isUserInteracting = pressed
                lastInteractionTime = System.currentTimeMillis()
            },
            onDismissDragChange = { isDragging -> isDraggingToDismiss = isDragging },
            videoPlaybackState = videoPlaybackState,
            onSaveFrameClick = { operations.saveVideoFrame(currentItem.uri, currentVideoPositionMs) },
            onPipClick = operations::enterPip,
            onRotateClick = handleRotate,
            onScrubbingChanged = { scrubbing ->
                isSliderScrubbing = scrubbing
                if (!scrubbing) lastInteractionTime = System.currentTimeMillis()
            },
            isTransitionRunning = isTransitionRunning,
            cellMorphProgressProvider = cellMorphProgressProvider,
            predictiveBackProgressProvider = { predictiveBackProgress },
            onDismissDragFractionChange = { fraction -> dismissDragFraction = fraction },
            sliderStyle = playerSliderStyle
        )

        MediaViewerControlsOverlay(
            currentItem = currentItem,
            activeItems = activeItems,
            pagerState = pagerState,
            operations = operations,
            areControlsVisible = areControlsVisible,
            isDraggingToDismiss = isDraggingToDismiss,
            isLandscape = screenState.isLandscape,
            isCompactLandscape = screenState.isCompactLandscape,
            isLandscapeMode = screenState.isLandscape,
            isInfoSheetVisible = isInfoSheetVisible,
            isThumbnailCarouselEnabled = isThumbnailCarouselEnabled,
            isItemInTrash = isItemInTrash,
            isInVault = isInVault,
            isFavorite = isFavorite,
            customAlbums = customAlbums,
            screenWidthDp = screenState.screenWidthDp,
            adaptiveHorizontalPadding = screenState.adaptiveHorizontalPadding,
            dateLine1 = dateLine1,
            timeLine2 = timeLine2,
            compactDateTimeLine = compactDateTimeLine,
            currentVideoPositionMs = currentVideoPositionMs,
            onBackClick = handleDismissViewer,
            onRestoreClick = {
                if (isDeleteConfirmationEnabled) isRestoreSheetVisible = true else handleRestoreCurrentItem()
            },
            onDuplicateClick = {
                onDuplicateClick(currentItem) { newUri -> operations.targetMediaUriToFocus = newUri }
            },
            onRotateClick = handleRotate,
            onCreateAlbumClick = { onCreateAlbumClick(currentItem) },
            onAddToAlbumClick = { album -> onAddToAlbumClick(currentItem, album) },
            onDeleteClick = {
                if (isDeleteConfirmationEnabled) isDeleteSheetVisible = true else handleDeleteCurrentItem()
            },
            onPickMedia = if (onPickMedia != null) { { onPickMedia(currentItem) } } else null,
            onRestoreFromVaultClick = if (onRestoreFromVaultClick != null) {
                {
                    val item = currentItem
                    onRestoreFromVaultClick.invoke(item) {
                        if (activeItems.size <= 1) onBackClick() else advanceToNextItemOptimistically(item)
                    }
                }
            } else null,
            onInfoClick = { isInfoSheetVisible = true },
            onEditClick = { onEditClick(currentItem) },
            onToggleFavorite = {
                val nextFav = !isFavorite
                favoritesMap[currentItem.id] = nextFav
                onToggleFavorite(currentItem.copy(isFavorite = nextFav))
            },
            onRemoveFromAlbumClick = if (onRemoveFromAlbumClick != null) {
                {
                    val item = currentItem
                    onRemoveFromAlbumClick.invoke(item) {
                        if (activeItems.size <= 1) onBackClick() else advanceToNextItemOptimistically(item)
                    }
                }
            } else null,
            videoPlaybackState = videoPlaybackState,
            isVideoMuted = isVideoMuted,
            onToggleMute = handleToggleMute,
            onSaveFrameClick = { operations.saveVideoFrame(currentItem.uri, currentVideoPositionMs) },
            onPipClick = operations::enterPip,
            sliderStyle = playerSliderStyle,
            onScrubbingChanged = { scrubbing ->
                isSliderScrubbing = scrubbing
                if (!scrubbing) lastInteractionTime = System.currentTimeMillis()
            },
            onMenuExpandedChanged = { open ->
                isMoreMenuOpen = open
                if (!open) lastInteractionTime = System.currentTimeMillis()
            },
            uiMorphProgressProvider = combinedUiMorphProgressProvider,
            modifier = Modifier.fillMaxSize()
        )

        val currentPhotoTags by remember(resolvedCurrentItem.id) {
            viewerViewModel.getTagsForMedia(resolvedCurrentItem.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        MediaViewerOverlays(
            currentItem = resolvedCurrentItem,
            operations = operations,
            isInfoSheetVisible = isInfoSheetVisible,
            isDeleteSheetVisible = isDeleteSheetVisible,
            isRestoreSheetVisible = isRestoreSheetVisible,
            isRemoveExifSheetVisible = isRemoveExifSheetVisible,
            tags = currentPhotoTags,
            isItemInTrash = isItemInTrash,
            isInVault = isInVault,
            onDismissInfoSheet = { isInfoSheetVisible = false },
            onDismissDeleteSheet = { isDeleteSheetVisible = false },
            onDismissRestoreSheet = { isRestoreSheetVisible = false },
            onDismissRemoveExifSheet = { isRemoveExifSheetVisible = false },
            onAddTag = { newTag -> viewerViewModel.addTag(resolvedCurrentItem.id, newTag) },
            onRemoveTag = { tag -> viewerViewModel.removeTag(resolvedCurrentItem.id, tag) },
            onRemoveMetadataClick = {
                operations.pendingExifRemovalUri = Uri.parse(currentItem.uri)
                isRemoveExifSheetVisible = true
            },
            onConfirmDelete = handleDeleteCurrentItem,
            onConfirmRestore = handleRestoreCurrentItem
        )
    }
}
