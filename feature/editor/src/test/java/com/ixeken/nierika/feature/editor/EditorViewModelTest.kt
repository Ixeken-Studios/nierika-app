package com.ixeken.nierika.feature.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.domain.model.AlbumButtonsLocation
import com.ixeken.nierika.core.domain.model.AppLauncherAlias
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
import com.ixeken.nierika.core.domain.repository.UserPreferences
import com.ixeken.nierika.core.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import com.ixeken.nierika.feature.editor.components.CropDragHandle
import com.ixeken.nierika.feature.editor.components.EditorLayoutTier
import com.ixeken.nierika.feature.editor.components.calculateNewCropRect
import com.ixeken.nierika.feature.editor.components.computeFittedMediaBounds
import com.ixeken.nierika.feature.editor.components.computeRotationFitScale
import com.ixeken.nierika.feature.editor.components.normalizeCropRect
import com.ixeken.nierika.feature.editor.components.resolveAspectRatio
import com.ixeken.nierika.feature.editor.components.resolveEditorLayoutTier
import com.ixeken.nierika.feature.editor.model.CanvasBackgroundMode
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DeviceFrameFinish
import com.ixeken.nierika.feature.editor.model.DeviceFrameFitMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameOrientation
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.DrawPathData
import com.ixeken.nierika.feature.editor.model.EditorTool
import com.ixeken.nierika.feature.editor.model.TextStickerData
import com.ixeken.nierika.feature.editor.util.ColorMatrixUtils
import com.ixeken.nierika.feature.editor.util.DeviceFrameRenderer
import com.ixeken.nierika.feature.editor.util.Gif89aStreamEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class EditorViewModelTest {

    @Test
    fun setMediaUri_selectsExpectedInitialToolByMediaType() {
        val vm = EditorViewModel()

        vm.setMediaUri("content://media/1", isVideo = false)
        assertEquals(EditorTool.CROP, vm.uiState.value.activeTool)

        vm.setMediaUri("content://media/2", isVideo = true)
        assertEquals(EditorTool.EDIT, vm.uiState.value.activeTool)
    }

    @Test
    fun setPhotoAndVideoCropBounds_recordsUndoRedoHistoryAndMarksUnsavedChanges() {
        val vm = EditorViewModel()
        vm.setMediaUri("content://media/photo", isVideo = false)

        val photoBounds = Rect(0.1f, 0.15f, 0.85f, 0.9f)
        vm.setPhotoCropBounds(photoBounds)
        assertTrue(vm.hasUnsavedChanges)
        assertEquals(photoBounds, vm.uiState.value.photoCropBounds)

        vm.undo()
        assertFalse(vm.hasUnsavedChanges)
        assertNull(vm.uiState.value.photoCropBounds)

        vm.redo()
        assertEquals(photoBounds, vm.uiState.value.photoCropBounds)

        vm.setMediaUri("content://media/video", isVideo = true)
        val videoBounds = Rect(0.1f, 0.2f, 0.8f, 0.9f)
        vm.setVideoCropBounds(videoBounds)
        assertTrue(vm.hasUnsavedChanges)
        assertEquals(videoBounds, vm.uiState.value.videoCropBounds)
    }

    @Test
    fun updateTextStickerTransient_doesNotFloodUndoHistory() {
        val vm = EditorViewModel()
        vm.setMediaUri("content://media/photo", isVideo = false)

        val initial = TextStickerData(id = "s1", text = "Nierika", positionNorm = Offset(0.5f, 0.5f))
        vm.addOrUpdateTextSticker(initial)
        vm.saveHistoryCheckpoint()

        // Simula 30 frames de arrastre continuo
        for (i in 1..30) {
            vm.updateTextStickerTransient(initial.copy(positionNorm = Offset(0.5f + i * 0.01f, 0.5f)))
        }

        // Un solo Undo revierte todo el arrastre al estado inicial del sticker
        vm.undo()
        assertEquals(0.5f, vm.uiState.value.textStickers.first().positionNorm.x, 0.001f)

        // El segundo Undo elimina la creacion del sticker
        vm.undo()
        assertTrue(vm.uiState.value.textStickers.isEmpty())
    }

    @Test
    fun globalUndoRedo_restoresAdjustmentsStickersAndStrokesAndClearsOnReset() {
        val vm = EditorViewModel()
        vm.setMediaUri("content://media/video", isVideo = true)
        vm.setVideoDuration(10_000L)

        vm.saveHistoryCheckpoint()
        vm.setBrightness(0.4f)
        assertTrue(vm.uiState.value.hasColorAdjustments)
        assertNotNull(vm.uiState.value.colorMatrixOrNull)

        vm.setVideoSpeed(2.0f)
        vm.addDrawingPath(
            DrawPathData(
                points = listOf(Offset(0.1f, 0.1f), Offset(0.5f, 0.5f)),
                color = Color.Red,
                strokeWidth = 12f,
                brushMode = DrawBrushMode.PEN
            )
        )
        vm.addOrUpdateTextSticker(TextStickerData(id = "s1", text = "Test"))

        assertTrue(vm.hasUnsavedChanges)
        assertTrue(vm.uiState.value.canUndo)

        vm.undo()
        assertTrue(vm.uiState.value.textStickers.isEmpty())
        assertEquals(1, vm.uiState.value.drawingPaths.size)
        assertTrue(vm.uiState.value.canRedo)

        vm.redo()
        assertEquals(1, vm.uiState.value.textStickers.size)

        vm.undo()
        vm.undo()
        vm.undo()
        vm.undo()
        assertEquals(0f, vm.uiState.value.brightness, 0.001f)
        assertFalse(vm.uiState.value.hasColorAdjustments)
        assertNull(vm.uiState.value.colorMatrixOrNull)
        assertEquals(1.0f, vm.uiState.value.videoSpeed, 0.001f)
        assertFalse(vm.hasUnsavedChanges)

        vm.setVideoSpeed(4.0f)
        assertTrue(vm.hasUnsavedChanges)
        vm.resetAllEditorState()
        assertFalse(vm.hasUnsavedChanges)
        assertFalse(vm.uiState.value.canUndo)
        assertFalse(vm.uiState.value.canRedo)
        assertEquals(10_000L, vm.uiState.value.videoDurationMs)
        assertEquals(10_000L, vm.uiState.value.trimEndMs)
    }

    @Test
    fun parameterSetters_clampOutOfRangeValues() {
        val vm = EditorViewModel()
        vm.setBrightness(3f)
        vm.setContrast(0f)
        vm.setSaturation(5f)
        vm.setVideoSpeed(10f)
        vm.setVideoVolume(-1f)

        val state = vm.uiState.value
        assertEquals(1f, state.brightness, 0.001f)
        assertEquals(0.2f, state.contrast, 0.001f)
        assertEquals(2f, state.saturation, 0.001f)
        assertEquals(4.0f, state.videoSpeed, 0.001f)
        assertEquals(0f, state.videoVolume, 0.001f)
    }

    @Test
    fun cropMathAndGeometry_resolveCustomRatioAndNormalizeBounds() {
        assertEquals(2.0f, resolveAspectRatio(CropAspectRatio.OTHER, Pair(4f, 2f)) ?: 0f, 0.001f)
        assertNull(resolveAspectRatio(CropAspectRatio.FREE, Pair(4f, 2f)))

        val fitScale = computeRotationFitScale(Size(1920f, 1080f), 90f, 1000f, 1000f)
        assertEquals(1f, fitScale, 0.001f)

        val bounds = computeFittedMediaBounds(Size(1000f, 500f), 0f, 1f, 1000f, 1000f)
        assertEquals(Rect(0f, 250f, 1000f, 750f), bounds)

        val moved = calculateNewCropRect(
            current = Rect(100f, 300f, 500f, 700f),
            dragAmount = Offset(50f, -20f),
            handle = CropDragHandle.CENTER,
            aspectRatio = 1f,
            bounds = bounds
        )
        assertEquals(Rect(150f, 280f, 550f, 680f), moved)

        val normalized = normalizeCropRect(Rect(250f, 375f, 750f, 625f), bounds)
        assertEquals(0.25f, normalized.left, 0.001f)
        assertEquals(0.25f, normalized.top, 0.001f)
        assertEquals(0.75f, normalized.right, 0.001f)
        assertEquals(0.75f, normalized.bottom, 0.001f)
    }

    @Test
    fun colorMatrixUtils_convertsToOpenGl4x4ColumnMajor() {
        assertTrue(ColorMatrixUtils.isNeutral())
        assertFalse(ColorMatrixUtils.isNeutral(brightness = 0.25f))

        val cm = ColorMatrixUtils.createColorMatrix(brightness = 0.5f)
        val gl = ColorMatrixUtils.toOpenGlRgbMatrix4x4(cm)
        assertEquals(16, gl.size)
        assertEquals(1f, gl[0], 0.001f)
        assertEquals(0.5f, gl[12], 0.01f)
        assertEquals(0.5f, gl[13], 0.01f)
        assertEquals(0.5f, gl[14], 0.01f)
        assertEquals(1f, gl[15], 0.001f)
    }

    @Test
    fun gif89aStreamEncoder_producesValidGifHeaderLoopAndTrailer() {
        val out = ByteArrayOutputStream()
        val encoder = Gif89aStreamEncoder(width = 8, height = 8)
        val frame1 = IntArray(64) { idx -> if (idx % 2 == 0) 0xFFFF0000.toInt() else 0xFF00FF00.toInt() }
        val frame2 = IntArray(64) { idx -> if (idx < 32) 0xFF0000FF.toInt() else 0xFFFFFFFF.toInt() }

        encoder.writeHeader(out)
        encoder.writeFrame(out, frame1, delayCs = 7)
        encoder.writeFrame(out, frame2, delayCs = 7)
        encoder.writeTrailer(out)

        val bytes = out.toByteArray()
        assertTrue(bytes.size > 60)
        // Firma GIF89a
        assertEquals("GIF89a", String(bytes, 0, 6))
        // Terminador GIF 0x3B
        assertEquals(0x3B.toByte(), bytes.last())
        // Extension Netscape 2.0 presente
        val ascii = String(bytes, Charsets.ISO_8859_1)
        assertTrue(ascii.contains("NETSCAPE2.0"))
    }

    @Test
    fun resolveEditorLayoutTier_mapsPhoneFoldTabletAndDesktopCorrectly() {
        assertEquals(EditorLayoutTier.COMPACT_PORTRAIT, resolveEditorLayoutTier(360.dp, 800.dp))
        assertEquals(EditorLayoutTier.SLIM_EDGE, resolveEditorLayoutTier(915.dp, 412.dp))
        assertEquals(EditorLayoutTier.SLIM_EDGE, resolveEditorLayoutTier(700.dp, 760.dp))
        assertEquals(EditorLayoutTier.EXPANDED_TABLET, resolveEditorLayoutTier(1024.dp, 768.dp))
        assertEquals(EditorLayoutTier.LARGE_DESKTOP, resolveEditorLayoutTier(1440.dp, 900.dp))
    }

    @Test
    fun deviceFrameActions_updateHistoryOrientationsAndResetCleanly() {
        val vm = EditorViewModel()
        vm.setMediaUri("content://media/screenshot", isVideo = false)
        assertFalse(vm.hasUnsavedChanges)

        vm.setDeviceFrameType(DeviceFrameType.PIXEL_PHONE)
        assertTrue(vm.hasUnsavedChanges)
        assertTrue(vm.uiState.value.isCanvasEnabled)
        assertEquals(DeviceFrameOrientation.PORTRAIT, vm.uiState.value.deviceFrameOrientation)

        vm.toggleDeviceFrameOrientation()
        assertEquals(DeviceFrameOrientation.LANDSCAPE, vm.uiState.value.deviceFrameOrientation)

        vm.toggleDeviceFrameFitMode()
        assertEquals(DeviceFrameFitMode.FILL, vm.uiState.value.deviceFrameFitMode)

        vm.setCanvasBgMode(CanvasBackgroundMode.NONE)
        assertEquals(CanvasBackgroundMode.NONE, vm.uiState.value.canvasBgMode)

        vm.setDeviceFrameFinish(DeviceFrameFinish.WHITE)
        assertEquals(DeviceFrameFinish.WHITE, vm.uiState.value.deviceFrameFinish)

        vm.undo()
        assertEquals(DeviceFrameFinish.BLACK, vm.uiState.value.deviceFrameFinish)

        vm.resetCanvas()
        assertEquals(DeviceFrameType.NONE, vm.uiState.value.deviceFrameType)
        assertEquals(DeviceFrameFitMode.FIT, vm.uiState.value.deviceFrameFitMode)
        assertEquals(CanvasBackgroundMode.BLUR, vm.uiState.value.canvasBgMode)
        assertFalse(vm.uiState.value.isCanvasEnabled)

        vm.setDeviceFrameType(DeviceFrameType.PIXEL_FOLD)
        assertEquals(DeviceFrameOrientation.LANDSCAPE, vm.uiState.value.deviceFrameOrientation)
    }

    @Test
    fun deviceFrameRenderer_computesProportionsShadowMarginAndFitFillBounds() {
        val phonePortrait = DeviceFrameRenderer.computeLayout(
            sourceWidth = 1080f,
            sourceHeight = 2400f,
            frameType = DeviceFrameType.PIXEL_PHONE,
            orientation = DeviceFrameOrientation.PORTRAIT,
            paddingX = 0f,
            paddingY = 0f
        )
        assertTrue(phonePortrait.canvasWidth > phonePortrait.deviceRect.width)
        assertTrue(phonePortrait.canvasHeight > phonePortrait.deviceRect.height)
        assertTrue(phonePortrait.screenRect.height > phonePortrait.screenRect.width)
        assertTrue(maxOf(phonePortrait.canvasWidth, phonePortrait.canvasHeight) <= 4096)

        val foldLandscape = DeviceFrameRenderer.computeLayout(
            sourceWidth = 5000f,
            sourceHeight = 5000f,
            frameType = DeviceFrameType.PIXEL_FOLD,
            orientation = DeviceFrameOrientation.LANDSCAPE,
            paddingX = 0.5f,
            paddingY = 0.5f
        )
        assertTrue(foldLandscape.screenRect.width > foldLandscape.screenRect.height)
        assertEquals(4096, maxOf(foldLandscape.canvasWidth, foldLandscape.canvasHeight))

        val fitRect = DeviceFrameRenderer.computeMediaDestinationRect(
            sourceWidth = 1600f,
            sourceHeight = 900f,
            screenRect = phonePortrait.screenRect,
            fitMode = DeviceFrameFitMode.FIT
        )
        assertEquals(phonePortrait.screenRect.width, fitRect.width, 0.5f)
        assertTrue(fitRect.height < phonePortrait.screenRect.height)

        val fillRect = DeviceFrameRenderer.computeMediaDestinationRect(
            sourceWidth = 1600f,
            sourceHeight = 900f,
            screenRect = phonePortrait.screenRect,
            fitMode = DeviceFrameFitMode.FILL
        )
        assertEquals(phonePortrait.screenRect.height, fillRect.height, 0.5f)
        assertTrue(fillRect.width > phonePortrait.screenRect.width)
    }

    @Test
    fun deviceFrameAndBackdropPreferences_persistAndRestoreAcrossEditorSessions() {
        val fakeRepo = FakeUserPreferencesRepository()
        val firstSession = EditorViewModel(
            userPreferencesRepository = fakeRepo,
            testScope = CoroutineScope(Dispatchers.Unconfined)
        )
        firstSession.setMediaUri("content://media/first", isVideo = false)

        firstSession.setDeviceFrameType(DeviceFrameType.PIXEL_PHONE)
        firstSession.toggleDeviceFrameOrientation()
        firstSession.toggleDeviceFrameFitMode()
        firstSession.setDeviceFrameFinish(DeviceFrameFinish.WHITE)
        firstSession.setCanvasBlurRadius(38f)
        firstSession.setCanvasSolidColor(Color(0xFF2C3E50))
        firstSession.setCanvasBgMode(CanvasBackgroundMode.NONE)

        // Alternar a Fold y ponerlo en vertical tambien debe recordarse por silueta
        firstSession.setDeviceFrameType(DeviceFrameType.PIXEL_FOLD)
        assertEquals(DeviceFrameOrientation.LANDSCAPE, firstSession.uiState.value.deviceFrameOrientation)
        firstSession.toggleDeviceFrameOrientation()
        assertEquals(DeviceFrameOrientation.PORTRAIT, firstSession.uiState.value.deviceFrameOrientation)

        val savedPrefs = fakeRepo.current.editorCanvasPreferences
        assertEquals("LANDSCAPE", savedPrefs.phoneOrientation)
        assertEquals("PORTRAIT", savedPrefs.foldOrientation)
        assertEquals("FILL", savedPrefs.fitMode)
        assertEquals("WHITE", savedPrefs.finish)
        assertEquals("NONE", savedPrefs.bgMode)
        assertEquals(38f, savedPrefs.blurRadius, 0.01f)
        assertEquals(Color(0xFF2C3E50).toArgb().toLong() and 0xFFFFFFFFL, savedPrefs.solidColorArgb)

        // Nueva sesion sobre otra imagen: arranca limpia pero recuerda la configuracion previa
        val secondSession = EditorViewModel(
            userPreferencesRepository = fakeRepo,
            testScope = CoroutineScope(Dispatchers.Unconfined)
        )
        secondSession.setMediaUri("content://media/second", isVideo = false)

        assertFalse(secondSession.hasUnsavedChanges)
        assertEquals(DeviceFrameType.NONE, secondSession.uiState.value.deviceFrameType)
        assertEquals(DeviceFrameFitMode.FILL, secondSession.uiState.value.deviceFrameFitMode)
        assertEquals(DeviceFrameFinish.WHITE, secondSession.uiState.value.deviceFrameFinish)
        assertEquals(CanvasBackgroundMode.NONE, secondSession.uiState.value.canvasBgMode)
        assertEquals(38f, secondSession.uiState.value.canvasBlurRadius, 0.01f)
        assertEquals(Color(0xFF2C3E50), secondSession.uiState.value.canvasSolidColor)

        secondSession.setDeviceFrameType(DeviceFrameType.PIXEL_PHONE)
        assertEquals(DeviceFrameOrientation.LANDSCAPE, secondSession.uiState.value.deviceFrameOrientation)

        secondSession.setDeviceFrameType(DeviceFrameType.PIXEL_FOLD)
        assertEquals(DeviceFrameOrientation.PORTRAIT, secondSession.uiState.value.deviceFrameOrientation)

        secondSession.resetCanvas()
        assertEquals(EditorCanvasPreferences(), fakeRepo.current.editorCanvasPreferences)
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val state = MutableStateFlow(UserPreferences())
        override val userPreferences: Flow<UserPreferences> = state
        val current: UserPreferences get() = state.value

        override suspend fun setEditorCanvasPreferences(preferences: EditorCanvasPreferences) {
            state.update { it.copy(editorCanvasPreferences = preferences) }
        }

        override suspend fun setLayoutMode(mode: LayoutMode) = Unit
        override suspend fun setDateGroupPeriod(period: DateGroupPeriod) = Unit
        override suspend fun setSortOrder(order: SortOrder) = Unit
        override suspend fun setQuickFilter(filter: QuickFilter) = Unit
        override suspend fun setShowDatesInGrid(show: Boolean) = Unit
        override suspend fun setShowDatesInTimelineGrid(show: Boolean) = Unit
        override suspend fun setShowDatesInCollectionsGrid(show: Boolean) = Unit
        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun setSelectedLanguage(languageCode: String) = Unit
        override suspend fun setUseDynamicColor(enabled: Boolean) = Unit
        override suspend fun setSelectedThemeId(themeId: String) = Unit
        override suspend fun setTheme(themeId: String, useDynamicColor: Boolean) = Unit
        override suspend fun setFontScaleMultiplier(scale: Float) = Unit
        override suspend fun setSelectedFontFamily(fontFamily: String) = Unit
        override suspend fun setAlbumButtonsLocation(location: AlbumButtonsLocation) = Unit
        override suspend fun setFloatingTabBarEnabled(enabled: Boolean) = Unit
        override suspend fun setNavigationBarStyle(style: NavigationBarStyle) = Unit
        override suspend fun setDeleteConfirmationEnabled(enabled: Boolean) = Unit
        override suspend fun setAppLockEnabled(enabled: Boolean) = Unit
        override suspend fun setThumbnailCarouselEnabled(enabled: Boolean) = Unit
        override suspend fun setVideoMuted(muted: Boolean) = Unit
        override suspend fun setShowAppLogoInTopBar(show: Boolean) = Unit
        override suspend fun setCheckUpdateOnStart(enabled: Boolean) = Unit
        override suspend fun setHasAcceptedUpdateInternetConsent(accepted: Boolean) = Unit
        override suspend fun enableUpdateOnStartWithConsent() = Unit
        override suspend fun setSkippedUpdateVersion(version: String) = Unit
        override suspend fun saveUpdateCheckCache(cache: UpdateCheckCache) = Unit
        override suspend fun setAppLauncherAlias(alias: AppLauncherAlias) = Unit
        override suspend fun setSplitHeaderMediaCount(enabled: Boolean) = Unit
        override suspend fun setHasCompletedWalkthrough(completed: Boolean) = Unit
        override suspend fun setLastSeenVersionCode(versionCode: Long) = Unit
        override suspend fun completeWalkthrough(versionCode: Long) = Unit
        override suspend fun setPlayerSliderStyle(style: PlayerSliderStyle) = Unit
        override suspend fun setProgressiveGradientMode(mode: ProgressiveGradientMode) = Unit
        override suspend fun setPaletteStyle(style: String) = Unit
        override suspend fun setHazeEffectMode(mode: HazeEffectMode) = Unit
        override suspend fun setHazePerformanceProfile(profile: HazePerformanceProfile) = Unit
        override suspend fun setHazeGlassStyle(style: HazeGlassStylePreference) = Unit
        override suspend fun setBlurIntensity(intensity: Float) = Unit
        override suspend fun setMotionStyle(style: String) = Unit
        override suspend fun setPureBlack(enabled: Boolean) = Unit
        override suspend fun setCollectionsAlbumDisplay(display: CollectionsAlbumDisplay) = Unit
        override suspend fun setMediaBadgeDisplay(display: MediaBadgeDisplay) = Unit
    }
}
