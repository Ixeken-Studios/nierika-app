package com.ixeken.nierika.core.designsystem.util

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.NierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.motionStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import kotlin.math.max
import kotlin.math.min

/**
 * Fraccion del recorrido espacial en la que el recorte de aspecto concluye por completo.
 * Adelantar el recorte evita que fotos verticales se superpongan sobre filas vecinas o que
 * fotos horizontales dejen huecos vacios al aproximarse a su celda destino.
 */
internal const val CROP_MORPH_ADVANCE_WINDOW = 0.60f

/**
 * Transformacion espacial exacta desde el centro de la ventana hacia la celda destino en
 * cuadricula regular o Comfy. Escalar desde el centro y trasladar directamente elimina
 * singularidades cuando una celda Comfy ocupa casi todo el ancho de la pantalla.
 */
@Immutable
data class MediaCellTargetTransform(
    val scale: Float = 0.33f,
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val cellWidthInCanvas: Float = 0f,
    val cellHeightInCanvas: Float = 0f
)

/**
 * Calcula la escala uniforme exacta entre el rectangulo real de la celda destino y el lienzo
 * del visor sin truncar filas anchas de Comfy que superan el 88% del ancho de pantalla.
 */
fun resolveCellScale(
    rectWidth: Float,
    rectHeight: Float,
    canvasWidth: Float,
    canvasHeight: Float
): Float = max(
    rectWidth / canvasWidth.coerceAtLeast(1f),
    rectHeight / canvasHeight.coerceAtLeast(1f)
).coerceIn(0.08f, 1.0f)

/**
 * Adelanta con curva cubica suave el progreso del recorte y zoom de aspecto para que alcance
 * el 100% antes de aterrizar en la fila destino y arranque sin quiebres al abrir.
 */
fun resolveAdvancedCropProgress(rawProgress: Float): Float {
    val t = (rawProgress / CROP_MORPH_ADVANCE_WINDOW).coerceIn(0f, 1f)
    val inv = 1f - t
    return 1f - inv * inv * inv
}

/**
 * Calcula la escala centrada, traslacion y tamano en espacio de lienzo hacia la celda destino
 * usando las coordenadas reales medidas o un respaldo seguro por columna cuando no hay bounds.
 */
fun resolveMediaCellTargetTransform(
    rect: Rect?,
    fallbackIndex: Int,
    columnsCount: Int,
    canvasWidthPx: Float,
    canvasHeightPx: Float
): MediaCellTargetTransform {
    if (rect != null && rect.width > 0f && rect.height > 0f && canvasWidthPx > 0f && canvasHeightPx > 0f) {
        val cellScale = resolveCellScale(
            rectWidth = rect.width,
            rectHeight = rect.height,
            canvasWidth = canvasWidthPx,
            canvasHeight = canvasHeightPx
        )
        return MediaCellTargetTransform(
            scale = cellScale,
            translationX = rect.center.x - canvasWidthPx * 0.5f,
            translationY = rect.center.y - canvasHeightPx * 0.5f,
            cellWidthInCanvas = (rect.width / cellScale).coerceAtMost(canvasWidthPx),
            cellHeightInCanvas = (rect.height / cellScale).coerceAtMost(canvasHeightPx)
        )
    }
    val safeCols = columnsCount.coerceAtLeast(1)
    val fallbackScale = (1f / safeCols.toFloat()).coerceIn(0.15f, 0.5f)
    val colIndex = (fallbackIndex.coerceAtLeast(0)) % safeCols
    val normCenterX = (colIndex + 0.5f) / safeCols.toFloat()
    val minDim = min(canvasWidthPx, canvasHeightPx).coerceAtLeast(0f)
    return MediaCellTargetTransform(
        scale = fallbackScale,
        translationX = (normCenterX - 0.5f) * canvasWidthPx,
        translationY = 0f,
        cellWidthInCanvas = minDim,
        cellHeightInCanvas = minDim
    )
}

/**
 * Homologa el esquema de movimiento del visor para que el modo Expresivo emplee la fisica
 * Estandar y evite rebotes excesivos al regresar la foto a la cuadricula, preservando sin
 * cambios los modos Estandar y Reducido.
 */
fun resolveMediaViewerMotionScheme(
    motionStyle: MotionStyle,
    currentScheme: NierikaMotionScheme<Any>
): NierikaMotionScheme<Any> = when (motionStyle) {
    MotionStyle.EXPRESSIVE -> NierikaMotionScheme.standard()
    MotionStyle.STANDARD -> currentScheme
    MotionStyle.REDUCED -> currentScheme
}

/**
 * Recuerda el esquema de movimiento efectivo para las transiciones del visor multimedia,
 * igualando Expresivo con Estandar para un aterrizaje controlado sin rebote exagerado.
 */
@Composable
fun rememberMediaViewerMotionScheme(): NierikaMotionScheme<Any> {
    val motionStyle = MaterialTheme.motionStyle
    val currentScheme = MaterialTheme.nierikaMotionScheme
    return remember(motionStyle, currentScheme) {
        resolveMediaViewerMotionScheme(
            motionStyle = motionStyle,
            currentScheme = currentScheme
        )
    }
}

/**
 * Par inmutable de transiciones de entrada y salida posicionales para el visor multimedia.
 * Se precalcula para garantizar simetria espacial entre la apertura y el cierre hacia la celda activa.
 */
@Immutable
data class MediaViewerDirectionalTransitions(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val transformOrigin: TransformOrigin,
    val initialScale: Float = 0.33f
)

/**
 * Registro ligero de coordenadas de celdas en ventana para anclar las animaciones de apertura
 * y cierre del visor exactamente sobre la miniatura correspondiente sin inducir recomposiciones
 * durante el scroll a 120 FPS.
 */
@Stable
class MediaTransitionTracker {
    private val boundsByKey = HashMap<String, Rect>(128)

    var activeKey by mutableStateOf<String?>(null)
        private set

    var hiddenMediaKey by mutableStateOf<String?>(null)
        private set

    var activeKeyBoundsVersion by mutableIntStateOf(0)
        private set

    var lastResolvedScale by mutableFloatStateOf(0.33f)
        private set

    var lastResolvedOrigin by mutableStateOf(TransformOrigin.Center)
        private set

    var lastResolvedTransform by mutableStateOf(MediaCellTargetTransform())
        private set

    /**
     * Registra el rectangulo en coordenadas de ventana de una celda visible.
     * Usa un HashMap plano para evitar invalidar snapshots de Compose mientras el usuario hace scroll,
     * notificando unicamente cuando cambia la posicion del elemento que esta abierto en el visor.
     */
    fun recordBounds(key: String, rect: Rect) {
        if (key.isEmpty() || rect.width <= 0f || rect.height <= 0f) return
        val previous = boundsByKey.put(key, rect)
        if ((key == activeKey || key == hiddenMediaKey) && previous != rect) {
            activeKeyBoundsVersion++
        }
    }

    /**
     * Sincroniza la clave actualmente activa en el visor y mantiene oculta su celda origen/destino
     * en la cuadricula desde el instante en que se abre hasta que concluye la animacion de salida.
     */
    fun updateViewerState(isVisible: Boolean, currentKey: String?) {
        if (isVisible && !currentKey.isNullOrEmpty()) {
            activeKey = currentKey
            hiddenMediaKey = currentKey
        } else {
            activeKey = null
        }
    }

    /**
     * Restaura la visibilidad de la celda en la cuadricula en el fotograma exacto en que
     * el visor termina su transicion espacial de salida y se desmonta de la composicion.
     */
    fun releaseHiddenKey() {
        if (activeKey == null) {
            hiddenMediaKey = null
        }
    }

    /**
     * Obtiene el ultimo rectangulo conocido en ventana para la clave indicada.
     */
    fun getBounds(key: String?): Rect? {
        if (key.isNullOrEmpty()) return null
        return boundsByKey[key]
    }

    /**
     * Calcula la escala exacta de la celda respecto a la ventana y el TransformOrigin compensado
     * para que al escalar a [cellScale] el centro de la fotografia a pantalla completa coincida
     * milimetricamente con el centro y tamano real de la miniatura en la cuadricula, evitando que
     * la imagen nazca o termine mas pequena que su celda original.
     */
    fun resolveScaleAndOrigin(
        key: String?,
        fallbackIndex: Int,
        columnsCount: Int,
        windowWidthPx: Float,
        windowHeightPx: Float
    ): Pair<Float, TransformOrigin> {
        val rect = getBounds(key)
        val target = resolveMediaCellTargetTransform(
            rect = rect,
            fallbackIndex = fallbackIndex,
            columnsCount = columnsCount,
            canvasWidthPx = windowWidthPx,
            canvasHeightPx = windowHeightPx
        )
        lastResolvedTransform = target
        lastResolvedScale = target.scale
        if (rect != null && windowWidthPx > 0f && windowHeightPx > 0f) {
            val denom = (1f - target.scale).coerceAtLeast(0.05f)
            val normCenterX = rect.center.x / windowWidthPx
            val normCenterY = rect.center.y / windowHeightPx
            val pivotX = ((normCenterX - 0.5f * target.scale) / denom).coerceIn(-0.35f, 1.35f)
            val pivotY = ((normCenterY - 0.5f * target.scale) / denom).coerceIn(-0.35f, 1.35f)
            val origin = TransformOrigin(pivotX, pivotY)
            lastResolvedOrigin = origin
            return target.scale to origin
        }
        val safeCols = columnsCount.coerceAtLeast(1)
        val denom = (1f - target.scale).coerceAtLeast(0.05f)
        val colIndex = (fallbackIndex.coerceAtLeast(0)) % safeCols
        val normCenterX = (colIndex + 0.5f) / safeCols.toFloat()
        val fallbackPivotX = ((normCenterX - 0.5f * target.scale) / denom).coerceIn(0f, 1f)
        val fallbackOrigin = TransformOrigin(fallbackPivotX, 0.5f)
        lastResolvedOrigin = fallbackOrigin
        return target.scale to fallbackOrigin
    }
}

/**
 * CompositionLocal que provee la instancia activa de [MediaTransitionTracker] a las celdas de cuadricula
 * y contenedores de visor sin acoplar las firmas intermedias.
 */
val LocalMediaTransitionTracker = compositionLocalOf { MediaTransitionTracker() }

/**
 * Envuelve una jerarquia de pantalla con su propio [MediaTransitionTracker] aislado para evitar
 * colisiones de coordenadas cuando una subpantalla o modal se superpone sobre la galeria principal.
 */
@Composable
fun ProvideMediaTransitionTracker(
    content: @Composable () -> Unit
) {
    val tracker = remember { MediaTransitionTracker() }
    CompositionLocalProvider(
        LocalMediaTransitionTracker provides tracker,
        content = content
    )
}

/**
 * Modificador basado en [Modifier.Node] que captura las coordenadas de ventana de cada miniatura
 * sin alojar lambdas en composicion ni degradar el reciclaje de LazyVerticalGrid.
 */
fun Modifier.trackMediaBounds(key: String): Modifier =
    this.then(TrackMediaBoundsElement(key))

private data class TrackMediaBoundsElement(
    val key: String
) : ModifierNodeElement<TrackMediaBoundsNode>() {

    override fun create(): TrackMediaBoundsNode = TrackMediaBoundsNode(key)

    override fun update(node: TrackMediaBoundsNode) {
        if (node.key != key) {
            node.key = key
            node.invalidateDraw()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "trackMediaBounds"
        properties["key"] = key
    }
}

private class TrackMediaBoundsNode(
    var key: String
) : Modifier.Node(),
    GlobalPositionAwareModifierNode,
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (!isAttached || !coordinates.isAttached || key.isEmpty()) return
        val size = coordinates.size
        if (size.width <= 0 || size.height <= 0) return
        val pos = coordinates.positionInWindow()
        val rect = Rect(
            left = pos.x,
            top = pos.y,
            right = pos.x + size.width.toFloat(),
            bottom = pos.y + size.height.toFloat()
        )
        currentValueOf(LocalMediaTransitionTracker).recordBounds(key, rect)
    }

    override fun ContentDrawScope.draw() {
        val tracker = currentValueOf(LocalMediaTransitionTracker)
        if (key.isNotEmpty() && tracker.hiddenMediaKey == key) {
            return
        }
        drawContent()
    }
}

/**
 * Sincroniza silenciosamente la posicion de un [LazyGridState] en segundo plano cuando el usuario
 * se desplaza entre elementos dentro del visor inmersivo, garantizando que la celda de destino
 * este en pantalla y con su hueco preparado antes de iniciar la animacion de cierre.
 */
@Composable
fun SyncLazyGridWithTransitionTracker(
    gridState: LazyGridState,
    resolveGridIndex: (String) -> Int
) {
    val tracker = LocalMediaTransitionTracker.current
    val activeMediaKey = tracker.activeKey
    LaunchedEffect(activeMediaKey) {
        if (!activeMediaKey.isNullOrEmpty()) {
            val targetIndex = resolveGridIndex(activeMediaKey)
            if (targetIndex >= 0) {
                val isAlreadyVisible = gridState.layoutInfo.visibleItemsInfo.any { it.index == targetIndex }
                if (!isAlreadyVisible) {
                    gridState.scrollToItem(targetIndex)
                }
            }
        }
    }
}

/**
 * Recuerda y construye las transiciones espaciales simetricas de apertura y cierre del visor
 * reteniendo la ultima clave e indice validos durante toda la animacion de salida para que
 * la foto regrese exactamente a su celda de origen al cerrarse.
 */
@Composable
fun rememberMediaViewerTransition(
    isVisible: Boolean,
    activeMediaKey: String?,
    activeMediaIndex: Int,
    columnsCount: Int = 3
): MediaViewerDirectionalTransitions {
    val tracker = LocalMediaTransitionTracker.current
    val motionScheme = rememberMediaViewerMotionScheme()
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    var displayedKey by remember { mutableStateOf(activeMediaKey) }
    var displayedIndex by remember { mutableIntStateOf(activeMediaIndex) }

    if (isVisible && !activeMediaKey.isNullOrEmpty()) {
        displayedKey = activeMediaKey
        displayedIndex = activeMediaIndex
    }

    tracker.updateViewerState(isVisible = isVisible, currentKey = displayedKey)

    val windowWidthPx = if (view.width > 0) {
        view.width.toFloat()
    } else {
        with(density) { configuration.screenWidthDp.dp.toPx() }
    }
    val windowHeightPx = if (view.height > 0) {
        view.height.toFloat()
    } else {
        with(density) { configuration.screenHeightDp.dp.toPx() }
    }

    val boundsVersion = tracker.activeKeyBoundsVersion

    return remember(
        isVisible,
        displayedKey,
        displayedIndex,
        columnsCount,
        windowWidthPx,
        windowHeightPx,
        boundsVersion,
        motionScheme
    ) {
        val (cellScale, origin) = tracker.resolveScaleAndOrigin(
            key = displayedKey,
            fallbackIndex = displayedIndex,
            columnsCount = columnsCount,
            windowWidthPx = windowWidthPx,
            windowHeightPx = windowHeightPx
        )
        MediaViewerDirectionalTransitions(
            enter = scaleIn(
                animationSpec = motionScheme.defaultSpatialSpec(),
                initialScale = 0.999f,
                transformOrigin = origin
            ),
            exit = scaleOut(
                animationSpec = motionScheme.defaultSpatialSpec(),
                targetScale = 0.999f,
                transformOrigin = origin
            ),
            transformOrigin = origin,
            initialScale = cellScale
        )
    }
}

/**
 * Anima de forma continua la metamorfosis espacial unificada entre la celda de la cuadricula (1f)
 * y el visor a pantalla completa (0f), sincronizando al 100% la posicion, escala y recorte de la
 * fotografia con el fondo inmersivo y las barras de controles en fase de dibujo sin recomposiciones.
 */
@Composable
fun AnimatedVisibilityScope.rememberMediaCellMorphProgress(): State<Float> {
    val motionScheme = rememberMediaViewerMotionScheme()
    return transition.animateFloat(
        transitionSpec = { motionScheme.defaultSpatialSpec() },
        label = "mediaCellAspectRatioMorph"
    ) { state ->
        when (state) {
            EnterExitState.Visible -> 0f
            EnterExitState.PreEnter, EnterExitState.PostExit -> 1f
        }
    }
}
