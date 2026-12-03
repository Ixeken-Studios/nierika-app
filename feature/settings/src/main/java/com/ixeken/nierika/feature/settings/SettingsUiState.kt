package com.ixeken.nierika.feature.settings

import androidx.compose.runtime.Immutable
import com.ixeken.nierika.core.domain.model.UpdateResult

/**
 * Estado inmutable de la pantalla de ajustes de la aplicación Nierika.
 */
@Immutable
data class SettingsUiState(
    val isDeleteConfirmationEnabled: Boolean = false,
    val isAppLockEnabled: Boolean = false,
    val isPermissionsBottomSheetVisible: Boolean = false,
    val isPrivacyInfoBottomSheetVisible: Boolean = false,
    val isAppIconBottomSheetVisible: Boolean = false,
    val isWalkthroughVisible: Boolean = false,
    val isCheckingForUpdates: Boolean = false,
    val manualUpdateResult: UpdateResult? = null
)
