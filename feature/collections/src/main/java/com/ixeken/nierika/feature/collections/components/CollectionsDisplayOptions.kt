package com.ixeken.nierika.feature.collections.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.CollectionsAlbumDisplay
import com.ixeken.nierika.core.domain.model.CollectionsAlbumLayout
import com.ixeken.nierika.core.domain.model.CollectionsAlbumSortBy
import com.ixeken.nierika.core.domain.model.SortOrder

/**
 * Cabecera de la seccion de albumes dentro de Colecciones.
 * Acompana la lista con un boton tonal de solo icono cuyo glifo refleja la densidad activa,
 * evitando etiquetas redundantes y conservando blanco tactil accesible de 48 dp.
 */
@Composable
fun CollectionsAlbumsHeader(
    albumLayout: CollectionsAlbumLayout,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val tooltipText = stringResource(R.string.tooltip_collections_display_options)

    val layoutIcon = resolveLayoutIcon(albumLayout)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.collections_albums_section_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.colors.onBackground
        )

        NierikaPlainTooltipBox(tooltipText = tooltipText) {
            IconButtonWithAnimatedShape(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onOptionsClick()
                },
                buttonSize = 40.dp,
                enforceMinTouchTarget = true,
                containerColor = tokens.colors.surfaceContainerHigh,
                contentColor = tokens.colors.onSurface
            ) {
                Icon(
                    painter = painterResource(layoutIcon),
                    contentDescription = tooltipText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Hoja modal inferior M3 Expressive para configurar densidad de columnas y orden de albumes.
 * Aplica cambios en vivo sobre CollectionsAlbumDisplay sin boton de confirmacion y restringe
 * el cierre por arrastre al tirador superior mediante NierikaModalBottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsDisplayOptionsBottomSheet(
    isVisible: Boolean,
    albumDisplay: CollectionsAlbumDisplay,
    onDisplayChange: (CollectionsAlbumDisplay) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current

    val layoutItems = remember { CollectionsAlbumLayout.entries }
    val sortByItems = remember { CollectionsAlbumSortBy.entries }
    val sortOrderItems = remember { listOf(SortOrder.DESCENDING, SortOrder.ASCENDING) }

    val listLabel = stringResource(R.string.collections_layout_list)
    val col2Label = stringResource(R.string.collections_columns_2)
    val col3Label = stringResource(R.string.collections_columns_3)
    val col4Label = stringResource(R.string.collections_columns_4)

    val customLabel = stringResource(R.string.collections_sort_by_custom)
    val dateLabel = stringResource(R.string.sort_by_date)
    val countLabel = stringResource(R.string.collections_sort_by_count)
    val nameLabel = stringResource(R.string.collections_sort_by_name)

    val descLabel = stringResource(R.string.sort_descending)
    val ascLabel = stringResource(R.string.sort_ascending)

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
                .navigationBarsPadding()
                .padding(horizontal = tokens.spacing.screenPadding)
                .padding(bottom = tokens.spacing.sectionGap)
        ) {
            Text(
                text = stringResource(R.string.collections_display_options_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            Text(
                text = stringResource(R.string.collections_columns_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )
            Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

            NierikaConnectedButtonGroup(
                items = layoutItems,
                selectedItem = albumDisplay.layout,
                onItemSelected = { selectedLayout ->
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onDisplayChange(albumDisplay.copy(layout = selectedLayout))
                },
                isLarge = true,
                labelProvider = { layout ->
                    when (layout) {
                        CollectionsAlbumLayout.LIST -> listLabel
                        CollectionsAlbumLayout.COLUMNS_2 -> col2Label
                        CollectionsAlbumLayout.COLUMNS_3 -> col3Label
                        CollectionsAlbumLayout.COLUMNS_4 -> col4Label
                    }
                },
                iconProvider = ::resolveLayoutIcon
            )

            Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))

            Text(
                text = stringResource(R.string.options_sort_by),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )
            Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

            NierikaConnectedButtonGroup(
                items = sortByItems,
                selectedItem = albumDisplay.sortBy,
                onItemSelected = { selectedSortBy ->
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onDisplayChange(albumDisplay.copy(sortBy = selectedSortBy))
                },
                isLarge = true,
                labelProvider = { sortBy ->
                    when (sortBy) {
                        CollectionsAlbumSortBy.CUSTOM -> customLabel
                        CollectionsAlbumSortBy.DATE -> dateLabel
                        CollectionsAlbumSortBy.ITEM_COUNT -> countLabel
                        CollectionsAlbumSortBy.NAME -> nameLabel
                    }
                },
                iconProvider = { sortBy ->
                    when (sortBy) {
                        CollectionsAlbumSortBy.CUSTOM -> NierikaIcons.SwapVert
                        CollectionsAlbumSortBy.DATE -> NierikaIcons.CalendarToday
                        CollectionsAlbumSortBy.ITEM_COUNT -> NierikaIcons.PhotoLibrary
                        CollectionsAlbumSortBy.NAME -> NierikaIcons.SortByAlpha
                    }
                }
            )

            AnimatedVisibility(
                visible = albumDisplay.sortBy != CollectionsAlbumSortBy.CUSTOM,
                enter = expandVertically(animationSpec = motionScheme.fastSpatialSpec()),
                exit = shrinkVertically(animationSpec = motionScheme.fastSpatialSpec())
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))

                    Text(
                        text = stringResource(R.string.options_sorting),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                    NierikaConnectedButtonGroup(
                        items = sortOrderItems,
                        selectedItem = albumDisplay.sortOrder,
                        onItemSelected = { selectedOrder ->
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onDisplayChange(albumDisplay.copy(sortOrder = selectedOrder))
                        },
                        isLarge = false,
                        labelProvider = { order ->
                            when (order) {
                                SortOrder.DESCENDING -> descLabel
                                SortOrder.ASCENDING -> ascLabel
                            }
                        },
                        iconProvider = { order ->
                            when (order) {
                                SortOrder.DESCENDING -> NierikaIcons.ArrowDownward
                                SortOrder.ASCENDING -> NierikaIcons.ArrowUpward
                            }
                        }
                    )
                }
            }
        }
    }
}

@DrawableRes private fun resolveLayoutIcon(layout: CollectionsAlbumLayout): Int = when (layout) {
    CollectionsAlbumLayout.LIST -> NierikaIcons.ViewList
    CollectionsAlbumLayout.COLUMNS_2 -> NierikaIcons.ViewCozy
    CollectionsAlbumLayout.COLUMNS_3 -> NierikaIcons.ViewComfy
    CollectionsAlbumLayout.COLUMNS_4 -> NierikaIcons.ViewCompact
}
