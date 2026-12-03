package com.ixeken.nierika.feature.viewer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.MediaItem

/**
 * Carrusel interactivo inferior de miniaturas sincronizado con el Pager del visor.
 *
 * Utiliza un Layout determinista centrado para anclar la fotografia activa exactamente
 * en el centro horizontal de la pantalla sin derivas acumulativas ni conflictos de fisica espacial.
 * El desplazamiento continuo durante el arrastre se delega a la fase de dibujo para evitar recomposiciones.
 */
@Composable
fun MediaThumbnailHeroCarousel(
    mediaItems: List<MediaItem>,
    pagerState: PagerState,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (mediaItems.size <= 1) return

    val density = LocalDensity.current
    val currentPage = pagerState.currentPage.coerceIn(0, mediaItems.lastIndex)

    val windowHalfSpan = 12
    val startIndex = (currentPage - windowHalfSpan).coerceAtLeast(0)
    val endIndex = (currentPage + windowHalfSpan).coerceAtMost(mediaItems.lastIndex)
    val visibleItems = remember(mediaItems, startIndex, endIndex) {
        mediaItems.subList(startIndex, endIndex + 1)
    }

    val selectedWidthDp = 44.dp
    val selectedHeightDp = 44.dp
    val unselectedWidthDp = 14.dp
    val unselectedHeightDp = 40.dp
    val spacingDp = 5.dp
    val neighborDistanceDp = 34.dp
    val unselectedDistanceDp = 19.dp

    val selectedWidthPx = with(density) { selectedWidthDp.roundToPx() }
    val selectedHeightPx = with(density) { selectedHeightDp.roundToPx() }
    val unselectedWidthPx = with(density) { unselectedWidthDp.roundToPx() }
    val unselectedHeightPx = with(density) { unselectedHeightDp.roundToPx() }
    val spacingPx = with(density) { spacingDp.roundToPx() }
    val neighborDistancePx = with(density) { neighborDistanceDp.roundToPx() }
    val unselectedDistancePx = with(density) { unselectedDistanceDp.roundToPx() }
    val containerHeightPx = with(density) { 46.dp.roundToPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                translationX = -pagerState.currentPageOffsetFraction * neighborDistancePx
            },
        contentAlignment = Alignment.Center
    ) {
        Layout(
            content = {
                for (i in visibleItems.indices) {
                    val originalIndex = startIndex + i
                    val item = visibleItems[i]
                    key("${item.id}_$originalIndex") {
                        ThumbnailHeroItem(
                            item = item,
                            isSelected = originalIndex == currentPage,
                            onClick = { onSelectIndex(originalIndex) }
                        )
                    }
                }
            }
        ) { measurables, constraints ->
            val placeables = measurables.mapIndexed { i, measurable ->
                val originalIndex = startIndex + i
                val isSelected = originalIndex == currentPage
                val width = if (isSelected) selectedWidthPx else unselectedWidthPx
                val height = if (isSelected) selectedHeightPx else unselectedHeightPx
                measurable.measure(
                    constraints.copy(
                        minWidth = width,
                        maxWidth = width,
                        minHeight = height,
                        maxHeight = height
                    )
                )
            }

            val viewportWidth = constraints.maxWidth
            val centerX = viewportWidth / 2

            layout(viewportWidth, containerHeightPx.coerceAtLeast(constraints.minHeight)) {
                placeables.forEachIndexed { i, placeable ->
                    val originalIndex = startIndex + i
                    val x = when {
                        originalIndex == currentPage -> centerX - (placeable.width / 2)
                        originalIndex < currentPage -> {
                            val steps = currentPage - originalIndex
                            centerX - (selectedWidthPx / 2) - spacingPx - unselectedWidthPx - ((steps - 1) * unselectedDistancePx)
                        }
                        else -> {
                            val steps = originalIndex - currentPage
                            centerX + (selectedWidthPx / 2) + spacingPx + ((steps - 1) * unselectedDistancePx)
                        }
                    }
                    val y = (containerHeightPx - placeable.height) / 2
                    placeable.placeRelative(x = x, y = y)
                }
            }
        }
    }
}

/**
 * Elemento visual individual de miniatura para el carrusel de exploracion rápida.
 *
 * Mantiene la inmutabilidad de formas y colores desde NierikaTokens sin instanciaciones en caliente.
 */
@Composable
private fun ThumbnailHeroItem(
    item: MediaItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val shape = if (isSelected) RoundedCornerShape(12.dp) else tokens.shapes.pill
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (isSelected) 1f else 0.65f }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .background(tokens.colors.surfaceContainerHigh)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 2.dp,
                        color = tokens.colors.primary,
                        shape = shape
                    )
                } else Modifier
            )
    ) {
        val context = LocalContext.current
        val heroThumbnailRequest = remember(item.uri) {
            ImageRequest.Builder(context)
                .data(item.uri)
                .size(160, 160)
                .memoryCacheKey("${item.uri}_hero_160")
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = heroThumbnailRequest,
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
