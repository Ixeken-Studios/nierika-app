package com.ixeken.nierika.feature.settings

import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.util.predictiveBackScale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSection
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.component.NierikaWalkthroughSheet
import com.ixeken.nierika.feature.settings.components.SettingsCollapsibleScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Pantalla raíz de Ajustes (SettingsScreen) alineada con Material 3 Expressive.
 * Organiza las entradas en dos grupos simétricos por dominio: Personalización y Aplicación y privacidad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onRequestPermissions: () -> Unit,
    onNavigateToAppearance: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    modifier: Modifier = Modifier,
    sessionKey: Int = 0,
    enabled: Boolean = true,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    var isAppearanceVisible by remember { mutableStateOf(false) }
    var isDisplayVisible by remember { mutableStateOf(false) }
    var isGalleryViewerVisible by remember { mutableStateOf(false) }
    var isPrivacySecurityVisible by remember { mutableStateOf(false) }
    var isAboutVisible by remember { mutableStateOf(false) }
    var isLanguageBsVisible by remember { mutableStateOf(false) }

    var rootSessionToken by remember(sessionKey) { mutableIntStateOf(0) }
    var appearanceSessionToken by remember { mutableIntStateOf(0) }
    var displaySessionToken by remember { mutableIntStateOf(0) }
    var galleryViewerSessionToken by remember { mutableIntStateOf(0) }
    var privacySessionToken by remember { mutableIntStateOf(0) }
    var aboutSessionToken by remember { mutableIntStateOf(0) }

    val rootCascadeKey = remember(sessionKey, rootSessionToken) { "settings_root_${sessionKey}_$rootSessionToken" }

    val handleBack: () -> Unit = {
        when {
            isAboutVisible -> {
                isAboutVisible = false
                rootSessionToken++
            }
            isPrivacySecurityVisible -> {
                isPrivacySecurityVisible = false
                rootSessionToken++
            }
            isGalleryViewerVisible -> {
                isGalleryViewerVisible = false
                rootSessionToken++
            }
            isDisplayVisible -> {
                isDisplayVisible = false
                rootSessionToken++
            }
            isAppearanceVisible -> {
                isAppearanceVisible = false
                rootSessionToken++
            }
            else -> onBackClick()
        }
    }

    val isAnySubscreenOpen = isAppearanceVisible ||
        isDisplayVisible ||
        isGalleryViewerVisible ||
        isPrivacySecurityVisible ||
        isAboutVisible

    Box(
        modifier = modifier
            .fillMaxSize()
            .predictiveBackScale(
                enabled = enabled && !isAnySubscreenOpen,
                onBack = handleBack
            )
            .background(tokens.screen.scaffoldSurface)
    ) {
        SettingsCollapsibleScaffold(
            title = stringResource(R.string.settings_title),
            onBackClick = handleBack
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
                // Sección 1: Personalización
                NierikaSegmentedSection(title = stringResource(R.string.settings_section_customization)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Palette,
                            title = stringResource(R.string.settings_appearance_title),
                            subtitle = stringResource(R.string.settings_appearance_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 3),
                            cascadeIndex = 0,
                            cascadeKey = rootCascadeKey,
                            onClick = {
                                appearanceSessionToken++
                                isAppearanceVisible = true
                                onNavigateToAppearance()
                            }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.DisplaySettings,
                            title = stringResource(R.string.settings_interface_effects_title),
                            subtitle = stringResource(R.string.settings_interface_effects_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 3),
                            cascadeIndex = 1,
                            cascadeKey = rootCascadeKey,
                            onClick = {
                                displaySessionToken++
                                isDisplayVisible = true
                            }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.PhotoLibrary,
                            title = stringResource(R.string.settings_gallery_viewer_title),
                            subtitle = stringResource(R.string.settings_gallery_viewer_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 2, count = 3),
                            cascadeIndex = 2,
                            cascadeKey = rootCascadeKey,
                            onClick = {
                                galleryViewerSessionToken++
                                isGalleryViewerVisible = true
                            }
                        )
                    }
                }

                // Sección 2: Aplicación y privacidad
                NierikaSegmentedSection(title = stringResource(R.string.settings_section_privacy_app)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.ShieldLock,
                            title = stringResource(R.string.settings_section_privacy_security),
                            subtitle = stringResource(R.string.settings_privacy_security_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 3),
                            cascadeIndex = 3,
                            cascadeKey = rootCascadeKey,
                            onClick = {
                                privacySessionToken++
                                isPrivacySecurityVisible = true
                            }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Translate,
                            title = stringResource(R.string.settings_language_title),
                            subtitle = when (userPreferences.selectedLanguage) {
                                "es" -> stringResource(R.string.language_spanish_mx)
                                "en" -> stringResource(R.string.language_english_us)
                                else -> stringResource(R.string.language_system_default)
                            },
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 3),
                            cascadeIndex = 4,
                            cascadeKey = rootCascadeKey,
                            onClick = {
                                isLanguageBsVisible = true
                            }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Info,
                            title = stringResource(R.string.settings_nierika_about_title),
                            subtitle = stringResource(R.string.settings_nierika_about_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 2, count = 3),
                            cascadeIndex = 5,
                            cascadeKey = rootCascadeKey,
                            onClick = {
                                aboutSessionToken++
                                isAboutVisible = true
                                onNavigateToAbout()
                            }
                        )
                    }
                }
            }
        }

        val context = LocalContext.current
        LanguageSelectionBottomSheet(
            isVisible = isLanguageBsVisible,
            selectedLanguageCode = userPreferences.selectedLanguage,
            onLanguageSelect = { code ->
                viewModel.updateSelectedLanguage(context, code)
                isLanguageBsVisible = false
            },
            onDismiss = { isLanguageBsVisible = false }
        )

        PermissionsBottomSheet(
            isVisible = uiState.isPermissionsBottomSheetVisible,
            onDismiss = { viewModel.onShowPermissionsBottomSheet(false) },
            onRequestPermissions = onRequestPermissions
        )

        PrivacyInfoBottomSheet(
            isVisible = uiState.isPrivacyInfoBottomSheetVisible,
            onDismiss = { viewModel.onShowPrivacyInfoBottomSheet(false) }
        )

        if (uiState.isWalkthroughVisible) {
            NierikaWalkthroughSheet(
                onDismissRequest = { viewModel.onShowWalkthrough(false) },
                onComplete = { viewModel.onShowWalkthrough(false) }
            )
        }

        AnimatedVisibility(
            visible = isAppearanceVisible,
            enter = EnterTransition.None,
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            key(appearanceSessionToken) {
                AppearanceScreen(
                    viewModel = viewModel,
                    sessionKey = appearanceSessionToken,
                    enabled = isAppearanceVisible,
                    onBackClick = {
                        isAppearanceVisible = false
                        rootSessionToken++
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isDisplayVisible,
            enter = EnterTransition.None,
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            key(displaySessionToken) {
                DisplayScreen(
                    viewModel = viewModel,
                    sessionKey = displaySessionToken,
                    enabled = isDisplayVisible,
                    onBackClick = {
                        isDisplayVisible = false
                        rootSessionToken++
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isGalleryViewerVisible,
            enter = EnterTransition.None,
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            key(galleryViewerSessionToken) {
                GallerySettingsScreen(
                    viewModel = viewModel,
                    sessionKey = galleryViewerSessionToken,
                    enabled = isGalleryViewerVisible,
                    onBackClick = {
                        isGalleryViewerVisible = false
                        rootSessionToken++
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isPrivacySecurityVisible,
            enter = EnterTransition.None,
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            key(privacySessionToken) {
                PrivacySecurityScreen(
                    viewModel = viewModel,
                    sessionKey = privacySessionToken,
                    enabled = isPrivacySecurityVisible,
                    onBackClick = {
                        isPrivacySecurityVisible = false
                        rootSessionToken++
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isAboutVisible,
            enter = EnterTransition.None,
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            key(aboutSessionToken) {
                AboutScreen(
                    sessionKey = aboutSessionToken,
                    enabled = isAboutVisible,
                    onBackClick = {
                        isAboutVisible = false
                        rootSessionToken++
                    }
                )
            }
        }

        AppIconSelectionBottomSheet(
            isVisible = uiState.isAppIconBottomSheetVisible,
            currentAlias = userPreferences.appLauncherAlias,
            onAliasSelected = { selectedAlias ->
                viewModel.onSelectLauncherAlias(selectedAlias, context)
            },
            onDismiss = { viewModel.onShowAppIconBottomSheet(false) }
        )
    }
}
