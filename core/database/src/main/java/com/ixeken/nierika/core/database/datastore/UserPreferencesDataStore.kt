package com.ixeken.nierika.core.database.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nierika_user_preferences")

/**
 * Gestor de preferencias persistentes del usuario mediante Jetpack DataStore.
 */
class UserPreferencesDataStore(private val context: Context) {

    private object PreferenceKeys {
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val DATE_GROUP_PERIOD = stringPreferencesKey("date_group_period")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val QUICK_FILTER = stringPreferencesKey("quick_filter")
        val SHOW_DATES_IN_GRID = booleanPreferencesKey("show_dates_in_grid")
        val SHOW_DATES_IN_TIMELINE_GRID = booleanPreferencesKey("show_dates_in_timeline_grid")
        val SHOW_DATES_IN_COLLECTIONS_GRID = booleanPreferencesKey("show_dates_in_collections_grid")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
        val FONT_SCALE_MULTIPLIER = floatPreferencesKey("font_scale_multiplier")
        val SELECTED_FONT_FAMILY = stringPreferencesKey("selected_font_family")
        val ALBUM_BUTTONS_LOCATION = stringPreferencesKey("album_buttons_location")
        val FLOATING_TAB_BAR_ENABLED = booleanPreferencesKey("floating_tab_bar_enabled")
        val IS_DELETE_CONFIRMATION_ENABLED = booleanPreferencesKey("is_delete_confirmation_enabled")
        val IS_APP_LOCK_ENABLED = booleanPreferencesKey("is_app_lock_enabled")
        val IS_THUMBNAIL_CAROUSEL_ENABLED = booleanPreferencesKey("is_thumbnail_carousel_enabled")
        val IS_VIDEO_MUTED = booleanPreferencesKey("is_video_muted")
        val SHOW_APP_LOGO_IN_TOP_BAR = booleanPreferencesKey("show_app_logo_in_top_bar")
        val CHECK_UPDATE_ON_START = booleanPreferencesKey("check_update_on_start")
        val HAS_ACCEPTED_UPDATE_CONSENT = booleanPreferencesKey("has_accepted_update_consent")
        val SKIPPED_UPDATE_VERSION = stringPreferencesKey("skipped_update_version")
        val UPDATE_CACHE_ETAG = stringPreferencesKey("update_cache_etag")
        val UPDATE_CACHE_TAG = stringPreferencesKey("update_cache_tag")
        val UPDATE_CACHE_URL = stringPreferencesKey("update_cache_url")
        val UPDATE_CACHE_CHANGELOG = stringPreferencesKey("update_cache_changelog")
        val UPDATE_LAST_CHECK_MS = longPreferencesKey("update_last_check_ms")
        val APP_LAUNCHER_ALIAS = stringPreferencesKey("app_launcher_alias")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val SPLIT_HEADER_MEDIA_COUNT = booleanPreferencesKey("split_header_media_count")
        val HAS_COMPLETED_WALKTHROUGH = booleanPreferencesKey("has_completed_walkthrough")
        val LAST_SEEN_VERSION_CODE = longPreferencesKey("last_seen_version_code")
        val PLAYER_SLIDER_STYLE = stringPreferencesKey("player_slider_style")
        val NAVIGATION_BAR_STYLE = stringPreferencesKey("navigation_bar_style")
        val PROGRESSIVE_GRADIENT_MODE = stringPreferencesKey("progressive_gradient_mode")
        val PALETTE_STYLE = stringPreferencesKey("palette_style")
        val HAZE_EFFECT_MODE = stringPreferencesKey("haze_effect_mode")
        val HAZE_PERFORMANCE_PROFILE = stringPreferencesKey("haze_performance_profile")
        val HAZE_GLASS_STYLE = stringPreferencesKey("haze_glass_style")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val MOTION_STYLE = stringPreferencesKey("motion_style")
        val IS_PURE_BLACK = booleanPreferencesKey("is_pure_black")
        val COLLECTIONS_ALBUM_LAYOUT = stringPreferencesKey("collections_album_layout")
        val COLLECTIONS_ALBUM_SORT_BY = stringPreferencesKey("collections_album_sort_by")
        val COLLECTIONS_ALBUM_SORT_ORDER = stringPreferencesKey("collections_album_sort_order")
        val MEDIA_BADGE_STYLE = stringPreferencesKey("media_badge_style")
        val MEDIA_BADGE_SIZE = stringPreferencesKey("media_badge_size")
        val MEDIA_BADGE_MEDIA_CORNER = stringPreferencesKey("media_badge_media_corner")
        val MEDIA_BADGE_FAV_CORNER = stringPreferencesKey("media_badge_fav_corner")
        val MEDIA_BADGE_TRASH_CORNER = stringPreferencesKey("media_badge_trash_corner")
        val EDITOR_CANVAS_PHONE_ORIENTATION = stringPreferencesKey("editor_canvas_phone_orientation")
        val EDITOR_CANVAS_FOLD_ORIENTATION = stringPreferencesKey("editor_canvas_fold_orientation")
        val EDITOR_CANVAS_FIT_MODE = stringPreferencesKey("editor_canvas_fit_mode")
        val EDITOR_CANVAS_FINISH = stringPreferencesKey("editor_canvas_finish")
        val EDITOR_CANVAS_BG_MODE = stringPreferencesKey("editor_canvas_bg_mode")
        val EDITOR_CANVAS_BLUR_RADIUS = floatPreferencesKey("editor_canvas_blur_radius")
        val EDITOR_CANVAS_SOLID_COLOR_ARGB = longPreferencesKey("editor_canvas_solid_color_argb")
    }

    val isVaultConfigured: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[PreferenceKeys.VAULT_PIN_HASH].isNullOrBlank()
    }

    val vaultPinHash: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[PreferenceKeys.VAULT_PIN_HASH] ?: ""
    }

    val preferencesFlow: Flow<Map<String, Any>> = context.dataStore.data.map { prefs ->
        val timelineShowDates = prefs[PreferenceKeys.SHOW_DATES_IN_TIMELINE_GRID]
            ?: prefs[PreferenceKeys.SHOW_DATES_IN_GRID]
            ?: true
        val collectionsShowDates = prefs[PreferenceKeys.SHOW_DATES_IN_COLLECTIONS_GRID]
            ?: true

        val isFloatingLegacy = prefs[PreferenceKeys.FLOATING_TAB_BAR_ENABLED] ?: true
        val resolvedNavStyle = prefs[PreferenceKeys.NAVIGATION_BAR_STYLE]
            ?: if (isFloatingLegacy) "EXPERIMENTAL_SPLIT_PILL" else "DOCKED_BAR"
        val resolvedThemeMode = prefs[PreferenceKeys.THEME_MODE]
            ?: when (prefs[PreferenceKeys.IS_DARK_THEME]) {
                true -> "DARK"
                false -> "LIGHT"
                null -> "SYSTEM"
            }

        mapOf(
            "layout_mode" to (prefs[PreferenceKeys.LAYOUT_MODE] ?: "GRID_3"),
            "date_group_period" to (prefs[PreferenceKeys.DATE_GROUP_PERIOD] ?: "DAY"),
            "sort_order" to (prefs[PreferenceKeys.SORT_ORDER] ?: "DESCENDING"),
            "quick_filter" to (prefs[PreferenceKeys.QUICK_FILTER] ?: "ALL"),
            "show_dates_in_grid" to timelineShowDates,
            "show_dates_in_timeline_grid" to timelineShowDates,
            "show_dates_in_collections_grid" to collectionsShowDates,
            "theme_mode" to resolvedThemeMode,
            "selected_language" to (prefs[PreferenceKeys.SELECTED_LANGUAGE] ?: ""),
            "use_dynamic_color" to (prefs[PreferenceKeys.USE_DYNAMIC_COLOR] ?: true),
            "selected_theme_id" to (prefs[PreferenceKeys.SELECTED_THEME_ID] ?: "dynamic"),
            "font_scale_multiplier" to (prefs[PreferenceKeys.FONT_SCALE_MULTIPLIER] ?: 1.0f),
            "selected_font_family" to (prefs[PreferenceKeys.SELECTED_FONT_FAMILY] ?: "Google Sans Flex"),
            "album_buttons_location" to (prefs[PreferenceKeys.ALBUM_BUTTONS_LOCATION] ?: "TOP"),
            "floating_tab_bar_enabled" to isFloatingLegacy,
            "navigation_bar_style" to resolvedNavStyle,
            "is_delete_confirmation_enabled" to (prefs[PreferenceKeys.IS_DELETE_CONFIRMATION_ENABLED] ?: false),
            "is_app_lock_enabled" to (prefs[PreferenceKeys.IS_APP_LOCK_ENABLED] ?: false),
            "is_thumbnail_carousel_enabled" to (prefs[PreferenceKeys.IS_THUMBNAIL_CAROUSEL_ENABLED] ?: true),
            "is_video_muted" to (prefs[PreferenceKeys.IS_VIDEO_MUTED] ?: false),
            "show_app_logo_in_top_bar" to (prefs[PreferenceKeys.SHOW_APP_LOGO_IN_TOP_BAR] ?: false),
            "check_update_on_start" to (prefs[PreferenceKeys.CHECK_UPDATE_ON_START] ?: false),
            "has_accepted_update_consent" to (prefs[PreferenceKeys.HAS_ACCEPTED_UPDATE_CONSENT]
                ?: (prefs[PreferenceKeys.CHECK_UPDATE_ON_START] ?: false)),
            "skipped_update_version" to (prefs[PreferenceKeys.SKIPPED_UPDATE_VERSION] ?: ""),
            "update_cache_etag" to (prefs[PreferenceKeys.UPDATE_CACHE_ETAG] ?: ""),
            "update_cache_tag" to (prefs[PreferenceKeys.UPDATE_CACHE_TAG] ?: ""),
            "update_cache_url" to (prefs[PreferenceKeys.UPDATE_CACHE_URL] ?: ""),
            "update_cache_changelog" to (prefs[PreferenceKeys.UPDATE_CACHE_CHANGELOG] ?: ""),
            "update_last_check_ms" to (prefs[PreferenceKeys.UPDATE_LAST_CHECK_MS] ?: 0L),
            "app_launcher_alias" to (prefs[PreferenceKeys.APP_LAUNCHER_ALIAS] ?: "default"),
            "split_header_media_count" to (prefs[PreferenceKeys.SPLIT_HEADER_MEDIA_COUNT] ?: true),
            "has_completed_walkthrough" to (prefs[PreferenceKeys.HAS_COMPLETED_WALKTHROUGH] ?: false),
            "last_seen_version_code" to (prefs[PreferenceKeys.LAST_SEEN_VERSION_CODE] ?: -1L),
            "player_slider_style" to (prefs[PreferenceKeys.PLAYER_SLIDER_STYLE] ?: "SQUIGGLY"),
            "progressive_gradient_mode" to (prefs[PreferenceKeys.PROGRESSIVE_GRADIENT_MODE] ?: "BOTH"),
            "palette_style" to (prefs[PreferenceKeys.PALETTE_STYLE] ?: "expressive"),
            "haze_effect_mode" to (prefs[PreferenceKeys.HAZE_EFFECT_MODE] ?: "BLUR"),
            "haze_performance_profile" to (prefs[PreferenceKeys.HAZE_PERFORMANCE_PROFILE] ?: "DEFAULT"),
            "haze_glass_style" to (prefs[PreferenceKeys.HAZE_GLASS_STYLE] ?: "REGULAR"),
            "blur_intensity" to (prefs[PreferenceKeys.BLUR_INTENSITY] ?: 0.6f),
            "motion_style" to (prefs[PreferenceKeys.MOTION_STYLE] ?: "standard"),
            "is_pure_black" to (prefs[PreferenceKeys.IS_PURE_BLACK] ?: false),
            "collections_album_layout" to (prefs[PreferenceKeys.COLLECTIONS_ALBUM_LAYOUT] ?: "COLUMNS_2"),
            "collections_album_sort_by" to (prefs[PreferenceKeys.COLLECTIONS_ALBUM_SORT_BY] ?: "DATE"),
            "collections_album_sort_order" to (prefs[PreferenceKeys.COLLECTIONS_ALBUM_SORT_ORDER] ?: "DESCENDING"),
            "media_badge_style" to (prefs[PreferenceKeys.MEDIA_BADGE_STYLE] ?: "BLUR"),
            "media_badge_size" to (prefs[PreferenceKeys.MEDIA_BADGE_SIZE] ?: "SMALL"),
            "media_badge_media_corner" to (prefs[PreferenceKeys.MEDIA_BADGE_MEDIA_CORNER] ?: "BOTTOM_START"),
            "media_badge_fav_corner" to (prefs[PreferenceKeys.MEDIA_BADGE_FAV_CORNER] ?: "BOTTOM_END"),
            "media_badge_trash_corner" to (prefs[PreferenceKeys.MEDIA_BADGE_TRASH_CORNER] ?: "TOP_END"),
            "editor_canvas_phone_orientation" to (prefs[PreferenceKeys.EDITOR_CANVAS_PHONE_ORIENTATION] ?: "PORTRAIT"),
            "editor_canvas_fold_orientation" to (prefs[PreferenceKeys.EDITOR_CANVAS_FOLD_ORIENTATION] ?: "LANDSCAPE"),
            "editor_canvas_fit_mode" to (prefs[PreferenceKeys.EDITOR_CANVAS_FIT_MODE] ?: "FIT"),
            "editor_canvas_finish" to (prefs[PreferenceKeys.EDITOR_CANVAS_FINISH] ?: "BLACK"),
            "editor_canvas_bg_mode" to (prefs[PreferenceKeys.EDITOR_CANVAS_BG_MODE] ?: "BLUR"),
            "editor_canvas_blur_radius" to (prefs[PreferenceKeys.EDITOR_CANVAS_BLUR_RADIUS] ?: 25f),
            "editor_canvas_solid_color_argb" to (prefs[PreferenceKeys.EDITOR_CANVAS_SOLID_COLOR_ARGB] ?: 0xFF000000L)
        )
    }

    suspend fun updateLayoutMode(mode: String) {
        context.dataStore.edit { it[PreferenceKeys.LAYOUT_MODE] = mode }
    }

    suspend fun updateDateGroupPeriod(period: String) {
        context.dataStore.edit { it[PreferenceKeys.DATE_GROUP_PERIOD] = period }
    }

    suspend fun updateSortOrder(order: String) {
        context.dataStore.edit { it[PreferenceKeys.SORT_ORDER] = order }
    }

    suspend fun updateQuickFilter(filter: String) {
        context.dataStore.edit { it[PreferenceKeys.QUICK_FILTER] = filter }
    }

    suspend fun updateShowDatesInGrid(show: Boolean) {
        context.dataStore.edit {
            it[PreferenceKeys.SHOW_DATES_IN_GRID] = show
            it[PreferenceKeys.SHOW_DATES_IN_TIMELINE_GRID] = show
        }
    }

    suspend fun updateShowDatesInTimelineGrid(show: Boolean) {
        context.dataStore.edit {
            it[PreferenceKeys.SHOW_DATES_IN_GRID] = show
            it[PreferenceKeys.SHOW_DATES_IN_TIMELINE_GRID] = show
        }
    }

    suspend fun updateShowDatesInCollectionsGrid(show: Boolean) {
        context.dataStore.edit {
            it[PreferenceKeys.SHOW_DATES_IN_COLLECTIONS_GRID] = show
        }
    }

    /**
     * Persiste el modo de brillo del tema y mantiene sincronizada la clave heredada para evitar regresiones.
     */
    suspend fun updateThemeMode(mode: String) {
        context.dataStore.edit {
            it[PreferenceKeys.THEME_MODE] = mode
            when (mode) {
                "DARK" -> it[PreferenceKeys.IS_DARK_THEME] = true
                "LIGHT" -> it[PreferenceKeys.IS_DARK_THEME] = false
                else -> it.remove(PreferenceKeys.IS_DARK_THEME)
            }
        }
    }

    suspend fun updateSelectedLanguage(language: String) {
        context.dataStore.edit { it[PreferenceKeys.SELECTED_LANGUAGE] = language }
    }

    suspend fun updateUseDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun updateSelectedThemeId(themeId: String) {
        context.dataStore.edit { it[PreferenceKeys.SELECTED_THEME_ID] = themeId }
    }

    suspend fun updateTheme(themeId: String, useDynamicColor: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[PreferenceKeys.SELECTED_THEME_ID] = themeId
            prefs[PreferenceKeys.USE_DYNAMIC_COLOR] = useDynamicColor
        }
    }

    suspend fun updateFontScaleMultiplier(scale: Float) {
        context.dataStore.edit { it[PreferenceKeys.FONT_SCALE_MULTIPLIER] = scale }
    }

    suspend fun updateSelectedFontFamily(fontFamily: String) {
        context.dataStore.edit { it[PreferenceKeys.SELECTED_FONT_FAMILY] = fontFamily }
    }

    suspend fun updateAlbumButtonsLocation(location: String) {
        context.dataStore.edit { it[PreferenceKeys.ALBUM_BUTTONS_LOCATION] = location }
    }

    suspend fun updateFloatingTabBarEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.FLOATING_TAB_BAR_ENABLED] = enabled }
    }

    suspend fun updateDeleteConfirmationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.IS_DELETE_CONFIRMATION_ENABLED] = enabled }
    }

    suspend fun updateAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.IS_APP_LOCK_ENABLED] = enabled }
    }

    suspend fun updateShowAppLogoInTopBar(show: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.SHOW_APP_LOGO_IN_TOP_BAR] = show }
    }

    suspend fun updateThumbnailCarouselEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.IS_THUMBNAIL_CAROUSEL_ENABLED] = enabled }
    }

    suspend fun updateVideoMuted(muted: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.IS_VIDEO_MUTED] = muted }
    }

    suspend fun updateAppLauncherAlias(alias: String) {
        context.dataStore.edit { it[PreferenceKeys.APP_LAUNCHER_ALIAS] = alias }
    }

    suspend fun updateCheckUpdateOnStart(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.CHECK_UPDATE_ON_START] = enabled }
    }

    suspend fun updateHasAcceptedUpdateConsent(accepted: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.HAS_ACCEPTED_UPDATE_CONSENT] = accepted }
    }

    /**
     * Activa la comprobacion al iniciar y registra el consentimiento de red en una sola
     * transaccion para evitar escrituras duplicadas en disco.
     */
    suspend fun enableUpdateOnStartWithConsent() {
        context.dataStore.edit {
            it[PreferenceKeys.CHECK_UPDATE_ON_START] = true
            it[PreferenceKeys.HAS_ACCEPTED_UPDATE_CONSENT] = true
        }
    }

    suspend fun updateSkippedUpdateVersion(version: String) {
        context.dataStore.edit { it[PreferenceKeys.SKIPPED_UPDATE_VERSION] = version }
    }

    /**
     * Persiste atomicamente la instantanea de cache de GitHub Releases para habilitar
     * peticiones condicionales ETag 304 y enfriamiento local de 24 horas.
     */
    suspend fun saveUpdateCheckCache(
        etag: String,
        tagName: String,
        releaseUrl: String,
        changelog: String,
        lastCheckedAtMs: Long
    ) {
        context.dataStore.edit {
            it[PreferenceKeys.UPDATE_CACHE_ETAG] = etag
            it[PreferenceKeys.UPDATE_CACHE_TAG] = tagName
            it[PreferenceKeys.UPDATE_CACHE_URL] = releaseUrl
            it[PreferenceKeys.UPDATE_CACHE_CHANGELOG] = changelog
            it[PreferenceKeys.UPDATE_LAST_CHECK_MS] = lastCheckedAtMs
        }
    }

    suspend fun updateVaultPinHash(hash: String) {
        context.dataStore.edit { it[PreferenceKeys.VAULT_PIN_HASH] = hash }
    }

    suspend fun updateSplitHeaderMediaCount(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.SPLIT_HEADER_MEDIA_COUNT] = enabled }
    }

    suspend fun updateHasCompletedWalkthrough(completed: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.HAS_COMPLETED_WALKTHROUGH] = completed }
    }

    suspend fun updateLastSeenVersionCode(versionCode: Long) {
        context.dataStore.edit { it[PreferenceKeys.LAST_SEEN_VERSION_CODE] = versionCode }
    }

    suspend fun completeWalkthrough(versionCode: Long) {
        context.dataStore.edit {
            it[PreferenceKeys.HAS_COMPLETED_WALKTHROUGH] = true
            it[PreferenceKeys.LAST_SEEN_VERSION_CODE] = versionCode
        }
    }

    suspend fun updatePlayerSliderStyle(style: String) {
        context.dataStore.edit { it[PreferenceKeys.PLAYER_SLIDER_STYLE] = style }
    }

    suspend fun updateNavigationBarStyle(style: String, isFloating: Boolean) {
        context.dataStore.edit {
            it[PreferenceKeys.NAVIGATION_BAR_STYLE] = style
            it[PreferenceKeys.FLOATING_TAB_BAR_ENABLED] = isFloating
        }
    }

    suspend fun updateProgressiveGradientMode(mode: String) {
        context.dataStore.edit { it[PreferenceKeys.PROGRESSIVE_GRADIENT_MODE] = mode }
    }

    suspend fun updatePaletteStyle(style: String) {
        context.dataStore.edit { it[PreferenceKeys.PALETTE_STYLE] = style }
    }

    suspend fun updateHazeEffectMode(mode: String) {
        context.dataStore.edit { it[PreferenceKeys.HAZE_EFFECT_MODE] = mode }
    }

    suspend fun updateHazePerformanceProfile(profile: String) {
        context.dataStore.edit { it[PreferenceKeys.HAZE_PERFORMANCE_PROFILE] = profile }
    }

    suspend fun updateHazeGlassStyle(style: String) {
        context.dataStore.edit { it[PreferenceKeys.HAZE_GLASS_STYLE] = style }
    }

    suspend fun updateBlurIntensity(intensity: Float) {
        context.dataStore.edit { it[PreferenceKeys.BLUR_INTENSITY] = intensity }
    }

    suspend fun updateMotionStyle(style: String) {
        context.dataStore.edit { it[PreferenceKeys.MOTION_STYLE] = style }
    }

    suspend fun updatePureBlack(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.IS_PURE_BLACK] = enabled }
    }

    /**
     * Persiste atomicamente densidad y ordenamiento de Colecciones en una sola transaccion de DataStore.
     */
    suspend fun updateCollectionsAlbumDisplay(layout: String, sortBy: String, sortOrder: String) {
        context.dataStore.edit {
            it[PreferenceKeys.COLLECTIONS_ALBUM_LAYOUT] = layout
            it[PreferenceKeys.COLLECTIONS_ALBUM_SORT_BY] = sortBy
            it[PreferenceKeys.COLLECTIONS_ALBUM_SORT_ORDER] = sortOrder
        }
    }

    /**
     * Persiste atomicamente estilo, escala uniforme y esquinas de insignias multimedia en una sola transaccion.
     */
    suspend fun updateMediaBadgeDisplay(
        style: String,
        size: String,
        mediaCorner: String,
        favCorner: String,
        trashCorner: String
    ) {
        context.dataStore.edit {
            it[PreferenceKeys.MEDIA_BADGE_STYLE] = style
            it[PreferenceKeys.MEDIA_BADGE_SIZE] = size
            it[PreferenceKeys.MEDIA_BADGE_MEDIA_CORNER] = mediaCorner
            it[PreferenceKeys.MEDIA_BADGE_FAV_CORNER] = favCorner
            it[PreferenceKeys.MEDIA_BADGE_TRASH_CORNER] = trashCorner
        }
    }

    /**
     * Persiste atomicamente la ultima configuracion usada del lienzo y marco de dispositivo del editor.
     */
    suspend fun updateEditorCanvasPreferences(
        phoneOrientation: String,
        foldOrientation: String,
        fitMode: String,
        finish: String,
        bgMode: String,
        blurRadius: Float,
        solidColorArgb: Long
    ) {
        context.dataStore.edit {
            it[PreferenceKeys.EDITOR_CANVAS_PHONE_ORIENTATION] = phoneOrientation
            it[PreferenceKeys.EDITOR_CANVAS_FOLD_ORIENTATION] = foldOrientation
            it[PreferenceKeys.EDITOR_CANVAS_FIT_MODE] = fitMode
            it[PreferenceKeys.EDITOR_CANVAS_FINISH] = finish
            it[PreferenceKeys.EDITOR_CANVAS_BG_MODE] = bgMode
            it[PreferenceKeys.EDITOR_CANVAS_BLUR_RADIUS] = blurRadius
            it[PreferenceKeys.EDITOR_CANVAS_SOLID_COLOR_ARGB] = solidColorArgb
        }
    }
}
