package com.ixeken.nierika.feature.collections.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.SwitchWithThumbIcon
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.LayoutMode

/**
 * Modulo visual de configuracion de reticula y agrupamiento cronologico para paneles laterales de opciones.
 * Expone la densidad de celdas y condiciona la visibilidad del selector de periodo temporal al estado activo
 * del conmutador de fechas, evitando ofrecer opciones de agrupacion irrelevantes cuando la reticula se renderiza
 * plana sin cabeceras y aplicando transiciones espaciales simetricas bajo Material 3 Expressive Motion.
 */
@Composable
fun MediaGridDisplayOptionsSection(
    selectedLayoutMode: LayoutMode,
    onLayoutModeChange: (LayoutMode) -> Unit,
    selectedGroupPeriod: DateGroupPeriod,
    onGroupPeriodChange: (DateGroupPeriod) -> Unit,
    showDatesInGrid: Boolean,
    onShowDatesInGridChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme

    Column(modifier = modifier.fillMaxWidth()) {
        // Seccion 1: Diseno de reticula (Densidad visual)
        Text(
            text = stringResource(R.string.options_layout),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        val grid3Label = stringResource(R.string.layout_grid_3)
        val grid4Label = stringResource(R.string.layout_grid_4)
        val grid5Label = stringResource(R.string.layout_grid_5)
        val comfyLabel = stringResource(R.string.layout_comfortable)

        NierikaConnectedButtonGroup(
            items = listOf(LayoutMode.GRID_3, LayoutMode.GRID_4, LayoutMode.GRID_5, LayoutMode.COMFORTABLE),
            selectedItem = selectedLayoutMode,
            onItemSelected = onLayoutModeChange,
            isLarge = true,
            labelProvider = { layout ->
                when (layout) {
                    LayoutMode.GRID_3 -> grid3Label
                    LayoutMode.GRID_4 -> grid4Label
                    LayoutMode.GRID_5 -> grid5Label
                    LayoutMode.COMFORTABLE -> comfyLabel
                }
            },
            iconProvider = { layout ->
                when (layout) {
                    LayoutMode.GRID_3 -> NierikaIcons.ViewCozy
                    LayoutMode.GRID_4 -> NierikaIcons.ViewComfy
                    LayoutMode.GRID_5 -> NierikaIcons.ViewCompact
                    LayoutMode.COMFORTABLE -> NierikaIcons.ViewQuilt
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Seccion 2: Conmutador maestro para mostrar u ocultar fechas en la reticula
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onShowDatesInGridChange(!showDatesInGrid) }
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Event),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.options_show_dates),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            SwitchWithThumbIcon(
                checked = showDatesInGrid,
                onCheckedChange = onShowDatesInGridChange
            )
        }

        // Seccion 3: Agrupacion cronologica condicionada a la activacion de fechas en la reticula
        AnimatedVisibility(
            visible = showDatesInGrid,
            enter = expandVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                expandFrom = Alignment.Top
            ) + slideInVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                initialOffsetY = { -it / 2 }
            ),
            exit = shrinkVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                shrinkTowards = Alignment.Top
            ) + slideOutVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                targetOffsetY = { -it / 2 }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.options_grouping),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                val dayLabel = stringResource(R.string.grouping_day)
                val weekLabel = stringResource(R.string.grouping_week)
                val monthLabel = stringResource(R.string.grouping_month)
                val yearLabel = stringResource(R.string.grouping_year)

                NierikaConnectedButtonGroup(
                    items = listOf(DateGroupPeriod.DAY, DateGroupPeriod.WEEK, DateGroupPeriod.MONTH, DateGroupPeriod.YEAR),
                    selectedItem = selectedGroupPeriod,
                    onItemSelected = onGroupPeriodChange,
                    isLarge = true,
                    labelProvider = { period ->
                        when (period) {
                            DateGroupPeriod.DAY -> dayLabel
                            DateGroupPeriod.WEEK -> weekLabel
                            DateGroupPeriod.MONTH -> monthLabel
                            DateGroupPeriod.YEAR -> yearLabel
                        }
                    },
                    iconProvider = { period ->
                        when (period) {
                            DateGroupPeriod.DAY -> NierikaIcons.CalendarViewDay
                            DateGroupPeriod.WEEK -> NierikaIcons.CalendarViewWeek
                            DateGroupPeriod.MONTH -> NierikaIcons.CalendarViewMonth
                            DateGroupPeriod.YEAR -> NierikaIcons.ViewTimeline
                        }
                    }
                )
            }
        }
    }
}
