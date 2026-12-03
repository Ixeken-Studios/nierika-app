package com.ixeken.nierika.feature.timeline.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSelectionTopBar
import com.ixeken.nierika.core.designsystem.component.NierikaShadowedIcon
import com.ixeken.nierika.core.designsystem.util.rememberTopProgressiveGradient
import com.ixeken.nierika.core.designsystem.util.nierikaGlassScrim
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import com.ixeken.nierika.core.designsystem.component.NierikaTopAppBar
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.util.nierikaContinuousAngle

/**
 * Sección de barra superior para la pantalla de Timeline.
 * Se encarga de alternar limpiamente con animaciones espaciales simétricas entre la barra principal de la galería
 * y la barra de selección múltiple, aplicando un gradiente scrim vertical sobre el área de la barra de estado
 * para garantizar legibilidad óptima sobre el contenido en scroll sin recomposiciones del grid.
 */
@Composable
fun TimelineTopBarSection(
    isSelectionModeActive: Boolean,
    libraryTitle: String,
    currentSubtitle: String,
    splitCountContent: (@Composable () -> Unit)?,
    appBarContentColor: Color,
    showAppLogo: Boolean,
    appLogoRes: Int,
    onToggleSideSheet: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    selectedCount: Int,
    isAllSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    isTopGradientEnabled: Boolean = true,
    isScrolled: Boolean = false,
    hazeState: HazeState? = null,
    isGlass: Boolean = false,
    isGlassClear: Boolean = false,
    performanceMode: HazePerformanceMode = HazePerformanceMode.Default
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    val backgroundColor = MaterialTheme.colorScheme.background
    val topBarScrimBrush = rememberTopProgressiveGradient(backgroundColor)

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topScrimHeight = statusBarTop + (NierikaPrimitives.space80 * 0.75f)

    val scrimAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "timelineTopScrimAlpha"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = !isSelectionModeActive,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isTopGradientEnabled && scrimAlpha > 0.001f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topScrimHeight)
                            .graphicsLayer { alpha = scrimAlpha }
                            .nierikaGlassScrim(
                                hazeState = hazeState,
                                isTop = true,
                                tokens = tokens.glassScrim,
                                fallbackBrush = topBarScrimBrush,
                                isGlass = false,
                                isGlassClear = false,
                                performanceMode = performanceMode
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = tokens.spacing.screenPadding)
                ) {
                    NierikaTopAppBar(
                        title = libraryTitle,
                        subtitle = currentSubtitle,
                        subtitleContent = splitCountContent,
                        backgroundColor = Color.Transparent,
                        contentColor = appBarContentColor,
                        showAppLogo = showAppLogo,
                        appLogoRes = appLogoRes,
                        actions = {
                            NierikaPlainTooltipBox(
                                tooltipText = stringResource(R.string.tooltip_more_options)
                            ) {
                                IconButtonWithAnimatedShape(
                                    onClick = { onToggleSideSheet(true) },
                                    contentColor = appBarContentColor
                                ) {
                                    NierikaShadowedIcon(
                                        icon = NierikaIcons.MoreVert,
                                        contentDescription = stringResource(R.string.action_more_options),
                                        contentColor = appBarContentColor,
                                        iconSize = NierikaPrimitives.space24
                                    )
                                }
                            }

                            var settingsGearClicks by remember { mutableIntStateOf(0) }
                            NierikaPlainTooltipBox(
                                tooltipText = stringResource(R.string.action_settings)
                            ) {
                                IconButtonWithAnimatedShape(
                                    onClick = {
                                        settingsGearClicks++
                                        onOpenSettings()
                                    },
                                    contentColor = appBarContentColor
                                ) {
                                    NierikaShadowedIcon(
                                        icon = NierikaIcons.Settings,
                                        contentDescription = stringResource(R.string.action_settings),
                                        contentColor = appBarContentColor,
                                        iconSize = NierikaPrimitives.space24,
                                        modifier = Modifier.nierikaContinuousAngle(
                                            stepCount = settingsGearClicks,
                                            stepDegrees = 60f
                                        )
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(30f)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isTopGradientEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topScrimHeight)
                            .nierikaGlassScrim(
                                hazeState = hazeState,
                                isTop = true,
                                tokens = tokens.glassScrim,
                                fallbackBrush = topBarScrimBrush,
                                isGlass = isGlass,
                                isGlassClear = isGlassClear,
                                performanceMode = performanceMode
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = tokens.spacing.screenPadding)
                ) {
                    NierikaSelectionTopBar(
                        selectedCount = selectedCount,
                        isAllSelected = isAllSelected,
                        onClearSelection = onClearSelection,
                        onToggleSelectAll = onToggleSelectAll
                    )
                }
            }
        }
    }
}
