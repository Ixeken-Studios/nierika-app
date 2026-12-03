package com.ixeken.nierika.feature.editor.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaBackButton
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.percentCornerSize
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import kotlin.math.roundToInt

private enum class DrawDockSubPanel {
    MAIN,
    COLORS,
    SIZE
}

private data class DrawModeOption(
    val mode: DrawBrushMode,
    @param:DrawableRes val iconRes: Int,
    val tooltipResId: Int,
    val isDestructive: Boolean
)

/**
 * Paleta de colores de alta visibilidad para dibujo a mano alzada aislada del tema.
 */
internal val drawColorPalette = listOf(
    Color.Black,
    Color(0xFFE53935),
    Color(0xFFFDD835),
    Color(0xFF43A047),
    Color(0xFF1E88E5),
    Color(0xFFE91E63),
    Color.White
)

/**
 * Barra Material 3 Expressive de dibujo a mano alzada sin desplazamiento horizontal.
 * Reutiliza [NierikaBackButton], [percentCornerSize] y tokens de Nivel 3 `tokens.editor`
 * con blancos tactiles estrictos de 48dp en modos y muestras de color.
 */
@Composable
fun DrawingToolbar(
    brushMode: DrawBrushMode,
    strokeWidth: Float,
    selectedColor: Color,
    isVideo: Boolean,
    onSelectBrushMode: (DrawBrushMode) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onSelectColor: (Color) -> Unit,
    onGestureStart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    var activeSubPanel by remember { mutableStateOf(DrawDockSubPanel.MAIN) }

    val activeMode = if (isVideo && brushMode == DrawBrushMode.PIXELATE) DrawBrushMode.PEN else brushMode
    val brushModes = remember(isVideo) {
        buildList {
            add(DrawModeOption(DrawBrushMode.PEN, NierikaIcons.Brush, R.string.draw_tool_brush, false))
            if (!isVideo) {
                add(DrawModeOption(DrawBrushMode.PIXELATE, NierikaIcons.BlurOn, R.string.draw_tool_pixelate, false))
            }
            add(DrawModeOption(DrawBrushMode.ERASER, NierikaIcons.AutoFixHigh, R.string.draw_tool_eraser, true))
        }
    }

    BackHandler(enabled = activeSubPanel != DrawDockSubPanel.MAIN) {
        activeSubPanel = DrawDockSubPanel.MAIN
    }

    NierikaHorizontalAnimatedContent(
        targetState = activeSubPanel,
        isForward = { _, target -> target != DrawDockSubPanel.MAIN },
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spacing.screenPadding),
        label = "drawDockPanelAnimation"
    ) { subPanel ->
        when (subPanel) {
            DrawDockSubPanel.MAIN -> {
                val dotPreviewDp by animateDpAsState(
                    targetValue = (5f + ((strokeWidth - 4f) / 36f) * 10f).dp,
                    animationSpec = MaterialTheme.nierikaMotionScheme.fastSpatialSpec(),
                    label = "brushTriggerDotSize"
                )
                val dotFractionColor = if (activeMode == DrawBrushMode.PIXELATE) {
                    tokens.colors.onSurfaceVariant.copy(alpha = 0.42f)
                } else {
                    selectedColor
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(editorTokens.connectedGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        brushModes.forEachIndexed { index, modeOption ->
                            key(modeOption.mode) {
                                ConnectedDrawModeButton(
                                    iconRes = modeOption.iconRes,
                                    tooltipText = stringResource(modeOption.tooltipResId),
                                    position = index,
                                    totalCount = brushModes.size,
                                    isSelected = activeMode == modeOption.mode,
                                    isDestructive = modeOption.isDestructive,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSelectBrushMode(modeOption.mode)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(editorTokens.connectedGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(tokens.button.minHeight)
                                .clip(editorTokens.connectedLeadingShape)
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    activeSubPanel = DrawDockSubPanel.COLORS
                                }
                                .background(tokens.colors.surfaceContainerHigh)
                                .padding(horizontal = tokens.spacing.elementGap),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(editorTokens.iconSizeCompact)
                                        .clip(tokens.shapes.pill)
                                        .background(dotFractionColor)
                                        .border(1.5.dp, tokens.colors.primary, tokens.shapes.pill)
                                )
                                Text(
                                    text = stringResource(R.string.markup_color),
                                    style = editorTokens.compactLabelStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeMode == DrawBrushMode.PIXELATE) {
                                        tokens.colors.onSurfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        tokens.colors.onSurface
                                    },
                                    maxLines = 1
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(tokens.button.minHeight)
                                .clip(editorTokens.connectedTrailingShape)
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    activeSubPanel = DrawDockSubPanel.SIZE
                                }
                                .background(tokens.colors.surfaceContainerHigh)
                                .padding(horizontal = tokens.spacing.elementGap),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(dotPreviewDp)
                                        .clip(tokens.shapes.pill)
                                        .background(tokens.colors.onSurface)
                                )
                                Text(
                                    text = "${strokeWidth.roundToInt()}px",
                                    style = editorTokens.compactLabelStyle.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.colors.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            DrawDockSubPanel.COLORS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_back)) {
                        NierikaBackButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                activeSubPanel = DrawDockSubPanel.MAIN
                            },
                            buttonSize = tokens.button.minHeight,
                            containerColor = tokens.colors.surfaceContainerHigh,
                            contentColor = tokens.colors.onSurface,
                            contentDescription = stringResource(R.string.tooltip_back)
                        )
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        drawColorPalette.forEach { color ->
                            key(color.value) {
                                val isSelected = selectedColor == color
                                val cornerPercentState = animateIntAsState(
                                    targetValue = if (isSelected) 28 else 50,
                                    animationSpec = MaterialTheme.nierikaMotionScheme.fastSpatialSpec(),
                                    label = "swatchCornerMorph"
                                )
                                val swatchShape = remember(cornerPercentState) {
                                    RoundedCornerShape(percentCornerSize(cornerPercentState))
                                }
                                val borderColor = if (isSelected) {
                                    tokens.colors.primary
                                } else {
                                    tokens.colors.outlineVariant
                                }
                                val tickColor = if (color.luminance() > 0.5f) Color.Black else Color.White

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(tokens.button.minHeight)
                                        .clip(swatchShape)
                                        .clickable(role = Role.RadioButton) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSelectColor(color)
                                        }
                                        .background(color)
                                        .border(if (isSelected) 2.5.dp else 1.dp, borderColor, swatchShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            painter = painterResource(NierikaIcons.Check),
                                            contentDescription = null,
                                            tint = tickColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DrawDockSubPanel.SIZE -> {
                val livePreviewDp by animateDpAsState(
                    targetValue = (6f + ((strokeWidth - 4f) / 36f) * 18f).dp,
                    animationSpec = MaterialTheme.nierikaMotionScheme.fastSpatialSpec(),
                    label = "liveBrushPreviewDp"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_back)) {
                        NierikaBackButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                activeSubPanel = DrawDockSubPanel.MAIN
                            },
                            buttonSize = tokens.button.minHeight,
                            containerColor = tokens.colors.surfaceContainerHigh,
                            contentColor = tokens.colors.onSurface,
                            contentDescription = stringResource(R.string.tooltip_back)
                        )
                    }

                    EditorExpressiveSlider(
                        label = stringResource(R.string.draw_stroke_width),
                        formattedValue = "${strokeWidth.roundToInt()} px",
                        value = strokeWidth,
                        onValueChange = onStrokeWidthChange,
                        valueRange = 4f..40f,
                        onGestureStart = onGestureStart,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .size(tokens.button.minHeight)
                            .clip(tokens.shapes.pill)
                            .background(tokens.colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(livePreviewDp)
                                .clip(tokens.shapes.pill)
                                .background(
                                    if (activeMode == DrawBrushMode.ERASER) {
                                        tokens.colors.onSurfaceVariant
                                    } else {
                                        selectedColor
                                    }
                                )
                                .border(1.dp, tokens.colors.outlineVariant, tokens.shapes.pill)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectedDrawModeButton(
    @DrawableRes iconRes: Int,
    tooltipText: String,
    position: Int,
    totalCount: Int,
    isSelected: Boolean,
    isDestructive: Boolean,
    onClick: () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val outerPercentState = animateIntAsState(
        targetValue = 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "drawModeOuterCorner"
    )
    val innerPercentState = animateIntAsState(
        targetValue = if (isSelected) 50 else 18,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "drawModeInnerCorner"
    )
    val shape = remember(position, totalCount, outerPercentState, innerPercentState) {
        val outer = percentCornerSize(outerPercentState)
        val inner = percentCornerSize(innerPercentState)
        when {
            totalCount == 1 -> RoundedCornerShape(outer)
            position == 0 -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
            position == totalCount - 1 -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
            else -> RoundedCornerShape(inner)
        }
    }

    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected && isDestructive -> tokens.colors.errorContainer
            isSelected -> tokens.colors.primaryContainer
            else -> tokens.colors.surfaceContainerHigh
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "drawModeBg"
    )
    val tintColor by animateColorAsState(
        targetValue = when {
            isSelected && isDestructive -> tokens.colors.onErrorContainer
            isSelected -> tokens.colors.onPrimaryContainer
            else -> tokens.colors.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "drawModeTint"
    )

    NierikaPlainTooltipBox(tooltipText = tooltipText) {
        Box(
            modifier = Modifier
                .width(tokens.button.minHeight)
                .defaultMinSize(minHeight = tokens.button.minHeight)
                .height(tokens.button.minHeight)
                .clip(shape)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .background(containerColor)
                .semantics { selected = isSelected },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = tooltipText,
                tint = tintColor,
                modifier = Modifier.size(tokens.editor.iconSizeStandard)
            )
        }
    }
}
