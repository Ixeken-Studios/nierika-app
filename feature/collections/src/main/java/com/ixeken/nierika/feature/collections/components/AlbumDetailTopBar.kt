package com.ixeken.nierika.feature.collections.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaBackButton
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSelectionTopBarSwitcher
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Barra superior del detalle de álbum que conmuta de forma reactiva entre la cabecera
 * informativa del álbum y la barra contextual de selección múltiple mediante física espacial simétrica.
 */
@Composable
fun AlbumDetailTopBar(
    isSelectionModeActive: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    hasPhotos: Boolean,
    albumName: String,
    photosCount: Int,
    tags: List<String>,
    onBackClick: () -> Unit,
    onCancelSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    NierikaSelectionTopBarSwitcher(
        isSelectionModeActive = isSelectionModeActive,
        selectedCount = selectedCount,
        isAllSelected = allSelected && hasPhotos,
        onClearSelection = onCancelSelection,
        onToggleSelectAll = onToggleSelectAll,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.screenPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                modifier = Modifier.weight(1f)
            ) {
                NierikaPlainTooltipBox(
                    tooltipText = stringResource(R.string.tooltip_back)
                ) {
                    NierikaBackButton(onClick = onBackClick)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = albumName.ifEmpty { stringResource(R.string.album_form_album_title) },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.album_items_count, photosCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.onSurfaceVariant
                        )
                        if (tags.isNotEmpty()) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.colors.onSurfaceVariant
                            )
                            Text(
                                text = tags.joinToString(" ") { "#$it" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.colors.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            NierikaPlainTooltipBox(
                tooltipText = stringResource(R.string.tooltip_album_options)
            ) {
                IconButtonWithAnimatedShape(
                    onClick = onOptionsClick
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.MoreVert),
                        contentDescription = stringResource(R.string.album_detail_options_title),
                        tint = tokens.colors.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
