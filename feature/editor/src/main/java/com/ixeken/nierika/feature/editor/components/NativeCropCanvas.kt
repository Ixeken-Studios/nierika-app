package com.ixeken.nierika.feature.editor.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.model.CanvasBackgroundMode
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DeviceFrameFinish
import com.ixeken.nierika.feature.editor.model.DeviceFrameFitMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameOrientation
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.DeviceScreenGlassColor
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.DrawPathData
import com.ixeken.nierika.feature.editor.model.TextStickerData
import com.ixeken.nierika.feature.editor.util.DeviceFrameRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lienzo interactivo 100% Jetpack Compose para recorte no destructivo, rotacion, reflejo,
 * expansion de lienzo y anotaciones sobre fotografias sin dependencias externas ni copias de bitmap.
 */
@Composable
fun NativeCropCanvas(
    mediaUri: String,
    rotationDegrees: Float,
    isFlippedHorizontally: Boolean,
    isFlippedVertically: Boolean,
    aspectRatio: CropAspectRatio,
    customAspectRatioPair: Pair<Float, Float>? = null,
    photoCropBounds: Rect? = null,
    onCropBoundsChanged: (Rect?) -> Unit = {},
    colorMatrix: ColorMatrix? = null,
    isCropMode: Boolean = true,
    isCanvasExpansionMode: Boolean = false,
    isCanvasEnabled: Boolean = false,
    canvasPaddingX: Float = 0f,
    canvasPaddingY: Float = 0f,
    canvasBgMode: CanvasBackgroundMode = CanvasBackgroundMode.BLUR,
    canvasBlurRadius: Float = 25f,
    canvasSolidColor: Color = Color.Black,
    deviceFrameType: DeviceFrameType = DeviceFrameType.NONE,
    deviceFrameOrientation: DeviceFrameOrientation = DeviceFrameOrientation.PORTRAIT,
    deviceFrameFitMode: DeviceFrameFitMode = DeviceFrameFitMode.FIT,
    deviceFrameFinish: DeviceFrameFinish = DeviceFrameFinish.BLACK,
    isDrawingMode: Boolean = false,
    drawingPaths: List<DrawPathData> = emptyList(),
    brushColor: Color = Color.Red,
    strokeWidth: Float = 10f,
    brushMode: DrawBrushMode = DrawBrushMode.PEN,
    isEraserActive: Boolean = (brushMode == DrawBrushMode.ERASER),
    onAddDrawingPath: (DrawPathData) -> Unit = {},
    isTextMode: Boolean = false,
    textStickers: List<TextStickerData> = emptyList(),
    onStickerGestureStart: () -> Unit = {},
    onUpdateTextStickerTransient: (TextStickerData) -> Unit = {},
    onEditTextSticker: (TextStickerData) -> Unit = {},
    onDeleteTextSticker: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val canvasBackground = tokens.colors.background
    val density = LocalDensity.current
    val context = LocalContext.current

    var cropRectState by remember { mutableStateOf<Rect?>(null) }
    var imageIntrinsicSize by remember(mediaUri) { mutableStateOf<Size?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Mapa pixelado bajo demanda respetando orientacion EXIF, rotacion, reflejo y recorte activo
    var mosaicBitmap by remember(mediaUri, rotationDegrees, isFlippedHorizontally, isFlippedVertically, photoCropBounds) {
        mutableStateOf<Bitmap?>(null)
    }
    val needsMosaic = (isDrawingMode && brushMode == DrawBrushMode.PIXELATE) || drawingPaths.any { it.isPixelate }

    LaunchedEffect(mediaUri, rotationDegrees, isFlippedHorizontally, isFlippedVertically, photoCropBounds, needsMosaic) {
        if (!needsMosaic || mosaicBitmap != null) return@LaunchedEffect
        val built = withContext(Dispatchers.IO) {
            buildOrientedMosaicBitmap(
                context = context,
                mediaUri = mediaUri,
                rotationDegrees = rotationDegrees,
                flipH = isFlippedHorizontally,
                flipV = isFlippedVertically,
                cropBounds = photoCropBounds
            )
        }
        mosaicBitmap = built
    }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDegrees,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "photoRotationAnimation"
    )
    val animatedScaleX by animateFloatAsState(
        targetValue = if (isFlippedHorizontally) -1f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "photoScaleXAnimation"
    )
    val animatedScaleY by animateFloatAsState(
        targetValue = if (isFlippedVertically) -1f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "photoScaleYAnimation"
    )

    val resolvedAspectRatio = remember(aspectRatio, customAspectRatioPair) {
        resolveAspectRatio(aspectRatio, customAspectRatioPair)
    }

    LaunchedEffect(isCropMode) {
        if (!isCropMode) {
            zoomScale = 1f
            panOffset = Offset.Zero
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(canvasBackground),
        contentAlignment = Alignment.Center
    ) {
        val containerWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val rotationFitScale = remember(imageIntrinsicSize, rotationDegrees, containerWidth, containerHeight) {
            computeRotationFitScale(imageIntrinsicSize, rotationDegrees, containerWidth, containerHeight)
        }
        val animatedRotationFitScale by animateFloatAsState(
            targetValue = rotationFitScale,
            animationSpec = motionScheme.defaultSpatialSpec(),
            label = "photoRotationFitScale"
        )

        val imageBounds = remember(imageIntrinsicSize, rotationDegrees, rotationFitScale, containerWidth, containerHeight) {
            computeFittedMediaBounds(imageIntrinsicSize, rotationDegrees, rotationFitScale, containerWidth, containerHeight)
        }

        val baseImgW = imageIntrinsicSize?.let {
            val s0 = minOf(containerWidth / it.width, containerHeight / it.height)
            it.width * s0
        } ?: containerWidth
        val baseImgH = imageIntrinsicSize?.let {
            val s0 = minOf(containerWidth / it.width, containerHeight / it.height)
            it.height * s0
        } ?: containerHeight

        LaunchedEffect(isCropMode, resolvedAspectRatio, imageBounds, photoCropBounds) {
            if (!isCropMode && cropRectState != null) return@LaunchedEffect
            val availW = imageBounds.width
            val availH = imageBounds.height
            if (availW <= 1f || availH <= 1f) return@LaunchedEffect

            val (rectW, rectH) = when {
                resolvedAspectRatio != null -> {
                    if (availW / availH > resolvedAspectRatio) {
                        Pair(availH * resolvedAspectRatio, availH)
                    } else {
                        Pair(availW, availW / resolvedAspectRatio)
                    }
                }
                photoCropBounds != null -> Pair(photoCropBounds.width * availW, photoCropBounds.height * availH)
                else -> Pair(availW, availH)
            }

            val left = if (photoCropBounds != null && resolvedAspectRatio == null) {
                imageBounds.left + photoCropBounds.left * availW
            } else {
                imageBounds.left + (availW - rectW) / 2f
            }
            val top = if (photoCropBounds != null && resolvedAspectRatio == null) {
                imageBounds.top + photoCropBounds.top * availH
            } else {
                imageBounds.top + (availH - rectH) / 2f
            }

            val newCrop = Rect(left, top, left + rectW, top + rectH)
            cropRectState = newCrop
            if (isCropMode) {
                onCropBoundsChanged(normalizeCropRect(newCrop, imageBounds))
            }
        }

        val currentCropRect = cropRectState ?: imageBounds

        // Previsualizacion WYSIWYG del recorte no destructivo al salir de Crop
        val isRotated90 = (abs(rotationDegrees.toInt() / 90) % 2) == 1
        val dispW = if (isRotated90) baseImgH * rotationFitScale else baseImgW
        val dispH = if (isRotated90) baseImgW * rotationFitScale else baseImgH

        val isCroppedPreview = !isCropMode && photoCropBounds != null &&
            (photoCropBounds.left > 0.005f || photoCropBounds.top > 0.005f ||
                photoCropBounds.right < 0.995f || photoCropBounds.bottom < 0.995f)

        val cropPixelW = if (isCroppedPreview) (dispW * photoCropBounds.width).coerceAtLeast(10f) else dispW
        val cropPixelH = if (isCroppedPreview) (dispH * photoCropBounds.height).coerceAtLeast(10f) else dispH
        val cropFitScale = if (isCroppedPreview && cropPixelW > 0f && cropPixelH > 0f) {
            minOf(containerWidth / cropPixelW, containerHeight / cropPixelH)
        } else {
            1f
        }
        val displayBoxW = cropPixelW * cropFitScale
        val displayBoxH = cropPixelH * cropFitScale

        val cropCenterX = if (isCroppedPreview) (photoCropBounds.left + photoCropBounds.right) / 2f else 0.5f
        val cropCenterY = if (isCroppedPreview) (photoCropBounds.top + photoCropBounds.bottom) / 2f else 0.5f
        val cropOffsetX = (0.5f - cropCenterX) * (dispW * cropFitScale)
        val cropOffsetY = (0.5f - cropCenterY) * (dispH * cropFitScale)

        val imageRequest = remember(mediaUri) {
            ImageRequest.Builder(context)
                .data(mediaUri)
                .crossfade(false)
                .build()
        }
        val colorFilter = remember(colorMatrix) { colorMatrix?.let { ColorFilter.colorMatrix(it) } }

        val hasDeviceFrame = deviceFrameType != DeviceFrameType.NONE
        val isCanvasActive = !isCropMode && (
            (hasDeviceFrame && (isCanvasExpansionMode || isCanvasEnabled)) ||
                ((isCanvasExpansionMode || isCanvasEnabled) && (canvasPaddingX > 0f || canvasPaddingY > 0f))
            )

        val devicePreviewLayout = remember(
            isCanvasActive,
            hasDeviceFrame,
            displayBoxW,
            displayBoxH,
            deviceFrameType,
            deviceFrameOrientation,
            canvasPaddingX,
            canvasPaddingY,
            containerWidth,
            containerHeight
        ) {
            if (isCanvasActive && hasDeviceFrame) {
                val baseLayout = DeviceFrameRenderer.computeLayout(
                    sourceWidth = displayBoxW,
                    sourceHeight = displayBoxH,
                    frameType = deviceFrameType,
                    orientation = deviceFrameOrientation,
                    paddingX = canvasPaddingX,
                    paddingY = canvasPaddingY,
                    maxDimension = Float.MAX_VALUE
                )
                val fitScale = minOf(
                    containerWidth / baseLayout.canvasWidth.toFloat().coerceAtLeast(1f),
                    containerHeight / baseLayout.canvasHeight.toFloat().coerceAtLeast(1f)
                ).coerceAtLeast(0.01f)
                baseLayout.scaledBy(fitScale)
            } else {
                null
            }
        }

        if (isCanvasActive && devicePreviewLayout != null) {
            val spatialFloatSpec = motionScheme.defaultSpatialSpec<Float>()
            val spatialRectSpec = motionScheme.defaultSpatialSpec<Rect>()

            // Interpolacion espacial continua al alternar Portrait/Landscape, Pixel/Fold y Fit/Fill
            val canvasW by animateFloatAsState(
                targetValue = devicePreviewLayout.canvasWidth.toFloat(),
                animationSpec = spatialFloatSpec,
                label = "deviceFrameCanvasW"
            )
            val canvasH by animateFloatAsState(
                targetValue = devicePreviewLayout.canvasHeight.toFloat(),
                animationSpec = spatialFloatSpec,
                label = "deviceFrameCanvasH"
            )
            val animatedDeviceRect by animateRectAsState(
                targetValue = devicePreviewLayout.deviceRect,
                animationSpec = spatialRectSpec,
                label = "deviceFrameOuterRect"
            )
            val screenRect by animateRectAsState(
                targetValue = devicePreviewLayout.screenRect,
                animationSpec = spatialRectSpec,
                label = "deviceFrameScreenRect"
            )
            val animatedOuterRadius by animateFloatAsState(
                targetValue = devicePreviewLayout.outerCornerRadius,
                animationSpec = spatialFloatSpec,
                label = "deviceFrameOuterRadius"
            )
            val animatedScreenRadius by animateFloatAsState(
                targetValue = devicePreviewLayout.screenCornerRadius,
                animationSpec = spatialFloatSpec,
                label = "deviceFrameScreenRadius"
            )
            val animatedBezel by animateFloatAsState(
                targetValue = devicePreviewLayout.bezelThickness,
                animationSpec = spatialFloatSpec,
                label = "deviceFrameBezel"
            )
            val animatedButtonProtrusion by animateFloatAsState(
                targetValue = devicePreviewLayout.buttonProtrusion,
                animationSpec = spatialFloatSpec,
                label = "deviceFrameButtons"
            )

            val animatedLayout = devicePreviewLayout.copy(
                canvasWidth = canvasW.roundToInt().coerceAtLeast(1),
                canvasHeight = canvasH.roundToInt().coerceAtLeast(1),
                deviceRect = animatedDeviceRect,
                screenRect = screenRect,
                outerCornerRadius = animatedOuterRadius.coerceAtLeast(0f),
                screenCornerRadius = animatedScreenRadius.coerceAtLeast(0f),
                bezelThickness = animatedBezel.coerceAtLeast(1f),
                buttonProtrusion = animatedButtonProtrusion.coerceAtLeast(0f)
            )
            val screenShape = remember(animatedLayout.screenCornerRadius) {
                RoundedCornerShape(with(density) { animatedLayout.screenCornerRadius.toDp() })
            }
            val targetMediaDstRect = remember(displayBoxW, displayBoxH, devicePreviewLayout.screenRect, deviceFrameFitMode) {
                DeviceFrameRenderer.computeMediaDestinationRect(
                    sourceWidth = displayBoxW,
                    sourceHeight = displayBoxH,
                    screenRect = devicePreviewLayout.screenRect,
                    fitMode = deviceFrameFitMode
                )
            }
            val targetMediaScale = targetMediaDstRect.width / displayBoxW.coerceAtLeast(1f)
            val mediaToScreenScale by animateFloatAsState(
                targetValue = targetMediaScale,
                animationSpec = spatialFloatSpec,
                label = "deviceFrameFitFillScale"
            )
            val checkerLight = tokens.editor.transparentBackdropLight
            val checkerDark = tokens.editor.transparentBackdropDark
            val tilePx = with(density) { 12.dp.toPx() }

            Box(
                modifier = Modifier
                    .size(
                        with(density) { canvasW.coerceAtLeast(1f).toDp() },
                        with(density) { canvasH.coerceAtLeast(1f).toDp() }
                    )
                    .clipToBounds()
            ) {
                when (canvasBgMode) {
                    CanvasBackgroundMode.NONE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    drawTransparencyCheckerboard(
                                        lightColor = checkerLight,
                                        darkColor = checkerDark,
                                        tileSizePx = tilePx
                                    )
                                }
                        )
                    }

                    CanvasBackgroundMode.BLUR -> {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(canvasBlurRadius.dp)
                        )
                    }

                    CanvasBackgroundMode.SOLID -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(canvasSolidColor)
                        )
                    }
                }

                // Dibuja sombra y chasis detras del cristal recortado de la pantalla
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawIntoCanvas { canvas ->
                                DeviceFrameRenderer.drawShadowAndChassis(
                                    canvas = canvas.nativeCanvas,
                                    layout = animatedLayout,
                                    finish = deviceFrameFinish
                                )
                            }
                        }
                )

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = screenRect.left.roundToInt(),
                                y = screenRect.top.roundToInt()
                            )
                        }
                        .size(
                            width = with(density) { screenRect.width.coerceAtLeast(1f).toDp() },
                            height = with(density) { screenRect.height.coerceAtLeast(1f).toDp() }
                        )
                        .clip(screenShape)
                        .then(
                            if (deviceFrameFitMode == DeviceFrameFitMode.FIT) {
                                Modifier.background(DeviceScreenGlassColor)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        onSuccess = { state ->
                            imageIntrinsicSize = Size(
                                state.result.image.width.toFloat(),
                                state.result.image.height.toFloat()
                            )
                        },
                        modifier = Modifier
                            .requiredSize(
                                width = with(density) { (baseImgW * cropFitScale * mediaToScreenScale).toDp() },
                                height = with(density) { (baseImgH * cropFitScale * mediaToScreenScale).toDp() }
                            )
                            .graphicsLayer {
                                rotationZ = animatedRotation
                                scaleX = animatedScaleX * animatedRotationFitScale
                                scaleY = animatedScaleY * animatedRotationFitScale
                                translationX = cropOffsetX * mediaToScreenScale
                                translationY = cropOffsetY * mediaToScreenScale
                            }
                    )
                }
            }
        } else if (isCanvasActive) {
            val rawW = displayBoxW.coerceAtLeast(1f)
            val rawH = displayBoxH.coerceAtLeast(1f)
            val totalW = rawW * (1f + canvasPaddingX)
            val totalH = rawH * (1f + canvasPaddingY)
            val scaleToFit = minOf(containerWidth / totalW, containerHeight / totalH).coerceAtLeast(0.01f)
            val canvasW = totalW * scaleToFit
            val canvasH = totalH * scaleToFit
            val checkerLight = tokens.editor.transparentBackdropLight
            val checkerDark = tokens.editor.transparentBackdropDark
            val tilePx = with(density) { 12.dp.toPx() }

            Box(
                modifier = Modifier
                    .size(with(density) { canvasW.toDp() }, with(density) { canvasH.toDp() })
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                when (canvasBgMode) {
                    CanvasBackgroundMode.NONE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    drawTransparencyCheckerboard(
                                        lightColor = checkerLight,
                                        darkColor = checkerDark,
                                        tileSizePx = tilePx
                                    )
                                }
                        )
                    }

                    CanvasBackgroundMode.BLUR -> {
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(canvasBlurRadius.dp)
                        )
                    }

                    CanvasBackgroundMode.SOLID -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(canvasSolidColor)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(with(density) { (rawW * scaleToFit).toDp() }, with(density) { (rawH * scaleToFit).toDp() })
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        onSuccess = { state ->
                            imageIntrinsicSize = Size(
                                state.result.image.width.toFloat(),
                                state.result.image.height.toFloat()
                            )
                        },
                        modifier = Modifier
                            .requiredSize(
                                width = with(density) { (baseImgW * cropFitScale * scaleToFit).toDp() },
                                height = with(density) { (baseImgH * cropFitScale * scaleToFit).toDp() }
                            )
                            .graphicsLayer {
                                rotationZ = animatedRotation
                                scaleX = animatedScaleX * animatedRotationFitScale
                                scaleY = animatedScaleY * animatedRotationFitScale
                                translationX = cropOffsetX * scaleToFit
                                translationY = cropOffsetY * scaleToFit
                            }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(
                        width = with(density) { displayBoxW.toDp() },
                        height = with(density) { displayBoxH.toDp() }
                    )
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    onSuccess = { state ->
                        imageIntrinsicSize = Size(
                            state.result.image.width.toFloat(),
                            state.result.image.height.toFloat()
                        )
                    },
                    modifier = Modifier
                        .requiredSize(
                            width = with(density) { (baseImgW * cropFitScale).toDp() },
                            height = with(density) { (baseImgH * cropFitScale).toDp() }
                        )
                        .graphicsLayer {
                            rotationZ = animatedRotation
                            scaleX = animatedScaleX * zoomScale * animatedRotationFitScale
                            scaleY = animatedScaleY * zoomScale * animatedRotationFitScale
                            translationX = if (isCropMode) panOffset.x else cropOffsetX
                            translationY = if (isCropMode) panOffset.y else cropOffsetY
                        }
                )
            }

            if (isCropMode) {
                EditorCropOverlay(
                    currentCropRect = currentCropRect,
                    mediaBounds = imageBounds,
                    targetAspectRatio = resolvedAspectRatio,
                    onCropRectChange = { updated ->
                        cropRectState = updated
                        onCropBoundsChanged(normalizeCropRect(updated, imageBounds))
                    },
                    onMultiTouchTransform = { zoomDelta, panDelta ->
                        zoomScale = (zoomScale * zoomDelta).coerceIn(1.0f, 5.0f)
                        panOffset += panDelta
                    }
                )
            }
        }

        val targetBounds = remember(
            isCanvasActive,
            devicePreviewLayout,
            isCroppedPreview,
            displayBoxW,
            displayBoxH,
            canvasPaddingX,
            canvasPaddingY,
            containerWidth,
            containerHeight,
            imageBounds
        ) {
            when {
                isCanvasActive && devicePreviewLayout != null -> {
                    val cW = devicePreviewLayout.canvasWidth.toFloat()
                    val cH = devicePreviewLayout.canvasHeight.toFloat()
                    val cLeft = (containerWidth - cW) / 2f
                    val cTop = (containerHeight - cH) / 2f
                    Rect(cLeft, cTop, cLeft + cW, cTop + cH)
                }
                isCanvasActive -> {
                    val rawW = displayBoxW.coerceAtLeast(1f)
                    val rawH = displayBoxH.coerceAtLeast(1f)
                    val totalW = rawW * (1f + canvasPaddingX)
                    val totalH = rawH * (1f + canvasPaddingY)
                    val scaleToFit = minOf(containerWidth / totalW, containerHeight / totalH).coerceAtLeast(0.01f)
                    val cW = totalW * scaleToFit
                    val cH = totalH * scaleToFit
                    val cLeft = (containerWidth - cW) / 2f
                    val cTop = (containerHeight - cH) / 2f
                    Rect(cLeft, cTop, cLeft + cW, cTop + cH)
                }
                isCroppedPreview -> {
                    val left = (containerWidth - displayBoxW) / 2f
                    val top = (containerHeight - displayBoxH) / 2f
                    Rect(left, top, left + displayBoxW, top + displayBoxH)
                }
                else -> imageBounds
            }
        }

        val pixelShaderBrush = remember(mosaicBitmap, targetBounds) {
            mosaicBitmap?.let { bmp ->
                val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                val matrix = Matrix().apply {
                    postScale(targetBounds.width / bmp.width.toFloat(), targetBounds.height / bmp.height.toFloat())
                    postTranslate(targetBounds.left, targetBounds.top)
                }
                shader.setLocalMatrix(matrix)
                ShaderBrush(shader)
            }
        }

        if (!isCropMode && (isDrawingMode || isTextMode || drawingPaths.isNotEmpty() || textStickers.isNotEmpty())) {
            MediaMarkupOverlay(
                targetBounds = targetBounds,
                isDrawingMode = isDrawingMode,
                isTextMode = isTextMode,
                drawingPaths = drawingPaths,
                brushColor = brushColor,
                strokeWidth = strokeWidth,
                brushMode = brushMode,
                isEraserActive = isEraserActive,
                pixelShaderBrush = pixelShaderBrush,
                onAddDrawingPath = onAddDrawingPath,
                textStickers = textStickers,
                onStickerGestureStart = onStickerGestureStart,
                onUpdateTextStickerTransient = onUpdateTextStickerTransient,
                onEditTextSticker = onEditTextSticker,
                onDeleteTextSticker = onDeleteTextSticker
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTransparencyCheckerboard(
    lightColor: Color,
    darkColor: Color,
    tileSizePx: Float
) {
    drawRect(color = darkColor)
    val step = tileSizePx.coerceAtLeast(4f)
    val cols = (size.width / step).toInt() + 1
    val rows = (size.height / step).toInt() + 1
    val tileSize = Size(step, step)
    for (row in 0 until rows) {
        val top = row * step
        for (col in 0 until cols) {
            if ((row + col) % 2 == 0) {
                drawRect(
                    color = lightColor,
                    topLeft = Offset(col * step, top),
                    size = tileSize
                )
            }
        }
    }
}

private fun buildOrientedMosaicBitmap(
    context: android.content.Context,
    mediaUri: String,
    rotationDegrees: Float,
    flipH: Boolean,
    flipV: Boolean,
    cropBounds: Rect?
): Bitmap? {
    var decoded: Bitmap? = null
    var oriented: Bitmap? = null
    var cropped: Bitmap? = null
    return try {
        val uri = Uri.parse(mediaUri)
        val exifOrientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val exifRotation = when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270f
            else -> 0f
        }
        val exifFlipH = exifOrientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
        val exifFlipV = exifOrientation == ExifInterface.ORIENTATION_FLIP_VERTICAL

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        var sample = 1
        while (boundsOpts.outWidth / sample > 1024 || boundsOpts.outHeight / sample > 1024) {
            sample *= 2
        }
        decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val totalRot = (exifRotation + rotationDegrees) % 360f
        val finalFlipH = flipH xor exifFlipH
        val finalFlipV = flipV xor exifFlipV
        oriented = if (totalRot != 0f || finalFlipH || finalFlipV) {
            val m = Matrix().apply {
                postRotate(totalRot)
                postScale(if (finalFlipH) -1f else 1f, if (finalFlipV) -1f else 1f, decoded.width / 2f, decoded.height / 2f)
            }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
        } else {
            decoded
        }

        cropped = if (cropBounds != null &&
            (cropBounds.left > 0.005f || cropBounds.top > 0.005f || cropBounds.right < 0.995f || cropBounds.bottom < 0.995f)
        ) {
            val x = (cropBounds.left * oriented.width).roundToInt().coerceIn(0, (oriented.width - 1).coerceAtLeast(0))
            val y = (cropBounds.top * oriented.height).roundToInt().coerceIn(0, (oriented.height - 1).coerceAtLeast(0))
            val w = (cropBounds.width * oriented.width).roundToInt().coerceIn(1, (oriented.width - x).coerceAtLeast(1))
            val h = (cropBounds.height * oriented.height).roundToInt().coerceIn(1, (oriented.height - y).coerceAtLeast(1))
            Bitmap.createBitmap(oriented, x, y, w, h)
        } else {
            oriented
        }

        val block = (cropped.width / 80).coerceIn(6, 18)
        val small = Bitmap.createScaledBitmap(
            cropped,
            (cropped.width / block).coerceAtLeast(1),
            (cropped.height / block).coerceAtLeast(1),
            false
        )
        val pixelated = Bitmap.createScaledBitmap(small, cropped.width, cropped.height, false)
        if (small !== pixelated) small.recycle()
        pixelated
    } catch (_: Exception) {
        null
    } finally {
        if (decoded != null && decoded !== oriented && decoded !== cropped) decoded.recycle()
        if (oriented != null && oriented !== cropped) oriented.recycle()
        cropped?.recycle()
    }
}
