package com.ixeken.nierika.feature.editor.components

import android.net.Uri
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.DrawPathData
import com.ixeken.nierika.feature.editor.model.TextStickerData
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Superficie inmersiva interactiva del reproductor de video para el editor multimedia M3 Expressive.
 * Comparte el mismo motor geometrico [CropMath] y la capa [EditorCropOverlay] que fotografia,
 * aplica [android.graphics.RenderEffect] en vivo para color y alinea [MediaMarkupOverlay] ante rotacion.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoEditorCanvas(
    videoUri: String,
    isPlaying: Boolean,
    rotationDegrees: Float = 0f,
    isFlippedHorizontally: Boolean = false,
    isFlippedVertically: Boolean = false,
    aspectRatio: CropAspectRatio = CropAspectRatio.FREE,
    customAspectRatioPair: Pair<Float, Float>? = null,
    colorMatrix: ColorMatrix? = null,
    isCropMode: Boolean = false,
    trimStartMs: Long = 0L,
    trimEndMs: Long = 0L,
    isDrawingMode: Boolean = false,
    drawingPaths: List<DrawPathData> = emptyList(),
    brushColor: Color = Color.Red,
    strokeWidth: Float = 12f,
    brushMode: DrawBrushMode = DrawBrushMode.PEN,
    isEraserActive: Boolean = false,
    onAddDrawingPath: (DrawPathData) -> Unit = {},
    isTextMode: Boolean = false,
    textStickers: List<TextStickerData> = emptyList(),
    onStickerGestureStart: () -> Unit = {},
    onUpdateTextStickerTransient: (TextStickerData) -> Unit = {},
    onEditTextSticker: (TextStickerData) -> Unit = {},
    onDeleteTextSticker: (String) -> Unit = {},
    volume: Float = 1.0f,
    isMuted: Boolean = false,
    speed: Float = 1.0f,
    isScrubbing: Boolean = false,
    onDurationDiscovered: (Long) -> Unit = {},
    onPositionDiscovered: (Long) -> Unit = {},
    onPlayerReady: (ExoPlayer) -> Unit = {},
    videoCropBounds: Rect? = null,
    onCropBoundsChanged: (Rect?) -> Unit = {},
    centerOverlay: (@Composable () -> Unit)? = null,
    bottomPositionLabel: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.nierikaMotionScheme

    var cropRectState by remember { mutableStateOf<Rect?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var videoIntrinsicSize by remember(videoUri) { mutableStateOf<Size?>(null) }
    var isFirstFrameRendered by remember(videoUri) { mutableStateOf(false) }

    val player = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(videoUri)))
            repeatMode = Player.REPEAT_MODE_ONE
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        onDurationDiscovered(duration.coerceAtLeast(0L))
                        val curSize = videoSize
                        if (videoIntrinsicSize == null && curSize.width > 0 && curSize.height > 0) {
                            videoIntrinsicSize = resolveVideoIntrinsicSize(curSize)
                        }
                    }
                }

                override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                    if (duration > 0L) {
                        onDurationDiscovered(duration)
                    }
                }

                override fun onVideoSizeChanged(newVideoSize: VideoSize) {
                    if (newVideoSize.width > 0 && newVideoSize.height > 0) {
                        videoIntrinsicSize = resolveVideoIntrinsicSize(newVideoSize)
                    }
                }

                override fun onRenderedFirstFrame() {
                    isFirstFrameRendered = true
                }
            })
            prepare()
            if (duration > 0L) {
                onDurationDiscovered(duration)
            }
            onPlayerReady(this)
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    LaunchedEffect(volume, isMuted) {
        player.volume = if (isMuted) 0f else volume
    }

    LaunchedEffect(speed) {
        player.setPlaybackSpeed(speed)
    }

    LaunchedEffect(player, isScrubbing) {
        try {
            player.setScrubbingModeEnabled(isScrubbing)
            player.setSeekParameters(if (isScrubbing) SeekParameters.EXACT else SeekParameters.DEFAULT)
        } catch (_: Throwable) {
            // Proteccion ante decodificadores que no soportan parametros de scrubbing dinamico
        }
    }

    LaunchedEffect(player, isPlaying, isScrubbing, trimStartMs, trimEndMs) {
        if (isScrubbing) return@LaunchedEffect
        while (true) {
            if (player.isPlaying) {
                val currentPos = player.currentPosition
                when {
                    trimEndMs > 0L && currentPos >= trimEndMs -> {
                        player.seekTo(trimStartMs)
                        onPositionDiscovered(trimStartMs)
                    }
                    currentPos < trimStartMs -> {
                        player.seekTo(trimStartMs)
                        onPositionDiscovered(trimStartMs)
                    }
                    else -> onPositionDiscovered(currentPos)
                }
            }
            delay(40)
        }
    }

    DisposableEffect(player, isPlaying, isScrubbing) {
        if (isPlaying && !isScrubbing) {
            player.play()
        } else {
            player.pause()
        }
        onDispose { }
    }

    val composeRenderEffect = remember(colorMatrix) {
        colorMatrix?.let { cm ->
            android.graphics.RenderEffect.createColorFilterEffect(
                android.graphics.ColorMatrixColorFilter(cm.values)
            ).asComposeRenderEffect()
        }
    }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDegrees,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "videoRotation"
    )
    val animatedScaleX by animateFloatAsState(
        targetValue = if (isFlippedHorizontally) -1f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "videoScaleX"
    )
    val animatedScaleY by animateFloatAsState(
        targetValue = if (isFlippedVertically) -1f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "videoScaleY"
    )

    val resolvedAspectRatio = remember(aspectRatio, customAspectRatioPair) {
        resolveAspectRatio(aspectRatio, customAspectRatioPair)
    }

    val bottomReservePx = if (bottomPositionLabel != null) with(density) { 28.dp.toPx() } else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.TopCenter
    ) {
        val totalHeightPx = constraints.maxHeight.toFloat()
        val fitAreaHeightPx = (totalHeightPx - bottomReservePx).coerceAtLeast(1f)
        val fitAreaHeightDp = with(density) { fitAreaHeightPx.toDp() }
        val containerWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerHeight = fitAreaHeightPx

        val rotationFitScale = remember(videoIntrinsicSize, rotationDegrees, containerWidth, containerHeight) {
            computeRotationFitScale(videoIntrinsicSize, rotationDegrees, containerWidth, containerHeight)
        }
        val animatedRotationFitScale by animateFloatAsState(
            targetValue = rotationFitScale,
            animationSpec = motionScheme.defaultSpatialSpec(),
            label = "videoRotationFitScale"
        )
        val videoBounds = remember(videoIntrinsicSize, rotationDegrees, rotationFitScale, containerWidth, containerHeight) {
            computeFittedMediaBounds(videoIntrinsicSize, rotationDegrees, rotationFitScale, containerWidth, containerHeight)
        }

        val baseVidW = videoIntrinsicSize?.let {
            val s0 = minOf(containerWidth / it.width, containerHeight / it.height)
            it.width * s0
        } ?: containerWidth
        val baseVidH = videoIntrinsicSize?.let {
            val s0 = minOf(containerWidth / it.width, containerHeight / it.height)
            it.height * s0
        } ?: containerHeight

        LaunchedEffect(isCropMode) {
            if (!isCropMode) {
                zoomScale = 1f
                panOffset = Offset.Zero
            }
        }

        LaunchedEffect(isCropMode, resolvedAspectRatio, videoBounds, videoCropBounds) {
            if (!isCropMode && cropRectState != null) return@LaunchedEffect
            val availW = videoBounds.width
            val availH = videoBounds.height
            if (availW <= 1f || availH <= 1f) return@LaunchedEffect

            val (rectW, rectH) = when {
                resolvedAspectRatio != null -> {
                    if (availW / availH > resolvedAspectRatio) {
                        Pair(availH * resolvedAspectRatio, availH)
                    } else {
                        Pair(availW, availW / resolvedAspectRatio)
                    }
                }
                videoCropBounds != null -> Pair(videoCropBounds.width * availW, videoCropBounds.height * availH)
                else -> Pair(availW, availH)
            }

            val left = if (videoCropBounds != null && resolvedAspectRatio == null) {
                videoBounds.left + videoCropBounds.left * availW
            } else {
                videoBounds.left + (availW - rectW) / 2f
            }
            val top = if (videoCropBounds != null && resolvedAspectRatio == null) {
                videoBounds.top + videoCropBounds.top * availH
            } else {
                videoBounds.top + (availH - rectH) / 2f
            }

            val newCrop = Rect(left, top, left + rectW, top + rectH)
            cropRectState = newCrop
            if (isCropMode) {
                onCropBoundsChanged(normalizeCropRect(newCrop, videoBounds))
            }
        }

        val currentCropRect = cropRectState ?: videoBounds

        val isRotated90 = (abs(rotationDegrees.toInt() / 90) % 2) == 1
        val dispW = if (isRotated90) baseVidH * rotationFitScale else baseVidW
        val dispH = if (isRotated90) baseVidW * rotationFitScale else baseVidH

        val isCroppedPreview = !isCropMode && videoCropBounds != null &&
            (videoCropBounds.left > 0.005f || videoCropBounds.top > 0.005f ||
                videoCropBounds.right < 0.995f || videoCropBounds.bottom < 0.995f)

        val cropPixelW = if (isCroppedPreview) (dispW * videoCropBounds.width).coerceAtLeast(10f) else dispW
        val cropPixelH = if (isCroppedPreview) (dispH * videoCropBounds.height).coerceAtLeast(10f) else dispH
        val cropFitScale = if (isCroppedPreview && cropPixelW > 0f && cropPixelH > 0f) {
            minOf(containerWidth / cropPixelW, containerHeight / cropPixelH)
        } else {
            1f
        }
        val displayBoxW = cropPixelW * cropFitScale
        val displayBoxH = cropPixelH * cropFitScale

        val cropCenterX = if (isCroppedPreview) (videoCropBounds.left + videoCropBounds.right) / 2f else 0.5f
        val cropCenterY = if (isCroppedPreview) (videoCropBounds.top + videoCropBounds.bottom) / 2f else 0.5f
        val cropOffsetX = (0.5f - cropCenterX) * (dispW * cropFitScale)
        val cropOffsetY = (0.5f - cropCenterY) * (dispH * cropFitScale)

        val activeFrameHeightPx = if (isCropMode) dispH else displayBoxH
        val visualBottomPx = ((containerHeight + activeFrameHeightPx) / 2f).coerceIn(0f, containerHeight)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fitAreaHeightDp)
                .align(Alignment.TopCenter)
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(
                        width = with(density) { displayBoxW.toDp() },
                        height = with(density) { displayBoxH.toDp() }
                    )
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            player.setVideoTextureView(this)
                        }
                    },
                    modifier = Modifier
                        .requiredSize(
                            width = with(density) { (baseVidW * cropFitScale).toDp() },
                            height = with(density) { (baseVidH * cropFitScale).toDp() }
                        )
                        .graphicsLayer {
                            alpha = if (videoIntrinsicSize != null && isFirstFrameRendered) 1f else 0f
                            rotationZ = animatedRotation
                            scaleX = animatedScaleX * zoomScale * animatedRotationFitScale
                            scaleY = animatedScaleY * zoomScale * animatedRotationFitScale
                            translationX = if (isCropMode) panOffset.x else cropOffsetX
                            translationY = if (isCropMode) panOffset.y else cropOffsetY
                            renderEffect = composeRenderEffect
                        }
                )
            }

            if (isCropMode) {
                EditorCropOverlay(
                    currentCropRect = currentCropRect,
                    mediaBounds = videoBounds,
                    targetAspectRatio = resolvedAspectRatio,
                    onCropRectChange = { updated ->
                        cropRectState = updated
                        onCropBoundsChanged(normalizeCropRect(updated, videoBounds))
                    },
                    onMultiTouchTransform = { zoomDelta, panDelta ->
                        zoomScale = (zoomScale * zoomDelta).coerceIn(1.0f, 5.0f)
                        panOffset += panDelta
                    }
                )
            }

            val previewBounds = remember(isCroppedPreview, displayBoxW, displayBoxH, containerWidth, containerHeight, videoBounds) {
                if (isCroppedPreview) {
                    val left = (containerWidth - displayBoxW) / 2f
                    val top = (containerHeight - displayBoxH) / 2f
                    Rect(left, top, left + displayBoxW, top + displayBoxH)
                } else {
                    videoBounds
                }
            }

            if (!isCropMode && (isDrawingMode || isTextMode || drawingPaths.isNotEmpty() || textStickers.isNotEmpty())) {
                MediaMarkupOverlay(
                    targetBounds = previewBounds,
                    isDrawingMode = isDrawingMode,
                    isTextMode = isTextMode,
                    drawingPaths = drawingPaths,
                    brushColor = brushColor,
                    strokeWidth = strokeWidth,
                    brushMode = brushMode,
                    isEraserActive = isEraserActive,
                    onAddDrawingPath = onAddDrawingPath,
                    textStickers = textStickers,
                    onStickerGestureStart = onStickerGestureStart,
                    onUpdateTextStickerTransient = onUpdateTextStickerTransient,
                    onEditTextSticker = onEditTextSticker,
                    onDeleteTextSticker = onDeleteTextSticker
                )
            }

            if (centerOverlay != null) {
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    centerOverlay()
                }
            }
        }

        if (bottomPositionLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val desiredY = visualBottomPx + 8.dp.roundToPx()
                        val maxY = (totalHeightPx - 20.dp.roundToPx()).coerceAtLeast(0f)
                        IntOffset(0, desiredY.coerceAtMost(maxY).roundToInt())
                    }
            ) {
                bottomPositionLabel()
            }
        }
    }
}

private fun resolveVideoIntrinsicSize(videoSize: VideoSize): Size {
    val pixelRatio = if (videoSize.pixelWidthHeightRatio > 0f) videoSize.pixelWidthHeightRatio else 1f
    return Size(videoSize.width * pixelRatio, videoSize.height.toFloat())
}
