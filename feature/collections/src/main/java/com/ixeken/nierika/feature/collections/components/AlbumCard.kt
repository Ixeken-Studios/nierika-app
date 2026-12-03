package com.ixeken.nierika.feature.collections.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.Album

/**
 * Tarjeta individual de álbum fotográfico para la retícula y lista de colecciones.
 * Comparte la portada redondeada con efecto táctil window-peek en graphicsLayer y alterna entre
 * bloque vertical en cuadrícula o fila horizontal limpia al activar modo lista.
 */
@Composable
fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    isListMode: Boolean = false,
    isDragging: Boolean = false,
    onMoveBefore: (() -> Unit)? = null,
    onMoveAfter: (() -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens
    val microTokens = tokens.microMotion
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && !isDragging) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "albumCardPeekPress"
    )
    val dragContainerColor by animateColorAsState(
        targetValue = if (isDragging) tokens.colors.surfaceContainerHigh else Color.Transparent,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "albumCardDragSurface"
    )
    val moveBeforeLabel = stringResource(R.string.action_move_album_before)
    val moveAfterLabel = stringResource(R.string.action_move_album_after)
    val reorderSemanticsModifier = if (onMoveBefore != null || onMoveAfter != null) {
        Modifier.semantics {
            val actions = ArrayList<CustomAccessibilityAction>(2)
            if (onMoveBefore != null) {
                actions.add(
                    CustomAccessibilityAction(moveBeforeLabel) {
                        onMoveBefore()
                        true
                    }
                )
            }
            if (onMoveAfter != null) {
                actions.add(
                    CustomAccessibilityAction(moveAfterLabel) {
                        onMoveAfter()
                        true
                    }
                )
            }
            customActions = actions
        }
    } else {
        Modifier
    }

    if (isListMode) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(tokens.shapes.medium)
                .then(reorderSemanticsModifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                )
                .background(dragContainerColor)
                .padding(vertical = tokens.spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
        ) {
            AlbumCoverThumbnail(
                coverUri = album.coverUri,
                contentDescription = album.name,
                shape = tokens.shapes.medium,
                fallbackIconSize = 32.dp,
                pressProgressProvider = { pressProgress },
                frameScaleTarget = microTokens.peekCardScale,
                coverScaleTarget = microTokens.peekCoverScale,
                modifier = Modifier.size(72.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.album_items_count, album.itemCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        val cardShape = if (isCompact) tokens.shapes.medium else tokens.shapes.large
        val titleStyle = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium
        val fallbackIconSize = if (isCompact) 32.dp else 48.dp

        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(cardShape)
                .then(reorderSemanticsModifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                )
                .background(dragContainerColor),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AlbumCoverThumbnail(
                coverUri = album.coverUri,
                contentDescription = album.name,
                shape = cardShape,
                fallbackIconSize = fallbackIconSize,
                pressProgressProvider = { pressProgress },
                frameScaleTarget = microTokens.peekCardScale,
                coverScaleTarget = microTokens.peekCoverScale,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.0f)
            )

            Spacer(modifier = Modifier.height(tokens.spacing.elementGap))

            Text(
                text = album.name,
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.album_items_count, album.itemCount),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlbumCoverThumbnail(
    coverUri: String?,
    contentDescription: String,
    shape: Shape,
    fallbackIconSize: Dp,
    pressProgressProvider: () -> Float,
    frameScaleTarget: Float,
    coverScaleTarget: Float,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = pressProgressProvider().coerceIn(0f, 1.1f)
                val frameScale = 1f - (1f - frameScaleTarget) * p
                scaleX = frameScale
                scaleY = frameScale
            }
            .clip(shape)
            .background(tokens.colors.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (!coverUri.isNullOrEmpty()) {
            val coverRequest = remember(coverUri) {
                ImageRequest.Builder(context)
                    .data(coverUri)
                    .memoryCacheKey("${coverUri}_cover")
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = coverRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = pressProgressProvider().coerceIn(0f, 1.1f)
                        val coverScale = 1f + (coverScaleTarget - 1f) * p
                        scaleX = coverScale
                        scaleY = coverScale
                    }
            )
        } else {
            Icon(
                painter = painterResource(NierikaIcons.Folder),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier
                    .size(fallbackIconSize)
                    .graphicsLayer {
                        val p = pressProgressProvider().coerceIn(0f, 1.1f)
                        val coverScale = 1f + (coverScaleTarget - 1f) * p
                        scaleX = coverScale
                        scaleY = coverScale
                    }
            )
        }
    }
}
