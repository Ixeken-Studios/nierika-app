package com.ixeken.nierika.feature.viewer.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import java.util.Locale

/**
 * Fila segmentada de geolocalizacion GPS y apertura directa en la aplicacion de mapas.
 *
 * Se integra al grupo segmentado de archivo cuando el medio posee coordenadas validas,
 * evitando duplicar encabezados o contenedores circulares en el icono informativo.
 */
@Composable
fun PhotoLocationSection(
    exifDetails: PhotoExifDetails?,
    modifier: Modifier = Modifier,
    shape: Shape = NierikaSegmentedShapes.Bottom
) {
    val details = exifDetails ?: return
    val lat = details.latitude ?: return
    val lon = details.longitude ?: return

    val context = LocalContext.current
    val tokens = MaterialTheme.tokens
    val coordsStr = remember(lat, lon) {
        String.format(Locale.getDefault(), "%.4f, %.4f", lat, lon)
    }
    val altitudeStr = details.altitude?.let { alt ->
        stringResource(R.string.exif_location_altitude, alt)
    }
    val locationSubtitle = remember(coordsStr, altitudeStr) {
        listOfNotNull(coordsStr, altitudeStr).joinToString(" • ")
    }

    InfoItemRow(
        icon = NierikaIcons.LocationOn,
        title = stringResource(R.string.info_location_title),
        subtitle = locationSubtitle,
        shape = shape,
        modifier = modifier,
        trailingAction = {
            NierikaPlainTooltipBox(tooltipText = stringResource(R.string.menu_open_with)) {
                IconButtonWithAnimatedShape(
                    onClick = {
                        val mapUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon")
                        val mapIntent = Intent(Intent.ACTION_VIEW, mapUri)
                        runCatching { context.startActivity(mapIntent) }
                    },
                    buttonSize = 40.dp,
                    containerColor = tokens.colors.surfaceContainerHigh,
                    contentColor = tokens.colors.primary
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Map),
                        contentDescription = stringResource(R.string.menu_open_with),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    )
}
