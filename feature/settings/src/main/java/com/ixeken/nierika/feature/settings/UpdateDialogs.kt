package com.ixeken.nierika.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.FilledTonalButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaLoadingIndicator
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.UpdateResult

private val DIALOG_MIN_WIDTH = 280.dp
private val DIALOG_MAX_WIDTH = 560.dp
private val CHANGELOG_MAX_HEIGHT = 180.dp

/**
 * Dialogo M3 Expressive de consentimiento unico de acceso a internet para proteger
 * el enfoque offline de Nierika antes de contactar a GitHub por primera vez.
 */
@Composable
fun InternetConsentDialog(
    isVisible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val tokens = MaterialTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.Language),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_consent_dialog_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.update_consent_dialog_desc),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = onConfirm,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.button.primaryFill,
                    contentColor = tokens.button.onPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.update_consent_action_proceed),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = onDismiss,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.colors.surfaceContainerHighest,
                    contentColor = tokens.colors.onSurface
                )
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Dialogo M3 Expressive de espera cancelable mientras se consulta GitHub Releases.
 * Aloja [NierikaLoadingIndicator] solo dentro de la rama visible para evitar animaciones
 * infinitas activas en reposo y permite abortar la corrutina de red en cualquier momento.
 */
@Composable
fun UpdateCheckingDialog(
    isVisible: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val tokens = MaterialTheme.tokens

    AlertDialog(
        onDismissRequest = onCancel,
        icon = {
            NierikaLoadingIndicator(
                size = tokens.spacing.touchTargetMin,
                color = tokens.colors.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_checking_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.update_dialog_checking_desc),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = onCancel,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.colors.surfaceContainerHighest,
                    contentColor = tokens.colors.onSurface
                )
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Dialogo M3 Expressive que anuncia una nueva version disponible en GitHub Releases.
 * Formatea localmente encabezados, listas y negritas del changelog y ofrece una casilla
 * inline opcional para omitir la version en arranques automaticos respetando el limite de dos botones.
 */
@Composable
fun NewVersionAvailableDialog(
    newVersion: UpdateResult.NewVersion?,
    onViewRelease: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSkipVersion: ((String) -> Unit)? = null
) {
    if (newVersion == null) return

    val tokens = MaterialTheme.tokens
    var shouldSkipVersion by remember(newVersion.version) { mutableStateOf(false) }
    val formattedChangelog = remember(newVersion.changelog) {
        newVersion.changelog?.takeIf { it.isNotBlank() }?.let(::formatReleaseNotesMarkdown)
    }

    val handleDismiss: () -> Unit = {
        if (shouldSkipVersion && onSkipVersion != null) {
            onSkipVersion(newVersion.version)
        }
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = handleDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.SystemUpdate),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_new_version_dialog_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.primaryContainer)
                        .padding(
                            horizontal = tokens.spacing.mediumGap,
                            vertical = tokens.spacing.inlineGap
                        )
                ) {
                    Text(
                        text = newVersion.version,
                        color = tokens.colors.onPrimaryContainer,
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = stringResource(R.string.update_new_version_desc, newVersion.version),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body,
                    textAlign = TextAlign.Center
                )

                if (formattedChangelog != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = CHANGELOG_MAX_HEIGHT)
                            .clip(tokens.shapes.medium)
                            .background(tokens.colors.surfaceContainerHighest)
                            .verticalScroll(rememberScrollState())
                            .padding(tokens.spacing.mediumGap)
                    ) {
                        Text(
                            text = formattedChangelog,
                            color = tokens.colors.onSurfaceVariant,
                            style = tokens.typography.body
                        )
                    }
                }

                if (onSkipVersion != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = tokens.spacing.touchTargetMin)
                            .clip(tokens.shapes.medium)
                            .toggleable(
                                value = shouldSkipVersion,
                                role = Role.Checkbox,
                                onValueChange = { shouldSkipVersion = it }
                            )
                            .padding(horizontal = tokens.spacing.inlineGap)
                    ) {
                        Checkbox(
                            checked = shouldSkipVersion,
                            onCheckedChange = null
                        )
                        Text(
                            text = stringResource(R.string.update_new_version_skip_checkbox),
                            color = tokens.colors.onSurface,
                            style = tokens.typography.body
                        )
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = { onViewRelease(newVersion.releaseUrl) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.button.primaryFill,
                    contentColor = tokens.button.onPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.update_new_version_action_view),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = handleDismiss,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.colors.surfaceContainerHighest,
                    contentColor = tokens.colors.onSurface
                )
            ) {
                Text(
                    text = stringResource(R.string.action_later),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Dialogo M3 Expressive de acuse cuando la compilacion coincide con la ultima version publica.
 */
@Composable
fun UpToDateDialog(
    upToDate: UpdateResult.UpToDate?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (upToDate == null) return

    val tokens = MaterialTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.CheckCircle),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_up_to_date_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.update_dialog_up_to_date_desc, upToDate.currentVersion),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body,
                textAlign = TextAlign.Center
            )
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
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Dialogo M3 Expressive para compilaciones locales adelantadas respecto al ultimo lanzamiento publico.
 */
@Composable
fun FutureVersionDialog(
    futureVersion: UpdateResult.FutureVersion?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (futureVersion == null) return

    val tokens = MaterialTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.RocketLaunch),
                contentDescription = null,
                tint = tokens.colors.primary,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_future_version_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.update_dialog_future_version_desc,
                    futureVersion.currentVersion,
                    futureVersion.latestVersion
                ),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body,
                textAlign = TextAlign.Center
            )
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
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Dialogo M3 Expressive cuando el repositorio no existe, es privado o aun no publica releases estables.
 */
@Composable
fun RepoNotFoundOrPrivateDialog(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val tokens = MaterialTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.Lock),
                contentDescription = null,
                tint = tokens.colors.error,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_repo_unavailable_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.update_dialog_repo_unavailable_desc),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            FilledTonalButtonWithAnimatedShape(
                onClick = onDismiss,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.colors.surfaceContainerHighest,
                    contentColor = tokens.colors.onSurface
                )
            ) {
                Text(
                    text = stringResource(R.string.action_ok),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Dialogo M3 Expressive de error de conectividad con opcion directa de reintento.
 */
@Composable
fun UpdateErrorDialog(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    if (!isVisible) return

    val tokens = MaterialTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(NierikaIcons.WifiOff),
                contentDescription = null,
                tint = tokens.colors.error,
                modifier = Modifier.size(tokens.spacing.sectionGap)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_dialog_error_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.update_dialog_error_desc),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            if (onRetry != null) {
                FilledTonalButtonWithAnimatedShape(
                    onClick = onRetry,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.button.primaryFill,
                        contentColor = tokens.button.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                FilledTonalButtonWithAnimatedShape(
                    onClick = onDismiss,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.colors.surfaceContainerHighest,
                        contentColor = tokens.colors.onSurface
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_ok),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = if (onRetry != null) {
            {
                FilledTonalButtonWithAnimatedShape(
                    onClick = onDismiss,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.colors.surfaceContainerHighest,
                        contentColor = tokens.colors.onSurface
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_ok),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else null,
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        modifier = modifier.widthIn(min = DIALOG_MIN_WIDTH, max = DIALOG_MAX_WIDTH)
    )
}

/**
 * Convierte sintaxis Markdown basica de notas de GitHub Releases en [AnnotatedString]
 * sin incorporar librerias externas de parseo.
 * ponytail: soporta encabezados #, listas con guion o asterisco y negritas **; ampliar solo si los releases usan tablas o enlaces ricos.
 */
internal fun formatReleaseNotesMarkdown(raw: String): AnnotatedString = buildAnnotatedString {
    val lines = raw.replace("\r\n", "\n").trim().lines()
    lines.forEachIndexed { index, rawLine ->
        val trimmed = rawLine.trim()
        when {
            trimmed.startsWith("#") -> {
                val heading = trimmed.trimStart('#').trim()
                val start = length
                append(heading)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                append("• ")
                appendInlineBold(trimmed.drop(2).trim())
            }
            else -> appendInlineBold(trimmed)
        }
        if (index < lines.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.appendInlineBold(text: String) {
    var cursor = 0
    while (cursor < text.length) {
        val open = text.indexOf("**", cursor)
        if (open == -1) {
            append(text.substring(cursor))
            return
        }
        val close = text.indexOf("**", open + 2)
        if (close == -1) {
            append(text.substring(cursor))
            return
        }
        append(text.substring(cursor, open))
        val boldStart = length
        append(text.substring(open + 2, close))
        addStyle(SpanStyle(fontWeight = FontWeight.Bold), boldStart, length)
        cursor = close + 2
    }
}
