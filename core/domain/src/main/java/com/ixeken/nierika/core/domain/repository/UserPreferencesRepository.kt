package com.ixeken.nierika.core.domain.repository

import androidx.compose.runtime.Immutable
import com.ixeken.nierika.core.domain.model.AlbumButtonsLocation
import com.ixeken.nierika.core.domain.model.CollectionsAlbumDisplay
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.EditorCanvasPreferences
import com.ixeken.nierika.core.domain.model.HazeEffectMode
import com.ixeken.nierika.core.domain.model.HazeGlassStylePreference
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaBadgeDisplay
import com.ixeken.nierika.core.domain.model.NavigationBarStyle
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import com.ixeken.nierika.core.domain.model.ProgressiveGradientMode
import com.ixeken.nierika.core.domain.model.QuickFilter
import com.ixeken.nierika.core.domain.model.SortOrder
import com.ixeken.nierika.core.domain.model.ThemeMode
import com.ixeken.nierika.core.domain.model.UpdateCheckCache
import kotlinx.coroutines.flow.Flow

/**
 * Preferencias de usuario inmutables.
 */
@Immutable
data class UserPreferences(
    val layoutMode: LayoutMode = LayoutMode.GRID_3,
    val dateGroupPeriod: DateGroupPeriod = DateGroupPeriod.DAY,
    val sortOrder: SortOrder = SortOrder.DESCENDING,
    val quickFilter: QuickFilter = QuickFilter.ALL,
    val showDatesInGrid: Boolean = true,
    val showDatesInTimelineGrid: Boolean = true,
    val showDatesInCollectionsGrid: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedLanguage: String = "",
    val useDynamicColor: Boolean = true,
    val selectedThemeId: String = "dynamic",
    val fontScaleMultiplier: Float = 1.0f,
    val selectedFontFamily: String = "Google Sans Flex",
    val albumButtonsLocation: AlbumButtonsLocation = AlbumButtonsLocation.TOP,
    val floatingTabBarEnabled: Boolean = true,
    val navigationBarStyle: NavigationBarStyle = NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL,
    val isDeleteConfirmationEnabled: Boolean = false,
    val isAppLockEnabled: Boolean = false,
    val isThumbnailCarouselEnabled: Boolean = true,
    val isVideoMuted: Boolean = false,
    val showAppLogoInTopBar: Boolean = false,
    val checkUpdateOnStart: Boolean = false,
    val hasAcceptedUpdateInternetConsent: Boolean = false,
    val skippedUpdateVersion: String = "",
    val updateCheckCache: UpdateCheckCache = UpdateCheckCache(),
    val appLauncherAlias: com.ixeken.nierika.core.domain.model.AppLauncherAlias = com.ixeken.nierika.core.domain.model.AppLauncherAlias.DEFAULT,
    val splitHeaderMediaCount: Boolean = true,
    val hasCompletedWalkthrough: Boolean = false,
    val lastSeenVersionCode: Long = -1L,
    val arePreferencesLoaded: Boolean = false,
    val playerSliderStyle: PlayerSliderStyle = PlayerSliderStyle.SQUIGGLY,
    val progressiveGradientMode: ProgressiveGradientMode = ProgressiveGradientMode.BOTH,
    val paletteStyle: String = "expressive",
    val hazeEffectMode: HazeEffectMode = HazeEffectMode.BLUR,
    val hazePerformanceProfile: HazePerformanceProfile = HazePerformanceProfile.DEFAULT,
    val hazeGlassStyle: HazeGlassStylePreference = HazeGlassStylePreference.REGULAR,
    val blurIntensity: Float = 0.6f,
    val motionStyle: String = "standard",
    val isPureBlack: Boolean = false,
    val collectionsAlbumDisplay: CollectionsAlbumDisplay = CollectionsAlbumDisplay(),
    val mediaBadgeDisplay: MediaBadgeDisplay = MediaBadgeDisplay(),
    val editorCanvasPreferences: EditorCanvasPreferences = EditorCanvasPreferences()
)

/**
 * Contrato de repositorio para la persistencia de preferencias de usuario.
 */
interface UserPreferencesRepository {
    val userPreferences: Flow<UserPreferences>

    suspend fun setLayoutMode(mode: LayoutMode)
    suspend fun setDateGroupPeriod(period: DateGroupPeriod)
    suspend fun setSortOrder(order: SortOrder)
    suspend fun setQuickFilter(filter: QuickFilter)
    suspend fun setShowDatesInGrid(show: Boolean)
    suspend fun setShowDatesInTimelineGrid(show: Boolean)
    suspend fun setShowDatesInCollectionsGrid(show: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setSelectedLanguage(languageCode: String)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setSelectedThemeId(themeId: String)
    suspend fun setTheme(themeId: String, useDynamicColor: Boolean)
    suspend fun setFontScaleMultiplier(scale: Float)
    suspend fun setSelectedFontFamily(fontFamily: String)
    suspend fun setAlbumButtonsLocation(location: AlbumButtonsLocation)
    suspend fun setFloatingTabBarEnabled(enabled: Boolean)
    suspend fun setNavigationBarStyle(style: NavigationBarStyle)
    suspend fun setDeleteConfirmationEnabled(enabled: Boolean)
    suspend fun setAppLockEnabled(enabled: Boolean)
    suspend fun setThumbnailCarouselEnabled(enabled: Boolean)
    suspend fun setVideoMuted(muted: Boolean)
    suspend fun setShowAppLogoInTopBar(show: Boolean)
    suspend fun setCheckUpdateOnStart(enabled: Boolean)
    suspend fun setHasAcceptedUpdateInternetConsent(accepted: Boolean)
    suspend fun enableUpdateOnStartWithConsent()
    suspend fun setSkippedUpdateVersion(version: String)
    suspend fun saveUpdateCheckCache(cache: UpdateCheckCache)
    suspend fun setAppLauncherAlias(alias: com.ixeken.nierika.core.domain.model.AppLauncherAlias)
    suspend fun setSplitHeaderMediaCount(enabled: Boolean)
    suspend fun setHasCompletedWalkthrough(completed: Boolean)
    suspend fun setLastSeenVersionCode(versionCode: Long)
    suspend fun completeWalkthrough(versionCode: Long)
    suspend fun setPlayerSliderStyle(style: PlayerSliderStyle)
    suspend fun setProgressiveGradientMode(mode: ProgressiveGradientMode)
    suspend fun setPaletteStyle(style: String)
    suspend fun setHazeEffectMode(mode: HazeEffectMode)
    suspend fun setHazePerformanceProfile(profile: HazePerformanceProfile)
    suspend fun setHazeGlassStyle(style: HazeGlassStylePreference)
    suspend fun setBlurIntensity(intensity: Float)
    suspend fun setMotionStyle(style: String)
    suspend fun setPureBlack(enabled: Boolean)
    suspend fun setCollectionsAlbumDisplay(display: CollectionsAlbumDisplay)
    suspend fun setMediaBadgeDisplay(display: MediaBadgeDisplay)
    suspend fun setEditorCanvasPreferences(preferences: EditorCanvasPreferences)
}
