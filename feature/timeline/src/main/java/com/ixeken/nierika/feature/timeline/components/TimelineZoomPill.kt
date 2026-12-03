package com.ixeken.nierika.feature.timeline.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaVerticalAnimatedContent
import com.ixeken.nierika.core.domain.model.LayoutMode

/**
 * Control flotante interactivo de nivel de agrupacion para la reticula cronologica.
 * Proporciona acceso directo para alternar los modos visuales de visualizacion mes, dia y comfy
 * sin necesidad de abrir la hoja lateral de opciones, reduciendo friccion operativa y aprovechando
 * las fisicas espaciales simetricas de Material 3 Expressive Motion.
 */
@Composable
fun TimelineZoomPill(
    currentLayoutMode: LayoutMode,
    onLayoutModeChange: (LayoutMode) -> Unit,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { it * 2 },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { it * 2 },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = modifier
    ) {
        val nextMode = when (currentLayoutMode) {
            LayoutMode.GRID_3 -> LayoutMode.GRID_4
            LayoutMode.GRID_4 -> LayoutMode.GRID_5
            LayoutMode.GRID_5 -> LayoutMode.COMFORTABLE
            LayoutMode.COMFORTABLE -> LayoutMode.GRID_3
        }

        Surface(
            shape = tokens.shapes.pill,
            color = tokens.colors.surfaceContainerHigh,
            tonalElevation = tokens.spacing.inlineGap,
            shadowElevation = tokens.spacing.inlineGap,
            modifier = Modifier
                .clip(tokens.shapes.pill)
                .clickable { onLayoutModeChange(nextMode) }
        ) {
            Row(
                modifier = Modifier
                    .padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.elementGap
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
            ) {
                val icon = when (currentLayoutMode) {
                    LayoutMode.GRID_3 -> NierikaIcons.ViewCozy
                    LayoutMode.GRID_4 -> NierikaIcons.ViewComfy
                    LayoutMode.GRID_5 -> NierikaIcons.ViewCompact
                    LayoutMode.COMFORTABLE -> NierikaIcons.ViewQuilt
                }

                val label = when (currentLayoutMode) {
                    LayoutMode.GRID_3 -> stringResource(R.string.layout_grid_3)
                    LayoutMode.GRID_4 -> stringResource(R.string.layout_grid_4)
                    LayoutMode.GRID_5 -> stringResource(R.string.layout_grid_5)
                    LayoutMode.COMFORTABLE -> stringResource(R.string.layout_comfortable)
                }

                Icon(
                    painter = painterResource(icon),
                    contentDescription = label,
                    tint = tokens.colors.primary,
                    modifier = Modifier.size(tokens.spacing.sectionGap)
                )

                NierikaVerticalAnimatedContent(
                    targetState = currentLayoutMode,
                    isForward = { initial, target -> target.ordinal >= initial.ordinal },
                    contentAlignment = Alignment.Center,
                    label = "zoomPillLabelAnim"
                ) { mode ->
                    val modeLabel = when (mode) {
                        LayoutMode.GRID_3 -> stringResource(R.string.layout_grid_3)
                        LayoutMode.GRID_4 -> stringResource(R.string.layout_grid_4)
                        LayoutMode.GRID_5 -> stringResource(R.string.layout_grid_5)
                        LayoutMode.COMFORTABLE -> stringResource(R.string.layout_comfortable)
                    }
                    Text(
                        text = modeLabel,
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.onSurface
                    )
                }
            }
        }
    }
}
