package com.ixeken.nierika.feature.viewer.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGap
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

@Immutable
private data class ExifTelemetryMetric(
    @StringRes val labelRes: Int,
    val value: String
)

/**
 * Formas estaticas preinstanciadas para la fila inferior de celdas de telemetria EXIF,
 * evitando instanciar RoundedCornerShape durante recomposicion.
 */
@Immutable
private object ExifTelemetryShapes {
    val Only: Shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    val Start: Shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    val Middle: Shape = RoundedCornerShape(4.dp)
    val End: Shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 16.dp)

    fun forIndex(index: Int, count: Int): Shape = when {
        count <= 1 -> Only
        index == 0 -> Start
        index == count - 1 -> End
        else -> Middle
    }
}

private fun buildExifTelemetryMetrics(details: PhotoExifDetails): List<ExifTelemetryMetric> = buildList(4) {
    details.aperture?.takeIf { it.isNotBlank() }?.let {
        add(ExifTelemetryMetric(R.string.exif_aperture_label, it))
    }
    details.exposureTime?.takeIf { it.isNotBlank() }?.let {
        add(ExifTelemetryMetric(R.string.exif_shutter_label, it))
    }
    details.focalLength?.takeIf { it.isNotBlank() }?.let {
        add(ExifTelemetryMetric(R.string.exif_focal_label, it))
    }
    details.iso?.removePrefix("ISO")?.trim()?.takeIf { it.isNotBlank() }?.let {
        add(ExifTelemetryMetric(R.string.exif_iso_label, it))
    }
}

/**
 * Seccion modular de telemetria EXIF en formato Material 3 Expressive.
 *
 * Presenta el dispositivo y estado de flash en la fila superior segmentada sin contenedores
 * decorativos y distribuye apertura, obturacion, focal e ISO en una cuadricula Grid uniforme.
 */
@Composable
fun PhotoMetadataSection(
    exifDetails: PhotoExifDetails?,
    isLoaded: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val details = exifDetails
    val hasCaptureBlock = details != null &&
        (details.hasCameraData || !details.software.isNullOrBlank() || details.flash != null)

    if (hasCaptureBlock) {
        val telemetryMetrics = remember(details) { buildExifTelemetryMetrics(details) }
        val topShape = if (telemetryMetrics.isEmpty()) NierikaSegmentedShapes.Single else NierikaSegmentedShapes.Top
        val cameraTitle = details.cameraModel
            ?: details.lensModel
            ?: stringResource(R.string.exif_camera_and_capture)
        val cameraSubtitle = remember(details.cameraModel, details.lensModel, details.software) {
            when {
                details.cameraModel != null && details.lensModel != null && !details.software.isNullOrBlank() ->
                    "${details.lensModel} • ${details.software}"
                details.cameraModel != null && details.lensModel != null ->
                    details.lensModel
                else ->
                    details.software
            }
        }
        val flashFiredLabel = stringResource(R.string.exif_flash_fired)

        NierikaSegmentedGroup(modifier = modifier) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(topShape)
                    .background(tokens.card.containerSurface)
                    .padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.mediumGap
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.PhotoCamera),
                    contentDescription = null,
                    tint = tokens.colors.primary,
                    modifier = Modifier.size(tokens.spacing.sectionGap)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cameraTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!cameraSubtitle.isNullOrBlank()) {
                        Text(
                            text = cameraSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                details.flash?.let { flashText ->
                    val isFlashFired = flashText == flashFiredLabel
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                    ) {
                        if (isFlashFired) {
                            Icon(
                                painter = painterResource(NierikaIcons.FlashOn),
                                contentDescription = null,
                                tint = tokens.colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = flashText,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            if (telemetryMetrics.isNotEmpty()) {
                Grid(
                    config = {
                        repeat(telemetryMetrics.size) { column(1.fr) }
                        flow = GridFlow.Row
                        gap(NierikaSegmentedGap)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    telemetryMetrics.forEachIndexed { index, metric ->
                        key(metric.labelRes) {
                            ExifTelemetryTile(
                                label = stringResource(metric.labelRes),
                                value = metric.value,
                                shape = ExifTelemetryShapes.forIndex(index, telemetryMetrics.size),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    } else if (isLoaded && (details == null || !details.hasAnyExifData)) {
        InfoItemRow(
            icon = NierikaIcons.Shield,
            title = stringResource(R.string.exif_no_metadata),
            subtitle = stringResource(R.string.exif_no_metadata_desc),
            shape = NierikaSegmentedShapes.Single,
            modifier = modifier
        )
    }
}

@Composable
private fun ExifTelemetryTile(
    label: String,
    value: String,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val valueStyle = MaterialTheme.typography.titleSmall

    Column(
        modifier = modifier
            .clip(shape)
            .background(tokens.card.containerSurface)
            .padding(
                horizontal = tokens.spacing.elementGap,
                vertical = tokens.spacing.mediumGap
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = remember(valueStyle) {
                valueStyle.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            },
            color = tokens.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
