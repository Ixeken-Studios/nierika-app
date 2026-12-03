package com.ixeken.nierika.core.data.repository

import com.ixeken.nierika.core.database.datastore.UserPreferencesDataStore
import com.ixeken.nierika.core.domain.model.AlbumButtonsLocation
import com.ixeken.nierika.core.domain.model.CollectionsAlbumDisplay
import com.ixeken.nierika.core.domain.model.CollectionsAlbumLayout
import com.ixeken.nierika.core.domain.model.CollectionsAlbumSortBy
import com.ixeken.nierika.core.domain.model.DateGroupPeriod
import com.ixeken.nierika.core.domain.model.EditorCanvasPreferences
import com.ixeken.nierika.core.domain.model.HazeEffectMode
import com.ixeken.nierika.core.domain.model.HazeGlassStylePreference
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.LayoutMode
import com.ixeken.nierika.core.domain.model.MediaBadgeCorner
import com.ixeken.nierika.core.domain.model.MediaBadgeDisplay
import com.ixeken.nierika.core.domain.model.MediaBadgeSize
import com.ixeken.nierika.core.domain.model.MediaBadgeStyle
import com.ixeken.nierika.core.domain.model.NavigationBarStyle
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import com.ixeken.nierika.core.domain.model.ProgressiveGradientMode
import com.ixeken.nierika.core.domain.model.QuickFilter
import com.ixeken.nierika.core.domain.model.SortOrder
import com.ixeken.nierika.core.domain.model.ThemeMode
import com.ixeken.nierika.core.domain.model.UpdateCheckCache
import com.ixeken.nierika.core.domain.repository.UserPreferences
import com.ixeken.nierika.core.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Implementación del repositorio de preferencias respaldada por DataStore.
 */
class UserPreferencesRepositoryImpl @Inject constructor(
    private val dataStore: UserPreferencesDataStore
) : UserPreferencesRepository {

    override val userPreferences: Flow<UserPreferences> = dataStore.preferencesFlow.map { map ->
        val navStyle = runCatching {
            NavigationBarStyle.valueOf(map["navigation_bar_style"] as? String ?: "EXPERIMENTAL_SPLIT_PILL")
        }.getOrDefault(NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL)

        UserPreferences(
            layoutMode = LayoutMode.fromStorage(map["layout_mode"] as? String),
            dateGroupPeriod = DateGroupPeriod.fromStorage(map["date_group_period"] as? String),
            sortOrder = runCatching { SortOrder.valueOf(map["sort_order"] as? String ?: "DESCENDING") }.getOrDefault(SortOrder.DESCENDING),
            quickFilter = runCatching { QuickFilter.valueOf(map["quick_filter"] as? String ?: "ALL") }.getOrDefault(QuickFilter.ALL),
            showDatesInGrid = map["show_dates_in_grid"] as? Boolean ?: true,
            showDatesInTimelineGrid = map["show_dates_in_timeline_grid"] as? Boolean ?: true,
            showDatesInCollectionsGrid = map["show_dates_in_collections_grid"] as? Boolean ?: true,
            themeMode = ThemeMode.fromStorage(map["theme_mode"] as? String),
            selectedLanguage = map["selected_language"] as? String ?: "",
            useDynamicColor = map["use_dynamic_color"] as? Boolean ?: true,
            selectedThemeId = map["selected_theme_id"] as? String ?: "dynamic",
            fontScaleMultiplier = map["font_scale_multiplier"] as? Float ?: 1.0f,
            selectedFontFamily = map["selected_font_family"] as? String ?: "Google Sans Flex",
            albumButtonsLocation = runCatching { AlbumButtonsLocation.valueOf(map["album_buttons_location"] as? String ?: "TOP") }.getOrDefault(AlbumButtonsLocation.TOP),
            floatingTabBarEnabled = navStyle.isFloating,
            navigationBarStyle = navStyle,
            isDeleteConfirmationEnabled = map["is_delete_confirmation_enabled"] as? Boolean ?: false,
            isAppLockEnabled = map["is_app_lock_enabled"] as? Boolean ?: false,
            isThumbnailCarouselEnabled = map["is_thumbnail_carousel_enabled"] as? Boolean ?: true,
            isVideoMuted = map["is_video_muted"] as? Boolean ?: false,
            showAppLogoInTopBar = map["show_app_logo_in_top_bar"] as? Boolean ?: false,
            checkUpdateOnStart = map["check_update_on_start"] as? Boolean ?: false,
            hasAcceptedUpdateInternetConsent = map["has_accepted_update_consent"] as? Boolean ?: false,
            skippedUpdateVersion = map["skipped_update_version"] as? String ?: "",
            updateCheckCache = UpdateCheckCache(
                etag = map["update_cache_etag"] as? String ?: "",
                tagName = map["update_cache_tag"] as? String ?: "",
                releaseUrl = map["update_cache_url"] as? String ?: "",
                changelog = map["update_cache_changelog"] as? String ?: "",
                lastCheckedAtMs = map["update_last_check_ms"] as? Long ?: 0L
            ),
            appLauncherAlias = com.ixeken.nierika.core.domain.model.AppLauncherAlias.fromId(map["app_launcher_alias"] as? String ?: "default"),
            splitHeaderMediaCount = map["split_header_media_count"] as? Boolean ?: true,
            hasCompletedWalkthrough = map["has_completed_walkthrough"] as? Boolean ?: false,
            lastSeenVersionCode = map["last_seen_version_code"] as? Long ?: -1L,
            arePreferencesLoaded = true,
            playerSliderStyle = runCatching { PlayerSliderStyle.valueOf(map["player_slider_style"] as? String ?: "SQUIGGLY") }.getOrDefault(PlayerSliderStyle.SQUIGGLY),
            progressiveGradientMode = runCatching { ProgressiveGradientMode.valueOf(map["progressive_gradient_mode"] as? String ?: "BOTH") }.getOrDefault(ProgressiveGradientMode.BOTH),
            paletteStyle = map["palette_style"] as? String ?: "expressive",
            hazeEffectMode = runCatching { HazeEffectMode.valueOf(map["haze_effect_mode"] as? String ?: "BLUR") }.getOrDefault(HazeEffectMode.BLUR),
            hazePerformanceProfile = runCatching { HazePerformanceProfile.valueOf(map["haze_performance_profile"] as? String ?: "DEFAULT") }.getOrDefault(HazePerformanceProfile.DEFAULT),
            hazeGlassStyle = runCatching { HazeGlassStylePreference.valueOf(map["haze_glass_style"] as? String ?: "REGULAR") }.getOrDefault(HazeGlassStylePreference.REGULAR),
            blurIntensity = (map["blur_intensity"] as? Float) ?: 0.6f,
            motionStyle = map["motion_style"] as? String ?: "standard",
            isPureBlack = map["is_pure_black"] as? Boolean ?: false,
            collectionsAlbumDisplay = CollectionsAlbumDisplay(
                layout = CollectionsAlbumLayout.fromStorage(map["collections_album_layout"] as? String),
                sortBy = CollectionsAlbumSortBy.fromStorage(map["collections_album_sort_by"] as? String),
                sortOrder = runCatching {
                    SortOrder.valueOf(map["collections_album_sort_order"] as? String ?: "DESCENDING")
                }.getOrDefault(SortOrder.DESCENDING)
            ),
            mediaBadgeDisplay = MediaBadgeDisplay(
                style = MediaBadgeStyle.fromStorage(map["media_badge_style"] as? String),
                size = MediaBadgeSize.fromStorage(map["media_badge_size"] as? String),
                mediaTypeCorner = MediaBadgeCorner.fromStorage(
                    value = map["media_badge_media_corner"] as? String,
                    fallback = MediaBadgeCorner.BOTTOM_START
                ),
                favoriteCorner = MediaBadgeCorner.fromStorage(
                    value = map["media_badge_fav_corner"] as? String,
                    fallback = MediaBadgeCorner.BOTTOM_END
                ),
                trashDaysCorner = MediaBadgeCorner.fromStorage(
                    value = map["media_badge_trash_corner"] as? String,
                    fallback = MediaBadgeCorner.TOP_END
                )
            ),
            editorCanvasPreferences = EditorCanvasPreferences(
                phoneOrientation = map["editor_canvas_phone_orientation"] as? String
                    ?: EditorCanvasPreferences.DEFAULT_PHONE_ORIENTATION,
                foldOrientation = map["editor_canvas_fold_orientation"] as? String
                    ?: EditorCanvasPreferences.DEFAULT_FOLD_ORIENTATION,
                fitMode = map["editor_canvas_fit_mode"] as? String
                    ?: EditorCanvasPreferences.DEFAULT_FIT_MODE,
                finish = map["editor_canvas_finish"] as? String
                    ?: EditorCanvasPreferences.DEFAULT_FINISH,
                bgMode = map["editor_canvas_bg_mode"] as? String
                    ?: EditorCanvasPreferences.DEFAULT_BG_MODE,
                blurRadius = (map["editor_canvas_blur_radius"] as? Float)
                    ?: EditorCanvasPreferences.DEFAULT_BLUR_RADIUS,
                solidColorArgb = (map["editor_canvas_solid_color_argb"] as? Long)
                    ?: EditorCanvasPreferences.DEFAULT_SOLID_COLOR_ARGB
            )
        )
    }

    override suspend fun setLayoutMode(mode: LayoutMode) {
        dataStore.updateLayoutMode(mode.name)
    }

    override suspend fun setDateGroupPeriod(period: DateGroupPeriod) {
        dataStore.updateDateGroupPeriod(period.name)
    }

    override suspend fun setSortOrder(order: SortOrder) {
        dataStore.updateSortOrder(order.name)
    }

    override suspend fun setQuickFilter(filter: QuickFilter) {
        dataStore.updateQuickFilter(filter.name)
    }

    override suspend fun setShowDatesInGrid(show: Boolean) {
        dataStore.updateShowDatesInGrid(show)
    }

    override suspend fun setShowDatesInTimelineGrid(show: Boolean) {
        dataStore.updateShowDatesInTimelineGrid(show)
    }

    override suspend fun setShowDatesInCollectionsGrid(show: Boolean) {
        dataStore.updateShowDatesInCollectionsGrid(show)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.updateThemeMode(mode.name)
    }

    override suspend fun setSelectedLanguage(languageCode: String) {
        dataStore.updateSelectedLanguage(languageCode)
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.updateUseDynamicColor(enabled)
    }

    override suspend fun setSelectedThemeId(themeId: String) {
        dataStore.updateSelectedThemeId(themeId)
    }

    override suspend fun setTheme(themeId: String, useDynamicColor: Boolean) {
        dataStore.updateTheme(themeId = themeId, useDynamicColor = useDynamicColor)
    }

    override suspend fun setFontScaleMultiplier(scale: Float) {
        dataStore.updateFontScaleMultiplier(scale)
    }

    override suspend fun setSelectedFontFamily(fontFamily: String) {
        dataStore.updateSelectedFontFamily(fontFamily)
    }

    override suspend fun setAlbumButtonsLocation(location: AlbumButtonsLocation) {
        dataStore.updateAlbumButtonsLocation(location.name)
    }

    override suspend fun setFloatingTabBarEnabled(enabled: Boolean) {
        val targetStyle = if (enabled) NavigationBarStyle.FLOATING_PILL else NavigationBarStyle.DOCKED_BAR
        dataStore.updateNavigationBarStyle(targetStyle.name, enabled)
    }

    override suspend fun setNavigationBarStyle(style: NavigationBarStyle) {
        dataStore.updateNavigationBarStyle(style.name, style.isFloating)
    }

    override suspend fun setDeleteConfirmationEnabled(enabled: Boolean) {
        dataStore.updateDeleteConfirmationEnabled(enabled)
    }

    override suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.updateAppLockEnabled(enabled)
    }

    override suspend fun setThumbnailCarouselEnabled(enabled: Boolean) {
        dataStore.updateThumbnailCarouselEnabled(enabled)
    }

    override suspend fun setVideoMuted(muted: Boolean) {
        dataStore.updateVideoMuted(muted)
    }

    override suspend fun setShowAppLogoInTopBar(show: Boolean) {
        dataStore.updateShowAppLogoInTopBar(show)
    }

    override suspend fun setCheckUpdateOnStart(enabled: Boolean) {
        dataStore.updateCheckUpdateOnStart(enabled)
    }

    override suspend fun setHasAcceptedUpdateInternetConsent(accepted: Boolean) {
        dataStore.updateHasAcceptedUpdateConsent(accepted)
    }

    override suspend fun enableUpdateOnStartWithConsent() {
        dataStore.enableUpdateOnStartWithConsent()
    }

    override suspend fun setSkippedUpdateVersion(version: String) {
        dataStore.updateSkippedUpdateVersion(version)
    }

    override suspend fun saveUpdateCheckCache(cache: UpdateCheckCache) {
        dataStore.saveUpdateCheckCache(
            etag = cache.etag,
            tagName = cache.tagName,
            releaseUrl = cache.releaseUrl,
            changelog = cache.changelog,
            lastCheckedAtMs = cache.lastCheckedAtMs
        )
    }

    override suspend fun setAppLauncherAlias(alias: com.ixeken.nierika.core.domain.model.AppLauncherAlias) {
        dataStore.updateAppLauncherAlias(alias.id)
    }

    override suspend fun setSplitHeaderMediaCount(enabled: Boolean) {
        dataStore.updateSplitHeaderMediaCount(enabled)
    }

    override suspend fun setHasCompletedWalkthrough(completed: Boolean) {
        dataStore.updateHasCompletedWalkthrough(completed)
    }

    override suspend fun setLastSeenVersionCode(versionCode: Long) {
        dataStore.updateLastSeenVersionCode(versionCode)
    }

    override suspend fun completeWalkthrough(versionCode: Long) {
        dataStore.completeWalkthrough(versionCode)
    }

    override suspend fun setPlayerSliderStyle(style: PlayerSliderStyle) {
        dataStore.updatePlayerSliderStyle(style.name)
    }

    override suspend fun setProgressiveGradientMode(mode: ProgressiveGradientMode) {
        dataStore.updateProgressiveGradientMode(mode.name)
    }

    override suspend fun setPaletteStyle(style: String) {
        dataStore.updatePaletteStyle(style)
    }

    override suspend fun setHazeEffectMode(mode: HazeEffectMode) {
        dataStore.updateHazeEffectMode(mode.name)
    }

    override suspend fun setHazePerformanceProfile(profile: HazePerformanceProfile) {
        dataStore.updateHazePerformanceProfile(profile.name)
    }

    override suspend fun setHazeGlassStyle(style: HazeGlassStylePreference) {
        dataStore.updateHazeGlassStyle(style.name)
    }

    override suspend fun setBlurIntensity(intensity: Float) {
        dataStore.updateBlurIntensity(intensity)
    }

    override suspend fun setMotionStyle(style: String) {
        dataStore.updateMotionStyle(style)
    }

    override suspend fun setPureBlack(enabled: Boolean) {
        dataStore.updatePureBlack(enabled)
    }

    override suspend fun setCollectionsAlbumDisplay(display: CollectionsAlbumDisplay) {
        dataStore.updateCollectionsAlbumDisplay(
            layout = display.layout.name,
            sortBy = display.sortBy.name,
            sortOrder = display.sortOrder.name
        )
    }

    override suspend fun setMediaBadgeDisplay(display: MediaBadgeDisplay) {
        dataStore.updateMediaBadgeDisplay(
            style = display.style.name,
            size = display.size.name,
            mediaCorner = display.mediaTypeCorner.name,
            favCorner = display.favoriteCorner.name,
            trashCorner = display.trashDaysCorner.name
        )
    }

    override suspend fun setEditorCanvasPreferences(preferences: EditorCanvasPreferences) {
        dataStore.updateEditorCanvasPreferences(
            phoneOrientation = preferences.phoneOrientation,
            foldOrientation = preferences.foldOrientation,
            fitMode = preferences.fitMode,
            finish = preferences.finish,
            bgMode = preferences.bgMode,
            blurRadius = preferences.blurRadius,
            solidColorArgb = preferences.solidColorArgb
        )
    }
}
