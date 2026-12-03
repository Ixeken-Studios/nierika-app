package com.ixeken.nierika.feature.viewer.components

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.util.Rational
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.annotation.OptIn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.util.LocalMediaTransitionTracker
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val ACTION_PIP_PLAY = "com.ixeken.nierika.ACTION_PIP_PLAY"
private const val ACTION_PIP_PAUSE = "com.ixeken.nierika.ACTION_PIP_PAUSE"
private const val ACTION_PIP_REWIND = "com.ixeken.nierika.ACTION_PIP_REWIND"
private const val ACTION_PIP_FORWARD = "com.ixeken.nierika.ACTION_PIP_FORWARD"

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Composable para la reproduccion nativa de videos locales mediante AndroidX Media3 ExoPlayer.
 *
 * Razon de arquitectura y diseno:
 * Se enfoca exclusivamente en la inicializacion de ExoPlayer, gestion de ciclo de vida, soporte nativo
 * de Picture-in-Picture (PiP) y vinculacion reactiva con [VideoPlaybackState] cuando la pagina esta activa.
 * Los controles flotantes han sido elevados a [MediaViewerControlsOverlay] para evitar reentradas
 * y salidas verticales espurias durante la paginacion horizontal entre videos contiguos.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerView(
    uriString: String,
    isCurrentPage: Boolean,
    isMorphTargetPage: Boolean = isCurrentPage,
    areControlsVisible: Boolean,
    onToggleControls: () -> Unit,
    isVideoMuted: Boolean = false,
    isInPipMode: Boolean = false,
    allowAutoPip: Boolean = true,
    videoPlaybackState: VideoPlaybackState? = null,
    initialAspectRatio: Float = 0f,
    cellMorphProgressProvider: () -> Float = { 0f },
    onPositionChanged: (Long) -> Unit = {},
    onZoomStateChanged: (Boolean) -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activity = remember(context) { context.findActivity() }

    val exoPlayer = remember(context, uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = if (isVideoMuted) 0f else 1f
            prepare()
        }
    }

    // Sincronizar dinamicamente el volumen de ExoPlayer con la preferencia reactiva de silencio
    LaunchedEffect(isVideoMuted, exoPlayer) {
        exoPlayer.volume = if (isVideoMuted) 0f else 1f
    }

    var isPlaying by remember(uriString) { mutableStateOf(isCurrentPage) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var videoWidth by remember(uriString) { mutableIntStateOf(exoPlayer.videoSize.width) }
    var videoHeight by remember(uriString) { mutableIntStateOf(exoPlayer.videoSize.height) }
    var thumbAspectRatio by remember(uriString) { mutableFloatStateOf(0f) }
    var isFirstFrameRendered by remember(uriString) { mutableStateOf(false) }
    var videoContainerBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    var wasPlayingBeforeScrub by remember { mutableStateOf(false) }

    // Escuchar acciones nativas del sistema Android desde la ventana de Picture-in-Picture (PiP)
    DisposableEffect(context, exoPlayer) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    ACTION_PIP_PLAY -> exoPlayer.play()
                    ACTION_PIP_PAUSE -> exoPlayer.pause()
                    ACTION_PIP_REWIND -> {
                        val newPos = (exoPlayer.currentPosition - 5000L).coerceAtLeast(0L)
                        exoPlayer.seekTo(newPos)
                    }
                    ACTION_PIP_FORWARD -> {
                        val newPos = (exoPlayer.currentPosition + 5000L).coerceAtMost(exoPlayer.duration)
                        exoPlayer.seekTo(newPos)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY)
            addAction(ACTION_PIP_PAUSE)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) { }
        }
    }

    // Configurar Picture-in-Picture nativo de Android para video con sourceRectHint y autoEnterEnabled continuo
    LaunchedEffect(isCurrentPage, isPlaying, allowAutoPip, videoWidth, videoHeight, videoContainerBounds, activity) {
        if (activity != null && isCurrentPage) {
            val builder = PictureInPictureParams.Builder()

            builder.setAutoEnterEnabled(isPlaying && allowAutoPip)
            builder.setSeamlessResizeEnabled(false)

            val effectiveW = if (videoWidth > 0) videoWidth else exoPlayer.videoSize.width
            val effectiveH = if (videoHeight > 0) videoHeight else exoPlayer.videoSize.height

            if (effectiveW > 0 && effectiveH > 0) {
                val ratio = effectiveW.toFloat() / effectiveH.toFloat()
                // Límites estrictos de Android OS para PiP: entre 1/2.39 (~0.418410) y 2.39/1 (2.390000).
                // 100/239 = 0.41841004f garantiza cumplimiento exacto para prevenir IllegalArgumentException.
                val clampedRatio = when {
                    ratio > 2.39f -> Rational(239, 100)
                    ratio < (100f / 239f) -> Rational(100, 239)
                    else -> Rational(effectiveW, effectiveH)
                }
                builder.setAspectRatio(clampedRatio)
            }

            videoContainerBounds?.let { rect ->
                val displayMetrics = context.resources.displayMetrics
                val screenW = displayMetrics.widthPixels
                val screenH = displayMetrics.heightPixels
                val safeRect = android.graphics.Rect(
                    rect.left.coerceIn(0, screenW),
                    rect.top.coerceIn(0, screenH),
                    rect.right.coerceIn(0, screenW),
                    rect.bottom.coerceIn(0, screenH)
                )
                if (safeRect.width() > 0 && safeRect.height() > 0) {
                    builder.setSourceRectHint(safeRect)
                }
            }

            val actions = mutableListOf<RemoteAction>()

            // Rewind -5s: Se debe usar el paquete del sistema "android" para evitar Resources$NotFoundException en SystemUI
            val rewindIntent = PendingIntent.getBroadcast(
                context, 1, Intent(ACTION_PIP_REWIND).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val rewindIcon = AndroidIcon.createWithResource("android", android.R.drawable.ic_media_rew)
            val rewindLabel = context.getString(R.string.video_cd_rewind)
            actions.add(RemoteAction(rewindIcon, rewindLabel, rewindLabel, rewindIntent))

            // Play / Pause
            if (isPlaying) {
                val pauseIntent = PendingIntent.getBroadcast(
                    context, 2, Intent(ACTION_PIP_PAUSE).setPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val pauseIcon = AndroidIcon.createWithResource("android", android.R.drawable.ic_media_pause)
                val pauseLabel = context.getString(R.string.video_cd_pause)
                actions.add(RemoteAction(pauseIcon, pauseLabel, pauseLabel, pauseIntent))
            } else {
                val playIntent = PendingIntent.getBroadcast(
                    context, 3, Intent(ACTION_PIP_PLAY).setPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val playIcon = AndroidIcon.createWithResource("android", android.R.drawable.ic_media_play)
                val playLabel = context.getString(R.string.video_cd_play)
                actions.add(RemoteAction(playIcon, playLabel, playLabel, playIntent))
            }

            // Forward +5s
            val forwardIntent = PendingIntent.getBroadcast(
                context, 4, Intent(ACTION_PIP_FORWARD).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val forwardIcon = AndroidIcon.createWithResource("android", android.R.drawable.ic_media_ff)
            val forwardLabel = context.getString(R.string.video_cd_forward)
            actions.add(RemoteAction(forwardIcon, forwardLabel, forwardLabel, forwardIntent))

            builder.setActions(actions)

            val builtParams = builder.build()
            try {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    activity.setPictureInPictureParams(builtParams)
                }
            } catch (_: Throwable) { }
        }
    }

    // Desactivar el auto-enter de PiP únicamente cuando la página activa deja de serlo o se desmonta
    DisposableEffect(activity, isCurrentPage) {
        val act = activity
        onDispose {
            if (isCurrentPage && act != null && !act.isFinishing && !act.isDestroyed) {
                try {
                    act.setPictureInPictureParams(
                        PictureInPictureParams.Builder().setAutoEnterEnabled(false).build()
                    )
                } catch (_: Throwable) { }
            }
        }
    }



    // Controlar reproducción/pausa según la página activa SIN destruir exoPlayer
    LaunchedEffect(isCurrentPage, exoPlayer) {
        if (isCurrentPage) {
            if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.prepare()
            }
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        } else {
            exoPlayer.pause()
            exoPlayer.playWhenReady = false
        }
    }

    // Pausar al salir a segundo plano o cerrar la ventana PiP
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    exoPlayer.pause()
                    exoPlayer.playWhenReady = false
                }
                Lifecycle.Event.ON_PAUSE -> {
                    val act = activity as? ComponentActivity
                    val inPip = act?.isInPictureInPictureMode == true
                    if (!inPip) {
                        exoPlayer.pause()
                        exoPlayer.playWhenReady = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Cubre el caso donde onPictureInPictureModeChanged(false) llega despues de ON_STOP al cerrar PiP
    LaunchedEffect(isInPipMode, exoPlayer, lifecycleOwner) {
        if (!isInPipMode && !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            exoPlayer.pause()
            exoPlayer.playWhenReady = false
        }
    }

    // Liberar exoPlayer ÚNICAMENTE al desmontarse el composable por completo de la memoria
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onRenderedFirstFrame() {
                isFirstFrameRendered = true
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.pause()
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    LaunchedEffect(isCurrentPage, exoPlayer) {
        while (isActive) {
            if (isCurrentPage) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                onPositionChanged(currentPositionMs)
                videoPlaybackState?.let { state ->
                    state.currentPositionMs = currentPositionMs
                    state.durationMs = durationMs
                }
            }
            delay(200L)
        }
    }

    LaunchedEffect(isCurrentPage, isPlaying, currentPositionMs, durationMs, playbackSpeed, isVideoMuted, videoPlaybackState) {
        val state = videoPlaybackState ?: return@LaunchedEffect
        if (isCurrentPage) {
            state.isPlaying = isPlaying
            state.currentPositionMs = currentPositionMs
            state.durationMs = durationMs
            state.playbackSpeed = playbackSpeed
            state.isMuted = isVideoMuted
            state.currentPositionProvider = {
                try {
                    exoPlayer.currentPosition.coerceAtLeast(0L)
                } catch (_: Throwable) {
                    currentPositionMs
                }
            }
            state.onPlayPauseClick = {
                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
            }
            state.onSeek = { seekPosMs ->
                exoPlayer.seekTo(seekPosMs)
                currentPositionMs = seekPosMs
                onPositionChanged(seekPosMs)
            }
            state.onSpeedClick = {
                playbackSpeed = when (playbackSpeed) {
                    1.0f -> 1.5f
                    1.5f -> 2.0f
                    2.0f -> 0.5f
                    else -> 1.0f
                }
                exoPlayer.setPlaybackSpeed(playbackSpeed)
            }
            state.onSkip5s = { forward ->
                val delta = if (forward) 5000L else -5000L
                val newPos = (exoPlayer.currentPosition + delta).coerceIn(0L, durationMs.coerceAtLeast(0L))
                exoPlayer.seekTo(newPos)
                currentPositionMs = newPos
                onPositionChanged(newPos)
            }
            state.onScrubbingDetailChanged = { isScrubbing, isFine ->
                try {
                    exoPlayer.setScrubbingModeEnabled(isScrubbing)
                    if (isScrubbing) {
                        wasPlayingBeforeScrub = exoPlayer.isPlaying
                        if (wasPlayingBeforeScrub) {
                            exoPlayer.pause()
                        }
                        val seekParams = if (isFine) {
                            SeekParameters.EXACT
                        } else {
                            SeekParameters.CLOSEST_SYNC
                        }
                        exoPlayer.setSeekParameters(seekParams)
                    } else {
                        exoPlayer.setSeekParameters(SeekParameters.DEFAULT)
                        if (wasPlayingBeforeScrub) {
                            exoPlayer.play()
                        }
                    }
                } catch (_: Throwable) {
                    // Proteccion contra fallos silenciosos en decodificadores antiguos
                }
            }
        }
    }

    val transitionTracker = LocalMediaTransitionTracker.current
    val hasResolvedVideoSize = videoWidth > 0 && videoHeight > 0
    val resolvedAspectRatio = when {
        hasResolvedVideoSize -> videoWidth.toFloat() / videoHeight.toFloat()
        thumbAspectRatio > 0f -> thumbAspectRatio
        initialAspectRatio > 0f -> initialAspectRatio
        else -> 1f
    }
    val showVideoSurface = hasResolvedVideoSize && isFirstFrameRendered
    val thumbnailRequest = remember(uriString) {
        ImageRequest.Builder(context)
            .data(uriString)
            .size(512, 512)
            .precision(Precision.INEXACT)
            .placeholderMemoryCacheKey("${uriString}_thumb_512")
            .memoryCacheKey("${uriString}_thumb_512")
            .crossfade(false)
            .build()
    }

    ZoomableMediaContainer(
        modifier = modifier.fillMaxSize(),
        isCurrentPage = isCurrentPage,
        onToggleControls = onToggleControls,
        onZoomStateChanged = onZoomStateChanged,
        onDismiss = onDismiss,
        onHoldStart = if (!areControlsVisible && isPlaying) { { exoPlayer.pause() } } else null,
        onHoldEnd = if (!areControlsVisible && isPlaying) { { exoPlayer.play() } } else null
    ) { graphicsModifier ->
        // TextureView obedece las transformaciones de graphicsLayer y evita el salto a pantalla completa de SurfaceView
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    if (coordinates.isAttached) {
                        val bounds = coordinates.boundsInWindow()
                        if (bounds.width > 0 && bounds.height > 0) {
                            val w = if (videoWidth > 0) videoWidth else exoPlayer.videoSize.width
                            val h = if (videoHeight > 0) videoHeight else exoPlayer.videoSize.height
                            if (w > 0 && h > 0) {
                                val videoRatio = w.toFloat() / h.toFloat()
                                val viewRatio = bounds.width / bounds.height
                                val fittedRect = if (videoRatio > viewRatio) {
                                    val fittedHeight = bounds.width / videoRatio
                                    val topOffset = bounds.top + (bounds.height - fittedHeight) / 2f
                                    android.graphics.Rect(
                                        bounds.left.toInt(),
                                        topOffset.toInt(),
                                        bounds.right.toInt(),
                                        (topOffset + fittedHeight).toInt()
                                    )
                                } else {
                                    val fittedWidth = bounds.height * videoRatio
                                    val leftOffset = bounds.left + (bounds.width - fittedWidth) / 2f
                                    android.graphics.Rect(
                                        leftOffset.toInt(),
                                        bounds.top.toInt(),
                                        (leftOffset + fittedWidth).toInt(),
                                        bounds.bottom.toInt()
                                    )
                                }
                                videoContainerBounds = fittedRect
                            } else {
                                videoContainerBounds = android.graphics.Rect(
                                    bounds.left.toInt(),
                                    bounds.top.toInt(),
                                    bounds.right.toInt(),
                                    bounds.bottom.toInt()
                                )
                            }
                        }
                    }
                }
                .then(graphicsModifier)
                .mediaCellCropMorph(
                    mediaUri = uriString,
                    mediaAspectRatio = resolvedAspectRatio,
                    isCurrentPage = isMorphTargetPage,
                    cellMorphProgressProvider = cellMorphProgressProvider,
                    transitionTracker = transitionTracker
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!showVideoSurface) {
                AsyncImage(
                    model = thumbnailRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    onState = { state ->
                        val intrinsic = state.painter?.intrinsicSize
                        if (intrinsic != null && intrinsic.width > 0f && intrinsic.height > 0f) {
                            thumbAspectRatio = intrinsic.width / intrinsic.height
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        tag = exoPlayer
                        exoPlayer.setVideoTextureView(this)
                    }
                },
                update = { textureView ->
                    if (textureView.tag !== exoPlayer) {
                        textureView.tag = exoPlayer
                        exoPlayer.setVideoTextureView(textureView)
                    }
                },
                onRelease = { textureView ->
                    exoPlayer.clearVideoTextureView(textureView)
                },
                modifier = Modifier
                    .aspectRatio(resolvedAspectRatio.coerceAtLeast(0.05f))
                    .graphicsLayer {
                        alpha = if (showVideoSurface) 1f else 0f
                    }
            )
        }
    }
}






