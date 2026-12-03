package com.ixeken.nierika.feature.collections.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaHeartBeat
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import com.ixeken.nierika.core.designsystem.util.nierikaPressNudge

/**
 * Reaccion kinestetica tematica para cada mosaico de categoria del sistema.
 */
@Immutable
enum class CategoryTileReaction {
    HEART,
    HOP,
    WOBBLE,
    POP
}

/**
 * Mosaico tonal de categoría estilo Material 3 Expressive (Google Photos) con distribución vertical.
 * Emplea esquinas y colores semánticos normalizados junto a compresion tactil y reaccion tematica del icono.
 */
@Composable
fun CategoryGridTile(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    reaction: CategoryTileReaction = CategoryTileReaction.POP
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val microTokens = tokens.microMotion
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var tapTrigger by remember { mutableIntStateOf(0) }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) microTokens.peekCardScale else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "categoryTilePressScale"
    )

    val iconMotionModifier = when (reaction) {
        CategoryTileReaction.HEART -> Modifier.nierikaHeartBeat(likeTrigger = tapTrigger, unlikeTrigger = 0)
        CategoryTileReaction.HOP -> Modifier.nierikaPressNudge(isPressed = isPressed, offsetY = -microTokens.nudgeDistance)
        CategoryTileReaction.WOBBLE -> Modifier.nierikaImpulseRotation(trigger = tapTrigger, kickDegrees = 16f)
        CategoryTileReaction.POP -> Modifier.nierikaPopScale(trigger = tapTrigger, initialScale = 0.78f)
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .defaultMinSize(minHeight = 74.dp)
            .clip(tokens.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple()
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                tapTrigger++
                onClick()
            }
            .background(tokens.colors.surfaceContainerHigh)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier
                .size(26.dp)
                .then(iconMotionModifier)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = tokens.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Matriz simétrica de 3 columnas con los 6 mosaicos tonales de categorías del sistema (3×2).
 * Optimiza el espacio vertical en Colecciones organizando los accesos directos en 2 filas compactas.
 */
@Composable
fun CategoryGridSection(
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val gridGap = tokens.spacing.elementGap

    Grid(
        config = {
            val cols = if (constraints.maxWidth >= 560.dp.roundToPx()) 6 else 3
            repeat(cols) { column(1.fr) }
            flow = GridFlow.Row
            gap(gridGap)
        },
        modifier = modifier.fillMaxWidth()
    ) {
        CategoryGridTile(
            label = stringResource(R.string.category_favorites),
            icon = NierikaIcons.Favorite,
            reaction = CategoryTileReaction.HEART,
            onClick = { onCategoryClick("FAVORITES") },
            modifier = Modifier.fillMaxWidth()
        )
        CategoryGridTile(
            label = stringResource(R.string.category_videos),
            icon = NierikaIcons.VideoLibrary,
            reaction = CategoryTileReaction.HOP,
            onClick = { onCategoryClick("VIDEOS") },
            modifier = Modifier.fillMaxWidth()
        )
        CategoryGridTile(
            label = stringResource(R.string.category_screenshots),
            icon = NierikaIcons.Smartphone,
            reaction = CategoryTileReaction.POP,
            onClick = { onCategoryClick("SCREENSHOTS") },
            modifier = Modifier.fillMaxWidth()
        )
        CategoryGridTile(
            label = stringResource(R.string.category_camera),
            icon = NierikaIcons.PhotoCamera,
            reaction = CategoryTileReaction.POP,
            onClick = { onCategoryClick("CAMERA") },
            modifier = Modifier.fillMaxWidth()
        )
        CategoryGridTile(
            label = stringResource(R.string.category_not_in_album),
            icon = NierikaIcons.FolderOff,
            reaction = CategoryTileReaction.WOBBLE,
            onClick = { onCategoryClick("NOT_IN_ALBUM") },
            modifier = Modifier.fillMaxWidth()
        )
        CategoryGridTile(
            label = stringResource(R.string.category_trash),
            icon = NierikaIcons.Delete,
            iconTint = tokens.colors.error,
            reaction = CategoryTileReaction.WOBBLE,
            onClick = { onCategoryClick("TRASH") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Componente de estado vacío visual M3 Expressive para cuando no existen álbumes creados.
 * Sigue la jerarquía visual de TimelineEmptyState con contenedor tonal de icono interactivo y botón primario.
 */
@Composable
fun EmptyAlbumsState(
    onCreateAlbumClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    var emptyWinkTrigger by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(tokens.shapes.large)
            .background(tokens.colors.surfaceContainerHigh)
            .padding(horizontal = tokens.spacing.sectionGap, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    emptyWinkTrigger++
                }
                .background(tokens.colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(NierikaIcons.FolderOpen),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier
                    .size(40.dp)
                    .nierikaImpulseRotation(trigger = emptyWinkTrigger, kickDegrees = 14f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.empty_albums_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.colors.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(tokens.spacing.elementGap))

        Text(
            text = stringResource(R.string.empty_albums_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = tokens.spacing.screenPadding)
        )

        Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onCreateAlbumClick()
            },
            shape = tokens.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.colors.primary,
                contentColor = tokens.colors.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = tokens.spacing.sectionGap, vertical = tokens.spacing.mediumGap)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Add),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.action_create_album),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
