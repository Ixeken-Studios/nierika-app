package com.ixeken.nierika.feature.settings

import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedCustomItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSection
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.component.SliderWithTrackIcons
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.NavigationBarStyle
import com.ixeken.nierika.core.domain.model.ProgressiveGradientMode
import com.ixeken.nierika.feature.settings.components.SettingsCollapsibleScaffold
import com.ixeken.nierika.feature.settings.components.SettingsSegmentedHeader
import kotlin.math.roundToInt

/**
 * Pantalla de Interfaz y Efectos (DisplayScreen).
 * Agrupa la barra de navegación, la física del sistema de movimiento y todos los efectos
 * ópticos de desenfoque, degradados progresivos y perfil de rendimiento Haze en un solo lugar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    sessionKey: Int = 0,
    enabled: Boolean = true
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val tokens = MaterialTheme.tokens
    val screenKey = remember(sessionKey) { "display_screen_$sessionKey" }
    var isNavBarStyleBsVisible by remember { mutableStateOf(false) }
    var isHazePerformanceBsVisible by remember { mutableStateOf(false) }

    val motionStyles = remember { listOf(MotionStyle.REDUCED, MotionStyle.STANDARD, MotionStyle.EXPRESSIVE) }
    val gradientModes = remember {
        listOf(
            ProgressiveGradientMode.TOP_ONLY,
            ProgressiveGradientMode.BOTTOM_ONLY,
            ProgressiveGradientMode.BOTH,
            ProgressiveGradientMode.NONE
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .predictiveBackSlide(
                enabled = enabled,
                onBack = onBackClick
            )
            .background(tokens.screen.scaffoldSurface)
    ) {
        SettingsCollapsibleScaffold(
            title = stringResource(R.string.settings_interface_effects_title),
            onBackClick = onBackClick
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = tokens.screen.horizontalMargin)
                    .padding(
                        top = tokens.spacing.elementGap,
                        bottom = tokens.screen.sectionGap + innerPadding.calculateBottomPadding()
                    ),
                verticalArrangement = Arrangement.spacedBy(tokens.screen.sectionGap)
            ) {
                // Sección 1: Navegación y movimiento
                NierikaSegmentedSection(title = stringResource(R.string.settings_subsection_navigation_motion)) {
                    NierikaSegmentedGroup {
                        val navBarStyleName = when (userPreferences.navigationBarStyle) {
                            NavigationBarStyle.FLOATING_PILL -> stringResource(R.string.navbar_style_floating_pill)
                            NavigationBarStyle.DOCKED_BAR -> stringResource(R.string.navbar_style_docked_bar)
                            NavigationBarStyle.EXPERIMENTAL_PILL -> stringResource(R.string.navbar_style_experimental_pill)
                            NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL -> stringResource(R.string.navbar_style_experimental_split_pill)
                        }

                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.CallToAction,
                            title = stringResource(R.string.settings_navbar_style_title),
                            subtitle = navBarStyleName,
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 2),
                            cascadeIndex = 0,
                            cascadeKey = screenKey,
                            onClick = { isNavBarStyleBsVisible = true }
                        )

                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 2),
                            cascadeIndex = 1,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap)
                            ) {
                                SettingsSegmentedHeader(
                                    icon = NierikaIcons.Animation,
                                    title = stringResource(R.string.settings_motion_style_title),
                                    subtitle = stringResource(R.string.settings_motion_style_subtitle)
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                                val reducedLabel = stringResource(R.string.motion_style_reduced_title)
                                val standardLabel = stringResource(R.string.motion_style_standard_title)
                                val expressiveLabel = stringResource(R.string.motion_style_expressive_title)
                                val currentMotionStyle = MotionStyle.fromId(userPreferences.motionStyle)

                                NierikaConnectedButtonGroup(
                                    items = motionStyles,
                                    selectedItem = currentMotionStyle,
                                    onItemSelected = { viewModel.updateMotionStyle(it) },
                                    labelProvider = { style ->
                                        when (style) {
                                            MotionStyle.REDUCED -> reducedLabel
                                            MotionStyle.STANDARD -> standardLabel
                                            MotionStyle.EXPRESSIVE -> expressiveLabel
                                        }
                                    },
                                    iconProvider = { style ->
                                        when (style) {
                                            MotionStyle.REDUCED -> NierikaIcons.Bolt
                                            MotionStyle.STANDARD -> NierikaIcons.MotionPhotosOn
                                            MotionStyle.EXPRESSIVE -> NierikaIcons.AutoAwesomeMotion
                                        }
                                    },
                                    isLarge = true
                                )
                            }
                        }
                    }
                }

                // Sección 2: Desenfoque y bordes
                NierikaSegmentedSection(title = stringResource(R.string.settings_subsection_blur_edges)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 3),
                            cascadeIndex = 2,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap)
                            ) {
                                SettingsSegmentedHeader(
                                    icon = NierikaIcons.Gradient,
                                    title = stringResource(R.string.settings_progressive_gradient_title),
                                    subtitle = stringResource(R.string.settings_progressive_gradient_subtitle)
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                                val gradientTopLabel = stringResource(R.string.gradient_mode_top)
                                val gradientBottomLabel = stringResource(R.string.gradient_mode_bottom)
                                val gradientBothLabel = stringResource(R.string.gradient_mode_both)
                                val gradientNoneLabel = stringResource(R.string.gradient_mode_none)

                                NierikaConnectedButtonGroup(
                                    items = gradientModes,
                                    selectedItem = userPreferences.progressiveGradientMode,
                                    onItemSelected = { viewModel.updateProgressiveGradientMode(it) },
                                    labelProvider = { mode ->
                                        when (mode) {
                                            ProgressiveGradientMode.TOP_ONLY -> gradientTopLabel
                                            ProgressiveGradientMode.BOTTOM_ONLY -> gradientBottomLabel
                                            ProgressiveGradientMode.BOTH -> gradientBothLabel
                                            ProgressiveGradientMode.NONE -> gradientNoneLabel
                                        }
                                    },
                                    iconProvider = { mode ->
                                        when (mode) {
                                            ProgressiveGradientMode.TOP_ONLY -> NierikaIcons.VerticalAlignTop
                                            ProgressiveGradientMode.BOTTOM_ONLY -> NierikaIcons.VerticalAlignBottom
                                            ProgressiveGradientMode.BOTH -> NierikaIcons.UnfoldMore
                                            ProgressiveGradientMode.NONE -> NierikaIcons.Block
                                        }
                                    },
                                    isLarge = true
                                )
                            }
                        }

                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 3),
                            cascadeIndex = 3,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap)
                            ) {
                                SettingsSegmentedHeader(
                                    icon = NierikaIcons.LensBlur,
                                    title = stringResource(R.string.settings_blur_intensity_title),
                                    subtitle = stringResource(R.string.settings_blur_intensity_subtitle)
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                                var localIntensity by remember(userPreferences.blurIntensity) {
                                    mutableFloatStateOf(userPreferences.blurIntensity)
                                }

                                SliderWithTrackIcons(
                                    value = localIntensity,
                                    onValueChange = { localIntensity = it },
                                    onValueChangeFinished = {
                                        viewModel.updateBlurIntensity(localIntensity)
                                    },
                                    valueRange = 0.25f..1.0f,
                                    startIcon = NierikaIcons.Deblur,
                                    endIcon = NierikaIcons.BlurOn,
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.colors.primary,
                                        activeTrackColor = tokens.colors.primary,
                                        inactiveTrackColor = tokens.colors.surfaceContainerHighest
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    text = "${(localIntensity * 100f).roundToInt()}%",
                                    color = tokens.colors.onSurfaceVariant,
                                    style = tokens.typography.label,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = tokens.spacing.inlineGap)
                                )
                            }
                        }

                        val performanceProfileName = when (userPreferences.hazePerformanceProfile) {
                            HazePerformanceProfile.DEFAULT -> stringResource(R.string.settings_haze_performance_auto_title)
                            HazePerformanceProfile.BALANCED -> stringResource(R.string.settings_haze_performance_balanced_title)
                            HazePerformanceProfile.PERFORMANCE -> stringResource(R.string.settings_haze_performance_speed_title)
                            HazePerformanceProfile.QUALITY -> stringResource(R.string.settings_haze_performance_quality_title)
                        }

                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Speed,
                            title = stringResource(R.string.settings_haze_performance_title),
                            subtitle = performanceProfileName,
                            shape = NierikaSegmentedShapes.forIndex(index = 2, count = 3),
                            cascadeIndex = 4,
                            cascadeKey = screenKey,
                            onClick = { isHazePerformanceBsVisible = true }
                        )
                    }
                }
            }
        }

        NavigationBarStyleBottomSheet(
            isVisible = isNavBarStyleBsVisible,
            selectedStyle = userPreferences.navigationBarStyle,
            onStyleSelect = viewModel::updateNavigationBarStyle,
            onDismiss = { isNavBarStyleBsVisible = false }
        )

        HazePerformanceBottomSheet(
            isVisible = isHazePerformanceBsVisible,
            selectedProfile = userPreferences.hazePerformanceProfile,
            onProfileSelect = viewModel::updateHazePerformanceProfile,
            onDismiss = { isHazePerformanceBsVisible = false }
        )
    }
}
