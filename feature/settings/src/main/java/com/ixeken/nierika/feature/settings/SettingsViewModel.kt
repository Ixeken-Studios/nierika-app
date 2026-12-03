package com.ixeken.nierika.feature.settings

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.PaletteStyle
import com.ixeken.nierika.core.domain.model.AlbumButtonsLocation
import com.ixeken.nierika.core.domain.model.HazeEffectMode
import com.ixeken.nierika.core.domain.model.HazeGlassStylePreference
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.MediaBadgeDisplay
import com.ixeken.nierika.core.domain.model.NavigationBarStyle
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import com.ixeken.nierika.core.domain.model.ProgressiveGradientMode
import com.ixeken.nierika.core.domain.model.ThemeMode
import com.ixeken.nierika.core.domain.model.UpdateResult
import com.ixeken.nierika.core.domain.repository.AppUpdateChecker
import com.ixeken.nierika.core.domain.repository.UserPreferences
import com.ixeken.nierika.core.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel encargado de administrar el estado de preferencias en las pantallas de ajustes.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val appUpdateChecker: AppUpdateChecker
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val availableUpdate: StateFlow<UpdateResult.NewVersion?> = appUpdateChecker.availableUpdate

    private var manualUpdateCheckJob: Job? = null

    val userPreferences: StateFlow<UserPreferences> = userPreferencesRepository.userPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    fun onToggleDeleteConfirmation(enabled: Boolean) {
        _uiState.update { it.copy(isDeleteConfirmationEnabled = enabled) }
        viewModelScope.launch {
            userPreferencesRepository.setDeleteConfirmationEnabled(enabled)
        }
    }

    fun onToggleAppLock(enabled: Boolean) {
        _uiState.update { it.copy(isAppLockEnabled = enabled) }
        viewModelScope.launch {
            userPreferencesRepository.setAppLockEnabled(enabled)
        }
    }

    fun onShowPermissionsBottomSheet(show: Boolean) {
        _uiState.update { it.copy(isPermissionsBottomSheetVisible = show) }
    }

    fun onShowPrivacyInfoBottomSheet(show: Boolean) {
        _uiState.update { it.copy(isPrivacyInfoBottomSheetVisible = show) }
    }

    fun updateAlbumButtonsLocation(location: AlbumButtonsLocation) {
        viewModelScope.launch {
            userPreferencesRepository.setAlbumButtonsLocation(location)
        }
    }

    fun updateFloatingTabBarEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setFloatingTabBarEnabled(enabled)
        }
    }

    fun updateNavigationBarStyle(style: NavigationBarStyle) {
        viewModelScope.launch {
            userPreferencesRepository.setNavigationBarStyle(style)
        }
    }

    fun updateProgressiveGradientMode(mode: ProgressiveGradientMode) {
        viewModelScope.launch {
            userPreferencesRepository.setProgressiveGradientMode(mode)
        }
    }

    fun updateHazeEffectMode(mode: HazeEffectMode) {
        viewModelScope.launch {
            userPreferencesRepository.setHazeEffectMode(mode)
        }
    }

    fun updateHazePerformanceProfile(profile: HazePerformanceProfile) {
        viewModelScope.launch {
            userPreferencesRepository.setHazePerformanceProfile(profile)
        }
    }

    fun updateMediaBadgeDisplay(display: MediaBadgeDisplay) {
        viewModelScope.launch {
            userPreferencesRepository.setMediaBadgeDisplay(display)
        }
    }

    fun updateHazeGlassStyle(style: HazeGlassStylePreference) {
        viewModelScope.launch {
            userPreferencesRepository.setHazeGlassStyle(style)
        }
    }

    fun updateFontScaleMultiplier(scale: Float) {
        viewModelScope.launch {
            userPreferencesRepository.setFontScaleMultiplier(scale)
        }
    }

    fun updateSelectedFontFamily(fontFamily: String) {
        viewModelScope.launch {
            userPreferencesRepository.setSelectedFontFamily(fontFamily)
        }
    }

    fun updateSelectedThemeId(themeId: String) {
        viewModelScope.launch {
            val isDynamic = themeId.equals("dynamic", ignoreCase = true)
            userPreferencesRepository.setTheme(
                themeId = if (isDynamic) "dynamic" else themeId,
                useDynamicColor = isDynamic
            )
        }
    }

    /**
     * Persiste el modo de brillo de tema elegido por el usuario.
     */
    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun updateSelectedLanguage(context: Context, languageCode: String) {
        viewModelScope.launch {
            userPreferencesRepository.setSelectedLanguage(languageCode)
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                localeManager.applicationLocales = if (languageCode.isBlank()) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(languageCode)
                }
            }
        }
    }

    fun onToggleThumbnailCarousel(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setThumbnailCarouselEnabled(enabled)
        }
    }

    fun onToggleShowAppLogoInTopBar(show: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setShowAppLogoInTopBar(show)
        }
    }

    fun onToggleCheckUpdateOnStart(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                userPreferencesRepository.enableUpdateOnStartWithConsent()
            } else {
                userPreferencesRepository.setCheckUpdateOnStart(false)
            }
        }
    }

    /**
     * Inicia una busqueda manual cancelable dentro de [viewModelScope] para respetar el ciclo
     * de vida y evitar corrutinas huerfanas en composicion.
     */
    fun startManualUpdateCheck(persistConsent: Boolean = false) {
        manualUpdateCheckJob?.cancel()
        _uiState.update { it.copy(isCheckingForUpdates = true, manualUpdateResult = null) }
        manualUpdateCheckJob = viewModelScope.launch {
            try {
                if (persistConsent) {
                    userPreferencesRepository.setHasAcceptedUpdateInternetConsent(true)
                }
                val result = appUpdateChecker.checkForUpdates(forceNetwork = true)
                _uiState.update { it.copy(isCheckingForUpdates = false, manualUpdateResult = result) }
            } finally {
                _uiState.update { it.copy(isCheckingForUpdates = false) }
            }
        }
    }

    /** Aborta inmediatamente la consulta manual de red en curso. */
    fun cancelManualUpdateCheck() {
        manualUpdateCheckJob?.cancel()
        manualUpdateCheckJob = null
        _uiState.update { it.copy(isCheckingForUpdates = false) }
    }

    fun dismissManualUpdateResult() {
        _uiState.update { it.copy(manualUpdateResult = null) }
    }

    fun updateSplitHeaderMediaCount(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setSplitHeaderMediaCount(enabled)
        }
    }

    fun onShowAppIconBottomSheet(show: Boolean) {
        _uiState.update { it.copy(isAppIconBottomSheetVisible = show) }
    }

    fun onShowWalkthrough(show: Boolean) {
        _uiState.update { it.copy(isWalkthroughVisible = show) }
    }

    fun onSelectLauncherAlias(alias: com.ixeken.nierika.core.domain.model.AppLauncherAlias, context: android.content.Context) {
        viewModelScope.launch {
            userPreferencesRepository.setAppLauncherAlias(alias)
            com.ixeken.nierika.feature.settings.util.LauncherAliasHelper.applyLauncherAlias(context, alias)
        }
    }

    fun updatePlayerSliderStyle(style: PlayerSliderStyle) {
        viewModelScope.launch {
            userPreferencesRepository.setPlayerSliderStyle(style)
        }
    }

    fun updatePaletteStyle(style: PaletteStyle) {
        viewModelScope.launch {
            userPreferencesRepository.setPaletteStyle(style.id)
        }
    }

    /**
     * Persiste la preferencia de negro puro absoluto para pantallas OLED en modo oscuro.
     */
    fun updatePureBlack(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setPureBlack(enabled)
        }
    }

    /**
     * Persiste la potencia relativa del desenfoque progresivo en DataStore.
     * Se invoca unicamente al terminar el arrastre para evitar operaciones repetitivas de entrada y salida en disco.
     */
    fun updateBlurIntensity(intensity: Float) {
        viewModelScope.launch {
            userPreferencesRepository.setBlurIntensity(intensity)
        }
    }

    /**
     * Persiste la personalidad física del sistema de movimiento en DataStore.
     */
    fun updateMotionStyle(style: MotionStyle) {
        viewModelScope.launch {
            userPreferencesRepository.setMotionStyle(style.id)
        }
    }
}
