package com.ixeken.nierika.core.designsystem.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot

private val REORDER_AUTO_SCROLL_ZONE: Dp = 72.dp
private val REORDER_MAX_AUTO_SCROLL_SPEED: Dp = 960.dp
private const val REORDER_HYSTERESIS_INSET: Float = 0.18f
private const val SWAP_SETTLE_GUARD_NANOS: Long = 120_000_000L
private const val DRAG_OVERLAY_Z_INDEX: Float = 10f

/**
 * Titular de estado reactivo y ligero para reordenar elementos dentro de un [LazyGridState].
 * Mantiene el desplazamiento tactil en primitivos sincronos para no lanzar corrutinas por evento
 * a 240-480 Hz y reserva [Animatable] unicamente para el aterrizaje elastico al soltar.
 */
@Stable
class LazyGridDragReorderState(
    internal val gridState: LazyGridState,
    private val scope: CoroutineScope,
    internal var onMove: (fromKey: Long, toKey: Long) -> Unit,
    internal var onDragEnd: (didMove: Boolean) -> Unit,
    internal var settleSpecProvider: () -> AnimationSpec<Offset>
) {
    var draggingKey by mutableStateOf<Long?>(null)
        internal set

    var settlingKey by mutableStateOf<Long?>(null)
        internal set

    val isDragging: Boolean
        get() = draggingKey != null

    internal var pointerDeltaX by mutableFloatStateOf(0f)
    internal var pointerDeltaY by mutableFloatStateOf(0f)
    internal var settlingAnimatable by mutableStateOf<Animatable<Offset, AnimationVector2D>?>(null)

    internal var initialItemOffsetX: Int = 0
    internal var initialItemOffsetY: Int = 0
    internal var initialBeforePaddingPx: Int = 0
    internal var initialViewportLeft: Float = 0f
    internal var initialViewportTop: Float = 0f
    internal var draggedWidth: Int = 0
    internal var draggedHeight: Int = 0
    internal var initialPointer: Offset = Offset.Zero
    internal var didMoveDuringDrag: Boolean = false
    internal var pendingGridIndex: Int? = null
    internal var lastSwapTimeNanos: Long = 0L

    private var lastKnownItemOffsetX: Int = 0
    private var lastKnownItemOffsetY: Int = 0
    private var settleJob: Job? = null

    internal fun startDrag(
        key: Long,
        item: LazyGridItemInfo,
        pointer: Offset,
        startPaddingPx: Float,
        beforeContentPaddingPx: Int
    ) {
        settleJob?.cancel()
        settlingAnimatable = null
        settlingKey = null
        initialItemOffsetX = item.offset.x
        initialItemOffsetY = item.offset.y
        lastKnownItemOffsetX = item.offset.x
        lastKnownItemOffsetY = item.offset.y
        initialBeforePaddingPx = beforeContentPaddingPx
        initialViewportLeft = item.offset.x + startPaddingPx
        initialViewportTop = (item.offset.y + beforeContentPaddingPx).toFloat()
        draggedWidth = item.size.width
        draggedHeight = item.size.height
        initialPointer = pointer
        pointerDeltaX = 0f
        pointerDeltaY = 0f
        didMoveDuringDrag = false
        pendingGridIndex = null
        lastSwapTimeNanos = 0L
        draggingKey = key
    }

    internal fun updatePointer(pointer: Offset) {
        pointerDeltaX = pointer.x - initialPointer.x
        pointerDeltaY = pointer.y - initialPointer.y
    }

    /**
     * Calcula la traslacion exacta en fase de dibujo descontando el slot actual asignado por Compose.
     * Al restar `currentItem.offset` de la posicion deseada, la tarjeta permanece pegada al dedo
     * sin saltos de un cuadro tras intercambiar indices ni durante autodesplazamiento continuo.
     */
    internal fun resolveCurrentTranslation(): Offset {
        val activeKey = draggingKey ?: return Offset.Zero
        val layoutInfo = gridState.layoutInfo
        val currentItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeKey }
        val currentOffsetX = currentItem?.offset?.x ?: lastKnownItemOffsetX
        val currentOffsetY = currentItem?.offset?.y ?: lastKnownItemOffsetY
        if (currentItem != null) {
            lastKnownItemOffsetX = currentOffsetX
            lastKnownItemOffsetY = currentOffsetY
        }
        val desiredX = initialItemOffsetX + pointerDeltaX
        val desiredY = initialItemOffsetY + pointerDeltaY + (initialBeforePaddingPx - layoutInfo.beforeContentPadding)
        return Offset(
            x = desiredX - currentOffsetX,
            y = desiredY - currentOffsetY
        )
    }

    internal fun draggedCenterInViewport(): Offset = Offset(
        x = initialViewportLeft + pointerDeltaX + draggedWidth * 0.5f,
        y = initialViewportTop + pointerDeltaY + draggedHeight * 0.5f
    )

    internal fun finishDrag(cancelled: Boolean) {
        val activeKey = draggingKey ?: return
        val residual = resolveCurrentTranslation()
        val moved = didMoveDuringDrag && !cancelled
        val needsSettle = hypot(residual.x.toDouble(), residual.y.toDouble()) > 0.5

        // Inicializa Animatable sincronamente con el offset residual antes de soltar draggingKey
        // para eliminar el cuadro intermedio en Offset.Zero que causaba parpadeo al aterrizar.
        val anim = if (needsSettle) Animatable(residual, Offset.VectorConverter) else null
        settleJob?.cancel()
        settlingAnimatable = anim
        settlingKey = if (needsSettle) activeKey else null

        draggingKey = null
        pointerDeltaX = 0f
        pointerDeltaY = 0f
        pendingGridIndex = null
        didMoveDuringDrag = false

        onDragEnd(moved)

        if (anim != null) {
            settleJob = scope.launch {
                try {
                    anim.animateTo(
                        targetValue = Offset.Zero,
                        animationSpec = settleSpecProvider()
                    )
                } finally {
                    if (settlingAnimatable === anim) {
                        settlingAnimatable = null
                        settlingKey = null
                    }
                }
            }
        }
    }

    internal fun cancelActiveDrag() {
        if (draggingKey != null) {
            finishDrag(cancelled = true)
        }
    }
}

/**
 * Crea y recuerda un [LazyGridDragReorderState] vinculado al esquema espacial de Nierika.
 */
@Composable
fun rememberLazyGridDragReorderState(
    gridState: LazyGridState,
    onMove: (fromKey: Long, toKey: Long) -> Unit,
    onDragEnd: (didMove: Boolean) -> Unit = {}
): LazyGridDragReorderState {
    val scope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentMotionScheme by rememberUpdatedState(motionScheme)

    return remember(gridState, scope) {
        LazyGridDragReorderState(
            gridState = gridState,
            scope = scope,
            onMove = { from, to -> currentOnMove(from, to) },
            onDragEnd = { moved -> currentOnDragEnd(moved) },
            settleSpecProvider = { currentMotionScheme.fastSpatialSpec() }
        )
    }.also { state ->
        state.onMove = { from, to -> currentOnMove(from, to) }
        state.onDragEnd = { moved -> currentOnDragEnd(moved) }
        state.settleSpecProvider = { currentMotionScheme.fastSpatialSpec() }
    }
}

/**
 * Resuelve que celda vecina debe intercambiarse con el elemento arrastrado evaluando su centro
 * geometrico real con compensacion de `beforeContentPadding` y `startPaddingPx` mas un margen
 * interno de histeresis del 18% que erradica oscilaciones en los bordes entre tarjetas.
 */
internal inline fun findReorderTargetKey(
    count: Int,
    draggingKey: Long,
    draggedCenterX: Float,
    draggedCenterY: Float,
    beforeContentPaddingPx: Int,
    startPaddingPx: Float,
    hysteresisInsetFraction: Float = REORDER_HYSTERESIS_INSET,
    idAt: (Int) -> Long?,
    offsetXAt: (Int) -> Int,
    offsetYAt: (Int) -> Int,
    widthAt: (Int) -> Int,
    heightAt: (Int) -> Int
): Long? {
    if (count <= 1) return null
    val topOffset = beforeContentPaddingPx.toFloat()
    val safeInset = hysteresisInsetFraction.coerceIn(0f, 0.45f)

    for (i in 0 until count) {
        val candidateKey = idAt(i) ?: continue
        if (candidateKey == draggingKey) continue
        val w = widthAt(i)
        val h = heightAt(i)
        if (w <= 0 || h <= 0) continue

        val left = offsetXAt(i) + startPaddingPx
        val top = offsetYAt(i) + topOffset
        val insetX = w * safeInset
        val insetY = h * safeInset

        if (
            draggedCenterX >= left + insetX &&
            draggedCenterX <= left + w - insetX &&
            draggedCenterY >= top + insetY &&
            draggedCenterY <= top + h - insetY
        ) {
            return candidateKey
        }
    }
    return null
}

/**
 * Habilita reordenamiento tactil directo por pulsacion larga sobre un `LazyVerticalGrid`
 * usando [Modifier.Node] en `PointerEventPass.Initial` para capturar el gesto sin cancelar
 * recomposiciones, bloquear conflictos de swipe lateral y autodesplazar a 120 FPS.
 */
fun Modifier.lazyGridDragReorder(
    state: LazyGridDragReorderState,
    enabled: Boolean = true,
    startContentPadding: Dp = 0.dp
): Modifier = this.then(
    LazyGridDragReorderElement(
        state = state,
        enabled = enabled,
        startContentPadding = startContentPadding
    )
)

/**
 * Aplica la transformacion espacial diferida en `graphicsLayer` y prioridad Z a cada tarjeta
 * reordenable sin sombras difuminadas ni `Modifier.composed`, delegando el contraste visual
 * a la superficie tonal solida M3 del propio componente.
 */
@Composable
fun Modifier.reorderableGridItem(
    state: LazyGridDragReorderState,
    key: Long,
    shape: Shape
): Modifier {
    val microTokens = MaterialTheme.tokens.microMotion
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val isDragging = state.draggingKey == key
    val isSettling = state.settlingKey == key
    val isElevated = isDragging || isSettling

    val liftScale by animateFloatAsState(
        targetValue = if (isDragging) microTokens.dragLiftScale else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "reorderLiftScale"
    )

    return this
        .zIndex(if (isElevated) DRAG_OVERLAY_Z_INDEX else 0f)
        .graphicsLayer {
            val offset = when {
                isDragging -> state.resolveCurrentTranslation()
                isSettling -> state.settlingAnimatable?.value ?: Offset.Zero
                else -> Offset.Zero
            }
            translationX = offset.x
            translationY = offset.y
            scaleX = liftScale
            scaleY = liftScale
            this.shape = shape
            clip = false
        }
}

private data class LazyGridDragReorderElement(
    val state: LazyGridDragReorderState,
    val enabled: Boolean,
    val startContentPadding: Dp
) : ModifierNodeElement<LazyGridDragReorderNode>() {

    override fun create(): LazyGridDragReorderNode = LazyGridDragReorderNode(
        state = state,
        enabled = enabled,
        startContentPadding = startContentPadding
    )

    override fun update(node: LazyGridDragReorderNode) {
        node.state = state
        node.enabled = enabled
        node.startContentPadding = startContentPadding
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "lazyGridDragReorder"
        properties["enabled"] = enabled
    }
}

private class LazyGridDragReorderNode(
    var state: LazyGridDragReorderState,
    var enabled: Boolean,
    var startContentPadding: Dp
) : DelegatingNode(), PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private var autoScrollJob: Job? = null
    private var autoScrollVelocityPxPerSec: Float = 0f
    private var latestPointer: Offset = Offset.Zero

    private val pointerInputNode = delegate(
        SuspendingPointerInputModifierNode {
            awaitEachGesture {
                if (!enabled) return@awaitEachGesture

                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val pointerId = down.id
                val startPosition = down.position
                val anchorKey = hitTestAlbumKey(startPosition) ?: return@awaitEachGesture

                val viewConfig = currentValueOf(LocalViewConfiguration)
                val touchSlop = viewConfig.touchSlop
                val longPressTimeoutMs = viewConfig.longPressTimeoutMillis

                var currentPointer = startPosition
                var longPressConfirmed = false

                // Espera pulsacion larga sin consumir eventos para no interferir con tap, scroll ni swipe
                val timedOut = withTimeoutOrNull(longPressTimeoutMs) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: return@withTimeoutOrNull false
                        if (!change.pressed || change.isConsumed) {
                            return@withTimeoutOrNull false
                        }
                        currentPointer = change.position
                        val dist = hypot(
                            (currentPointer.x - startPosition.x).toDouble(),
                            (currentPointer.y - startPosition.y).toDouble()
                        ).toFloat()
                        if (dist > touchSlop) {
                            return@withTimeoutOrNull false
                        }
                    }
                    @Suppress("UNREACHABLE_CODE")
                    false
                }
                if (timedOut == null) {
                    longPressConfirmed = true
                }
                if (!longPressConfirmed || !enabled) return@awaitEachGesture

                val layoutInfo = state.gridState.layoutInfo
                val anchorItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == anchorKey }
                    ?: return@awaitEachGesture
                val density = currentValueOf(LocalDensity)
                val startPaddingPx = with(density) { startContentPadding.toPx() }
                val edgeZonePx = with(density) { REORDER_AUTO_SCROLL_ZONE.toPx() }
                val maxVelocityPxPerSec = with(density) { REORDER_MAX_AUTO_SCROLL_SPEED.toPx() }
                val haptic = currentValueOf(LocalHapticFeedback)

                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                state.startDrag(
                    key = anchorKey,
                    item = anchorItem,
                    pointer = currentPointer,
                    startPaddingPx = startPaddingPx,
                    beforeContentPaddingPx = layoutInfo.beforeContentPadding
                )
                latestPointer = currentPointer

                var cancelled = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                        if (change == null) {
                            cancelled = true
                            break
                        }
                        if (!change.pressed) {
                            change.consume()
                            break
                        }

                        val newPos = change.position
                        latestPointer = newPos
                        change.consume()

                        state.updatePointer(pointer = newPos)
                        evaluateSwap(startPaddingPx = startPaddingPx, haptic = haptic)

                        val gridLayout = state.gridState.layoutInfo
                        val velocity = computeAutoScrollVelocityPxPerSec(
                            pointerY = newPos.y,
                            viewportHeightPx = gridLayout.viewportSize.height,
                            beforeContentPaddingPx = gridLayout.beforeContentPadding,
                            afterContentPaddingPx = gridLayout.afterContentPadding,
                            edgeZonePx = edgeZonePx,
                            maxVelocityPxPerSec = maxVelocityPxPerSec
                        )
                        updateAutoScroll(velocity, startPaddingPx, haptic)
                    }
                } finally {
                    stopAutoScroll()
                    if (!cancelled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    state.finishDrag(cancelled = cancelled)
                }
            }
        }
    )

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        pointerInputNode.onPointerEvent(pointerEvent, pass, bounds)
    }

    override fun onCancelPointerInput() {
        stopAutoScroll()
        state.cancelActiveDrag()
        pointerInputNode.onCancelPointerInput()
    }

    override fun onDetach() {
        stopAutoScroll()
        state.cancelActiveDrag()
        super.onDetach()
    }

    private fun hitTestAlbumKey(pointer: Offset): Long? {
        val layoutInfo = state.gridState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        val startPaddingPx = with(currentValueOf(LocalDensity)) { startContentPadding.toPx() }
        return hitTestIndexedCells(
            count = visibleItems.size,
            pointerX = pointer.x,
            pointerY = pointer.y,
            beforeContentPaddingPx = layoutInfo.beforeContentPadding,
            startPaddingPx = startPaddingPx,
            mainAxisSpacingPx = layoutInfo.mainAxisItemSpacing,
            strictBounds = true,
            idAt = { idx -> visibleItems[idx].key as? Long },
            offsetXAt = { idx -> visibleItems[idx].offset.x },
            offsetYAt = { idx -> visibleItems[idx].offset.y },
            widthAt = { idx -> visibleItems[idx].size.width },
            heightAt = { idx -> visibleItems[idx].size.height }
        )
    }

    private fun evaluateSwap(
        startPaddingPx: Float,
        haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
    ) {
        val activeKey = state.draggingKey ?: return
        val layoutInfo = state.gridState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        val currentItem = visibleItems.firstOrNull { it.key == activeKey }

        // Evita dobles permutaciones antes de que Compose concluya el pase de layout del swap previo
        val expectedIndex = state.pendingGridIndex
        if (expectedIndex != null) {
            if (currentItem != null && currentItem.index == expectedIndex) {
                state.pendingGridIndex = null
            } else if (System.nanoTime() - state.lastSwapTimeNanos < SWAP_SETTLE_GUARD_NANOS) {
                return
            } else {
                state.pendingGridIndex = null
            }
        }

        val center = state.draggedCenterInViewport()
        val targetKey = findReorderTargetKey(
            count = visibleItems.size,
            draggingKey = activeKey,
            draggedCenterX = center.x,
            draggedCenterY = center.y,
            beforeContentPaddingPx = layoutInfo.beforeContentPadding,
            startPaddingPx = startPaddingPx,
            idAt = { idx -> visibleItems[idx].key as? Long },
            offsetXAt = { idx -> visibleItems[idx].offset.x },
            offsetYAt = { idx -> visibleItems[idx].offset.y },
            widthAt = { idx -> visibleItems[idx].size.width },
            heightAt = { idx -> visibleItems[idx].size.height }
        ) ?: return

        val targetItem = visibleItems.firstOrNull { it.key == targetKey } ?: return
        state.pendingGridIndex = targetItem.index
        state.lastSwapTimeNanos = System.nanoTime()
        state.didMoveDuringDrag = true
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        state.onMove(activeKey, targetKey)
    }

    private fun updateAutoScroll(
        velocityPxPerSec: Float,
        startPaddingPx: Float,
        haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
    ) {
        autoScrollVelocityPxPerSec = velocityPxPerSec
        if (velocityPxPerSec == 0f) {
            stopAutoScroll()
            return
        }
        if (autoScrollJob?.isActive == true) return

        autoScrollJob = coroutineScope.launch {
            var lastFrameNanos = withFrameNanos { it }
            while (isActive && state.isDragging) {
                val nowNanos = withFrameNanos { it }
                val dtSec = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNanos = nowNanos

                val v = autoScrollVelocityPxPerSec
                if (v == 0f) break
                val canMove = if (v < 0f) state.gridState.canScrollBackward else state.gridState.canScrollForward
                if (canMove && dtSec > 0f) {
                    val consumed = state.gridState.scrollBy(v * dtSec)
                    if (consumed != 0f) {
                        evaluateSwap(startPaddingPx = startPaddingPx, haptic = haptic)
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
}
