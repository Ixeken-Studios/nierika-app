package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaAnimatedCheckmark
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import com.ixeken.nierika.core.designsystem.util.shimmerEffect
import com.ixeken.nierika.core.designsystem.util.trackMediaBounds
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Componente estándar de celda fotográfica para cuadrículas en toda la aplicación Nierika.
 * Proporciona soporte uniforme para recorte según posición periférica de cuadrícula (`cellShape`),
 * insignias de vídeo, favoritos en color sólido, orden/check de selección múltiple,
 * carga optimizada con Coil 3 y animación de onda `shimmerEffect`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NierikaPhotoGridItem(
    uri: String,
    displayName: String? = null,
    isVideo: Boolean = false,
    isGif: Boolean = false,
    durationMillis: Long = 0L,
    isFavorite: Boolean = false,
    trashDaysRemaining: Int? = null,
    isSelected: Boolean = false,
    isAlreadyIncluded: Boolean = false,
    selectionIndex: Int? = null,
    isSelectionModeActive: Boolean = false,
    cellShape: Shape = NierikaPrimitives.shapeNone,
    targetRatio: Float = 1.0f,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val badgeSpec = LocalMediaBadgeSpec.current
    val tokens = MaterialTheme.tokens
    val microTokens = tokens.microMotion
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val isEffectivelySelected = isSelected && !isAlreadyIncluded
    val hasAnyBadge = (isGif && !isVideo) || isVideo || isFavorite || trashDaysRemaining != null
    val cellHazeState = remember(badgeSpec.style == BadgeVisualStyle.BLUR && hasAnyBadge) {
        if (badgeSpec.style == BadgeVisualStyle.BLUR && hasAnyBadge) HazeState() else null
    }

    // Escala y radio diferidos en fase de dibujo para seleccionar celdas sin re-layout a 120 FPS
    val selectionProgressState = animateFloatAsState(
        targetValue = if (isEffectivelySelected) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "photoGridSelectionProgress"
    )
    val selectedInnerShape = remember(microTokens.gridSelectedCorner, selectionProgressState) {
        RoundedCornerShape(
            object : CornerSize {
                override fun toPx(shapeSize: Size, density: Density): Float = with(density) {
                    (microTokens.gridSelectedCorner * selectionProgressState.value.coerceIn(0f, 1f)).toPx()
                }
            }
        )
    }

    var wasEffectivelySelected by remember(uri) { mutableStateOf(isEffectivelySelected) }
    var selectionPopTrigger by remember(uri) { mutableIntStateOf(0) }
    LaunchedEffect(isEffectivelySelected) {
        if (isEffectivelySelected && !wasEffectivelySelected) {
            selectionPopTrigger++
        }
        wasEffectivelySelected = isEffectivelySelected
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(targetRatio)
            .trackMediaBounds(uri)
            .clip(cellShape)
            .background(
                if (isEffectivelySelected) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surface
            )
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
    ) {
        if (uri.isNotEmpty()) {
            val context = LocalContext.current
            val thumbnailRequest = remember(uri) {
                ImageRequest.Builder(context)
                    .data(uri)
                    .size(512, 512)
                    .memoryCacheKey("${uri}_thumb_512")
                    .crossfade(false)
                    .build()
            }
            val painter = rememberAsyncImagePainter(model = thumbnailRequest)
            val painterState by painter.state.collectAsState()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = selectionProgressState.value.coerceIn(0f, 1.1f)
                        val scale = 1f - (1f - microTokens.gridSelectedScale) * p
                        scaleX = scale
                        scaleY = scale
                        if (p > 0.005f) {
                            shape = selectedInnerShape
                            clip = true
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (cellHazeState != null) Modifier.hazeSource(cellHazeState) else Modifier)
                ) {
                    if (painterState is AsyncImagePainter.State.Loading || painterState is AsyncImagePainter.State.Empty) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shimmerEffect()
                        )
                    }
                    Image(
                        painter = painter,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                NierikaMediaBadgesOverlay(
                    isVideo = isVideo,
                    isGif = isGif,
                    durationMillis = durationMillis,
                    isFavorite = isFavorite,
                    trashDaysRemaining = trashDaysRemaining,
                    isSelectionModeActive = isSelectionModeActive,
                    hazeState = cellHazeState,
                    spec = badgeSpec
                )
            }
        }

        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec(), initialScale = 0.6f),
            exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec(), targetScale = 0.6f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .nierikaPopScale(trigger = selectionPopTrigger, initialScale = 0.68f)
                    .clip(CircleShape)
                    .then(
                        when {
                            isAlreadyIncluded -> {
                                Modifier
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            }
                            isEffectivelySelected -> {
                                Modifier
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            }
                            else -> {
                                Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isAlreadyIncluded -> {
                        Icon(
                            painter = painterResource(NierikaIcons.Check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    isEffectivelySelected && selectionIndex != null -> {
                        AnimatedContent(
                            targetState = selectionIndex,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { it } togetherWith
                                            slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { -it }
                                } else {
                                    slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { -it } togetherWith
                                            slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { it }
                                }
                            },
                            modifier = Modifier.clipToBounds(),
                            label = "photoGridSelectionIndex"
                        ) { index ->
                            Text(
                                text = index.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    isEffectivelySelected -> {
                        NierikaAnimatedCheckmark(
                            tint = MaterialTheme.colorScheme.onPrimary,
                            size = 16.dp
                        )
                    }
                }
            }
        }
    }
}


