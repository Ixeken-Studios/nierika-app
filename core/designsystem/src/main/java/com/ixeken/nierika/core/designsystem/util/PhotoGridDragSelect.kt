package com.ixeken.nierika.core.designsystem.util

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private val DEFAULT_AUTO_SCROLL_ZONE: Dp = 72.dp
private val MAX_AUTO_SCROLL_SPEED_DP_PER_SEC: Dp = 960.dp
private const val HORIZONTAL_DIRECTION_BIAS: Float = 1.15f

/**
 * Tramo horizontal normalizado de una celda dentro de una fila justificada en modo Comfy.
 * Permite resolver en O(1) que fotografia ocupa la coordenada X del dedo sin alojar mapas de LayoutCoordinates.
 */
@Immutable
data class ComfyRowCellSpan(
    val mediaId: Long,
    val startFraction: Float,
    val endFraction: Float
)

/**
 * Sincroniza de forma diferencial una [SnapshotStateList] con la nueva lista ordenada de seleccion.
 * Evita limpiar y reconstruir toda la lista en cada celda cruzada para conservar intactos los indices
 * numericos previos y minimizar invalidaciones de snapshot a 120 FPS.
 */
fun syncSelectionStateList(
    target: SnapshotStateList<Long>,
    updated: List<Long>
) {
    if (target.size == updated.size && target == updated) return
    val updatedSet = updated.toHashSet()
    target.removeAll { it !in updatedSet }
    val survivingSet = target.toHashSet()
    for (id in updated) {
        if (survivingSet.add(id)) {
            target.add(id)
        }
    }
}

/**
 * Calcula el conjunto ordenado resultante durante un gesto de seleccion o deseleccion por rango.
 * Parte siempre de [baseSelection] capturada al tocar la pantalla para que retroceder el dedo
 * revierta limpiamente el exceso y evita doble conmutacion cuando media una pulsacion larga previa.
 */
fun computeDragRangeSelection(
    orderedIds: List<Long>,
    baseSelection: List<Long>,
    anchorId: Long,
    currentId: Long,
    shouldSelect: Boolean,
    excludedIds: Set<Long> = emptySet()
): List<Long> {
    if (orderedIds.isEmpty()) return baseSelection
    val anchorIdx = orderedIds.indexOf(anchorId)
    val currentIdx = orderedIds.indexOf(currentId)
    if (anchorIdx < 0 || currentIdx < 0) {
        return when {
            !shouldSelect -> baseSelection.filter { it != anchorId && it != currentId }
            anchorId !in excludedIds && anchorId !in baseSelection -> baseSelection + anchorId
            else -> baseSelection
        }
    }

    if (shouldSelect) {
        val rangeCount = abs(currentIdx - anchorIdx) + 1
        val existingSet = HashSet<Long>(baseSelection.size + rangeCount)
        val result = ArrayList<Long>(baseSelection.size + rangeCount)
        for (id in baseSelection) {
            if (id !in excludedIds && existingSet.add(id)) {
                result.add(id)
            }
        }
        val progression = if (anchorIdx <= currentIdx) {
            anchorIdx..currentIdx
        } else {
            anchorIdx downTo currentIdx
        }
        for (idx in progression) {
            val id = orderedIds[idx]
            if (id !in excludedIds && existingSet.add(id)) {
                result.add(id)
            }
        }
        return result
    } else {
        val minIdx = minOf(anchorIdx, currentIdx)
        val maxIdx = maxOf(anchorIdx, currentIdx)
        val removeSet = HashSet<Long>(maxIdx - minIdx + 1)
        for (idx in minIdx..maxIdx) {
            removeSet.add(orderedIds[idx])
        }
        return baseSelection.filter { it !in removeSet }
    }
}

/**
 * Calcula la velocidad vertical de autodesplazamiento en pixeles por segundo descontando el relleno
 * ocupado por barras superiores e inferiores flotantes para que el scroll inicie sobre la primera y
 * ultima fila util visible sin obligar al usuario a meter el dedo debajo de controles del sistema.
 */
internal fun computeAutoScrollVelocityPxPerSec(
    pointerY: Float,
    viewportHeightPx: Int,
    beforeContentPaddingPx: Int,
    afterContentPaddingPx: Int,
    edgeZonePx: Float,
    maxVelocityPxPerSec: Float
): Float {
    if (viewportHeightPx <= 0 || edgeZonePx <= 0f || maxVelocityPxPerSec <= 0f) return 0f

    val visibleTop = beforeContentPaddingPx.toFloat().coerceAtLeast(0f)
    val visibleBottom = (viewportHeightPx - afterContentPaddingPx).toFloat().coerceAtLeast(visibleTop + 1f)
    val effectiveZone = minOf(edgeZonePx, (visibleBottom - visibleTop) * 0.35f).coerceAtLeast(1f)

    val topZoneLimit = visibleTop + effectiveZone
    val bottomZoneStart = visibleBottom - effectiveZone

    return when {
        pointerY < topZoneLimit -> {
            val rawFraction = ((topZoneLimit - pointerY) / effectiveZone).coerceIn(0f, 1.35f)
            val curved = 0.18f + 0.82f * (rawFraction * rawFraction).coerceAtMost(1f)
            -maxVelocityPxPerSec * curved
        }
        pointerY > bottomZoneStart -> {
            val rawFraction = ((pointerY - bottomZoneStart) / effectiveZone).coerceIn(0f, 1.35f)
            val curved = 0.18f + 0.82f * (rawFraction * rawFraction).coerceAtMost(1f)
            maxVelocityPxPerSec * curved
        }
        else -> 0f
    }
}

/**
 * Resuelve que celda fotografica intercepta la coordenada local del puntero compensando el desplazamiento
 * visual real que AOSP LazyGrid y LazyList suman al colocar cada item (`startPaddingPx` y `beforeContentPaddingPx`).
 * En el toque inicial exige contencion estricta para descartar encabezados de fecha; durante el arrastre
 * acota los extremos verticales visibles y elige la columna mas cercana de la fila activa.
 */
internal inline fun hitTestIndexedCells(
    count: Int,
    pointerX: Float,
    pointerY: Float,
    beforeContentPaddingPx: Int,
    startPaddingPx: Float,
    mainAxisSpacingPx: Int,
    strictBounds: Boolean,
    idAt: (Int) -> Long?,
    offsetXAt: (Int) -> Int,
    offsetYAt: (Int) -> Int,
    widthAt: (Int) -> Int,
    heightAt: (Int) -> Int
): Long? {
    if (count <= 0) return null
    val topOffset = beforeContentPaddingPx.toFloat()

    if (strictBounds) {
        for (i in 0 until count) {
            val id = idAt(i) ?: continue
            val w = widthAt(i)
            val h = heightAt(i)
            if (w <= 0 || h <= 0) continue
            val left = offsetXAt(i) + startPaddingPx
            val top = offsetYAt(i) + topOffset
            if (
                pointerX >= left &&
                pointerX <= left + w &&
                pointerY >= top &&
                pointerY <= top + h
            ) {
                return id
            }
        }
        return null
    }

    var minPhotoTop = Float.POSITIVE_INFINITY
    var maxPhotoBottom = Float.NEGATIVE_INFINITY
    for (i in 0 until count) {
        if (idAt(i) == null) continue
        val w = widthAt(i)
        val h = heightAt(i)
        if (w <= 0 || h <= 0) continue
        val top = offsetYAt(i) + topOffset
        val bottom = top + h
        if (top < minPhotoTop) minPhotoTop = top
        if (bottom > maxPhotoBottom) maxPhotoBottom = bottom
    }
    if (minPhotoTop > maxPhotoBottom) return null

    val effectiveY = when {
        pointerY < minPhotoTop -> minPhotoTop + 0.5f
        pointerY > maxPhotoBottom -> maxPhotoBottom - 0.5f
        else -> pointerY
    }

    val halfSpacing = (mainAxisSpacingPx * 0.5f).coerceAtLeast(1f)
    var bestId: Long? = null
    var bestHorizontalDist = Float.POSITIVE_INFINITY

    for (i in 0 until count) {
        val id = idAt(i) ?: continue
        val w = widthAt(i)
        val h = heightAt(i)
        if (w <= 0 || h <= 0) continue
        val top = offsetYAt(i) + topOffset
        val bottom = top + h
        if (effectiveY >= top - halfSpacing && effectiveY <= bottom + halfSpacing) {
            val left = offsetXAt(i) + startPaddingPx
            val right = left + w
            val horizDist = when {
                pointerX < left -> left - pointerX
                pointerX > right -> pointerX - right
                else -> 0f
            }
            if (horizDist < bestHorizontalDist) {
                bestHorizontalDist = horizDist
                bestId = id
            }
        }
    }
    return bestId
}

/**
 * Habilita la seleccion y deseleccion continua de fotografias deslizando el dedo sobre un [LazyGridState]
 * al estilo Fotos de iPhone, combinando captura horizontal inmediata en modo seleccion, pulsacion larga
 * con arrastre libre desde modo normal y autodesplazamiento suave sincronizado a los fotogramas de pantalla.
 * Se implementa con [Modifier.Node] para actualizar colecciones paginadas sin cancelar el gesto activo.
 */
fun Modifier.photoGridDragSelect(
    gridState: LazyGridState,
    orderedIds: List<Long>,
    selectedIds: List<Long>,
    isSelectionModeActive: Boolean,
    onSelectionChange: (List<Long>) -> Unit,
    enabled: Boolean = true,
    startContentPadding: Dp = 0.dp,
    excludedIds: Set<Long> = emptySet()
): Modifier = this.then(
    PhotoGridDragSelectElement(
        gridState = gridState,
        orderedIds = orderedIds,
        selectedIds = selectedIds,
        isSelectionModeActive = isSelectionModeActive,
        onSelectionChange = onSelectionChange,
        enabled = enabled,
        startContentPadding = startContentPadding,
        excludedIds = excludedIds
    )
)

/**
 * Variante del motor de seleccion por deslizamiento adaptada a [LazyListState] para filas justificadas
 * de altura dinamica en modo Comfy, compartiendo exactamente la misma fisica tactil y autodesplazamiento.
 */
fun Modifier.comfyListDragSelect(
    listState: LazyListState,
    rowSpansByFirstId: Map<Long, List<ComfyRowCellSpan>>,
    orderedIds: List<Long>,
    selectedIds: List<Long>,
    isSelectionModeActive: Boolean,
    onSelectionChange: (List<Long>) -> Unit,
    enabled: Boolean = true,
    horizontalContentPadding: Dp = 0.dp,
    excludedIds: Set<Long> = emptySet()
): Modifier = this.then(
    ComfyListDragSelectElement(
        listState = listState,
        rowSpansByFirstId = rowSpansByFirstId,
        orderedIds = orderedIds,
        selectedIds = selectedIds,
        isSelectionModeActive = isSelectionModeActive,
        onSelectionChange = onSelectionChange,
        enabled = enabled,
        horizontalContentPadding = horizontalContentPadding,
        excludedIds = excludedIds
    )
)

private data class PhotoGridDragSelectElement(
    val gridState: LazyGridState,
    val orderedIds: List<Long>,
    val selectedIds: List<Long>,
    val isSelectionModeActive: Boolean,
    val onSelectionChange: (List<Long>) -> Unit,
    val enabled: Boolean,
    val startContentPadding: Dp,
    val excludedIds: Set<Long>
) : ModifierNodeElement<PhotoGridDragSelectNode>() {

    override fun create(): PhotoGridDragSelectNode = PhotoGridDragSelectNode(
        gridState = gridState,
        orderedIds = orderedIds,
        selectedIds = selectedIds,
        isSelectionModeActive = isSelectionModeActive,
        onSelectionChange = onSelectionChange,
        enabled = enabled,
        startContentPadding = startContentPadding,
        excludedIds = excludedIds
    )

    override fun update(node: PhotoGridDragSelectNode) {
        node.gridState = gridState
        node.orderedIds = orderedIds
        node.selectedIds = selectedIds
        node.isSelectionModeActive = isSelectionModeActive
        node.onSelectionChange = onSelectionChange
        node.enabled = enabled
        node.startContentPadding = startContentPadding
        node.excludedIds = excludedIds
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "photoGridDragSelect"
        properties["enabled"] = enabled
        properties["isSelectionModeActive"] = isSelectionModeActive
    }
}

private class PhotoGridDragSelectNode(
    var gridState: LazyGridState,
    orderedIds: List<Long>,
    selectedIds: List<Long>,
    isSelectionModeActive: Boolean,
    onSelectionChange: (List<Long>) -> Unit,
    enabled: Boolean,
    var startContentPadding: Dp,
    excludedIds: Set<Long>
) : BaseDragSelectNode(
    orderedIds = orderedIds,
    selectedIds = selectedIds,
    isSelectionModeActive = isSelectionModeActive,
    onSelectionChange = onSelectionChange,
    enabled = enabled,
    excludedIds = excludedIds
) {
    override fun hitTestMediaId(pointer: Offset, strictBounds: Boolean): Long? {
        val layoutInfo = gridState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        val startPaddingPx = with(currentValueOf(LocalDensity)) { startContentPadding.toPx() }
        return hitTestIndexedCells(
            count = visibleItems.size,
            pointerX = pointer.x,
            pointerY = pointer.y,
            beforeContentPaddingPx = layoutInfo.beforeContentPadding,
            startPaddingPx = startPaddingPx,
            mainAxisSpacingPx = layoutInfo.mainAxisItemSpacing,
            strictBounds = strictBounds,
            idAt = { idx -> visibleItems[idx].key as? Long },
            offsetXAt = { idx -> visibleItems[idx].offset.x },
            offsetYAt = { idx -> visibleItems[idx].offset.y },
            widthAt = { idx -> visibleItems[idx].size.width },
            heightAt = { idx -> visibleItems[idx].size.height }
        )
    }

    override fun computeAutoScrollSpeed(pointerY: Float, edgeZonePx: Float, maxVelocityPxPerSec: Float): Float {
        val layoutInfo = gridState.layoutInfo
        return computeAutoScrollVelocityPxPerSec(
            pointerY = pointerY,
            viewportHeightPx = layoutInfo.viewportSize.height,
            beforeContentPaddingPx = layoutInfo.beforeContentPadding,
            afterContentPaddingPx = layoutInfo.afterContentPadding,
            edgeZonePx = edgeZonePx,
            maxVelocityPxPerSec = maxVelocityPxPerSec
        )
    }

    override fun canScroll(velocityPxPerSec: Float): Boolean =
        if (velocityPxPerSec < 0f) gridState.canScrollBackward else gridState.canScrollForward

    override suspend fun scrollByDelta(deltaPx: Float): Float = gridState.scrollBy(deltaPx)
}

private data class ComfyListDragSelectElement(
    val listState: LazyListState,
    val rowSpansByFirstId: Map<Long, List<ComfyRowCellSpan>>,
    val orderedIds: List<Long>,
    val selectedIds: List<Long>,
    val isSelectionModeActive: Boolean,
    val onSelectionChange: (List<Long>) -> Unit,
    val enabled: Boolean,
    val horizontalContentPadding: Dp,
    val excludedIds: Set<Long>
) : ModifierNodeElement<ComfyListDragSelectNode>() {

    override fun create(): ComfyListDragSelectNode = ComfyListDragSelectNode(
        listState = listState,
        rowSpansByFirstId = rowSpansByFirstId,
        orderedIds = orderedIds,
        selectedIds = selectedIds,
        isSelectionModeActive = isSelectionModeActive,
        onSelectionChange = onSelectionChange,
        enabled = enabled,
        horizontalContentPadding = horizontalContentPadding,
        excludedIds = excludedIds
    )

    override fun update(node: ComfyListDragSelectNode) {
        node.listState = listState
        node.rowSpansByFirstId = rowSpansByFirstId
        node.orderedIds = orderedIds
        node.selectedIds = selectedIds
        node.isSelectionModeActive = isSelectionModeActive
        node.onSelectionChange = onSelectionChange
        node.enabled = enabled
        node.horizontalContentPadding = horizontalContentPadding
        node.excludedIds = excludedIds
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "comfyListDragSelect"
        properties["enabled"] = enabled
        properties["isSelectionModeActive"] = isSelectionModeActive
    }
}

private class ComfyListDragSelectNode(
    var listState: LazyListState,
    var rowSpansByFirstId: Map<Long, List<ComfyRowCellSpan>>,
    orderedIds: List<Long>,
    selectedIds: List<Long>,
    isSelectionModeActive: Boolean,
    onSelectionChange: (List<Long>) -> Unit,
    enabled: Boolean,
    var horizontalContentPadding: Dp,
    excludedIds: Set<Long>
) : BaseDragSelectNode(
    orderedIds = orderedIds,
    selectedIds = selectedIds,
    isSelectionModeActive = isSelectionModeActive,
    onSelectionChange = onSelectionChange,
    enabled = enabled,
    excludedIds = excludedIds
) {
    override fun hitTestMediaId(pointer: Offset, strictBounds: Boolean): Long? {
        val layoutInfo = listState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) return null

        val sidePadPx = with(currentValueOf(LocalDensity)) { horizontalContentPadding.toPx() }
        val rowWidthPx = (layoutInfo.viewportSize.width - sidePadPx * 2f).coerceAtLeast(1f)

        if (strictBounds && (pointer.x < sidePadPx || pointer.x > sidePadPx + rowWidthPx)) {
            return null
        }

        val targetRowKey = hitTestIndexedCells(
            count = visibleItems.size,
            pointerX = pointer.x,
            pointerY = pointer.y,
            beforeContentPaddingPx = layoutInfo.beforeContentPadding,
            startPaddingPx = sidePadPx,
            mainAxisSpacingPx = layoutInfo.mainAxisItemSpacing,
            strictBounds = strictBounds,
            idAt = { idx -> visibleItems[idx].key as? Long },
            offsetXAt = { 0 },
            offsetYAt = { idx -> visibleItems[idx].offset },
            widthAt = { rowWidthPx.toInt() },
            heightAt = { idx -> visibleItems[idx].size }
        ) ?: return null

        val spans = rowSpansByFirstId[targetRowKey] ?: return targetRowKey
        if (spans.isEmpty()) return targetRowKey

        val normalizedX = ((pointer.x - sidePadPx) / rowWidthPx).coerceIn(0f, 1f)
        var closestId = spans[0].mediaId
        var closestDist = Float.POSITIVE_INFINITY
        for (span in spans) {
            if (normalizedX >= span.startFraction && normalizedX <= span.endFraction) {
                return span.mediaId
            }
            val dist = if (normalizedX < span.startFraction) {
                span.startFraction - normalizedX
            } else {
                normalizedX - span.endFraction
            }
            if (dist < closestDist) {
                closestDist = dist
                closestId = span.mediaId
            }
        }
        return if (strictBounds) null else closestId
    }

    override fun computeAutoScrollSpeed(pointerY: Float, edgeZonePx: Float, maxVelocityPxPerSec: Float): Float {
        val layoutInfo = listState.layoutInfo
        return computeAutoScrollVelocityPxPerSec(
            pointerY = pointerY,
            viewportHeightPx = layoutInfo.viewportSize.height,
            beforeContentPaddingPx = layoutInfo.beforeContentPadding,
            afterContentPaddingPx = layoutInfo.afterContentPadding,
            edgeZonePx = edgeZonePx,
            maxVelocityPxPerSec = maxVelocityPxPerSec
        )
    }

    override fun canScroll(velocityPxPerSec: Float): Boolean =
        if (velocityPxPerSec < 0f) listState.canScrollBackward else listState.canScrollForward

    override suspend fun scrollByDelta(deltaPx: Float): Float = listState.scrollBy(deltaPx)
}

/**
 * Nodo base compartido que centraliza la maquina de estados en `PointerEventPass.Initial`, la seleccion
 * reversible por rango y el bucle `withFrameNanos` de autodesplazamiento para todas las cuadriculas.
 */
private abstract class BaseDragSelectNode(
    var orderedIds: List<Long>,
    var selectedIds: List<Long>,
    var isSelectionModeActive: Boolean,
    var onSelectionChange: (List<Long>) -> Unit,
    var enabled: Boolean,
    var excludedIds: Set<Long>
) : DelegatingNode(), PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private var autoScrollVelocityPxPerSec: Float = 0f
    private var latestPointerPosition: Offset = Offset.Zero
    private var autoScrollJob: Job? = null

    protected abstract fun hitTestMediaId(pointer: Offset, strictBounds: Boolean): Long?
    protected abstract fun computeAutoScrollSpeed(pointerY: Float, edgeZonePx: Float, maxVelocityPxPerSec: Float): Float
    protected abstract fun canScroll(velocityPxPerSec: Float): Boolean
    protected abstract suspend fun scrollByDelta(deltaPx: Float): Float

    private val pointerInputNode = delegate(
        SuspendingPointerInputModifierNode {
            awaitEachGesture {
                if (!enabled) return@awaitEachGesture

                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (!enabled) return@awaitEachGesture

                val anchorId = hitTestMediaId(down.position, strictBounds = true) ?: return@awaitEachGesture
                val downId = down.id
                val downPos = down.position
                val downUptime = down.uptimeMillis
                val wasSelectionModeOnDown = isSelectionModeActive
                val snapshotAtDown = selectedIds.toList()
                val shouldSelect = anchorId !in snapshotAtDown

                val viewConfig = currentValueOf(LocalViewConfiguration)
                val touchSlop = viewConfig.touchSlop
                val longPressTimeoutMs = viewConfig.longPressTimeoutMillis

                var isDragSelecting = false
                var lastHitId: Long = -1L
                var lastEmittedSelection: List<Long> = snapshotAtDown

                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        if (!isDragSelecting && pressedCount > 1) {
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == downId } ?: break
                        if (!change.pressed) {
                            if (isDragSelecting) {
                                change.consume()
                            }
                            break
                        }

                        val pos = change.position
                        if (!isDragSelecting) {
                            if (change.isConsumed) break

                            val dx = pos.x - downPos.x
                            val dy = pos.y - downPos.y
                            val absDx = abs(dx)
                            val absDy = abs(dy)
                            val dist = hypot(dx, dy)
                            val isLongPressReached = (change.uptimeMillis - downUptime) >= longPressTimeoutMs

                            when {
                                wasSelectionModeOnDown && absDx > touchSlop && absDx > absDy * HORIZONTAL_DIRECTION_BIAS -> {
                                    isDragSelecting = true
                                }
                                isLongPressReached && dist > touchSlop -> {
                                    isDragSelecting = true
                                }
                                dist > touchSlop -> {
                                    break
                                }
                            }

                            if (isDragSelecting) {
                                change.consume()
                                latestPointerPosition = pos
                                val initialHit = hitTestMediaId(pos, strictBounds = false) ?: anchorId
                                lastHitId = initialHit
                                // Sincroniza con la seleccion viva por si onLongClick ya conmuto la celda ancla
                                lastEmittedSelection = selectedIds.toList()
                                lastEmittedSelection = applyRangeAndNotify(
                                    anchorId = anchorId,
                                    currentId = initialHit,
                                    baseSelection = snapshotAtDown,
                                    shouldSelect = shouldSelect,
                                    lastEmittedSelection = lastEmittedSelection
                                )
                                refreshAutoScroll(
                                    pointerY = pos.y,
                                    onScrolledHit = { scrolledHit ->
                                        if (scrolledHit != lastHitId) {
                                            lastHitId = scrolledHit
                                            lastEmittedSelection = applyRangeAndNotify(
                                                anchorId = anchorId,
                                                currentId = scrolledHit,
                                                baseSelection = snapshotAtDown,
                                                shouldSelect = shouldSelect,
                                                lastEmittedSelection = lastEmittedSelection
                                            )
                                        }
                                    }
                                )
                            }
                        } else {
                            change.consume()
                            latestPointerPosition = pos
                            val hitId = hitTestMediaId(pos, strictBounds = false)
                            if (hitId != null && hitId != lastHitId) {
                                lastHitId = hitId
                                lastEmittedSelection = applyRangeAndNotify(
                                    anchorId = anchorId,
                                    currentId = hitId,
                                    baseSelection = snapshotAtDown,
                                    shouldSelect = shouldSelect,
                                    lastEmittedSelection = lastEmittedSelection
                                )
                            }
                            refreshAutoScroll(
                                pointerY = pos.y,
                                onScrolledHit = { scrolledHit ->
                                    if (scrolledHit != lastHitId) {
                                        lastHitId = scrolledHit
                                        lastEmittedSelection = applyRangeAndNotify(
                                            anchorId = anchorId,
                                            currentId = scrolledHit,
                                            baseSelection = snapshotAtDown,
                                            shouldSelect = shouldSelect,
                                            lastEmittedSelection = lastEmittedSelection
                                        )
                                    }
                                }
                            )
                        }
                    }
                } finally {
                    stopAutoScroll()
                }
            }
        }
    )

    private fun applyRangeAndNotify(
        anchorId: Long,
        currentId: Long,
        baseSelection: List<Long>,
        shouldSelect: Boolean,
        lastEmittedSelection: List<Long>
    ): List<Long> {
        val updated = computeDragRangeSelection(
            orderedIds = orderedIds,
            baseSelection = baseSelection,
            anchorId = anchorId,
            currentId = currentId,
            shouldSelect = shouldSelect,
            excludedIds = excludedIds
        )
        if (updated != lastEmittedSelection) {
            onSelectionChange(updated)
            currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.SegmentTick)
            return updated
        }
        return lastEmittedSelection
    }

    private fun refreshAutoScroll(
        pointerY: Float,
        onScrolledHit: (Long) -> Unit
    ) {
        val density = currentValueOf(LocalDensity)
        val edgeZonePx = with(density) { DEFAULT_AUTO_SCROLL_ZONE.toPx() }
        val maxSpeedPx = with(density) { MAX_AUTO_SCROLL_SPEED_DP_PER_SEC.toPx() }
        val newVelocity = computeAutoScrollSpeed(pointerY, edgeZonePx, maxSpeedPx)
        autoScrollVelocityPxPerSec = newVelocity

        if (newVelocity == 0f) {
            autoScrollJob?.cancel()
            autoScrollJob = null
            return
        }

        if (autoScrollJob?.isActive == true) return

        autoScrollJob = coroutineScope.launch {
            var lastFrameNanos = 0L
            while (isActive && autoScrollVelocityPxPerSec != 0f) {
                val dtSeconds = withFrameNanos { frameTimeNanos ->
                    val dt = if (lastFrameNanos == 0L) {
                        1f / 120f
                    } else {
                        ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    }
                    lastFrameNanos = frameTimeNanos
                    dt
                }
                val currentVel = autoScrollVelocityPxPerSec
                if (currentVel != 0f && canScroll(currentVel)) {
                    val consumed = scrollByDelta(currentVel * dtSeconds)
                    if (abs(consumed) > 0.01f) {
                        val hitAfterScroll = hitTestMediaId(latestPointerPosition, strictBounds = false)
                        if (hitAfterScroll != null) {
                            onScrolledHit(hitAfterScroll)
                        }
                    }
                }
            }
        }
    }

    private fun stopAutoScroll() {
        autoScrollVelocityPxPerSec = 0f
        autoScrollJob?.cancel()
        autoScrollJob = null
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        pointerInputNode.onPointerEvent(pointerEvent, pass, bounds)
    }

    override fun onCancelPointerInput() {
        stopAutoScroll()
        pointerInputNode.onCancelPointerInput()
    }

    override fun onDetach() {
        stopAutoScroll()
        super.onDetach()
    }
}
