package com.ixeken.nierika.feature.settings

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedCustomItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSection
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSwitchItem
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import com.ixeken.nierika.core.domain.model.AlbumButtonsLocation
import com.ixeken.nierika.core.domain.model.MediaBadgeSize
import com.ixeken.nierika.core.domain.model.MediaBadgeStyle
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import com.ixeken.nierika.feature.settings.components.SettingsCollapsibleScaffold
import com.ixeken.nierika.feature.settings.components.SettingsSegmentedHeader

/**
 * Pantalla de Galería y Visor (GallerySettingsScreen).
 * Reúne las preferencias de la biblioteca, colecciones, insignias, papelera y controles del visor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GallerySettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    sessionKey: Int = 0,
    enabled: Boolean = true
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val tokens = MaterialTheme.tokens
    val screenKey = remember(sessionKey) { "gallery_settings_screen_$sessionKey" }
    var isMediaBadgesBsVisible by remember { mutableStateOf(false) }
    var isSliderStyleBsVisible by remember { mutableStateOf(false) }

    val albumButtonLocations = remember { listOf(AlbumButtonsLocation.TOP, AlbumButtonsLocation.BOTTOM) }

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
            title = stringResource(R.string.settings_gallery_viewer_title),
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
                // Sección 1: Biblioteca y colecciones
                NierikaSegmentedSection(title = stringResource(R.string.settings_subsection_library_collections)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedSwitchItem(
                            icon = NierikaIcons.BrandingWatermark,
                            title = stringResource(R.string.settings_show_app_logo_title),
                            subtitle = stringResource(R.string.settings_show_app_logo_subtitle),
                            checked = userPreferences.showAppLogoInTopBar,
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 5),
                            cascadeIndex = 0,
                            cascadeKey = screenKey,
                            onCheckedChange = viewModel::onToggleShowAppLogoInTopBar
                        )

                        NierikaSegmentedSwitchItem(
                            icon = NierikaIcons.PieChart,
                            title = stringResource(R.string.settings_split_media_count_title),
                            subtitle = stringResource(R.string.settings_split_media_count_subtitle),
                            checked = userPreferences.splitHeaderMediaCount,
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 5),
                            cascadeIndex = 1,
                            cascadeKey = screenKey,
                            onCheckedChange = viewModel::updateSplitHeaderMediaCount
                        )

                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 2, count = 5),
                            cascadeIndex = 2,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap)
                            ) {
                                SettingsSegmentedHeader(
                                    icon = NierikaIcons.SwapVert,
                                    title = stringResource(R.string.appearance_album_buttons_location_title),
                                    subtitle = stringResource(R.string.appearance_album_buttons_location_subtitle)
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                                val topLabel = stringResource(R.string.location_top)
                                val bottomLabel = stringResource(R.string.location_bottom)

                                NierikaConnectedButtonGroup(
                                    items = albumButtonLocations,
                                    selectedItem = userPreferences.albumButtonsLocation,
                                    onItemSelected = viewModel::updateAlbumButtonsLocation,
                                    labelProvider = { loc -> if (loc == AlbumButtonsLocation.TOP) topLabel else bottomLabel },
                                    iconProvider = { loc ->
                                        if (loc == AlbumButtonsLocation.TOP) NierikaIcons.VerticalAlignTop else NierikaIcons.VerticalAlignBottom
                                    }
                                )
                            }
                        }

                        val badgeStyleLabel = when (userPreferences.mediaBadgeDisplay.style) {
                            MediaBadgeStyle.BLUR -> stringResource(R.string.badge_style_blur)
                            MediaBadgeStyle.SOLID_M3E -> stringResource(R.string.badge_style_solid)
                            MediaBadgeStyle.MINIMAL -> stringResource(R.string.badge_style_minimal)
                        }
                        val badgeSizeLabel = when (userPreferences.mediaBadgeDisplay.size) {
                            MediaBadgeSize.SMALL -> stringResource(R.string.badge_size_small)
                            MediaBadgeSize.MEDIUM -> stringResource(R.string.badge_size_medium)
                            MediaBadgeSize.LARGE -> stringResource(R.string.badge_size_large)
                        }

                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.DashboardCustomize,
                            title = stringResource(R.string.settings_media_badges_title),
                            subtitle = "$badgeStyleLabel - $badgeSizeLabel",
                            shape = NierikaSegmentedShapes.forIndex(index = 3, count = 5),
                            cascadeIndex = 3,
                            cascadeKey = screenKey,
                            onClick = { isMediaBadgesBsVisible = true }
                        )

                        NierikaSegmentedSwitchItem(
                            icon = NierikaIcons.DeleteForever,
                            title = stringResource(R.string.settings_delete_confirmation_title),
                            subtitle = stringResource(R.string.settings_delete_confirmation_subtitle),
                            checked = userPreferences.isDeleteConfirmationEnabled,
                            shape = NierikaSegmentedShapes.forIndex(index = 4, count = 5),
                            cascadeIndex = 4,
                            cascadeKey = screenKey,
                            onCheckedChange = viewModel::onToggleDeleteConfirmation
                        )
                    }
                }

                // Sección 2: Visor y reproductor
                NierikaSegmentedSection(title = stringResource(R.string.settings_subsection_media_viewer)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedSwitchItem(
                            icon = NierikaIcons.ViewCarousel,
                            title = stringResource(R.string.settings_thumbnail_carousel_title),
                            subtitle = stringResource(R.string.settings_thumbnail_carousel_subtitle),
                            checked = userPreferences.isThumbnailCarouselEnabled,
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 2),
                            cascadeIndex = 5,
                            cascadeKey = screenKey,
                            onCheckedChange = viewModel::onToggleThumbnailCarousel
                        )

                        val sliderStyleName = when (userPreferences.playerSliderStyle) {
                            PlayerSliderStyle.SQUIGGLY -> stringResource(R.string.slider_style_squiggly)
                            PlayerSliderStyle.WAVY -> stringResource(R.string.slider_style_wavy)
                            PlayerSliderStyle.SLIM -> stringResource(R.string.slider_style_slim)
                        }

                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.GraphicEq,
                            title = stringResource(R.string.settings_player_slider_style_title),
                            subtitle = sliderStyleName,
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 2),
                            cascadeIndex = 6,
                            cascadeKey = screenKey,
                            onClick = { isSliderStyleBsVisible = true }
                        )
                    }
                }
            }
        }

        MediaBadgesStyleBottomSheet(
            isVisible = isMediaBadgesBsVisible,
            display = userPreferences.mediaBadgeDisplay,
            hazePerformanceProfile = userPreferences.hazePerformanceProfile,
            onDisplayChange = viewModel::updateMediaBadgeDisplay,
            onDismiss = { isMediaBadgesBsVisible = false }
        )

        PlayerSliderStyleBottomSheet(
            isVisible = isSliderStyleBsVisible,
            selectedStyle = userPreferences.playerSliderStyle,
            onStyleSelect = viewModel::updatePlayerSliderStyle,
            onDismiss = { isSliderStyleBsVisible = false }
        )
    }
}
