package com.ixeken.nierika.feature.settings.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Encabezado reutilizable para tarjetas personalizadas con controles embebidos en ajustes.
 * Centraliza icono, título y subtítulo manteniendo alineación uniforme y cero recomposiciones extra.
 */
@Composable
@NonRestartableComposable
fun SettingsSegmentedHeader(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tokens.colors.primary,
            modifier = Modifier.size(tokens.spacing.sectionGap)
        )
        Column {
            Text(
                text = title,
                color = tokens.colors.onSurface,
                style = tokens.typography.title,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))
            Text(
                text = subtitle,
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )
        }
    }
}
