package com.ixeken.nierika.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Bottom Sheet de Notas de Versión (Release Notes) de Nierika.
 * Diseñado con Material 3 Expressive, tipografía limpia y sin emojis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseNotesBottomSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = tokens.screen.horizontalMargin)
                .verticalScroll(rememberScrollState())
                .padding(bottom = tokens.screen.sectionGap),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap + tokens.spacing.elementGap)
        ) {
            // Header del Bottom Sheet
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)) {
                Text(
                    text = stringResource(R.string.release_notes_bs_title),
                    color = tokens.colors.onBackground,
                    style = tokens.typography.headline,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = stringResource(R.string.release_notes_bs_subtitle),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body
                )
            }

            // Tarjeta de Versión 1.1.1
            ReleaseVersionCard(
                header = stringResource(R.string.release_notes_v111_header),
                tag = stringResource(R.string.release_notes_v111_tag),
                description = stringResource(R.string.release_notes_v111_changelog)
            )

            // Tarjeta de Versión 1.1
            ReleaseVersionCard(
                header = stringResource(R.string.release_notes_v11_header),
                tag = stringResource(R.string.release_notes_v11_tag)
            ) {
                ReleaseFeatureItem(
                    icon = NierikaIcons.GridView,
                    title = stringResource(R.string.release_notes_v11_grid_title),
                    description = stringResource(R.string.release_notes_v11_grid_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.ColorLens,
                    title = stringResource(R.string.release_notes_v11_palette_title),
                    description = stringResource(R.string.release_notes_v11_palette_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.AutoAwesomeMotion,
                    title = stringResource(R.string.release_notes_v11_motion_title),
                    description = stringResource(R.string.release_notes_v11_motion_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.SmartDisplay,
                    title = stringResource(R.string.release_notes_v11_player_title),
                    description = stringResource(R.string.release_notes_v11_player_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.DashboardCustomize,
                    title = stringResource(R.string.release_notes_v11_custom_title),
                    description = stringResource(R.string.release_notes_v11_custom_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.Bookmarks,
                    title = stringResource(R.string.release_notes_v11_collections_title),
                    description = stringResource(R.string.release_notes_v11_collections_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.BugReport,
                    title = stringResource(R.string.release_notes_v11_fixes_title),
                    description = stringResource(R.string.release_notes_v11_fixes_desc)
                )
            }

            // Tarjeta de Versión 1.0
            ReleaseVersionCard(
                header = stringResource(R.string.release_notes_version_header),
                tag = stringResource(R.string.release_notes_version_tag),
                description = stringResource(R.string.release_notes_welcome_desc)
            ) {
                ReleaseFeatureItem(
                    icon = NierikaIcons.Palette,
                    title = stringResource(R.string.release_notes_feature_m3_title),
                    description = stringResource(R.string.release_notes_feature_m3_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.FolderZip,
                    title = stringResource(R.string.release_notes_feature_zip_title),
                    description = stringResource(R.string.release_notes_feature_zip_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.PhotoAlbum,
                    title = stringResource(R.string.release_notes_feature_albums_title),
                    description = stringResource(R.string.release_notes_feature_albums_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.EnhancedEncryption,
                    title = stringResource(R.string.release_notes_feature_vault_title),
                    description = stringResource(R.string.release_notes_feature_vault_desc)
                )

                ReleaseFeatureItem(
                    icon = NierikaIcons.FitScreen,
                    title = stringResource(R.string.release_notes_feature_canvas_title),
                    description = stringResource(R.string.release_notes_feature_canvas_desc)
                )
            }
        }
    }
}

/**
 * Tarjeta de una versión con encabezado, insignia y lista de novedades.
 * Se extrae para que cada release nueva se agregue arriba sin duplicar el layout
 * y el historial de versiones previas siga visible debajo.
 *
 * @param header Nombre de la versión, por ejemplo "Versión 1.1".
 * @param tag Texto corto de la insignia a la derecha del encabezado.
 * @param description Introducción opcional; se omite junto con su divisor cuando es nula.
 * @param features Lista de [ReleaseFeatureItem] de la versión.
 */
@Composable
private fun ReleaseVersionCard(
    header: String,
    tag: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    features: (@Composable ColumnScope.() -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(tokens.shapes.large)
            .background(tokens.colors.surfaceContainerHighest)
            .padding(tokens.spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
    ) {
        // Fila de Encabezado de Versión con Insignia
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = header,
                color = tokens.colors.onSurface,
                style = tokens.typography.title,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier
                    .clip(tokens.shapes.pill)
                    .border(
                        width = 1.dp,
                        color = tokens.colors.primary.copy(alpha = 0.6f),
                        shape = tokens.shapes.pill
                    )
                    .background(tokens.colors.primary.copy(alpha = 0.12f))
                    .padding(horizontal = tokens.spacing.mediumGap, vertical = tokens.spacing.inlineGap / 2)
            ) {
                Text(
                    text = tag,
                    color = tokens.colors.primary,
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (description != null) {
            Text(
                text = description,
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )
        }

        if (features != null) {
            HorizontalDivider(
                color = tokens.colors.outlineVariant.copy(alpha = 0.4f)
            )

            // Lista de Funcionalidades Principales
            Column(
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding),
                content = features
            )
        }
    }
}

/**
 * Elemento individual de novedad con icono relleno sólido y descripción.
 */
@Composable
private fun ReleaseFeatureItem(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
    ) {
        Box(
            modifier = Modifier
                .size(tokens.spacing.touchTargetMin - tokens.spacing.mediumGap)
                .clip(tokens.shapes.pill)
                .background(tokens.colors.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(tokens.spacing.mediumGap + tokens.spacing.elementGap)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap / 2)
        ) {
            Text(
                text = title,
                color = tokens.colors.onSurface,
                style = tokens.typography.title,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = description,
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )
        }
    }
}
