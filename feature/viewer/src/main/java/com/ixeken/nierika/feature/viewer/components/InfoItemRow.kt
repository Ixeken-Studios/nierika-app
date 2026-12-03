package com.ixeken.nierika.feature.viewer.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Fila segmentada modular para metadatos y atributos de archivo en el visor.
 *
 * Omite el contenedor circular en el icono informativo para evitar que parezca un control
 * interactivo, reservando la elevacion tonal de botones exclusivamente a [trailingAction].
 */
@Composable
fun InfoItemRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.tokens.card.corner,
    containerColor: Color = MaterialTheme.tokens.card.containerSurface,
    iconTint: Color = MaterialTheme.tokens.colors.primary,
    isScrollable: Boolean = false,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .padding(
                horizontal = tokens.spacing.screenPadding,
                vertical = tokens.spacing.mediumGap
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(tokens.spacing.sectionGap)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                if (isScrollable) {
                    val scrollState = rememberScrollState()
                    LaunchedEffect(subtitle) {
                        scrollState.scrollTo(0)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        color = tokens.colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.horizontalScroll(scrollState)
                    )
                } else {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        color = tokens.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        trailingAction?.invoke()
    }
}
