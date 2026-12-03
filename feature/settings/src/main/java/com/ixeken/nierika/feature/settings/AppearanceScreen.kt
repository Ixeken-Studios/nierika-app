package com.ixeken.nierika.feature.settings

import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import com.ixeken.nierika.feature.settings.components.SettingsCollapsibleScaffold
import com.ixeken.nierika.feature.settings.components.SettingsSegmentedHeader
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedCustomItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSection
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSwitchItem
import com.ixeken.nierika.core.designsystem.component.SliderWithTrackIcons
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.ColorSchemeStyle
import com.ixeken.nierika.core.designsystem.theme.PaletteStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.resolveDarkTheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.ThemeMode

/**
 * Pantalla de Ajustes de Tema y Tipografía (AppearanceScreen).
 * Concentra exclusivamente temas cromáticos, estilo de paleta, modo oscuro, negro puro y tipografía.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    sessionKey: Int = 0,
    enabled: Boolean = true
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val tokens = MaterialTheme.tokens

    var isThemeBsVisible by remember { mutableStateOf(false) }
    var isPaletteStyleBsVisible by remember { mutableStateOf(false) }
    var isFontBsVisible by remember { mutableStateOf(false) }

    val fontScaleSteps = remember { listOf(0.85f, 0.92f, 1.0f, 1.08f, 1.16f) }
    val themeModes = remember { listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK) }
    val effectiveDarkTheme = resolveDarkTheme(userPreferences.themeMode.toExplicitDarkThemeOrNull())
    val screenKey = remember(sessionKey) { "appearance_screen_$sessionKey" }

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
            title = stringResource(R.string.settings_appearance_title),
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
                val currentPaletteStyle = PaletteStyle.fromId(userPreferences.paletteStyle)
                val isMonochromePalette = currentPaletteStyle == PaletteStyle.MONOCHROME
                val supportsPureBlack = currentPaletteStyle == PaletteStyle.FIDELITY || isMonochromePalette
                val themingCount = if (supportsPureBlack) 4 else 3
                val motionScheme = MaterialTheme.nierikaMotionScheme

                // Sección 1: Temas y colores
                NierikaSegmentedSection(title = stringResource(R.string.appearance_section_theming)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = themingCount),
                            cascadeIndex = 0,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap)
                            ) {
                                SettingsSegmentedHeader(
                                    icon = NierikaIcons.Brightness6,
                                    title = stringResource(R.string.appearance_theme_mode_title),
                                    subtitle = stringResource(R.string.appearance_theme_mode_subtitle)
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                                val systemLabel = stringResource(R.string.theme_mode_system)
                                val lightLabel = stringResource(R.string.theme_mode_light)
                                val darkLabel = stringResource(R.string.theme_mode_dark)

                                NierikaConnectedButtonGroup(
                                    items = themeModes,
                                    selectedItem = userPreferences.themeMode,
                                    onItemSelected = viewModel::updateThemeMode,
                                    labelProvider = { mode ->
                                        when (mode) {
                                            ThemeMode.SYSTEM -> systemLabel
                                            ThemeMode.LIGHT -> lightLabel
                                            ThemeMode.DARK -> darkLabel
                                        }
                                    },
                                    iconProvider = { mode ->
                                        when (mode) {
                                            ThemeMode.SYSTEM -> NierikaIcons.Smartphone
                                            ThemeMode.LIGHT -> NierikaIcons.Flare
                                            ThemeMode.DARK -> NierikaIcons.DarkMode
                                        }
                                    },
                                    isLarge = true
                                )
                            }
                        }
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.FormatPaint,
                            title = stringResource(R.string.appearance_theme_selection_title),
                            subtitle = if (isMonochromePalette) {
                                stringResource(R.string.appearance_theme_selection_disabled_monochrome)
                            } else {
                                stringResource(ColorSchemeStyle.fromId(userPreferences.selectedThemeId).titleRes)
                            },
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = themingCount),
                            cascadeIndex = 1,
                            cascadeKey = screenKey,
                            enabled = !isMonochromePalette,
                            onClick = { isThemeBsVisible = true }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.ColorLens,
                            title = stringResource(R.string.appearance_palette_style_title),
                            subtitle = stringResource(currentPaletteStyle.titleRes),
                            shape = NierikaSegmentedShapes.forIndex(index = 2, count = themingCount),
                            cascadeIndex = 2,
                            cascadeKey = screenKey,
                            onClick = { isPaletteStyleBsVisible = true }
                        )
                        AnimatedVisibility(
                            visible = supportsPureBlack,
                            enter = expandVertically(animationSpec = motionScheme.fastSpatialSpec()),
                            exit = shrinkVertically(animationSpec = motionScheme.fastSpatialSpec()),
                            modifier = Modifier.clipToBounds()
                        ) {
                            NierikaSegmentedSwitchItem(
                                icon = NierikaIcons.Contrast,
                                title = stringResource(R.string.appearance_pure_black_title),
                                subtitle = stringResource(R.string.appearance_pure_black_subtitle),
                                checked = userPreferences.isPureBlack,
                                shape = NierikaSegmentedShapes.forIndex(index = 3, count = 4),
                                cascadeIndex = 3,
                                cascadeKey = screenKey,
                                onCheckedChange = { viewModel.updatePureBlack(it) }
                            )
                        }
                    }
                }

                // Sección 2: Tipografía
                NierikaSegmentedSection(title = stringResource(R.string.appearance_section_font_style)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.MatchCase,
                            title = stringResource(R.string.appearance_font_selection_title),
                            subtitle = userPreferences.selectedFontFamily,
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 2),
                            cascadeIndex = themingCount,
                            cascadeKey = screenKey,
                            onClick = { isFontBsVisible = true }
                        )

                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 2),
                            cascadeIndex = themingCount + 1,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap)
                            ) {
                                SettingsSegmentedHeader(
                                    icon = NierikaIcons.TextIncrease,
                                    title = stringResource(R.string.appearance_font_size_title),
                                    subtitle = stringResource(R.string.appearance_font_size_subtitle)
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                                val currentStep = remember(userPreferences.fontScaleMultiplier) {
                                    fontScaleSteps.indexOfFirst {
                                        kotlin.math.abs(it - userPreferences.fontScaleMultiplier) < 0.02f
                                    }.let { if (it != -1) it.toFloat() else 2f }
                                }

                                SliderWithTrackIcons(
                                    value = currentStep,
                                    onValueChange = { step ->
                                        val targetScale = fontScaleSteps[step.toInt().coerceIn(0, 4)]
                                        viewModel.updateFontScaleMultiplier(targetScale)
                                    },
                                    valueRange = 0f..4f,
                                    steps = 3,
                                    startIcon = NierikaIcons.TextDecrease,
                                    endIcon = NierikaIcons.TextIncrease,
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.colors.primary,
                                        activeTrackColor = tokens.colors.primary,
                                        inactiveTrackColor = tokens.colors.surfaceContainerHighest,
                                        activeTickColor = tokens.colors.onPrimary,
                                        inactiveTickColor = tokens.colors.onSurfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                val scaleLabelRes = when (currentStep.toInt()) {
                                    0 -> R.string.font_scale_very_small
                                    1 -> R.string.font_scale_small
                                    2 -> R.string.font_scale_default
                                    3 -> R.string.font_scale_large
                                    else -> R.string.font_scale_very_large
                                }

                                Text(
                                    text = stringResource(scaleLabelRes),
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
                    }
                }
            }
        }

        PaletteStyleBottomSheet(
            isVisible = isPaletteStyleBsVisible,
            selectedStyle = PaletteStyle.fromId(userPreferences.paletteStyle),
            currentThemeStyle = ColorSchemeStyle.fromId(userPreferences.selectedThemeId),
            isDarkTheme = effectiveDarkTheme,
            isPureBlack = userPreferences.isPureBlack,
            useDynamicColor = userPreferences.useDynamicColor,
            onStyleSelect = { style ->
                viewModel.updatePaletteStyle(style)
            },
            onDismiss = { isPaletteStyleBsVisible = false }
        )

        ThemeSelectionBottomSheet(
            isVisible = isThemeBsVisible,
            selectedStyle = ColorSchemeStyle.fromId(userPreferences.selectedThemeId),
            isDarkTheme = effectiveDarkTheme,
            paletteStyle = PaletteStyle.fromId(userPreferences.paletteStyle),
            isPureBlack = userPreferences.isPureBlack,
            onStyleSelect = { style ->
                viewModel.updateSelectedThemeId(style.id)
            },
            onDismiss = { isThemeBsVisible = false }
        )

        FontSelectionBottomSheet(
            isVisible = isFontBsVisible,
            selectedFontName = userPreferences.selectedFontFamily,
            onFontSelect = { fontName ->
                viewModel.updateSelectedFontFamily(fontName)
                isFontBsVisible = false
            },
            onDismiss = { isFontBsVisible = false }
        )
    }
}
