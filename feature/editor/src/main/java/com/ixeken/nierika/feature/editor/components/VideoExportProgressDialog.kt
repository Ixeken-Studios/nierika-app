package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaLinearWavyProgressIndicator
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.EditorExportKind

/**
 * Dialogo modal M3 Expressive que muestra el progreso grafico ondulado y porcentual
 * durante la exportacion de video MP4 o GIF animado con cancelacion real.
 */
@Composable
fun VideoExportProgressDialog(
    progress: Float,
    exportKind: EditorExportKind,
    onCancel: () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val percentage = (progress * 100).toInt().coerceIn(0, 100)
    val titleResId = when (exportKind) {
        EditorExportKind.GIF -> R.string.editor_export_gif_title
        EditorExportKind.VIDEO,
        EditorExportKind.NONE -> R.string.video_export_title
    }

    Dialog(onDismissRequest = { }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(tokens.shapes.large)
                .background(tokens.colors.surfaceContainerHigh)
                .padding(tokens.spacing.sectionGap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(titleResId),
                style = tokens.typography.title,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaLinearWavyProgressIndicator(
                progress = progress.coerceIn(0f, 1f),
                color = tokens.colors.primary,
                trackColor = tokens.colors.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

            Text(
                text = stringResource(R.string.video_export_progress, percentage),
                style = tokens.typography.body.copy(fontFeatureSettings = "tnum"),
                color = tokens.colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            TextButton(
                onClick = onCancel,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = stringResource(R.string.video_export_cancel),
                    style = tokens.typography.label,
                    color = tokens.colors.error
                )
            }
        }
    }
}
