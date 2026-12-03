package com.ixeken.nierika.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.FilledTonalButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

@Immutable
private data class WhatsNewHighlight(
    @DrawableRes val icon: Int,
    @StringRes val textRes: Int
)

private val CURRENT_VERSION_HIGHLIGHTS: List<WhatsNewHighlight> = listOf(
    WhatsNewHighlight(
        icon = NierikaIcons.GridView,
        textRes = R.string.whats_new_v11_summary_grid
    ),
    WhatsNewHighlight(
        icon = NierikaIcons.ColorLens,
        textRes = R.string.whats_new_v11_summary_theme
    ),
    WhatsNewHighlight(
        icon = NierikaIcons.SmartDisplay,
        textRes = R.string.whats_new_v11_summary_player
    ),
    WhatsNewHighlight(
        icon = NierikaIcons.Bookmarks,
        textRes = R.string.whats_new_v11_summary_collections
    )
)

private val WHATS_NEW_MIN_WIDTH = 280.dp
private val WHATS_NEW_MAX_WIDTH = 560.dp
private val WHATS_NEW_LIST_MAX_HEIGHT = 320.dp
private val WHATS_NEW_BADGE_SIZE = 32.dp
private val WHATS_NEW_ICON_SIZE = 18.dp

/**
 * Dialogo compacto M3 Expressive que resume unicamente lo nuevo de la version recien instalada.
 * Sustituye el despliegue automatico del historial extenso al abrir tras actualizar, ofreciendo
 * lectura rapida y acceso directo a [ReleaseNotesBottomSheet] solo si el usuario desea mas detalle.
 */
@Composable
fun WhatsNewDialog(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onViewFullHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    val versionLabel = remember(context) {
        val raw = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.1.0"
        if (raw.startsWith("v", ignoreCase = true)) raw else "v$raw"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.AutoAwesome),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.whats_new_dialog_title, versionLabel),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = WHATS_NEW_LIST_MAX_HEIGHT)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
            ) {
                CURRENT_VERSION_HIGHLIGHTS.forEach { highlight ->
                    key(highlight.textRes) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(WHATS_NEW_BADGE_SIZE)
                                    .clip(tokens.shapes.pill)
                                    .background(tokens.colors.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(highlight.icon),
                                    contentDescription = null,
                                    tint = tokens.colors.onPrimaryContainer,
                                    modifier = Modifier.size(WHATS_NEW_ICON_SIZE)
                                )
                            }

                            Text(
                                text = stringResource(highlight.textRes),
                                color = tokens.colors.onSurfaceVariant,
                                style = tokens.typography.body,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = onDismiss,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.button.primaryFill,
                    contentColor = tokens.button.onPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.action_ok),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = onViewFullHistory,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.colors.surfaceContainerHighest,
                    contentColor = tokens.colors.onSurface
                )
            ) {
                Text(
                    text = stringResource(R.string.whats_new_action_history),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = WHATS_NEW_MIN_WIDTH, max = WHATS_NEW_MAX_WIDTH)
    )
}
