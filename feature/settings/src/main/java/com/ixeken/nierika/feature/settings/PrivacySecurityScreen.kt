package com.ixeken.nierika.feature.settings

import androidx.activity.compose.BackHandler
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedCustomItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSection
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedSwitchItem
import com.ixeken.nierika.core.designsystem.util.BiometricHelper
import com.ixeken.nierika.core.domain.model.AppLauncherAlias
import com.ixeken.nierika.feature.settings.components.SettingsCollapsibleScaffold
import com.ixeken.nierika.feature.settings.util.getDrawableRes
import com.ixeken.nierika.feature.settings.util.getLabelRes
import com.ixeken.nierika.feature.settings.util.getDescRes
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Pantalla dedicada de Privacidad y Seguridad (PrivacySecurityScreen) que sigue estrictamente
 * Material 3 Expressive, con gestión biométrica, modo camuflaje / icono del launcher,
 * permisos y políticas de almacenamiento local.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PrivacySecurityScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    sessionKey: Int = 0,
    enabled: Boolean = true
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokens = MaterialTheme.tokens
    val screenKey = remember(sessionKey) { "privacy_screen_$sessionKey" }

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
            title = stringResource(R.string.settings_section_privacy_security),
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
                // Sección 1: Seguridad y Bloqueo
                NierikaSegmentedSection(title = stringResource(R.string.settings_security_header)) {
                    NierikaSegmentedGroup {
                        val promptTitle = stringResource(R.string.app_lock_prompt_title)
                        NierikaSegmentedSwitchItem(
                            icon = NierikaIcons.Lock,
                            title = stringResource(R.string.settings_lock_app_title),
                            subtitle = stringResource(R.string.settings_lock_app_subtitle),
                            checked = userPreferences.isAppLockEnabled,
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 1),
                            cascadeIndex = 0,
                            cascadeKey = screenKey,
                            onCheckedChange = { targetState ->
                                val activity = context as? androidx.fragment.app.FragmentActivity
                                if (activity != null && BiometricHelper.canAuthenticate(context)) {
                                    BiometricHelper.showBiometricPrompt(
                                        activity = activity,
                                        title = promptTitle,
                                        onSuccess = {
                                            viewModel.onToggleAppLock(targetState)
                                        }
                                    )
                                } else {
                                    viewModel.onToggleAppLock(targetState)
                                }
                            }
                        )
                    }
                }

                // Sección 2: Identidad de la App y Modo Camuflaje
                NierikaSegmentedSection(title = stringResource(R.string.settings_app_identity_header)) {
                    NierikaSegmentedGroup {
                        val currentAlias = userPreferences.appLauncherAlias
                        val nameRes = currentAlias.labelOption.getLabelRes()
                        val descRes = currentAlias.labelOption.getDescRes()
                        val iconDrawable = currentAlias.iconStyle.getDrawableRes()

                        NierikaSegmentedCustomItem(
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 1),
                            cascadeIndex = 1,
                            cascadeKey = screenKey
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(tokens.spacing.screenPadding)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_app_icon_title),
                                    color = tokens.colors.onSurface,
                                    style = tokens.typography.title,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

                                Text(
                                    text = stringResource(R.string.settings_app_icon_subtitle),
                                    color = tokens.colors.onSurfaceVariant,
                                    style = tokens.typography.body
                                )

                                Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

                                // Preview Card
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(tokens.shapes.medium)
                                        .clickable { viewModel.onShowAppIconBottomSheet(true) },
                                    color = tokens.colors.surfaceContainerHighest,
                                    shape = tokens.shapes.medium
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(tokens.spacing.mediumGap),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(tokens.spacing.touchTargetMin)
                                                .clip(tokens.shapes.small)
                                                .background(tokens.colors.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = iconDrawable),
                                                contentDescription = null,
                                                modifier = Modifier.size(tokens.spacing.screenPadding * 2)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(tokens.spacing.mediumGap))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(nameRes),
                                                color = tokens.colors.onSurface,
                                                style = tokens.typography.title,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(descRes),
                                                color = tokens.colors.onSurfaceVariant,
                                                style = tokens.typography.label
                                            )
                                        }

                                        Icon(
                                            painter = painterResource(NierikaIcons.KeyboardArrowRight),
                                            contentDescription = stringResource(R.string.settings_customize_icon_button),
                                            tint = tokens.colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sección 3: Permisos y privacidad
                NierikaSegmentedSection(title = stringResource(R.string.settings_system_data_header)) {
                    NierikaSegmentedGroup {
                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.AdminPanelSettings,
                            title = stringResource(R.string.settings_permissions_title),
                            subtitle = stringResource(R.string.settings_permissions_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 0, count = 2),
                            cascadeIndex = 2,
                            cascadeKey = screenKey,
                            onClick = { viewModel.onShowPermissionsBottomSheet(true) }
                        )

                        NierikaSegmentedNavigationItem(
                            icon = NierikaIcons.PrivacyTip,
                            title = stringResource(R.string.settings_privacy_info_title),
                            subtitle = stringResource(R.string.settings_privacy_info_subtitle),
                            shape = NierikaSegmentedShapes.forIndex(index = 1, count = 2),
                            cascadeIndex = 3,
                            cascadeKey = screenKey,
                            onClick = { viewModel.onShowPrivacyInfoBottomSheet(true) }
                        )
                    }
                }
            }
        }
    }
}


