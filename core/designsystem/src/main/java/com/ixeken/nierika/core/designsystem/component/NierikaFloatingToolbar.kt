package com.ixeken.nierika.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Valores por defecto para barras de herramientas flotantes segun Material 3 Expressive.
 * Reutiliza formas estaticas de Nivel 1 para evitar instanciaciones por cuadro.
 */
object FloatingToolbarDefaults {
    val ContainerShape: Shape = NierikaPrimitives.shape32
    val TonalElevation: Dp = 6.dp
    val ShadowElevation: Dp = NierikaPrimitives.space8
    val ContentPadding: PaddingValues = PaddingValues(horizontal = NierikaPrimitives.space12, vertical = NierikaPrimitives.space8)
    val ItemSpacing: Dp = 10.dp
}

/**
 * Componente ScrollableHorizontalFloatingToolbar segun la especificacion Material 3 Expressive.
 * Proporciona una barra de herramientas flotante con desplazamiento horizontal fluido y elevacion tonal.
 */
@Composable
fun ScrollableHorizontalFloatingToolbar(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = FloatingToolbarDefaults.ContainerShape,
    tonalElevation: Dp = FloatingToolbarDefaults.TonalElevation,
    shadowElevation: Dp = FloatingToolbarDefaults.ShadowElevation,
    contentPadding: PaddingValues = FloatingToolbarDefaults.ContentPadding,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(FloatingToolbarDefaults.ItemSpacing),
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement,
            content = content
        )
    }
}

/**
 * Componente HorizontalFloatingToolbar sin desplazamiento segun la especificacion Material 3 Expressive.
 */
@Composable
fun HorizontalFloatingToolbar(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = FloatingToolbarDefaults.ContainerShape,
    tonalElevation: Dp = FloatingToolbarDefaults.TonalElevation,
    shadowElevation: Dp = FloatingToolbarDefaults.ShadowElevation,
    contentPadding: PaddingValues = FloatingToolbarDefaults.ContentPadding,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(FloatingToolbarDefaults.ItemSpacing),
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement,
            content = content
        )
    }
}

/**
 * Boton conectado asimetrico para barras de herramientas flotantes Material 3 Expressive.
 * Aisla el morphing de esquinas en fase de contorno mediante CornerSize sobre State para evitar
 * asignaciones de RoundedCornerShape por fotograma y respetar el orden estricto de modificadores.
 */
@Composable
fun NierikaConnectedToolbarButton(
    @DrawableRes icon: Int,
    label: String,
    tooltipText: String,
    isLeading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.tokens.colors.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.tokens.colors.onSurface
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val outerPercentState = animateIntAsState(
        targetValue = if (isPressed) 38 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedToolbarOuterCorner"
    )
    val innerPercentState = animateIntAsState(
        targetValue = if (isPressed) 10 else 18,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedToolbarInnerCorner"
    )

    val shape = remember(isLeading) {
        val outerCorner = percentCornerSize(outerPercentState)
        val innerCorner = percentCornerSize(innerPercentState)
        if (isLeading) {
            RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = innerCorner,
                bottomEnd = innerCorner
            )
        } else {
            RoundedCornerShape(
                topStart = innerCorner,
                bottomStart = innerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner
            )
        }
    }

    NierikaPlainTooltipBox(tooltipText = tooltipText) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .height(tokens.spacing.touchTargetMin)
                .widthIn(min = tokens.spacing.touchTargetMin)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = if (enabled) ripple() else null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .background(containerColor)
                .padding(horizontal = tokens.spacing.mediumGap)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(NierikaPrimitives.space20)
                )
                Text(
                    text = label,
                    style = tokens.typography.label,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Crea un [CornerSize] diferido que lee el porcentaje animado en fase de contorno
 * evitando reasignar instancias de [RoundedCornerShape] en cada fotograma.
 */
fun percentCornerSize(percentState: State<Int>): CornerSize = object : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float =
        shapeSize.minDimension * (percentState.value.coerceIn(0, 50) / 100f)
}

/**
 * Titular reactivo que gobierna el ocultamiento de barras flotantes mediante umbrales discretos
 * de desplazamiento, evitando recomponer en cada pixel durante el scroll de la reticula.
 */
@Stable
class ToolbarScrollVisibilityState(
    initialVisible: Boolean = true,
    hideThresholdPx: Float,
    showThresholdPx: Float
) {
    var isVisible by mutableStateOf(initialVisible)
        internal set

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        private var accumulatedDeltaY = 0f

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            val dy = consumed.y
            when {
                dy < 0f -> {
                    if (accumulatedDeltaY > 0f) accumulatedDeltaY = 0f
                    accumulatedDeltaY += dy
                    if (accumulatedDeltaY < -hideThresholdPx && isVisible) {
                        isVisible = false
                        accumulatedDeltaY = 0f
                    }
                }
                dy > 0f -> {
                    if (accumulatedDeltaY < 0f) accumulatedDeltaY = 0f
                    accumulatedDeltaY += dy
                    if (accumulatedDeltaY > showThresholdPx && !isVisible) {
                        isVisible = true
                        accumulatedDeltaY = 0f
                    }
                }
                available.y > 0f && !isVisible -> {
                    isVisible = true
                    accumulatedDeltaY = 0f
                }
            }
            return Offset.Zero
        }
    }
}

/**
 * Recuerda el controlador de visibilidad por scroll para barras flotantes M3 Expressive
 * restableciendo la visibilidad al cambiar [resetKey].
 */
@Composable
fun rememberToolbarScrollVisibility(
    resetKey: Any? = Unit
): ToolbarScrollVisibilityState {
    val density = LocalDensity.current
    val hideThresholdPx = remember(density) { with(density) { 28.dp.toPx() } }
    val showThresholdPx = remember(density) { with(density) { 20.dp.toPx() } }
    val state = remember(hideThresholdPx, showThresholdPx) {
        ToolbarScrollVisibilityState(
            initialVisible = true,
            hideThresholdPx = hideThresholdPx,
            showThresholdPx = showThresholdPx
        )
    }
    LaunchedEffect(resetKey) {
        state.isVisible = true
    }
    return state
}
