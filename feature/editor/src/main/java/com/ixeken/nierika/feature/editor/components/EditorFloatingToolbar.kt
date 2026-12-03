package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.component.FloatingToolbarDefaults
import com.ixeken.nierika.core.designsystem.component.NavItemData
import com.ixeken.nierika.core.designsystem.component.NierikaExperimentalPillNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.model.EditorTool
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Modos de presentacion adaptativa para la barra principal de herramientas del editor.
 */
enum class EditorRailMode {
    BOTTOM_PILL,
    VERTICAL_FLOATING,
    VERTICAL_LABELED,
    VERTICAL_EXPANDED
}

private val VIDEO_TOOLS = listOf(
    EditorTool.EDIT,
    EditorTool.CROP,
    EditorTool.ADJUST,
    EditorTool.MARKUP
)

private val PHOTO_TOOLS = listOf(
    EditorTool.CROP,
    EditorTool.ADJUST,
    EditorTool.CANVAS,
    EditorTool.MARKUP
)

private fun EditorTool.shortcutKey(): String = when (this) {
    EditorTool.EDIT -> "E"
    EditorTool.CROP -> "C"
    EditorTool.ADJUST -> "A"
    EditorTool.CANVAS -> "L"
    EditorTool.MARKUP -> "M"
}

/**
 * Barra principal adaptativa del editor reutilizando una sola definicion de destinos para
 * telefono vertical, telefono horizontal y plegables, tablet y monitor de escritorio.
 * Replica en todos los rieles verticales el indicador deslizante en `drawBehind` y el scrubbing
 * tactil vertical entre pestanas con la misma respuesta fisica que `NierikaExperimentalPillNavBar`.
 */
@Composable
fun EditorFloatingToolbar(
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
    isVideo: Boolean,
    railMode: EditorRailMode = EditorRailMode.BOTTOM_PILL,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tools = if (isVideo) VIDEO_TOOLS else PHOTO_TOOLS

    when (railMode) {
        EditorRailMode.BOTTOM_PILL -> {
            val navItems = remember(isVideo, context) {
                tools.map { tool ->
                    NavItemData(
                        destination = tool,
                        label = context.getString(tool.titleResId),
                        icon = tool.icon
                    )
                }
            }

            Box(
                modifier = modifier
                    .navigationBarsPadding()
                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.inlineGap),
                contentAlignment = Alignment.Center
            ) {
                NierikaExperimentalPillNavBar(
                    items = navItems,
                    selectedDestination = activeTool,
                    onItemSelect = { next ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectTool(next)
                    },
                    showSearchButton = false,
                    backgroundColor = tokens.colors.surfaceContainerHigh,
                    indicatorColor = tokens.colors.primary,
                    selectedContentColor = tokens.colors.onPrimary,
                    unselectedContentColor = tokens.colors.onSurfaceVariant
                )
            }
        }

        EditorRailMode.VERTICAL_FLOATING -> {
            EditorVerticalScrubRail(
                tools = tools,
                activeTool = activeTool,
                onSelectTool = onSelectTool,
                containerShape = FloatingToolbarDefaults.ContainerShape,
                containerColor = tokens.colors.surfaceContainerHigh,
                tonalElevation = FloatingToolbarDefaults.TonalElevation,
                shadowElevation = FloatingToolbarDefaults.ShadowElevation,
                contentPadding = PaddingValues(6.dp),
                itemSpacing = 4.dp,
                indicatorCornerRestPercent = 50,
                indicatorCornerScrubPercent = 28,
                modifier = modifier.padding(start = tokens.spacing.elementGap, top = 4.dp, bottom = 4.dp)
            ) { tool, isHighlighted, contentColor, itemModifier, onClick ->
                val title = stringResource(tool.titleResId)
                val interactionSource = remember { MutableInteractionSource() }
                Box(modifier = itemModifier) {
                    NierikaPlainTooltipBox(tooltipText = title) {
                        Box(
                            modifier = Modifier
                                .size(tokens.button.minHeight)
                                .clip(tokens.shapes.pill)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(),
                                    role = Role.Tab,
                                    onClick = onClick
                                )
                                .semantics { selected = isHighlighted },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(tool.icon),
                                contentDescription = title,
                                tint = contentColor,
                                modifier = Modifier.size(editorTokens.iconSizeStandard)
                            )
                        }
                    }
                }
            }
        }

        EditorRailMode.VERTICAL_LABELED -> {
            EditorVerticalScrubRail(
                tools = tools,
                activeTool = activeTool,
                onSelectTool = onSelectTool,
                containerShape = tokens.shapes.large,
                containerColor = tokens.colors.surfaceContainerLow,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                contentPadding = PaddingValues(vertical = tokens.spacing.mediumGap, horizontal = 6.dp),
                itemSpacing = tokens.spacing.elementGap,
                indicatorCornerRestPercent = 28,
                indicatorCornerScrubPercent = 18,
                modifier = modifier.padding(
                    start = tokens.spacing.mediumGap,
                    top = tokens.spacing.elementGap,
                    bottom = tokens.spacing.elementGap
                ),
                columnModifier = Modifier.width(76.dp)
            ) { tool, isHighlighted, contentColor, itemModifier, onClick ->
                val title = stringResource(tool.titleResId)
                Column(
                    modifier = itemModifier
                        .fillMaxWidth()
                        .clip(tokens.shapes.medium)
                        .clickable(role = Role.Tab, onClick = onClick)
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .semantics { selected = isHighlighted },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(tool.icon),
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(editorTokens.iconSizeStandard)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        style = editorTokens.compactLabelStyle,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        EditorRailMode.VERTICAL_EXPANDED -> {
            EditorVerticalScrubRail(
                tools = tools,
                activeTool = activeTool,
                onSelectTool = onSelectTool,
                containerShape = tokens.shapes.large,
                containerColor = tokens.colors.surfaceContainerLow,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                contentPadding = PaddingValues(tokens.spacing.mediumGap),
                itemSpacing = tokens.spacing.inlineGap,
                indicatorCornerRestPercent = 50,
                indicatorCornerScrubPercent = 28,
                modifier = modifier.padding(
                    start = tokens.spacing.screenPadding,
                    top = tokens.spacing.elementGap,
                    bottom = tokens.spacing.elementGap
                ),
                columnModifier = Modifier.width(editorTokens.expandedRailWidth)
            ) { tool, isHighlighted, contentColor, itemModifier, onClick ->
                val title = stringResource(tool.titleResId)
                Row(
                    modifier = itemModifier
                        .fillMaxWidth()
                        .height(tokens.button.minHeight)
                        .clip(tokens.shapes.pill)
                        .clickable(role = Role.Tab, onClick = onClick)
                        .padding(horizontal = tokens.spacing.mediumGap)
                        .semantics { selected = isHighlighted },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                    ) {
                        Icon(
                            painter = painterResource(tool.icon),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(editorTokens.iconSizeStandard)
                        )
                        Text(
                            text = title,
                            style = tokens.typography.label,
                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = tool.shortcutKey(),
                        style = editorTokens.compactLabelStyle,
                        color = contentColor.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

/**
 * Riel vertical interactivo con indicador activo interpolado en `drawBehind` y gesto de arrastre
 * vertical continuo entre pestanas con pulsos hapticos, manteniendo paridad exacta con la pildora
 * horizontal de `NierikaExperimentalPillNavBar`.
 */
@Composable
private fun EditorVerticalScrubRail(
    tools: List<EditorTool>,
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
    containerShape: Shape,
    containerColor: Color,
    tonalElevation: Dp,
    shadowElevation: Dp,
    contentPadding: PaddingValues,
    itemSpacing: Dp,
    indicatorCornerRestPercent: Int,
    indicatorCornerScrubPercent: Int,
    modifier: Modifier = Modifier,
    columnModifier: Modifier = Modifier,
    itemContent: @Composable (
        tool: EditorTool,
        isHighlighted: Boolean,
        contentColor: Color,
        itemModifier: Modifier,
        onClick: () -> Unit
    ) -> Unit
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    val totalCount = tools.size
    val selectedIndex = remember(tools, activeTool) {
        tools.indexOf(activeTool).coerceAtLeast(0)
    }

    var scrubbedIndex by remember { mutableStateOf<Int?>(null) }
    val activeIndex = (scrubbedIndex ?: selectedIndex).coerceIn(0, (totalCount - 1).coerceAtLeast(0))

    val itemBounds = remember(totalCount) { IntArray(totalCount * 2) }
    val animatedIndex = remember { Animatable(selectedIndex.toFloat()) }
    val spatialSpec = motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(activeIndex) {
        animatedIndex.animateTo(activeIndex.toFloat(), spatialSpec)
    }

    val indicatorCornerPercent by animateIntAsState(
        targetValue = if (scrubbedIndex != null) indicatorCornerScrubPercent else indicatorCornerRestPercent,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "editorVerticalRailCorner"
    )

    val currentTools by rememberUpdatedState(tools)
    val currentActiveTool by rememberUpdatedState(activeTool)
    val currentOnSelectTool by rememberUpdatedState(onSelectTool)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val indicatorColor = tokens.colors.primary

    Surface(
        modifier = modifier,
        shape = containerShape,
        color = containerColor,
        contentColor = tokens.colors.onSurface,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation
    ) {
        Column(
            modifier = columnModifier
                .padding(contentPadding)
                .drawBehind {
                    if (totalCount > 0) {
                        val maxSegmentStart = (totalCount - 2).coerceAtLeast(0)
                        val lower = floor(animatedIndex.value).toInt().coerceIn(0, maxSegmentStart)
                        val upper = (lower + 1).coerceAtMost(totalCount - 1)
                        val fraction = if (upper > lower) animatedIndex.value - lower else 0f

                        val lowerTop = itemBounds[lower * 2].toFloat()
                        val lowerBottom = itemBounds[lower * 2 + 1].toFloat()
                        val upperTop = itemBounds[upper * 2].toFloat()
                        val upperBottom = itemBounds[upper * 2 + 1].toFloat()

                        val top = lowerTop + (upperTop - lowerTop) * fraction
                        val bottom = lowerBottom + (upperBottom - lowerBottom) * fraction
                        val height = bottom - top

                        if (height > 0f && size.width > 0f) {
                            val cornerPx = min(size.width, height) * (indicatorCornerPercent / 100f)
                            drawRoundRect(
                                color = indicatorColor,
                                topLeft = Offset(0f, top),
                                size = Size(size.width, height),
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )
                        }
                    }
                }
                .then(
                    if (totalCount > 1) {
                        Modifier.pointerInput(totalCount) {
                            fun resolveIndexAt(y: Float): Int {
                                for (i in 0 until totalCount) {
                                    val top = itemBounds[i * 2]
                                    val bottom = itemBounds[i * 2 + 1]
                                    if (bottom > top && y >= top && y <= bottom) {
                                        return i
                                    }
                                }
                                var closestIndex = 0
                                var minDistance = Float.MAX_VALUE
                                for (i in 0 until totalCount) {
                                    val top = itemBounds[i * 2]
                                    val bottom = itemBounds[i * 2 + 1]
                                    if (bottom > top) {
                                        val center = (top + bottom) * 0.5f
                                        val dist = abs(y - center)
                                        if (dist < minDistance) {
                                            minDistance = dist
                                            closestIndex = i
                                        }
                                    }
                                }
                                return closestIndex
                            }

                            detectVerticalDragGestures(
                                onDragStart = { startOffset ->
                                    val startIndex = resolveIndexAt(startOffset.y)
                                    scrubbedIndex = startIndex
                                    if (startIndex != currentSelectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    val committedIndex = scrubbedIndex
                                    scrubbedIndex = null
                                    if (committedIndex != null && committedIndex in currentTools.indices) {
                                        val targetTool = currentTools[committedIndex]
                                        if (targetTool != currentActiveTool) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnSelectTool(targetTool)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scrubbedIndex = null
                                },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val newIndex = resolveIndexAt(change.position.y)
                                    if (newIndex != scrubbedIndex) {
                                        scrubbedIndex = newIndex
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            tools.forEachIndexed { index, tool ->
                key(tool) {
                    val isHighlighted = index == activeIndex
                    val contentColor by animateColorAsState(
                        targetValue = if (isHighlighted) tokens.colors.onPrimary else tokens.colors.onSurfaceVariant,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "editorVerticalRailFg"
                    )
                    val placedModifier = Modifier.onPlaced { coords ->
                        val top = coords.positionInParent().y.roundToInt()
                        itemBounds[index * 2] = top
                        itemBounds[index * 2 + 1] = top + coords.size.height
                    }
                    itemContent(tool, isHighlighted, contentColor, placedModifier) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectTool(tool)
                    }
                }
            }
        }
    }
}
