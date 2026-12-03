package com.ixeken.nierika.feature.viewer.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaRichTooltipBox
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaFavoriteBurst
import com.ixeken.nierika.core.designsystem.util.nierikaHeartBeat
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation

/**
 * Posicion ordinal del boton dentro del grupo conectado para determinar la curvatura de esquinas.
 */
private enum class ConnectedButtonPosition {
    SOLO,
    LEADING,
    MIDDLE,
    TRAILING
}

/**
 * Tipos de accion soportados en la barra de acciones del visor multimedia.
 */
private enum class ActionsPillButtonType {
    PICK,
    RESTORE,
    VAULT_RESTORE,
    EDIT,
    FAVORITE,
    INFO,
    REMOVE_FROM_ALBUM
}

/**
 * Calcula dinamicamente la forma conectada con morphing reactivo de Material 3 Expressive.
 * Transiciona entre esquinas asimetricas segun la posicion en el grupo y transforma el boton
 * en circular completo cuando se activa la condicion de override para favoritos.
 */
@Composable
private fun rememberConnectedShape(
    position: ConnectedButtonPosition,
    isPressed: Boolean,
    isCircleOverride: Boolean = false
): Shape {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val innerPercent by animateIntAsState(
        targetValue = when {
            isCircleOverride -> 50
            isPressed -> 10
            else -> 18
        },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedInnerCorner"
    )
    val outerPercent by animateIntAsState(
        targetValue = when {
            isCircleOverride -> 50
            isPressed -> 38
            else -> 50
        },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedOuterCorner"
    )

    return when (position) {
        ConnectedButtonPosition.SOLO -> CircleShape
        ConnectedButtonPosition.LEADING -> RoundedCornerShape(
            topStartPercent = outerPercent,
            bottomStartPercent = outerPercent,
            topEndPercent = innerPercent,
            bottomEndPercent = innerPercent
        )
        ConnectedButtonPosition.MIDDLE -> RoundedCornerShape(innerPercent)
        ConnectedButtonPosition.TRAILING -> RoundedCornerShape(
            topStartPercent = innerPercent,
            bottomStartPercent = innerPercent,
            topEndPercent = outerPercent,
            bottomEndPercent = outerPercent
        )
    }
}

/**
 * Boton individual del grupo conectado con superficie tonal y orden estricto de modificadores.
 */
@Composable
private fun ConnectedActionButton(
    onClick: () -> Unit,
    shape: Shape,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    buttonSize: Dp = 48.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shadowElevation: Dp = 4.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit
) {
    Surface(
        shape = shape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.38f),
        shadowElevation = shadowElevation,
        modifier = modifier
            .size(buttonSize)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(
                LocalContentColor provides (if (enabled) contentColor else contentColor.copy(alpha = 0.38f))
            ) {
                content()
            }
        }
    }
}

/**
 * Grupo de botones conectados de acciones rapidas del visor multimedia bajo Material 3 Expressive.
 * Reemplaza la capsula solida monolítica por un Connected Button Group con morphing espacial de esquinas,
 * transicionando el boton de favoritos a redondo solido en rojo cuando esta marcado como favorito.
 */
@Composable
fun MediaViewerActionsPill(
    isCompact: Boolean = true,
    isLandscape: Boolean = false,
    isItemInTrash: Boolean,
    isInVault: Boolean,
    isFavorite: Boolean,
    onPickMedia: (() -> Unit)? = null,
    onRestoreClick: () -> Unit = {},
    onRestoreFromVaultClick: (() -> Unit)? = null,
    onInfoClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onRemoveFromAlbumClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val btnSize = if (isCompact) 36.dp else if (isLandscape) 40.dp else 48.dp
    val icnSize = if (isCompact) 18.dp else if (isLandscape) 20.dp else 24.dp

    val activeActions = remember(isItemInTrash, isInVault, onPickMedia, onRestoreFromVaultClick, onRemoveFromAlbumClick) {
        buildList {
            if (onPickMedia != null) add(ActionsPillButtonType.PICK)
            if (isItemInTrash) {
                add(ActionsPillButtonType.RESTORE)
                add(ActionsPillButtonType.INFO)
            } else if (isInVault) {
                if (onRestoreFromVaultClick != null) add(ActionsPillButtonType.VAULT_RESTORE)
                add(ActionsPillButtonType.INFO)
            } else {
                add(ActionsPillButtonType.EDIT)
                add(ActionsPillButtonType.FAVORITE)
                add(ActionsPillButtonType.INFO)
                if (onRemoveFromAlbumClick != null) add(ActionsPillButtonType.REMOVE_FROM_ALBUM)
            }
        }
    }

    val totalCount = activeActions.size

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        activeActions.forEachIndexed { index, actionType ->
            val position = when {
                totalCount <= 1 -> ConnectedButtonPosition.SOLO
                index == 0 -> ConnectedButtonPosition.LEADING
                index == totalCount - 1 -> ConnectedButtonPosition.TRAILING
                else -> ConnectedButtonPosition.MIDDLE
            }

            when (actionType) {
                ActionsPillButtonType.PICK -> {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val shape = rememberConnectedShape(position, isPressed)

                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.action_select)) {
                        ConnectedActionButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPickMedia?.invoke()
                            },
                            shape = shape,
                            contentDescription = stringResource(R.string.action_select),
                            buttonSize = btnSize,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            interactionSource = interactionSource
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Check),
                                contentDescription = stringResource(R.string.action_select),
                                modifier = Modifier.size(icnSize)
                            )
                        }
                    }
                }
                ActionsPillButtonType.RESTORE -> {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val shape = rememberConnectedShape(position, isPressed)

                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.menu_restore)) {
                        ConnectedActionButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRestoreClick()
                            },
                            shape = shape,
                            contentDescription = stringResource(R.string.menu_restore),
                            buttonSize = btnSize,
                            contentColor = MaterialTheme.colorScheme.primary,
                            interactionSource = interactionSource
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.RestoreFromTrash),
                                contentDescription = stringResource(R.string.menu_restore),
                                modifier = Modifier.size(icnSize)
                            )
                        }
                    }
                }
                ActionsPillButtonType.VAULT_RESTORE -> {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val shape = rememberConnectedShape(position, isPressed)

                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.vault_action_restore)) {
                        ConnectedActionButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRestoreFromVaultClick?.invoke()
                            },
                            shape = shape,
                            contentDescription = stringResource(R.string.vault_action_restore),
                            buttonSize = btnSize,
                            contentColor = MaterialTheme.colorScheme.primary,
                            interactionSource = interactionSource
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.LockOpen),
                                contentDescription = stringResource(R.string.vault_action_restore),
                                modifier = Modifier.size(icnSize)
                            )
                        }
                    }
                }
                ActionsPillButtonType.EDIT -> {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val shape = rememberConnectedShape(position, isPressed)

                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_edit_media)) {
                        ConnectedActionButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEditClick()
                            },
                            shape = shape,
                            contentDescription = stringResource(R.string.action_edit),
                            buttonSize = btnSize,
                            interactionSource = interactionSource
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Tune),
                                contentDescription = stringResource(R.string.action_edit),
                                modifier = Modifier.size(icnSize)
                            )
                        }
                    }
                }
                ActionsPillButtonType.FAVORITE -> {
                    val tokens = MaterialTheme.tokens
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    var favBurstTrigger by remember { mutableIntStateOf(0) }
                    var unfavTrigger by remember { mutableIntStateOf(0) }
                    val shape = rememberConnectedShape(
                        position = position,
                        isPressed = isPressed,
                        isCircleOverride = isFavorite
                    )

                    val favoriteTint by animateColorAsState(
                        targetValue = if (isFavorite) tokens.microMotion.favoriteHeartColor else MaterialTheme.colorScheme.onSurface,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "favColorMorph"
                    )

                    // Contenedor exterior sin recorte con zIndex elevado para que las 8 chispas irradian sobre vecinos
                    Box(
                        modifier = Modifier
                            .zIndex(if (favBurstTrigger > 0) 2f else 0f)
                            .nierikaFavoriteBurst(
                                trigger = favBurstTrigger,
                                tokens = tokens.microMotion
                            )
                    ) {
                        NierikaPlainTooltipBox(
                            tooltipText = stringResource(
                                if (isFavorite) R.string.tooltip_favorite_remove else R.string.tooltip_favorite_add
                            )
                        ) {
                            ConnectedActionButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!isFavorite) {
                                        favBurstTrigger++
                                    } else {
                                        unfavTrigger++
                                    }
                                    onToggleFavorite()
                                },
                                shape = shape,
                                contentDescription = stringResource(R.string.action_favorite),
                                buttonSize = btnSize,
                                contentColor = favoriteTint,
                                interactionSource = interactionSource
                            ) {
                                Icon(
                                    painter = painterResource(if (isFavorite) NierikaIcons.Favorite else NierikaIcons.FavoriteBorder),
                                    contentDescription = stringResource(R.string.action_favorite),
                                    tint = favoriteTint,
                                    modifier = Modifier
                                        .size(icnSize)
                                        .nierikaHeartBeat(
                                            likeTrigger = favBurstTrigger,
                                            unlikeTrigger = unfavTrigger
                                        )
                                )
                            }
                        }
                    }
                }
                ActionsPillButtonType.INFO -> {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val shape = rememberConnectedShape(position, isPressed)

                    NierikaRichTooltipBox(
                        title = stringResource(R.string.tooltip_exif_info_title),
                        text = stringResource(R.string.tooltip_exif_info_desc)
                    ) {
                        ConnectedActionButton(
                            onClick = onInfoClick,
                            shape = shape,
                            contentDescription = stringResource(R.string.action_info),
                            buttonSize = btnSize,
                            interactionSource = interactionSource
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Info),
                                contentDescription = stringResource(R.string.action_info),
                                modifier = Modifier.size(icnSize)
                            )
                        }
                    }
                }
                ActionsPillButtonType.REMOVE_FROM_ALBUM -> {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val shape = rememberConnectedShape(position, isPressed)

                    NierikaRichTooltipBox(
                        title = stringResource(R.string.tooltip_remove_from_album_title),
                        text = stringResource(R.string.tooltip_remove_from_album_desc)
                    ) {
                        ConnectedActionButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRemoveFromAlbumClick?.invoke()
                            },
                            shape = shape,
                            contentDescription = stringResource(R.string.action_remove_from_album),
                            buttonSize = btnSize,
                            interactionSource = interactionSource
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.FolderDelete),
                                contentDescription = stringResource(R.string.action_remove_from_album),
                                modifier = Modifier.size(icnSize)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Agrupa los botones de Compartir y Eliminar en un Connected Button Group bajo Material 3 Expressive.
 * Se ubica a la izquierda del grupo de acciones principales en la vista horizontal para optimizar
 * la distribucion espacial superior y despejar los controles del reproductor en la parte inferior.
 */
@Composable
fun MediaViewerShareDeleteGroup(
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    isItemInTrash: Boolean,
    isInVault: Boolean,
    isLandscape: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val btnSize = if (isLandscape) 40.dp else 48.dp
    val icnSize = if (isLandscape) 20.dp else 24.dp

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isItemInTrash) {
            val shareInteractionSource = remember { MutableInteractionSource() }
            val isSharePressed by shareInteractionSource.collectIsPressedAsState()
            val shareShape = rememberConnectedShape(
                position = ConnectedButtonPosition.LEADING,
                isPressed = isSharePressed
            )

            NierikaPlainTooltipBox(
                tooltipText = stringResource(R.string.action_share)
            ) {
                ConnectedActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onShareClick()
                    },
                    shape = shareShape,
                    contentDescription = stringResource(R.string.action_share),
                    buttonSize = btnSize,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 4.dp,
                    interactionSource = shareInteractionSource
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Share),
                        contentDescription = stringResource(R.string.action_share),
                        modifier = Modifier.size(icnSize)
                    )
                }
            }
        }

        val deletePosition = if (isItemInTrash) ConnectedButtonPosition.SOLO else ConnectedButtonPosition.TRAILING
        val deleteInteractionSource = remember { MutableInteractionSource() }
        val isDeletePressed by deleteInteractionSource.collectIsPressedAsState()
        var deleteTrigger by remember { mutableIntStateOf(0) }
        val deleteShape = rememberConnectedShape(
            position = deletePosition,
            isPressed = isDeletePressed
        )
        val deleteContentColor = if (isItemInTrash || isInVault) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurface
        }

        NierikaRichTooltipBox(
            title = stringResource(
                if (isItemInTrash || isInVault) {
                    R.string.vault_action_delete_permanent
                } else {
                    R.string.tooltip_move_to_trash_title
                }
            ),
            text = stringResource(
                if (isItemInTrash || isInVault) {
                    R.string.vault_delete_dialog_desc
                } else {
                    R.string.tooltip_move_to_trash_desc
                }
            )
        ) {
            ConnectedActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    deleteTrigger++
                    onDeleteClick()
                },
                shape = deleteShape,
                contentDescription = stringResource(R.string.action_delete),
                buttonSize = btnSize,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = deleteContentColor,
                shadowElevation = 4.dp,
                interactionSource = deleteInteractionSource
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Delete),
                    contentDescription = stringResource(R.string.action_delete),
                    modifier = Modifier
                        .size(icnSize)
                        .nierikaImpulseRotation(trigger = deleteTrigger, kickDegrees = 16f)
                )
            }
        }
    }
}
