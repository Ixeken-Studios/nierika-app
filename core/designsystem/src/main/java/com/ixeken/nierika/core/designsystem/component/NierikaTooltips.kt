package com.ixeken.nierika.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Contenedor de Plain Tooltip segun Material 3 Expressive.
 * Muestra una etiqueta concisa empleando formas preinstanciadas para evitar recoleccion de basura.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NierikaPlainTooltipBox(
    tooltipText: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val tooltipState = rememberTooltipState()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(
                shape = tokens.shapes.small,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            ) {
                Text(
                    text = tooltipText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        state = tooltipState,
        modifier = modifier,
        content = content
    )
}

/**
 * Contenedor de Rich Tooltip segun Material 3 Expressive.
 * Muestra un panel enriquecido con titulo, descripcion y accion opcional.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NierikaRichTooltipBox(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val tooltipState = rememberTooltipState()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            RichTooltip(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                },
                action = action,
                shape = tokens.shapes.medium,
                colors = TooltipDefaults.richTooltipColors(
                    containerColor = tokens.colors.surfaceContainerHighest,
                    contentColor = tokens.colors.onSurface,
                    titleContentColor = tokens.colors.onSurface
                )
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        state = tooltipState,
        modifier = modifier,
        content = content
    )
}
