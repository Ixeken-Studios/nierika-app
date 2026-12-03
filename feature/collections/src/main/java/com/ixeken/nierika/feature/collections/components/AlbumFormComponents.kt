package com.ixeken.nierika.feature.collections.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.FloatingToolbarDefaults
import com.ixeken.nierika.core.designsystem.component.HorizontalFloatingToolbar
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedFlowButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedToolbarButton
import com.ixeken.nierika.core.designsystem.component.NierikaPhotoGridItem
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.feature.collections.AlbumFormMode
import kotlin.math.roundToInt

/**
 * Modelo inmutable que unifica las etiquetas del album y la accion final para agregar nuevas
 * dentro de un mismo flujo conectado de Material 3 Expressive.
 */
@Immutable
sealed interface AlbumFormTagItem {
    @Immutable
    data class Tag(val name: String) : AlbumFormTagItem

    @Immutable
    data object AddAction : AlbumFormTagItem
}

/**
 * Seccion de etiquetas del formulario delegada a NierikaConnectedFlowButtonGroup.
 * Mantiene los chips activos y el disparador para agregar etiquetas dentro de un unico FlowRow
 * sin bordes decorativos ni textos auxiliares cuando la lista esta vacia.
 */
@Composable
fun AlbumTagsFlowSection(
    selectedTags: List<String>,
    onAddTagClick: () -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val addTagLabel = stringResource(R.string.action_add_tag)

    val flowItems = remember(selectedTags) {
        selectedTags.map { AlbumFormTagItem.Tag(it) } + AlbumFormTagItem.AddAction
    }

    NierikaConnectedFlowButtonGroup(
        items = flowItems,
        isSelected = { it is AlbumFormTagItem.Tag },
        onItemSelected = { item ->
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            when (item) {
                is AlbumFormTagItem.AddAction -> onAddTagClick()
                is AlbumFormTagItem.Tag -> onRemoveTag(item.name)
            }
        },
        labelProvider = { item ->
            when (item) {
                is AlbumFormTagItem.Tag -> "#${item.name}"
                is AlbumFormTagItem.AddAction -> addTagLabel
            }
        },
        iconProvider = { item ->
            when (item) {
                is AlbumFormTagItem.Tag -> null
                is AlbumFormTagItem.AddAction -> NierikaIcons.Tag
            }
        },
        trailingIconProvider = { item ->
            when (item) {
                is AlbumFormTagItem.Tag -> NierikaIcons.Close
                is AlbumFormTagItem.AddAction -> null
            }
        },
        onTrailingIconClick = { item ->
            if (item is AlbumFormTagItem.Tag) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onRemoveTag(item.name)
            }
        },
        selectedContainerColor = tokens.colors.secondaryContainer,
        selectedContentColor = tokens.colors.onSecondaryContainer,
        unselectedContainerColor = tokens.colors.surfaceContainerHigh,
        unselectedContentColor = tokens.colors.primary,
        contentPadding = PaddingValues(
            horizontal = tokens.spacing.mediumGap,
            vertical = tokens.spacing.elementGap
        ),
        fontSize = NierikaPrimitives.font14,
        iconSize = NierikaPrimitives.space16,
        modifier = modifier
    )
}

/**
 * Grupo segmentado interactivo para agregar multimedia y configurar la portada del album.
 * Mantiene la accion de agregar multimedia como fila unica cuando el borrador esta vacio
 * y acopla la fila de portada abajo con 3 dp de separacion al existir elementos.
 */
@Composable
fun AlbumMediaCoverSection(
    hasMedia: Boolean,
    effectiveCoverUri: String?,
    isCustomCover: Boolean,
    onAddMediaClick: () -> Unit,
    onChangeCoverClick: () -> Unit,
    onResetCoverClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val segmentCount = if (hasMedia) 2 else 1

    NierikaSegmentedGroup(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NierikaSegmentedShapes.forIndex(0, segmentCount))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onAddMediaClick()
                }
                .background(tokens.colors.surfaceContainerHigh)
                .padding(tokens.spacing.screenPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
        ) {
            Icon(
                painter = painterResource(NierikaIcons.AddPhotoAlternate),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(NierikaPrimitives.space24)
            )

            Text(
                text = stringResource(R.string.album_form_add_media),
                style = tokens.typography.title,
                fontWeight = FontWeight.SemiBold,
                color = tokens.colors.onSurface
            )
        }

        AnimatedVisibility(
            visible = hasMedia && effectiveCoverUri != null,
            enter = expandVertically(animationSpec = motionScheme.defaultSpatialSpec()),
            exit = shrinkVertically(animationSpec = motionScheme.defaultSpatialSpec())
        ) {
            if (effectiveCoverUri != null) {
                val coverRequest = remember(effectiveCoverUri) {
                    ImageRequest.Builder(context)
                        .data(effectiveCoverUri)
                        .size(160, 160)
                        .memoryCacheKey("${effectiveCoverUri}_thumb_160")
                        .crossfade(false)
                        .build()
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(NierikaSegmentedShapes.Bottom)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onChangeCoverClick()
                        }
                        .background(tokens.colors.surfaceContainerHigh)
                        .padding(tokens.spacing.mediumGap),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = stringResource(R.string.album_form_album_cover),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(NierikaPrimitives.shape12)
                            .background(tokens.colors.surfaceContainerHighest)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.album_form_album_cover),
                            style = tokens.typography.title,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCustomCover) {
                                stringResource(R.string.album_form_cover_custom_badge)
                            } else {
                                stringResource(R.string.album_form_cover_auto_badge)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedVisibility(
                        visible = isCustomCover,
                        enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()),
                        exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec())
                    ) {
                        NierikaPlainTooltipBox(
                            tooltipText = stringResource(R.string.album_form_reset_cover_auto)
                        ) {
                            IconButtonWithAnimatedShape(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    onResetCoverClick()
                                },
                                buttonSize = 36.dp,
                                containerColor = tokens.colors.surfaceContainerHighest,
                                contentColor = tokens.colors.onSurfaceVariant
                            ) {
                                Icon(
                                    painter = painterResource(NierikaIcons.Autorenew),
                                    contentDescription = stringResource(R.string.album_form_reset_cover_auto),
                                    modifier = Modifier.size(NierikaPrimitives.space18)
                                )
                            }
                        }
                    }

                    NierikaPlainTooltipBox(
                        tooltipText = stringResource(R.string.album_form_change_cover)
                    ) {
                        IconButtonWithAnimatedShape(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onChangeCoverClick()
                            },
                            buttonSize = 40.dp,
                            containerColor = tokens.colors.surfaceContainerHighest,
                            contentColor = tokens.colors.onSurface
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Edit),
                                contentDescription = stringResource(R.string.album_form_change_cover),
                                modifier = Modifier.size(NierikaPrimitives.space20)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Celda multimedia del formulario que reutiliza NierikaPhotoGridItem para compartir cache,
 * shimmer e insignias NierikaMediaBadgesOverlay con el resto de la aplicacion.
 * Coloca el boton de retiro en la parte superior central sobresaliendo ligeramente sobre
 * la miniatura para evitar colisiones con cualquier esquina de insignias multimedia.
 */
@Composable
fun AlbumFormMediaGridCell(
    photo: MediaItem,
    cellShape: Shape,
    isCover: Boolean,
    onSelectAsCover: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val protrudeOffsetPx = remember(density) {
        with(density) { NierikaPrimitives.space6.toPx().roundToInt() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = NierikaPrimitives.space8)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            NierikaPhotoGridItem(
                uri = photo.uri,
                displayName = photo.displayName,
                isVideo = photo.isVideo || photo.mimeType.startsWith("video/"),
                isGif = photo.isGif,
                durationMillis = photo.durationMillis,
                isFavorite = photo.isFavorite,
                cellShape = cellShape,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSelectAsCover()
                }
            )

            if (isCover) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(2.5.dp, tokens.colors.primary, cellShape)
                )
            }
        }

        // Blanco tactil accesible de 48 dp centrado sobre el borde superior para evitar colision con esquinas
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, -protrudeOffsetPx) }
                .zIndex(2f)
                .size(NierikaPrimitives.space48)
                .clip(tokens.shapes.pill)
                .clickable(role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onRemoveClick()
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .size(NierikaPrimitives.space24)
                    .clip(CircleShape)
                    .border(2.dp, tokens.colors.background, CircleShape)
                    .background(tokens.colors.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Close),
                    contentDescription = stringResource(R.string.album_form_remove_media),
                    tint = tokens.colors.onSurface,
                    modifier = Modifier.size(NierikaPrimitives.space14)
                )
            }
        }
    }
}

/**
 * Barra inferior flotante del formulario alineada al patron conectado de TrashFloatingActionBar.
 * Ubica Cerrar y Guardar al alcance del pulgar, reservando un boton satelite independiente
 * en tono de error unicamente para eliminar el album durante la edicion.
 */
@Composable
fun AlbumFormBottomBar(
    mode: AlbumFormMode,
    isSaveReady: Boolean,
    onCloseClick: () -> Unit,
    onSaveClick: () -> Unit,
    onDeleteAlbumClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                horizontal = tokens.spacing.screenPadding,
                vertical = tokens.spacing.screenPadding
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
    ) {
        HorizontalFloatingToolbar(
            modifier = Modifier.weight(1f, fill = false),
            containerColor = tokens.colors.surfaceContainerHigh,
            shape = tokens.shapes.pill,
            contentPadding = PaddingValues(tokens.spacing.elementGap),
            horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
        ) {
            NierikaConnectedToolbarButton(
                icon = NierikaIcons.Close,
                label = stringResource(R.string.action_close),
                tooltipText = stringResource(R.string.action_close),
                isLeading = true,
                containerColor = tokens.colors.surfaceContainerHighest,
                contentColor = tokens.colors.onSurface,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onCloseClick()
                }
            )

            NierikaConnectedToolbarButton(
                icon = NierikaIcons.Check,
                label = stringResource(R.string.action_save),
                tooltipText = stringResource(R.string.action_save),
                isLeading = false,
                containerColor = if (isSaveReady) {
                    tokens.colors.primary
                } else {
                    tokens.colors.surfaceContainerHighest
                },
                contentColor = if (isSaveReady) {
                    tokens.colors.onPrimary
                } else {
                    tokens.colors.onSurfaceVariant
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSaveClick()
                }
            )
        }

        if (mode == AlbumFormMode.EDIT && onDeleteAlbumClick != null) {
            NierikaPlainTooltipBox(
                tooltipText = stringResource(R.string.album_detail_delete_album)
            ) {
                IconButtonWithAnimatedShape(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onDeleteAlbumClick()
                    },
                    modifier = Modifier.semantics { role = Role.Button },
                    buttonSize = NierikaPrimitives.space56,
                    restCornerPercent = 50,
                    pressedCornerPercent = 24,
                    containerColor = tokens.colors.errorContainer,
                    contentColor = tokens.colors.onErrorContainer,
                    shadowElevation = FloatingToolbarDefaults.ShadowElevation
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.FolderDelete),
                        contentDescription = stringResource(R.string.album_detail_delete_album),
                        modifier = Modifier.size(NierikaPrimitives.space24)
                    )
                }
            }
        }
    }
}
