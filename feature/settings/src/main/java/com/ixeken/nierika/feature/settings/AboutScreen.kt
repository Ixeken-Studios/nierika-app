package com.ixeken.nierika.feature.settings

import androidx.activity.compose.BackHandler
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSection
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSwitchItem
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.UpdateResult
import com.ixeken.nierika.feature.settings.components.SettingsCollapsibleScaffold

private const val SOURCE_CODE_URL = "https://github.com/Ixeken-Studios/nierika-app"
private const val IXEKEN_STUDIOS_URL = "https://github.com/Ixeken-Studios"

private enum class UpdateConsentAction {
    MANUAL_CHECK,
    ENABLE_STARTUP_CHECK
}

/**
 * Pantalla de Información de la Aplicación (Nierika AboutScreen).
 * Sigue estrictamente M3 Expressive, los tokens de tema oscuro y la maqueta oficial.
 */
@Composable
fun AboutScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    sessionKey: Int = 0,
    enabled: Boolean = true,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val tokens = MaterialTheme.tokens

    val installedVersionLabel = remember(context) {
        val raw = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.1.1"
        if (raw.startsWith("v", ignoreCase = true)) raw else "v$raw"
    }

    var showReleaseNotesBottomSheet by remember { mutableStateOf(false) }
    var showConsentDialog by remember { mutableStateOf(false) }
    var pendingConsentAction by remember { mutableStateOf<UpdateConsentAction?>(null) }
    val screenKey = remember(sessionKey) { "about_screen_$sessionKey" }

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
            title = stringResource(R.string.settings_nierika_about_title),
            subtitle = installedVersionLabel,
            onBackClick = onBackClick,
            actions = {
                Image(
                    painter = painterResource(R.drawable.nierika_logo),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = tokens.spacing.elementGap)
                        .size(tokens.spacing.touchTargetMin - tokens.spacing.inlineGap)
                        .clip(tokens.shapes.pill)
                )
            }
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
                // Section 1: Information
                NierikaSegmentedSection(title = stringResource(R.string.about_section_information)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Code,
                            title = stringResource(R.string.about_view_source_code_title),
                            subtitle = null,
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 4),
                            cascadeIndex = 0,
                            cascadeKey = screenKey,
                            onClick = {
                                try {
                                    uriHandler.openUri(SOURCE_CODE_URL)
                                } catch (_: Exception) {
                                    // Fail-safe silencioso si no se encuentra un handler/navegador disponible
                                }
                            }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Article,
                            title = stringResource(R.string.about_release_notes_title),
                            subtitle = null,
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 4),
                            cascadeIndex = 1,
                            cascadeKey = screenKey,
                            onClick = { showReleaseNotesBottomSheet = true }
                        )
                        NierikaSegmentedNavigationItem(
                            painter = painterResource(R.drawable.ixeken_logo),
                            title = stringResource(R.string.about_by_ixeken_studios_title),
                            subtitle = stringResource(R.string.about_by_ixeken_studios_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 2, count = 4),
                            cascadeIndex = 2,
                            cascadeKey = screenKey,
                            onClick = {
                                try {
                                    uriHandler.openUri(IXEKEN_STUDIOS_URL)
                                } catch (_: Exception) {
                                    // Fail-safe silencioso si no se encuentra un handler/navegador disponible
                                }
                            }
                        )
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.Explore,
                            title = stringResource(R.string.settings_about_walkthrough_title),
                            subtitle = stringResource(R.string.settings_about_walkthrough_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 3, count = 4),
                            cascadeIndex = 3,
                            cascadeKey = screenKey,
                            onClick = { viewModel.onShowWalkthrough(true) }
                        )
                    }
                }

                // Section 2: App updating
                NierikaSegmentedSection(title = stringResource(R.string.about_section_app_updating)) {
                    val detectedUpdate = availableUpdate
                    NierikaSegmentedGroup {
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.SystemUpdate,
                            title = stringResource(R.string.about_check_for_updates_title),
                            subtitle = if (detectedUpdate != null) {
                                stringResource(R.string.update_available_subtitle, detectedUpdate.version)
                            } else {
                                stringResource(R.string.about_check_for_updates_subtitle)
                            },
                            subtitleColor = if (detectedUpdate != null) {
                                tokens.colors.primary
                            } else {
                                tokens.colors.onSurfaceVariant
                            },
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 2),
                            cascadeIndex = 4,
                            cascadeKey = screenKey,
                            onClick = {
                                if (userPreferences.hasAcceptedUpdateInternetConsent) {
                                    viewModel.startManualUpdateCheck()
                                } else {
                                    pendingConsentAction = UpdateConsentAction.MANUAL_CHECK
                                    showConsentDialog = true
                                }
                            }
                        )
                        NierikaSegmentedSwitchItem(
                            icon = NierikaIcons.Update,
                            title = stringResource(R.string.about_check_update_on_start_title),
                            subtitle = stringResource(R.string.about_check_update_on_start_subtitle),
                            checked = userPreferences.checkUpdateOnStart,
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 2),
                            cascadeIndex = 5,
                            cascadeKey = screenKey,
                            onCheckedChange = { isChecked ->
                                if (isChecked && !userPreferences.hasAcceptedUpdateInternetConsent) {
                                    pendingConsentAction = UpdateConsentAction.ENABLE_STARTUP_CHECK
                                    showConsentDialog = true
                                } else {
                                    viewModel.onToggleCheckUpdateOnStart(isChecked)
                                }
                            }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.about_stands_with_palestine),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = tokens.spacing.mediumGap, bottom = tokens.spacing.screenPadding)
                )
            }
        }

        ReleaseNotesBottomSheet(
            isVisible = showReleaseNotesBottomSheet,
            onDismiss = { showReleaseNotesBottomSheet = false }
        )

        InternetConsentDialog(
            isVisible = showConsentDialog,
            onConfirm = {
                val action = pendingConsentAction
                showConsentDialog = false
                pendingConsentAction = null
                when (action) {
                    UpdateConsentAction.ENABLE_STARTUP_CHECK -> {
                        viewModel.onToggleCheckUpdateOnStart(true)
                    }
                    UpdateConsentAction.MANUAL_CHECK -> {
                        viewModel.startManualUpdateCheck(persistConsent = true)
                    }
                    null -> Unit
                }
            },
            onDismiss = {
                showConsentDialog = false
                pendingConsentAction = null
            }
        )

        UpdateCheckingDialog(
            isVisible = uiState.isCheckingForUpdates,
            onCancel = viewModel::cancelManualUpdateCheck
        )

        val manualResult = uiState.manualUpdateResult

        NewVersionAvailableDialog(
            newVersion = manualResult as? UpdateResult.NewVersion,
            onViewRelease = { releaseUrl ->
                viewModel.dismissManualUpdateResult()
                try {
                    uriHandler.openUri(releaseUrl)
                } catch (_: Exception) {
                    // Fail-safe silencioso si no se encuentra un navegador disponible
                }
            },
            onDismiss = viewModel::dismissManualUpdateResult
        )

        UpToDateDialog(
            upToDate = manualResult as? UpdateResult.UpToDate,
            onDismiss = viewModel::dismissManualUpdateResult
        )

        FutureVersionDialog(
            futureVersion = manualResult as? UpdateResult.FutureVersion,
            onDismiss = viewModel::dismissManualUpdateResult
        )

        RepoNotFoundOrPrivateDialog(
            isVisible = manualResult is UpdateResult.RepoNotFoundOrPrivate,
            onDismiss = viewModel::dismissManualUpdateResult
        )

        UpdateErrorDialog(
            isVisible = manualResult is UpdateResult.NoInternet,
            onRetry = { viewModel.startManualUpdateCheck() },
            onDismiss = viewModel::dismissManualUpdateResult
        )
    }
}


