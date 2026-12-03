package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.annotation.DrawableRes
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Contador numerico odometrico que anima digito por digito segun su valor posicional.
 * Reutilizable en barras de seleccion multiple e indicadores acumulativos de salto de video.
 */
@Composable
fun NierikaOdometerCount(
    count: Int,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    var prevCount by remember { mutableIntStateOf(count) }
    val isIncreasing = count >= prevCount
    SideEffect {
        prevCount = count
    }
    val countStr = remember(count) { count.toString() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier.clipToBounds()
    ) {
        countStr.forEachIndexed { i, digitChar ->
            val placeValue = countStr.length - 1 - i
            key(placeValue) {
                AnimatedContent(
                    targetState = digitChar,
                    transitionSpec = {
                        if (isIncreasing) {
                            slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { it } togetherWith
                                    slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { -it }
                        } else {
                            slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { -it } togetherWith
                                    slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { it }
                        }
                    },
                    modifier = Modifier.clipToBounds(),
                    label = "odometerDigit_$placeValue"
                ) { char ->
                    Text(
                        text = char.toString(),
                        color = color,
                        style = style,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * TopBar oficial para el modo de Seleccion Multiple segun Material 3 Expressive.
 * Muestra el contador en capsula interactiva con boton de cierre y transiciones espaciales simetricas.
 * Admite un subtitulo opcional para identificar el destino en flujos de seleccion y acciones extra.
 */
@Composable
fun NierikaSelectionTopBar(
    selectedCount: Int,
    isAllSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    extraActions: (@Composable RowScope.() -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spacing.screenPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Capsula izquierda de cierre y conteo
        Box(modifier = Modifier.weight(1f, fill = false)) {
            NierikaPlainTooltipBox(
                tooltipText = stringResource(R.string.tooltip_cancel_selection)
            ) {
                Row(
                    modifier = Modifier
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.surfaceContainerHigh)
                        .clickable(onClick = onClearSelection)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Close),
                        contentDescription = stringResource(R.string.action_back),
                        tint = tokens.colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    val formatPattern = stringResource(R.string.items_selected_count)
                    val parts = remember(formatPattern) { formatPattern.split("%d", "%1\$d") }
                    val prefix = parts.getOrNull(0).orEmpty()
                    val suffix = parts.getOrNull(1).orEmpty()

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (prefix.isNotEmpty()) {
                                Text(
                                    text = prefix,
                                    color = tokens.colors.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val countStyle = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                            NierikaOdometerCount(
                                count = selectedCount,
                                color = tokens.colors.onSurface,
                                style = countStyle
                            )
                            if (suffix.isNotEmpty()) {
                                Text(
                                    text = suffix,
                                    color = tokens.colors.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Acciones derechas y Seleccionar Todo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
        ) {
            extraActions?.invoke(this)

            NierikaPlainTooltipBox(
                tooltipText = stringResource(R.string.tooltip_select_all)
            ) {
                IconButton(
                    onClick = onToggleSelectAll,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.surfaceContainerHigh)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.SelectAll),
                        contentDescription = stringResource(R.string.tooltip_select_all),
                        tint = if (isAllSelected && selectedCount > 0) tokens.colors.primary else tokens.colors.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Contenedor sincronizado que alterna entre la cabecera normal y NierikaSelectionTopBar.
 * Replica la fisica vertical simetrica de TimelineTopBarSection desde el borde superior
 * con recorte estricto y fondo solido en seleccion para evitar colisiones visuales entre textos.
 */
@Composable
fun NierikaSelectionTopBarSwitcher(
    isSelectionModeActive: Boolean,
    selectedCount: Int,
    isAllSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    selectionBackgroundColor: Color = MaterialTheme.tokens.colors.background,
    normalContent: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
    ) {
        AnimatedVisibility(
            visible = !isSelectionModeActive,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            normalContent()
        }

        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(30f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = NierikaPrimitives.space64)
                    .background(selectionBackgroundColor),
                contentAlignment = Alignment.Center
            ) {
                NierikaSelectionTopBar(
                    selectedCount = selectedCount,
                    isAllSelected = isAllSelected,
                    onClearSelection = onClearSelection,
                    onToggleSelectAll = onToggleSelectAll
                )
            }
        }
    }
}

/**
 * BottomBar oficial para el modo de Seleccion Multiple segun Material 3 Expressive.
 * Despliega uniformemente los botones de accion contextuales.
 */
@Composable
fun NierikaSelectionBottomBar(
    onRemoveFromAlbumClick: (() -> Unit)? = null,
    onRestoreClick: (() -> Unit)? = null,
    onShareClick: () -> Unit,
    onFavoriteClick: (() -> Unit)? = null,
    isAllFavorites: Boolean = false,
    onAddToAlbumClick: (() -> Unit)? = null,
    onSelectClick: (() -> Unit)? = null,
    onDeleteClick: () -> Unit,
    deleteLabel: String = stringResource(R.string.selection_action_trash),
    @DrawableRes deleteIcon: Int = NierikaIcons.Delete,
    deleteColor: Color = MaterialTheme.colorScheme.error,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    Surface(
        shape = tokens.shapes.large,
        color = tokens.floatingBar.containerSurface,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Quitar del Album si aplica
            if (onRemoveFromAlbumClick != null) {
                SelectionBarButton(
                    icon = NierikaIcons.FolderDelete,
                    label = stringResource(R.string.selection_action_remove_from_album),
                    contentDescription = stringResource(R.string.action_remove_from_album),
                    iconTint = tokens.colors.error,
                    textColor = tokens.colors.error,
                    onClick = onRemoveFromAlbumClick
                )
            }

            // 2. Restaurar si aplica a papelera
            if (onRestoreClick != null) {
                SelectionBarButton(
                    icon = NierikaIcons.RestoreFromTrash,
                    label = stringResource(R.string.selection_action_restore),
                    contentDescription = stringResource(R.string.action_restore_photo),
                    iconTint = tokens.colors.primary,
                    textColor = tokens.colors.primary,
                    onClick = onRestoreClick
                )
            }

            // 3. Compartir
            SelectionBarButton(
                icon = NierikaIcons.Share,
                label = stringResource(R.string.selection_action_share),
                contentDescription = stringResource(R.string.action_share),
                iconTint = tokens.colors.onSurface,
                textColor = tokens.colors.onSurface,
                onClick = onShareClick
            )

            // 4. Favoritos con estilo solido estricto
            if (onFavoriteClick != null) {
                SelectionBarButton(
                    icon = NierikaIcons.Favorite,
                    label = stringResource(R.string.selection_action_favorite),
                    contentDescription = stringResource(
                        if (isAllFavorites) R.string.action_remove_from_favorite else R.string.action_add_to_favorite
                    ),
                    iconTint = if (isAllFavorites) Color(0xFFE91E63) else tokens.colors.onSurface,
                    textColor = if (isAllFavorites) Color(0xFFE91E63) else tokens.colors.onSurface,
                    onClick = onFavoriteClick
                )
            }

            // 5. Agregar a Album
            if (onAddToAlbumClick != null) {
                SelectionBarButton(
                    icon = NierikaIcons.CreateNewFolder,
                    label = stringResource(R.string.selection_action_album),
                    contentDescription = stringResource(R.string.action_add_to_album),
                    iconTint = tokens.colors.onSurface,
                    textColor = tokens.colors.onSurface,
                    onClick = onAddToAlbumClick
                )
            }

            // 6. Seleccionar si Nierika fue invocada como selector
            if (onSelectClick != null) {
                SelectionBarButton(
                    icon = NierikaIcons.Check,
                    label = stringResource(R.string.action_select),
                    contentDescription = stringResource(R.string.action_select),
                    iconTint = tokens.colors.primary,
                    textColor = tokens.colors.primary,
                    onClick = onSelectClick
                )
            }

            // 7. Papelera / Eliminar
            SelectionBarButton(
                icon = deleteIcon,
                label = deleteLabel,
                contentDescription = deleteLabel,
                iconTint = deleteColor,
                textColor = deleteColor,
                onClick = onDeleteClick
            )
        }
    }
}

@Composable
private fun RowScope.SelectionBarButton(
    @DrawableRes icon: Int,
    label: String,
    contentDescription: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val tokens = MaterialTheme.tokens

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .clip(tokens.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = tokens.spacing.inlineGap, horizontal = 2.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                lineHeight = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
