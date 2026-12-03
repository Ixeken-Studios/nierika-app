package com.ixeken.nierika.feature.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldDefaults
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldTrailingIcon
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.AlbumSortOrder

/**
 * Modal BottomSheet oficial M3 Expressive para "Add to album".
 * Muestra barra de búsqueda interactiva, selector de ordenamiento cíclico, opción "New album" y lista de álbumes creados.
 * Restringe los gestos de deslizamiento exclusivamente al tirador superior para evitar cierres accidentales al desplazarse.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddToAlbumBottomSheet(
    isVisible: Boolean,
    albums: List<Album>,
    onDismiss: () -> Unit,
    onCreateNewAlbumClick: () -> Unit,
    onAlbumSelected: (Album) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    val searchQueryState = rememberTextFieldState()
    val searchQuery = searchQueryState.text.toString()
    var sortOrder by remember { mutableStateOf(AlbumSortOrder.LAST_MODIFIED) }

    val filteredAlbums = remember(albums, searchQuery, sortOrder) {
        val searched = if (searchQuery.isBlank()) {
            albums
        } else {
            albums.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
        }

        when (sortOrder) {
            AlbumSortOrder.LAST_MODIFIED -> searched.sortedByDescending { it.createdAtMillis }
            AlbumSortOrder.DATE_CREATED -> searched.sortedBy { it.createdAtMillis }
            AlbumSortOrder.ALPHABETICALLY -> searched.sortedBy { it.name.lowercase() }
        }
    }

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        containerColor = tokens.colors.surfaceContainerHigh,
        contentColor = tokens.colors.onSurface,
        shape = tokens.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.screenPadding)
        ) {
            // Barra de Busqueda Expressive estilo pildora tonal
            val hasSearchQuery by remember {
                derivedStateOf { searchQueryState.text.isNotEmpty() }
            }
            TextField(
                state = searchQueryState,
                lineLimits = TextFieldLineLimits.SingleLine,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_all_albums),
                        style = tokens.typography.body,
                        color = tokens.textField.placeholderColor
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(NierikaIcons.Search),
                        contentDescription = null,
                        tint = tokens.colors.onSurfaceVariant,
                        modifier = Modifier.size(tokens.textField.iconSize - tokens.spacing.inlineGap)
                    )
                },
                trailingIcon = {
                    NierikaTextFieldTrailingIcon(
                        hasText = hasSearchQuery,
                        isError = false,
                        onClear = { searchQueryState.clearText() }
                    )
                },
                shape = tokens.textField.searchPillShape,
                colors = NierikaTextFieldDefaults.tonalColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            // Fila de Ordenamiento interactiva
            val sortLabel = when (sortOrder) {
                AlbumSortOrder.LAST_MODIFIED -> stringResource(R.string.sort_last_modified)
                AlbumSortOrder.DATE_CREATED -> stringResource(R.string.sort_date_created)
                AlbumSortOrder.ALPHABETICALLY -> stringResource(R.string.sort_alphabetically)
            }

            Row(
                modifier = Modifier
                    .clip(tokens.shapes.small)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        sortOrder = when (sortOrder) {
                            AlbumSortOrder.LAST_MODIFIED -> AlbumSortOrder.DATE_CREATED
                            AlbumSortOrder.DATE_CREATED -> AlbumSortOrder.ALPHABETICALLY
                            AlbumSortOrder.ALPHABETICALLY -> AlbumSortOrder.LAST_MODIFIED
                        }
                    }
                    .padding(vertical = tokens.spacing.inlineGap + 2.dp, horizontal = tokens.spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Sort),
                    contentDescription = null,
                    tint = tokens.colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = sortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.colors.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

            // Lista de Opciones y Álbumes
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = tokens.spacing.sectionGap + 4.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
            ) {
                // Opción 1: "New album" con ícono '+'
                item(contentType = "new_album_item") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tokens.shapes.medium)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onDismiss()
                                onCreateNewAlbumClick()
                            }
                            .padding(vertical = tokens.spacing.inlineGap + 2.dp, horizontal = tokens.spacing.inlineGap),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(tokens.shapes.medium)
                                .background(tokens.colors.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Add),
                                contentDescription = null,
                                tint = tokens.colors.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.action_create_album),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.colors.onSurface
                        )
                    }
                }

                // Lista de Álbumes existentes
                items(
                    items = filteredAlbums,
                    key = { it.id },
                    contentType = { "album_item" }
                ) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tokens.shapes.medium)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onDismiss()
                                onAlbumSelected(album)
                            }
                            .padding(vertical = tokens.spacing.inlineGap + 2.dp, horizontal = tokens.spacing.inlineGap),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(tokens.shapes.medium)
                                .background(tokens.colors.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!album.coverUri.isNullOrEmpty()) {
                                val context = LocalContext.current
                                val coverRequest = remember(album.coverUri) {
                                    ImageRequest.Builder(context)
                                        .data(album.coverUri)
                                        .size(120, 120)
                                        .memoryCacheKey("${album.coverUri}_thumb_120")
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = coverRequest,
                                    contentDescription = album.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(58.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(NierikaIcons.Folder),
                                    contentDescription = null,
                                    tint = tokens.colors.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.colors.onSurface,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.album_items_count, album.itemCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
