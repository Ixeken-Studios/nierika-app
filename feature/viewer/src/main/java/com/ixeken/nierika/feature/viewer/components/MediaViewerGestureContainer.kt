package com.ixeken.nierika.feature.viewer.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.util.LocalMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.MediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.rememberMediaViewerMotionScheme
import com.ixeken.nierika.core.designsystem.util.resolveAdvancedCropProgress
import com.ixeken.nierika.core.designsystem.util.resolveCellScale
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Contenedor inmersivo que gestiona los gestos espaciales del visor de medios:
 * - Detección de interacción continua del usuario para suspender el temporizador de ocultamiento.
 * - Deslizamiento vertical (swipe-to-dismiss) con transformación de escala, traslación Y y
 *   desvanecimiento progresivo del fondo negro hacia la transparencia.
 * - Transición háptica al alcanzar el umbral de descarte.
 * - Paginador horizontal (HorizontalPager) con optimización de claves estables y tipo de contenido.
 */
@Composable
fun MediaViewerGestureContainer(
    pagerState: PagerState,
    items: List<MediaItem>,
    isZoomedIn: Boolean,
    isEditingActive: Boolean,
    isOcrActive: Boolean = false,
    areControlsVisible: Boolean,
    isVideoMuted: Boolean,
    isThumbnailCarouselEnabled: Boolean,
    isLandscape: Boolean,
    isLandscapeMode: Boolean,
    isInPipMode: Boolean,
    allowAutoPip: Boolean = true,
    onBackClick: () -> Unit,
    onToggleControls: () -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onVideoPositionChanged: (Long) -> Unit,
    onZoomStateChanged: (Boolean) -> Unit,
    onUserInteraction: (Boolean) -> Unit,
    onDismissDragChange: (Boolean) -> Unit,
    videoPlaybackState: VideoPlaybackState? = null,
    onSaveFrameClick: (() -> Unit)? = null,
    onPipClick: (() -> Unit)? = null,
    onRotateClick: (() -> Unit)? = null,
    onScrubbingChanged: (Boolean) -> Unit = {},
    isTransitionRunning: Boolean = false,
    cellMorphProgressProvider: () -> Float = { 0f },
    predictiveBackProgressProvider: () -> Float = { 0f },
    onDismissDragFractionChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.SQUIGGLY
) {
    val haptic = LocalHapticFeedback.current
    val motionScheme = rememberMediaViewerMotionScheme()
    val transitionTracker = LocalMediaTransitionTracker.current
    val density = LocalDensity.current
    val maxDismissDistancePx = with(density) { 240.dp.toPx() }
    val bottomSystemGesturesPx = WindowInsets.systemGestures.getBottom(density)
    val bottomNavBarsPx = WindowInsets.navigationBars.getBottom(density)
    val minGestureExclusionPx = with(density) { 56.dp.roundToPx() }
    val bottomExclusionPx = max(max(bottomSystemGesturesPx, bottomNavBarsPx), minGestureExclusionPx)

    var offsetY by remember { mutableFloatStateOf(0f) }

    val animatedOffsetY by animateFloatAsState(
        targetValue = offsetY,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "swipeToDismissY"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val anyPressed = event.changes.any { it.pressed }
                        onUserInteraction(anyPressed)
                    }
                }
            }
            .drawBehind {
                val morph = cellMorphProgressProvider().coerceIn(0f, 1f)
                val verticalDrag = (abs(animatedOffsetY) / maxDismissDistancePx).coerceIn(0f, 1f)
                val pred = predictiveBackProgressProvider().coerceIn(0f, 1f)
                val dragFraction = max(verticalDrag, pred)
                onDismissDragFractionChange(dragFraction)
                val uiProgress = (morph + dragFraction * (1f - morph)).coerceIn(0f, 1f)
                val alpha = (1f - uiProgress).coerceIn(0f, 1f)
                if (alpha > 0.001f) {
                    drawRect(Color.Black.copy(alpha = alpha))
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rawMorph = cellMorphProgressProvider()
                    val posMorph = rawMorph.coerceIn(0f, 1f)
                    val target = transitionTracker.lastResolvedTransform
                    val dragScale = (1f - (abs(animatedOffsetY) / (maxDismissDistancePx * 3f))).coerceIn(0.78f, 1f)
                    val pred = predictiveBackProgressProvider().coerceIn(0f, 1f)
                    val predScale = (1f - (pred * 0.12f)).coerceIn(0.85f, 1f)
                    val startScale = dragScale * predScale
                    // Amortiguamos cualquier sobreimpulso de escala por encima de 1f para conservar
                    // el asentamiento sutil sin encoger la foto por debajo del hueco de la celda.
                    val scaleMorph = if (rawMorph > 1f) {
                        1f + (rawMorph - 1f) * 0.35f
                    } else {
                        rawMorph
                    }
                    val effectiveScale = (startScale + (target.scale - startScale) * scaleMorph)
                        .coerceAtLeast(0.05f)
                    transformOrigin = TransformOrigin.Center
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                    translationX = target.translationX * posMorph
                    translationY = animatedOffsetY + (target.translationY - animatedOffsetY) * posMorph
                    if (pred > 0f && posMorph < 0.05f) {
                        clip = true
                        shape = NierikaPrimitives.shape28
                    }
                }
                .pointerInput(isZoomedIn, isInPipMode, isOcrActive) {
                    if (!isZoomedIn && !isInPipMode && !isOcrActive) {
                        var hasTriggeredThresholdHaptic = false
                        var isIgnoredDrag = false
                        val dismissThreshold = maxDismissDistancePx * 0.45f
                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                val isBottomGestureZone = startOffset.y >= (size.height - bottomExclusionPx)
                                if (isBottomGestureZone) {
                                    isIgnoredDrag = true
                                    return@detectVerticalDragGestures
                                }
                                isIgnoredDrag = false
                                hasTriggeredThresholdHaptic = false
                                onDismissDragChange(true)
                            },
                            onDragEnd = {
                                if (isIgnoredDrag) {
                                    isIgnoredDrag = false
                                    offsetY = 0f
                                    onDismissDragChange(false)
                                    return@detectVerticalDragGestures
                                }
                                val shouldDismiss = abs(offsetY) >= dismissThreshold
                                hasTriggeredThresholdHaptic = false
                                if (shouldDismiss) {
                                    onBackClick()
                                } else {
                                    offsetY = 0f
                                    onDismissDragChange(false)
                                }
                            },
                            onDragCancel = {
                                isIgnoredDrag = false
                                offsetY = 0f
                                hasTriggeredThresholdHaptic = false
                                onDismissDragChange(false)
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (isIgnoredDrag) return@detectVerticalDragGestures
                                change.consume()
                                offsetY += dragAmount
                                onDismissDragChange(abs(offsetY) > 0f)
                                val isPast = abs(offsetY) >= dismissThreshold
                                if (isPast && !hasTriggeredThresholdHaptic) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    hasTriggeredThresholdHaptic = true
                                } else if (!isPast && hasTriggeredThresholdHaptic) {
                                    hasTriggeredThresholdHaptic = false
                                }
                            }
                        )
                    }
                }
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = if (isInPipMode) 0.dp else 16.dp,
                userScrollEnabled = !isZoomedIn && !isInPipMode && !isOcrActive,
                modifier = Modifier.fillMaxSize(),
                key = { pageIndex -> items.getOrNull(pageIndex)?.id ?: pageIndex }
            ) { pageIndex ->
                val pageItem = items.getOrNull(pageIndex) ?: return@HorizontalPager
                val pageMorphProgressProvider: () -> Float = {
                    val rawMorph = cellMorphProgressProvider()
                    val clampedMorph = rawMorph.coerceIn(0f, 1f)
                    val dragMorph = (abs(animatedOffsetY) / (maxDismissDistancePx * 1.15f)).coerceIn(0f, 0.60f)
                    val predMorph = predictiveBackProgressProvider().coerceIn(0f, 1f) * 0.60f
                    val gestureMorph = max(dragMorph, predMorph)
                    rawMorph + gestureMorph * (1f - clampedMorph)
                }
                // Separamos la pagina activa del paginador del estado de pausa/edicion para que el
                // morph de recorte siga activo durante toda la animacion de salida al cerrar el visor.
                val isActivePagerPage = pageIndex == pagerState.currentPage
                val isPlaybackActive = isActivePagerPage && !isEditingActive
                if (pageItem.isVideo) {
                    VideoPlayerView(
                        uriString = pageItem.uri,
                        isCurrentPage = isPlaybackActive,
                        isMorphTargetPage = isActivePagerPage,
                        areControlsVisible = areControlsVisible,
                        onToggleControls = onToggleControls,
                        isVideoMuted = isVideoMuted,
                        isInPipMode = isInPipMode,
                        allowAutoPip = allowAutoPip,
                        videoPlaybackState = videoPlaybackState,
                        initialAspectRatio = if (pageItem.width > 0 && pageItem.height > 0) pageItem.aspectRatio else 0f,
                        cellMorphProgressProvider = pageMorphProgressProvider,
                        onPositionChanged = onVideoPositionChanged,
                        onZoomStateChanged = onZoomStateChanged,
                        onDismiss = onBackClick
                    )
                } else {
                    ZoomableImagePage(
                        mediaItem = pageItem,
                        isCurrentPage = isActivePagerPage,
                        resetZoom = isActivePagerPage && isOcrActive,
                        cellMorphProgressProvider = pageMorphProgressProvider,
                        onToggleControls = onToggleControls,
                        onZoomStateChanged = onZoomStateChanged,
                        onDismiss = onBackClick
                    )
                }
            }
        }
    }
}

/**
 * Componente individual de imagen en el paginador que delega en [ZoomableMediaContainer]
 * los gestos optimizados de zoom, arrastre y doble toque sin disparar recomposiciones innecesarias.
 */
@Composable
private fun ZoomableImagePage(
    mediaItem: MediaItem,
    isCurrentPage: Boolean = true,
    resetZoom: Boolean = false,
    cellMorphProgressProvider: () -> Float = { 0f },
    onToggleControls: () -> Unit,
    onZoomStateChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit = {}
) {
    val context = LocalContext.current
    var imageAspectRatio by remember(mediaItem.uri) {
        mutableFloatStateOf(if (mediaItem.width > 0 && mediaItem.height > 0) mediaItem.aspectRatio else 1f)
    }
    val fullImageRequest = remember(mediaItem.uri) {
        ImageRequest.Builder(context)
            .data(mediaItem.uri)
            .size(Size.ORIGINAL)
            .precision(Precision.EXACT)
            .placeholderMemoryCacheKey("${mediaItem.uri}_thumb_512")
            .memoryCacheKey("${mediaItem.uri}_full")
            .crossfade(false)
            .build()
    }

    ZoomableMediaContainer(
        isCurrentPage = isCurrentPage,
        resetZoom = resetZoom,
        mediaUri = mediaItem.uri,
        mediaAspectRatio = imageAspectRatio,
        cellMorphProgressProvider = cellMorphProgressProvider,
        onToggleControls = onToggleControls,
        onZoomStateChanged = onZoomStateChanged,
        onDismiss = onDismiss
    ) { graphicsModifier ->
        AsyncImage(
            model = fullImageRequest,
            contentDescription = mediaItem.displayName,
            contentScale = ContentScale.Fit,
            onState = { state ->
                val intrinsic = state.painter?.intrinsicSize
                if (intrinsic != null && intrinsic.width > 0f && intrinsic.height > 0f) {
                    imageAspectRatio = intrinsic.width / intrinsic.height
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .then(graphicsModifier)
        )
    }
}

/**
 * Aplica la metamorfosis en fase de dibujo desde la celda recortada en cuadricula hacia ContentScale.Fit
 * para unificar la transicion espacial de apertura y cierre entre fotografias y videos, incluso
 * cuando el usuario cierra el visor manteniendo zoom o desplazamiento activos.
 */
internal fun Modifier.mediaCellCropMorph(
    mediaUri: String,
    mediaAspectRatio: Float,
    isCurrentPage: Boolean,
    cellMorphProgressProvider: () -> Float,
    transitionTracker: MediaTransitionTracker,
    zoomScaleProvider: () -> Float = { 1f },
    zoomOffsetProvider: () -> Offset = { Offset.Zero }
): Modifier = this.drawWithContent {
    val rawProgress = if (isCurrentPage) cellMorphProgressProvider() else 0f
    val cropProgress = resolveAdvancedCropProgress(rawProgress)
    if (cropProgress <= 0.001f) {
        drawContent()
    } else {
        val canvasW = size.width
        val canvasH = size.height
        if (canvasW > 0f && canvasH > 0f) {
            val photoRatio = mediaAspectRatio.coerceAtLeast(0.05f)
            val canvasRatio = canvasW / canvasH
            val fitW: Float
            val fitH: Float
            if (photoRatio > canvasRatio) {
                fitW = canvasW
                fitH = canvasW / photoRatio
            } else {
                fitH = canvasH
                fitW = canvasH * photoRatio
            }
            val rect = transitionTracker.getBounds(mediaUri)
            val targetCellInCanvasW: Float
            val targetCellInCanvasH: Float
            if (rect != null && rect.width > 0f && rect.height > 0f) {
                val cellScale = resolveCellScale(
                    rectWidth = rect.width,
                    rectHeight = rect.height,
                    canvasWidth = canvasW,
                    canvasHeight = canvasH
                )
                targetCellInCanvasW = (rect.width / cellScale).coerceAtMost(canvasW)
                targetCellInCanvasH = (rect.height / cellScale).coerceAtMost(canvasH)
            } else {
                val minDim = min(canvasW, canvasH)
                targetCellInCanvasW = minDim
                targetCellInCanvasH = minDim
            }
            val targetCropScale = max(
                targetCellInCanvasW / fitW.coerceAtLeast(1f),
                targetCellInCanvasH / fitH.coerceAtLeast(1f)
            ).coerceAtLeast(1f)

            val zoomScale = zoomScaleProvider().coerceAtLeast(0.05f)
            val zoomOffset = zoomOffsetProvider()
            val halfCanvasW = canvasW * 0.5f
            val halfCanvasH = canvasH * 0.5f
            val halfZoomedW = fitW * 0.5f * zoomScale
            val halfZoomedH = fitH * 0.5f * zoomScale

            // Partimos del rectangulo visible real en pantalla para evitar cortes abruptos en el primer cuadro con zoom.
            val startLeft = (halfCanvasW + zoomOffset.x - halfZoomedW).coerceIn(0f, canvasW)
            val startRight = (halfCanvasW + zoomOffset.x + halfZoomedW).coerceIn(0f, canvasW)
            val startTop = (halfCanvasH + zoomOffset.y - halfZoomedH).coerceIn(0f, canvasH)
            val startBottom = (halfCanvasH + zoomOffset.y + halfZoomedH).coerceIn(0f, canvasH)

            val endLeft = (canvasW - targetCellInCanvasW) * 0.5f
            val endRight = endLeft + targetCellInCanvasW
            val endTop = (canvasH - targetCellInCanvasH) * 0.5f
            val endBottom = endTop + targetCellInCanvasH

            val left = startLeft + (endLeft - startLeft) * cropProgress
            val right = startRight + (endRight - startRight) * cropProgress
            val top = startTop + (endTop - startTop) * cropProgress
            val bottom = startBottom + (endBottom - startBottom) * cropProgress

            // Compensamos la escala activa del hijo para que la escala compuesta interpola linealmente de zoomScale a targetCropScale.
            val currentZoomScale = 1f + (zoomScale - 1f) * (1f - cropProgress)
            val desiredTotalScale = zoomScale + (targetCropScale - zoomScale) * cropProgress
            val currentCropScale = desiredTotalScale / currentZoomScale.coerceAtLeast(0.05f)

            clipRect(
                left = left,
                top = top,
                right = right,
                bottom = bottom
            ) {
                scale(
                    scaleX = currentCropScale,
                    scaleY = currentCropScale,
                    pivot = center
                ) {
                    this@drawWithContent.drawContent()
                }
            }
        } else {
            drawContent()
        }
    }
}
