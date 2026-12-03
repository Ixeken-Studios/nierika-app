package com.ixeken.nierika.feature.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldDefaults
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldTrailingIcon
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Dialogo modal Material 3 Expressive para previsualizar y confirmar la importacion de un album desde un archivo .ZIP.
 * Permite editar o confirmar el nombre sugerido mediante `TextField` tonal sin bordes con `TextFieldState`.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImportAlbumPreviewDialog(
    previewInfo: ZipPreviewInfo?,
    onDismiss: () -> Unit,
    onConfirmImport: (albumName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (previewInfo == null) return

    val tokens = MaterialTheme.tokens
    val albumNameState = key(previewInfo.suggestedAlbumName) {
        rememberTextFieldState(previewInfo.suggestedAlbumName)
    }
    val hasAlbumName by remember(albumNameState) {
        derivedStateOf { albumNameState.text.isNotEmpty() }
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        ),
        modifier = modifier
    ) {
        Surface(
            shape = tokens.shapes.large,
            color = tokens.colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.screenPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(tokens.spacing.sectionGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.textField.minHeight)
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.FolderZip),
                        contentDescription = null,
                        tint = tokens.colors.onPrimaryContainer,
                        modifier = Modifier.size(tokens.textField.iconSize + tokens.spacing.inlineGap)
                    )
                }

                Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

                Text(
                    text = stringResource(R.string.import_preview_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(tokens.spacing.elementGap))

                Text(
                    text = stringResource(R.string.import_preview_files_found, previewInfo.mediaCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(tokens.spacing.sectionGap - tokens.spacing.inlineGap))

                TextField(
                    state = albumNameState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    labelPosition = TextFieldLabelPosition.Above(),
                    label = { Text(stringResource(R.string.import_preview_album_name_label)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(NierikaIcons.PhotoAlbum),
                            contentDescription = null,
                            tint = tokens.colors.primary,
                            modifier = Modifier.size(tokens.textField.iconSize - tokens.spacing.inlineGap)
                        )
                    },
                    trailingIcon = {
                        NierikaTextFieldTrailingIcon(
                            hasText = hasAlbumName,
                            isError = false,
                            onClear = { albumNameState.clearText() }
                        )
                    },
                    shape = tokens.textField.fieldShape,
                    colors = NierikaTextFieldDefaults.tonalColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
                ) {
                    ButtonWithAnimatedShape(
                        onClick = onDismiss,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = tokens.colors.surfaceContainerHighest,
                            contentColor = tokens.colors.onSurface
                        ),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = tokens.spacing.mediumGap)
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    ButtonWithAnimatedShape(
                        onClick = {
                            val resolved = albumNameState.text.toString().trim().ifEmpty { previewInfo.suggestedAlbumName }
                            onConfirmImport(resolved)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.colors.primary,
                            contentColor = tokens.colors.onPrimary
                        ),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = tokens.spacing.mediumGap)
                    ) {
                        Text(
                            text = stringResource(R.string.action_import),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
