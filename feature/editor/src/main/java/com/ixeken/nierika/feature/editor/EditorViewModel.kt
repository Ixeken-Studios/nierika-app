package com.ixeken.nierika.feature.editor

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ixeken.nierika.core.domain.model.EditorCanvasPreferences
import com.ixeken.nierika.core.domain.repository.UserPreferencesRepository
import com.ixeken.nierika.feature.editor.model.CanvasBackgroundMode
import com.ixeken.nierika.feature.editor.model.CropAspectRatio
import com.ixeken.nierika.feature.editor.model.DeviceFrameFinish
import com.ixeken.nierika.feature.editor.model.DeviceFrameFitMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameOrientation
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.DrawPathData
import com.ixeken.nierika.feature.editor.model.EditorTool
import com.ixeken.nierika.feature.editor.model.MarkupSubTool
import com.ixeken.nierika.feature.editor.model.TextStickerData
import com.ixeken.nierika.feature.editor.util.ColorMatrixUtils
import com.ixeken.nierika.feature.editor.util.EditorGifExporter
import com.ixeken.nierika.feature.editor.util.EditorImageExporter
import com.ixeken.nierika.feature.editor.util.EditorVideoExporter
import com.ixeken.nierika.feature.editor.util.GifExportConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import javax.inject.Inject

/**
 * Tipo de exportacion progresiva activa en el editor de video.
 */
enum class EditorExportKind {
    NONE,
    VIDEO,
    GIF
}

/**
 * Estado inmutable de la interfaz del editor multimedia M3 Expressive.
 * Almacena recortes como [Rect] normalizados no destructivos sin retener bitmaps en el historial,
 * y separa indicadores de historial para evitar recomposiciones innecesarias.
 */
@Immutable
data class EditorUiState(
    val mediaUri: String = "",
    val isVideo: Boolean = false,
    val isLoading: Boolean = false,
    val activeTool: EditorTool = EditorTool.CROP,
    val markupSubTool: MarkupSubTool = MarkupSubTool.DRAW,
    val rotationDegrees: Float = 0f,
    val isFlippedHorizontally: Boolean = false,
    val isFlippedVertically: Boolean = false,
    val selectedAspectRatio: CropAspectRatio = CropAspectRatio.FREE,
    val customAspectRatioPair: Pair<Float, Float>? = null,
    val photoCropBounds: Rect? = null,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val temperature: Float = 0f,
    val isCanvasEnabled: Boolean = false,
    val canvasPaddingX: Float = 0f,
    val canvasPaddingY: Float = 0f,
    val canvasBgMode: CanvasBackgroundMode = CanvasBackgroundMode.BLUR,
    val canvasBlurRadius: Float = 25f,
    val canvasSolidColor: Color = Color.Black,
    val deviceFrameType: DeviceFrameType = DeviceFrameType.NONE,
    val deviceFrameOrientation: DeviceFrameOrientation = DeviceFrameOrientation.PORTRAIT,
    val deviceFrameFitMode: DeviceFrameFitMode = DeviceFrameFitMode.FIT,
    val deviceFrameFinish: DeviceFrameFinish = DeviceFrameFinish.BLACK,
    val drawingPaths: List<DrawPathData> = emptyList(),
    val brushColor: Color = Color.Red,
    val strokeWidth: Float = 10f,
    val brushMode: DrawBrushMode = DrawBrushMode.PEN,
    val isEraserActive: Boolean = false,
    val textStickers: List<TextStickerData> = emptyList(),
    val videoDurationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val videoCropBounds: Rect? = null,
    val videoVolume: Float = 1.0f,
    val isVideoMuted: Boolean = false,
    val videoSpeed: Float = 1.0f,
    val exportProgress: Float = 0f,
    val activeExportKind: EditorExportKind = EditorExportKind.NONE,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
) {
    /**
     * Indica si hay una exportacion progresiva de video o GIF en curso.
     */
    val isExportingVideo: Boolean
        get() = activeExportKind != EditorExportKind.NONE

    /**
     * Indica si algun parametro de color difiere del estado neutro.
     */
    val hasColorAdjustments: Boolean
        get() = !ColorMatrixUtils.isNeutral(
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            highlights = highlights,
            shadows = shadows,
            temperature = temperature
        )

    /**
     * Retorna la matriz de color solo cuando existen ajustes activos para evitar copias
     * y pases de filtro innecesarios en lienzos y exportadores.
     */
    val colorMatrixOrNull: ColorMatrix?
        get() = if (hasColorAdjustments) {
            ColorMatrixUtils.createColorMatrix(
                brightness = brightness,
                contrast = contrast,
                saturation = saturation,
                highlights = highlights,
                shadows = shadows,
                temperature = temperature
            )
        } else {
            null
        }
}

/**
 * ViewModel que administra transformaciones, recorte no destructivo, expansion de lienzo, dibujo,
 * texto, cache de filmstrip, exportacion cancelable de MP4/GIF/fotograma e historial global Undo/Redo.
 */
@HiltViewModel
class EditorViewModel private constructor(
    private val userPreferencesRepository: UserPreferencesRepository?,
    private val customScope: CoroutineScope?,
    private val blurPersistDebounceMs: Long
) : ViewModel() {

    @Inject
    constructor(userPreferencesRepository: UserPreferencesRepository) : this(
        userPreferencesRepository = userPreferencesRepository,
        customScope = null,
        blurPersistDebounceMs = BLUR_PERSIST_DEBOUNCE_MS
    )

    /**
     * Constructor auxiliar para pruebas unitarias JVM sin dependencia de Main dispatcher.
     */
    internal constructor(
        userPreferencesRepository: UserPreferencesRepository? = null,
        testScope: CoroutineScope? = null
    ) : this(
        userPreferencesRepository = userPreferencesRepository,
        customScope = testScope,
        blurPersistDebounceMs = 0L
    )

    private companion object {
        const val MAX_HISTORY_ENTRIES = 40
        const val FILMSTRIP_FRAME_COUNT = 8
        const val BLUR_PERSIST_DEBOUNCE_MS = 150L
    }

    private val activeScope: CoroutineScope
        get() = customScope ?: viewModelScope

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _filmstripThumbnails = MutableStateFlow<List<ImageBitmap>>(emptyList())
    val filmstripThumbnails: StateFlow<List<ImageBitmap>> = _filmstripThumbnails.asStateFlow()

    private var cachedFilmstripKey: String? = null
    private var filmstripJob: Job? = null
    private var exportJob: Job? = null
    private var blurPersistJob: Job? = null
    private var latestCanvasPrefs = EditorCanvasPreferences()
    private var hasUserModifiedCanvasInSession = false

    private val undoHistory = ArrayDeque<EditorUiState>()
    private val redoHistory = ArrayDeque<EditorUiState>()

    init {
        observeSavedCanvasPreferences()
    }

    /**
     * Determina si el usuario ha realizado modificaciones no guardadas en la imagen o video.
     */
    val hasUnsavedChanges: Boolean
        get() {
            val s = _uiState.value
            return s.rotationDegrees != 0f ||
                s.isFlippedHorizontally ||
                s.isFlippedVertically ||
                s.selectedAspectRatio != CropAspectRatio.FREE ||
                s.hasColorAdjustments ||
                isNormalizedRectCropped(s.photoCropBounds) ||
                isNormalizedRectCropped(s.videoCropBounds) ||
                s.drawingPaths.isNotEmpty() ||
                s.textStickers.isNotEmpty() ||
                s.isCanvasEnabled ||
                s.deviceFrameType != DeviceFrameType.NONE ||
                (s.isVideo && (
                    s.trimStartMs > 0L ||
                        (s.trimEndMs > 0L && (s.videoDurationMs == 0L || s.trimEndMs < s.videoDurationMs)) ||
                        s.isVideoMuted ||
                        s.videoVolume != 1.0f ||
                        s.videoSpeed != 1.0f
                    ))
        }

    /**
     * Registra una instantanea previa antes de un gesto continuo para agrupar todo el arrastre
     * en una sola entrada de Deshacer.
     */
    fun saveHistoryCheckpoint() {
        pushUndoSnapshot(_uiState.value)
        _uiState.value = _uiState.value.copy(
            canUndo = undoHistory.isNotEmpty(),
            canRedo = redoHistory.isNotEmpty()
        )
    }

    private fun pushUndoSnapshot(snapshot: EditorUiState) {
        if (undoHistory.size >= MAX_HISTORY_ENTRIES) {
            undoHistory.removeFirst()
        }
        undoHistory.addLast(snapshot)
        redoHistory.clear()
    }

    private inline fun mutateWithHistory(transform: (EditorUiState) -> EditorUiState) {
        val current = _uiState.value
        val next = transform(current)
        if (next == current) return
        pushUndoSnapshot(current)
        _uiState.value = next.copy(
            canUndo = undoHistory.isNotEmpty(),
            canRedo = false
        )
    }

    /**
     * Revierte el estado completo del editor a la instantanea anterior en la pila global.
     */
    fun undo() {
        if (undoHistory.isEmpty()) return
        val current = _uiState.value
        val previous = undoHistory.removeLast()
        redoHistory.addLast(current)
        val restored = previous.copy(
            activeTool = current.activeTool,
            markupSubTool = current.markupSubTool,
            videoDurationMs = current.videoDurationMs,
            isLoading = current.isLoading,
            activeExportKind = current.activeExportKind,
            exportProgress = current.exportProgress,
            canUndo = undoHistory.isNotEmpty(),
            canRedo = redoHistory.isNotEmpty()
        )
        _uiState.value = restored
        syncCanvasPreferencesAfterHistoryStep(previous = current, current = restored)
    }

    /**
     * Reaplica la ultima instantanea revertida desde la pila global de Rehacer.
     */
    fun redo() {
        if (redoHistory.isEmpty()) return
        val current = _uiState.value
        val next = redoHistory.removeLast()
        undoHistory.addLast(current)
        val restored = next.copy(
            activeTool = current.activeTool,
            markupSubTool = current.markupSubTool,
            videoDurationMs = current.videoDurationMs,
            isLoading = current.isLoading,
            activeExportKind = current.activeExportKind,
            exportProgress = current.exportProgress,
            canUndo = undoHistory.isNotEmpty(),
            canRedo = redoHistory.isNotEmpty()
        )
        _uiState.value = restored
        syncCanvasPreferencesAfterHistoryStep(previous = current, current = restored)
    }

    /**
     * Limpia y restablece todo el estado de edicion preservando la duracion del video
     * y las preferencias recordadas de lienzo y marco de dispositivo.
     */
    fun resetAllEditorState() {
        flushPendingCanvasPersist()
        val currentUri = _uiState.value.mediaUri
        val isVideo = _uiState.value.isVideo
        val currentDuration = _uiState.value.videoDurationMs
        undoHistory.clear()
        redoHistory.clear()
        hasUserModifiedCanvasInSession = false
        _uiState.value = EditorUiState(
            mediaUri = currentUri,
            isVideo = isVideo,
            videoDurationMs = currentDuration,
            trimStartMs = 0L,
            trimEndMs = currentDuration,
            activeTool = if (isVideo) EditorTool.EDIT else EditorTool.CROP
        ).withCanvasPreferences(latestCanvasPrefs)
    }

    /**
     * Establece la URI y tipo de recurso multimedia sobre el que se aplicara la edicion.
     */
    fun setMediaUri(uri: String, isVideo: Boolean = false) {
        val initialTool = if (isVideo) EditorTool.EDIT else EditorTool.CROP
        if (_uiState.value.mediaUri != uri) {
            undoHistory.clear()
            redoHistory.clear()
            clearFilmstripCache()
            hasUserModifiedCanvasInSession = false
            _uiState.value = EditorUiState(
                mediaUri = uri,
                isVideo = isVideo,
                activeTool = initialTool
            ).withCanvasPreferences(latestCanvasPrefs)
        } else {
            _uiState.value = _uiState.value.copy(isVideo = isVideo, activeTool = initialTool)
        }
    }

    /**
     * Extrae una sola vez por sesion las 8 miniaturas pre-escaladas del video con
     * [MediaMetadataRetriever.getScaledFrameAtTime] para evitar re-decodificaciones al alternar pestanas.
     */
    fun ensureFilmstripLoaded(context: Context, videoUri: String, durationMs: Long) {
        if (videoUri.isBlank() || durationMs <= 0L) return
        val key = "$videoUri|$durationMs"
        if (cachedFilmstripKey == key && _filmstripThumbnails.value.isNotEmpty()) return

        cachedFilmstripKey = key
        filmstripJob?.cancel()
        _filmstripThumbnails.value = emptyList()

        val appContext = context.applicationContext
        filmstripJob = viewModelScope.launch(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(appContext, Uri.parse(videoUri))
                val stepUs = (durationMs * 1000L) / FILMSTRIP_FRAME_COUNT
                val loaded = ArrayList<ImageBitmap>(FILMSTRIP_FRAME_COUNT)

                for (i in 0 until FILMSTRIP_FRAME_COUNT) {
                    val timeUs = (i * stepUs).coerceAtMost(durationMs * 1000L)
                    val frame = retriever.getScaledFrameAtTime(
                        timeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        160,
                        120
                    )
                    if (frame != null) {
                        loaded.add(frame.asImageBitmap())
                        withContext(Dispatchers.Main) {
                            _filmstripThumbnails.value = loaded.toList()
                        }
                    }
                    yield()
                }
            } catch (_: CancellationException) {
                // Cancelacion normal al cambiar de video o cerrar el editor
            } catch (_: Exception) {
                // Mantiene placeholder tonal si el contenedor de video no permite extraccion
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    private fun clearFilmstripCache() {
        filmstripJob?.cancel()
        filmstripJob = null
        cachedFilmstripKey = null
        _filmstripThumbnails.value = emptyList()
    }

    override fun onCleared() {
        exportJob?.cancel()
        clearFilmstripCache()
        super.onCleared()
    }

    fun setActiveTool(tool: EditorTool) {
        if (_uiState.value.activeTool == EditorTool.CANVAS && tool != EditorTool.CANVAS) {
            flushPendingCanvasPersist()
        }
        _uiState.value = _uiState.value.copy(activeTool = tool)
    }

    fun setMarkupSubTool(subTool: MarkupSubTool) {
        _uiState.value = _uiState.value.copy(markupSubTool = subTool)
    }

    fun rotate90Degrees() = mutateWithHistory { s ->
        s.copy(
            rotationDegrees = (s.rotationDegrees + 90f) % 360f,
            photoCropBounds = null,
            videoCropBounds = null
        )
    }

    fun toggleFlipHorizontal() = mutateWithHistory { s ->
        s.copy(isFlippedHorizontally = !s.isFlippedHorizontally)
    }

    fun toggleFlipVertical() = mutateWithHistory { s ->
        s.copy(isFlippedVertically = !s.isFlippedVertically)
    }

    fun setAspectRatio(aspectRatio: CropAspectRatio) = mutateWithHistory { s ->
        s.copy(selectedAspectRatio = aspectRatio)
    }

    fun setCustomAspectRatio(pair: Pair<Float, Float>) = mutateWithHistory { s ->
        s.copy(
            selectedAspectRatio = CropAspectRatio.OTHER,
            customAspectRatioPair = pair
        )
    }

    fun setPhotoCropBounds(rect: Rect?) = mutateWithHistory { s ->
        val normalized = rect?.takeIf { isNormalizedRectCropped(it) }
        s.copy(photoCropBounds = normalized)
    }

    fun setVideoCropBounds(rect: Rect?) = mutateWithHistory { s ->
        val normalized = rect?.takeIf { isNormalizedRectCropped(it) }
        s.copy(videoCropBounds = normalized)
    }

    fun setBrightness(value: Float) {
        _uiState.value = _uiState.value.copy(brightness = value.coerceIn(-1f, 1f))
    }

    fun setContrast(value: Float) {
        _uiState.value = _uiState.value.copy(contrast = value.coerceIn(0.2f, 2f))
    }

    fun setSaturation(value: Float) {
        _uiState.value = _uiState.value.copy(saturation = value.coerceIn(0f, 2f))
    }

    fun setHighlights(value: Float) {
        _uiState.value = _uiState.value.copy(highlights = value.coerceIn(-1f, 1f))
    }

    fun setShadows(value: Float) {
        _uiState.value = _uiState.value.copy(shadows = value.coerceIn(-1f, 1f))
    }

    fun setTemperature(value: Float) {
        _uiState.value = _uiState.value.copy(temperature = value.coerceIn(-1f, 1f))
    }

    fun setCanvasPaddingX(value: Float) {
        hasUserModifiedCanvasInSession = true
        val clamped = value.coerceIn(0f, 1f)
        val current = _uiState.value
        _uiState.value = current.copy(
            canvasPaddingX = clamped,
            isCanvasEnabled = (clamped > 0f || current.canvasPaddingY > 0f || current.deviceFrameType != DeviceFrameType.NONE)
        )
    }

    fun setCanvasPaddingY(value: Float) {
        hasUserModifiedCanvasInSession = true
        val clamped = value.coerceIn(0f, 1f)
        val current = _uiState.value
        _uiState.value = current.copy(
            canvasPaddingY = clamped,
            isCanvasEnabled = (clamped > 0f || current.canvasPaddingX > 0f || current.deviceFrameType != DeviceFrameType.NONE)
        )
    }

    fun setCanvasBgMode(mode: CanvasBackgroundMode) = mutateWithHistory { s ->
        val updated = s.copy(canvasBgMode = mode)
        updateAndPersistCanvasPreferences(updated)
        updated
    }

    fun setCanvasBlurRadius(radius: Float) {
        val clamped = radius.coerceIn(1f, 50f)
        val updated = _uiState.value.copy(canvasBlurRadius = clamped)
        _uiState.value = updated
        scheduleBlurPreferencesPersist(updated)
    }

    fun setCanvasSolidColor(color: Color) = mutateWithHistory { s ->
        val updated = s.copy(
            canvasSolidColor = color,
            canvasBgMode = CanvasBackgroundMode.SOLID
        )
        updateAndPersistCanvasPreferences(updated)
        updated
    }

    /**
     * Selecciona el tipo de chasis del dispositivo y recupera la ultima orientacion recordada
     * para esa silueta, actualizando la bandera activa del lienzo.
     */
    fun setDeviceFrameType(type: DeviceFrameType) = mutateWithHistory { s ->
        hasUserModifiedCanvasInSession = true
        val nextOrientation = when (type) {
            DeviceFrameType.PIXEL_PHONE -> runCatching {
                DeviceFrameOrientation.valueOf(latestCanvasPrefs.phoneOrientation)
            }.getOrDefault(DeviceFrameOrientation.PORTRAIT)

            DeviceFrameType.PIXEL_FOLD -> runCatching {
                DeviceFrameOrientation.valueOf(latestCanvasPrefs.foldOrientation)
            }.getOrDefault(DeviceFrameOrientation.LANDSCAPE)

            DeviceFrameType.NONE -> s.deviceFrameOrientation
        }
        s.copy(
            deviceFrameType = type,
            deviceFrameOrientation = nextOrientation,
            isCanvasEnabled = (type != DeviceFrameType.NONE || s.canvasPaddingX > 0f || s.canvasPaddingY > 0f)
        )
    }

    /**
     * Alterna la orientacion fisica del dispositivo entre vertical y horizontal y la persiste
     * para la silueta activa.
     */
    fun toggleDeviceFrameOrientation() = mutateWithHistory { s ->
        val next = if (s.deviceFrameOrientation == DeviceFrameOrientation.PORTRAIT) {
            DeviceFrameOrientation.LANDSCAPE
        } else {
            DeviceFrameOrientation.PORTRAIT
        }
        val updated = s.copy(deviceFrameOrientation = next)
        updateAndPersistCanvasPreferences(updated)
        updated
    }

    /**
     * Alterna el encuadre de la imagen dentro de la pantalla entre Fit y Fill y lo persiste.
     */
    fun toggleDeviceFrameFitMode() = mutateWithHistory { s ->
        val next = if (s.deviceFrameFitMode == DeviceFrameFitMode.FIT) {
            DeviceFrameFitMode.FILL
        } else {
            DeviceFrameFitMode.FIT
        }
        val updated = s.copy(deviceFrameFitMode = next)
        updateAndPersistCanvasPreferences(updated)
        updated
    }

    /**
     * Selecciona el acabado visual del chasis entre negro y blanco y lo persiste.
     */
    fun setDeviceFrameFinish(finish: DeviceFrameFinish) = mutateWithHistory { s ->
        val updated = s.copy(deviceFrameFinish = finish)
        updateAndPersistCanvasPreferences(updated)
        updated
    }

    fun resetCanvas() = mutateWithHistory { s ->
        hasUserModifiedCanvasInSession = true
        val defaults = EditorCanvasPreferences()
        latestCanvasPrefs = defaults
        blurPersistJob?.cancel()
        blurPersistJob = null
        persistCanvasPreferences(defaults)
        s.copy(
            isCanvasEnabled = false,
            canvasPaddingX = 0f,
            canvasPaddingY = 0f,
            canvasBgMode = CanvasBackgroundMode.BLUR,
            canvasBlurRadius = 25f,
            canvasSolidColor = Color.Black,
            deviceFrameType = DeviceFrameType.NONE,
            deviceFrameOrientation = DeviceFrameOrientation.PORTRAIT,
            deviceFrameFitMode = DeviceFrameFitMode.FIT,
            deviceFrameFinish = DeviceFrameFinish.BLACK
        )
    }

    fun addDrawingPath(pathData: DrawPathData) = mutateWithHistory { s ->
        s.copy(drawingPaths = s.drawingPaths + pathData)
    }

    fun clearDrawing() = mutateWithHistory { s ->
        if (s.drawingPaths.isEmpty()) s else s.copy(drawingPaths = emptyList())
    }

    fun setBrushColor(color: Color) {
        _uiState.value = _uiState.value.copy(
            brushColor = color,
            brushMode = DrawBrushMode.PEN,
            isEraserActive = false
        )
    }

    fun setStrokeWidth(width: Float) {
        _uiState.value = _uiState.value.copy(strokeWidth = width.coerceIn(4f, 40f))
    }

    fun setBrushMode(mode: DrawBrushMode) {
        _uiState.value = _uiState.value.copy(
            brushMode = mode,
            isEraserActive = (mode == DrawBrushMode.ERASER)
        )
    }

    /**
     * Agrega o actualiza una capa de texto flotante registrando un paso en el historial global.
     */
    fun addOrUpdateTextSticker(sticker: TextStickerData) = mutateWithHistory { s ->
        s.copy(textStickers = replaceOrAppendSticker(s.textStickers, sticker))
    }

    /**
     * Actualiza la posicion, escala o rotacion de un sticker durante el arrastre continuo
     * sin saturar la pila Undo; el gesto registra su punto inicial via [saveHistoryCheckpoint].
     */
    fun updateTextStickerTransient(sticker: TextStickerData) {
        val current = _uiState.value
        _uiState.value = current.copy(textStickers = replaceOrAppendSticker(current.textStickers, sticker))
    }

    fun removeTextSticker(id: String) = mutateWithHistory { s ->
        s.copy(textStickers = s.textStickers.filterNot { it.id == id })
    }

    fun setVideoDuration(durationMs: Long) {
        if (durationMs <= 0L) return
        val currentDuration = _uiState.value.videoDurationMs
        val currentEnd = _uiState.value.trimEndMs
        val currentStart = _uiState.value.trimStartMs

        if (currentDuration == durationMs && currentEnd > 0L) return

        val newEnd = if (currentEnd <= 0L || currentEnd > durationMs) durationMs else currentEnd
        val newStart = currentStart.coerceIn(0L, (newEnd - 100L).coerceAtLeast(0L))
        _uiState.value = _uiState.value.copy(
            videoDurationMs = durationMs,
            trimStartMs = newStart,
            trimEndMs = newEnd
        )
    }

    fun setTrimRange(startMs: Long, endMs: Long) {
        val maxDuration = _uiState.value.videoDurationMs
        val safeDuration = if (maxDuration > 0L) maxDuration else Long.MAX_VALUE
        val safeStart = startMs.coerceIn(0L, safeDuration)
        val safeEnd = endMs.coerceIn(safeStart, safeDuration)
        _uiState.value = _uiState.value.copy(
            trimStartMs = safeStart,
            trimEndMs = safeEnd
        )
    }

    fun setVideoVolume(volume: Float) {
        _uiState.value = _uiState.value.copy(videoVolume = volume.coerceIn(0f, 1f))
    }

    fun setVideoMuted(muted: Boolean) = mutateWithHistory { s ->
        s.copy(isVideoMuted = muted)
    }

    fun setVideoSpeed(speed: Float) = mutateWithHistory { s ->
        s.copy(videoSpeed = speed.coerceIn(0.25f, 4.0f))
    }

    /**
     * Inicia la exportacion cancelable de video MP4 mediante Media3 Transformer.
     */
    fun exportVideo(
        context: Context,
        onSaveSuccess: (String) -> Unit,
        onSaveError: ((String) -> Unit)? = null
    ) {
        flushPendingCanvasPersist()
        exportJob?.cancel()
        _uiState.value = _uiState.value.copy(activeExportKind = EditorExportKind.VIDEO, exportProgress = 0f)
        exportJob = viewModelScope.launch {
            try {
                val result = EditorVideoExporter.exportVideo(
                    context = context,
                    state = _uiState.value,
                    onProgress = { progress ->
                        _uiState.value = _uiState.value.copy(exportProgress = progress)
                    }
                )
                result.onSuccess { outputUri ->
                    onSaveSuccess(outputUri)
                }.onFailure { error ->
                    onSaveError?.invoke(error.localizedMessage ?: "Error al exportar video")
                }
            } catch (_: CancellationException) {
                // Cancelacion solicitada por el usuario
            } finally {
                _uiState.value = _uiState.value.copy(
                    activeExportKind = EditorExportKind.NONE,
                    exportProgress = 0f
                )
            }
        }
    }

    /**
     * Inicia la exportacion cancelable del clip de video a GIF89a animado sin dependencias externas.
     */
    fun exportVideoAsGif(
        context: Context,
        config: GifExportConfig,
        onSaveSuccess: (String) -> Unit,
        onSaveError: ((String) -> Unit)? = null
    ) {
        flushPendingCanvasPersist()
        exportJob?.cancel()
        _uiState.value = _uiState.value.copy(activeExportKind = EditorExportKind.GIF, exportProgress = 0f)
        exportJob = viewModelScope.launch {
            try {
                val result = EditorGifExporter.exportVideoToGif(
                    context = context,
                    state = _uiState.value,
                    config = config,
                    onProgress = { progress ->
                        _uiState.value = _uiState.value.copy(exportProgress = progress)
                    }
                )
                result.onSuccess { outputUri ->
                    onSaveSuccess(outputUri)
                }.onFailure { error ->
                    onSaveError?.invoke(error.localizedMessage ?: "Error al exportar GIF")
                }
            } catch (_: CancellationException) {
                // Cancelacion solicitada por el usuario
            } finally {
                _uiState.value = _uiState.value.copy(
                    activeExportKind = EditorExportKind.NONE,
                    exportProgress = 0f
                )
            }
        }
    }

    /**
     * Captura y guarda como JPEG en galeria el fotograma actual del video con ediciones aplicadas.
     */
    fun captureVideoFrame(
        context: Context,
        positionMs: Long,
        onCaptured: (String) -> Unit,
        onCaptureError: (String) -> Unit
    ) {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            try {
                val result = EditorVideoExporter.captureCurrentFrame(
                    context = context,
                    state = _uiState.value,
                    positionMs = positionMs
                )
                result.onSuccess(onCaptured).onFailure { error ->
                    onCaptureError(error.localizedMessage ?: "Error al capturar fotograma")
                }
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    /**
     * Cancela de forma real el trabajo activo de exportacion de MP4 o GIF y libera recursos temporales.
     */
    fun cancelVideoExport() {
        exportJob?.cancel()
        exportJob = null
        _uiState.value = _uiState.value.copy(
            activeExportKind = EditorExportKind.NONE,
            exportProgress = 0f
        )
    }

    fun resetAdjustments() = mutateWithHistory { s ->
        s.copy(
            brightness = 0f,
            contrast = 1f,
            saturation = 1f,
            highlights = 0f,
            shadows = 0f,
            temperature = 0f
        )
    }

    /**
     * Ejecuta el proceso de exportacion y guardado de la fotografia editada en segundo plano.
     */
    fun saveEditedImage(
        context: Context,
        onSaveSuccess: (String) -> Unit,
        onSaveError: ((String) -> Unit)? = null
    ) {
        flushPendingCanvasPersist()
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            try {
                val result = EditorImageExporter.saveEditedImage(context, _uiState.value)
                result.onSuccess { savedUri ->
                    onSaveSuccess(savedUri)
                }.onFailure { error ->
                    onSaveError?.invoke(error.localizedMessage ?: "Error al guardar imagen")
                }
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun resetTransformations() = mutateWithHistory { s ->
        s.copy(
            rotationDegrees = 0f,
            isFlippedHorizontally = false,
            isFlippedVertically = false,
            selectedAspectRatio = CropAspectRatio.FREE,
            photoCropBounds = null,
            videoCropBounds = null
        )
    }

    private fun observeSavedCanvasPreferences() {
        val repo = userPreferencesRepository ?: return
        activeScope.launch {
            repo.userPreferences.collectLatest { prefs ->
                val canvasPrefs = prefs.editorCanvasPreferences
                latestCanvasPrefs = canvasPrefs
                val current = _uiState.value
                if (!hasUserModifiedCanvasInSession &&
                    !current.isCanvasEnabled &&
                    current.deviceFrameType == DeviceFrameType.NONE
                ) {
                    _uiState.value = current.withCanvasPreferences(canvasPrefs)
                }
            }
        }
    }

    private fun EditorUiState.withCanvasPreferences(prefs: EditorCanvasPreferences): EditorUiState {
        val parsedFitMode = runCatching { DeviceFrameFitMode.valueOf(prefs.fitMode) }
            .getOrDefault(DeviceFrameFitMode.FIT)
        val parsedFinish = runCatching { DeviceFrameFinish.valueOf(prefs.finish) }
            .getOrDefault(DeviceFrameFinish.BLACK)
        val parsedBgMode = runCatching { CanvasBackgroundMode.valueOf(prefs.bgMode) }
            .getOrDefault(CanvasBackgroundMode.BLUR)
        val parsedPhoneOrientation = runCatching { DeviceFrameOrientation.valueOf(prefs.phoneOrientation) }
            .getOrDefault(DeviceFrameOrientation.PORTRAIT)
        return copy(
            canvasBgMode = parsedBgMode,
            canvasBlurRadius = prefs.blurRadius.coerceIn(1f, 50f),
            canvasSolidColor = Color(prefs.solidColorArgb.toInt()),
            deviceFrameOrientation = parsedPhoneOrientation,
            deviceFrameFitMode = parsedFitMode,
            deviceFrameFinish = parsedFinish
        )
    }

    private fun buildUpdatedCanvasPreferences(state: EditorUiState): EditorCanvasPreferences {
        val nextPhoneOrientation = if (state.deviceFrameType == DeviceFrameType.PIXEL_PHONE) {
            state.deviceFrameOrientation.name
        } else {
            latestCanvasPrefs.phoneOrientation
        }
        val nextFoldOrientation = if (state.deviceFrameType == DeviceFrameType.PIXEL_FOLD) {
            state.deviceFrameOrientation.name
        } else {
            latestCanvasPrefs.foldOrientation
        }
        return EditorCanvasPreferences(
            phoneOrientation = nextPhoneOrientation,
            foldOrientation = nextFoldOrientation,
            fitMode = state.deviceFrameFitMode.name,
            finish = state.deviceFrameFinish.name,
            bgMode = state.canvasBgMode.name,
            blurRadius = state.canvasBlurRadius,
            solidColorArgb = state.canvasSolidColor.toArgb().toLong() and 0xFFFFFFFFL
        )
    }

    private fun updateAndPersistCanvasPreferences(state: EditorUiState) {
        hasUserModifiedCanvasInSession = true
        val nextPrefs = buildUpdatedCanvasPreferences(state)
        latestCanvasPrefs = nextPrefs
        blurPersistJob?.cancel()
        blurPersistJob = null
        persistCanvasPreferences(nextPrefs)
    }

    private fun scheduleBlurPreferencesPersist(state: EditorUiState) {
        hasUserModifiedCanvasInSession = true
        val nextPrefs = buildUpdatedCanvasPreferences(state)
        latestCanvasPrefs = nextPrefs
        blurPersistJob?.cancel()
        if (blurPersistDebounceMs <= 0L) {
            persistCanvasPreferences(nextPrefs)
        } else {
            blurPersistJob = activeScope.launch {
                delay(blurPersistDebounceMs)
                userPreferencesRepository?.setEditorCanvasPreferences(nextPrefs)
            }
        }
    }

    private fun flushPendingCanvasPersist() {
        val pendingJob = blurPersistJob ?: return
        if (pendingJob.isActive) {
            pendingJob.cancel()
            blurPersistJob = null
            persistCanvasPreferences(latestCanvasPrefs)
        }
    }

    private fun persistCanvasPreferences(preferences: EditorCanvasPreferences) {
        val repo = userPreferencesRepository ?: return
        activeScope.launch {
            repo.setEditorCanvasPreferences(preferences)
        }
    }

    private fun syncCanvasPreferencesAfterHistoryStep(
        previous: EditorUiState,
        current: EditorUiState
    ) {
        val canvasPreferenceChanged = previous.canvasBgMode != current.canvasBgMode ||
            previous.canvasBlurRadius != current.canvasBlurRadius ||
            previous.canvasSolidColor != current.canvasSolidColor ||
            previous.deviceFrameOrientation != current.deviceFrameOrientation ||
            previous.deviceFrameFitMode != current.deviceFrameFitMode ||
            previous.deviceFrameFinish != current.deviceFrameFinish
        if (canvasPreferenceChanged) {
            updateAndPersistCanvasPreferences(current)
        }
    }

    private fun replaceOrAppendSticker(
        list: List<TextStickerData>,
        sticker: TextStickerData
    ): List<TextStickerData> {
        val index = list.indexOfFirst { it.id == sticker.id }
        return if (index >= 0) {
            list.toMutableList().apply { set(index, sticker) }
        } else {
            list + sticker
        }
    }

    private fun isNormalizedRectCropped(rect: Rect?): Boolean =
        rect != null && (rect.left > 0.005f || rect.top > 0.005f || rect.right < 0.995f || rect.bottom < 0.995f)
}
