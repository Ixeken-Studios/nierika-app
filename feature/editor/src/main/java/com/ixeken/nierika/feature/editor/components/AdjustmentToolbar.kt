package com.ixeken.nierika.feature.editor.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaBackButton
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Parametros tecnicos de ajuste de color soportados por el editor.
 */
enum class AdjustmentOption(
    val titleResId: Int,
    @param:DrawableRes val icon: Int,
    val defaultValue: Float,
    val valueRange: ClosedFloatingPointRange<Float>
) {
    BRIGHTNESS(R.string.adjust_brightness, NierikaIcons.Brightness6, 0f, -1f..1f),
    CONTRAST(R.string.adjust_contrast, NierikaIcons.Contrast, 1f, 0.2f..2f),
    SATURATION(R.string.adjust_saturation, NierikaIcons.WaterDrop, 1f, 0f..2f),
    HIGHLIGHTS(R.string.adjust_highlights, NierikaIcons.Flare, 0f, -1f..1f),
    SHADOWS(R.string.adjust_shadows, NierikaIcons.Tonality, 0f, -1f..1f),
    TEMPERATURE(R.string.adjust_temperature, NierikaIcons.DeviceThermostat, 0f, -1f..1f)
}

/**
 * Panel inline Studio Canvas M3E para ajustes de color sin desplazamiento horizontal.
 * Emplea [Grid] 3x2 con pistas `1.fr` de Compose 1.13.0, [NierikaBackButton] y tokens `tokens.editor`.
 */
@Composable
fun AdjustmentToolbar(
    brightness: Float,
    contrast: Float,
    saturation: Float,
    highlights: Float,
    shadows: Float,
    temperature: Float,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onHighlightsChange: (Float) -> Unit,
    onShadowsChange: (Float) -> Unit,
    onTemperatureChange: (Float) -> Unit,
    onGestureStart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    var selectedOption by remember { mutableStateOf<AdjustmentOption?>(null) }

    BackHandler(enabled = selectedOption != null) {
        selectedOption = null
    }

    NierikaHorizontalAnimatedContent(
        targetState = selectedOption,
        isForward = { _, target -> target != null },
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        label = "adjustmentInlineAnimation"
    ) { option ->
        when (option) {
            null -> {
                Grid(
                    config = {
                        repeat(3) { column(1.fr) }
                        flow = GridFlow.Row
                        gap(6.dp)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.spacing.screenPadding)
                ) {
                    AdjustmentOption.entries.forEach { item ->
                        key(item) {
                            val currentValue = adjustmentValueFor(
                                option = item,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation,
                                highlights = highlights,
                                shadows = shadows,
                                temperature = temperature
                            )
                            val deltaPercent = ((currentValue - item.defaultValue) * 100f).roundToInt()
                            val isModified = abs(currentValue - item.defaultValue) > 0.01f
                            val containerColor by animateColorAsState(
                                targetValue = if (isModified) tokens.colors.primaryContainer else tokens.colors.surfaceContainerHigh,
                                animationSpec = MaterialTheme.nierikaMotionScheme.fastEffectsSpec(),
                                label = "adjustGridCellBg"
                            )
                            val contentColor = if (isModified) tokens.colors.onPrimaryContainer else tokens.colors.onSurface

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = tokens.button.minHeight)
                                    .height(editorTokens.actionTileHeight)
                                    .clip(tokens.shapes.medium)
                                    .clickable(role = Role.Button) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedOption = item
                                    }
                                    .background(containerColor)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(item.icon),
                                            contentDescription = null,
                                            tint = contentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (isModified) {
                                            Text(
                                                text = if (deltaPercent > 0) "+$deltaPercent" else deltaPercent.toString(),
                                                style = editorTokens.compactLabelStyle.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.colors.primary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(item.titleResId),
                                        style = editorTokens.compactLabelStyle,
                                        fontWeight = if (isModified) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val currentValue = adjustmentValueFor(
                    option = option,
                    brightness = brightness,
                    contrast = contrast,
                    saturation = saturation,
                    highlights = highlights,
                    shadows = shadows,
                    temperature = temperature
                )
                val deltaPercent = ((currentValue - option.defaultValue) * 100f).roundToInt()
                val formatted = if (deltaPercent > 0) "+$deltaPercent" else deltaPercent.toString()

                val onValueChangeCallback: (Float) -> Unit = { value ->
                    when (option) {
                        AdjustmentOption.BRIGHTNESS -> onBrightnessChange(value)
                        AdjustmentOption.CONTRAST -> onContrastChange(value)
                        AdjustmentOption.SATURATION -> onSaturationChange(value)
                        AdjustmentOption.HIGHLIGHTS -> onHighlightsChange(value)
                        AdjustmentOption.SHADOWS -> onShadowsChange(value)
                        AdjustmentOption.TEMPERATURE -> onTemperatureChange(value)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.spacing.screenPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_back)) {
                        NierikaBackButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedOption = null
                            },
                            buttonSize = tokens.button.minHeight,
                            containerColor = tokens.colors.surfaceContainerHigh,
                            contentColor = tokens.colors.onSurface,
                            contentDescription = stringResource(R.string.tooltip_back)
                        )
                    }

                    EditorExpressiveSlider(
                        label = stringResource(option.titleResId),
                        formattedValue = formatted,
                        value = currentValue,
                        onValueChange = onValueChangeCallback,
                        valueRange = option.valueRange,
                        originValue = option.defaultValue,
                        isCentered = true,
                        onGestureStart = onGestureStart,
                        modifier = Modifier.weight(1f)
                    )

                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_reset_adjustment)) {
                        Box(
                            modifier = Modifier
                                .size(tokens.button.minHeight)
                                .clip(tokens.shapes.pill)
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onGestureStart()
                                    onValueChangeCallback(option.defaultValue)
                                }
                                .background(tokens.colors.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.RestartAlt),
                                contentDescription = stringResource(R.string.tooltip_reset_adjustment),
                                tint = tokens.colors.onSurfaceVariant,
                                modifier = Modifier.size(editorTokens.iconSizeStandard)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun adjustmentValueFor(
    option: AdjustmentOption,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    highlights: Float,
    shadows: Float,
    temperature: Float
): Float = when (option) {
    AdjustmentOption.BRIGHTNESS -> brightness
    AdjustmentOption.CONTRAST -> contrast
    AdjustmentOption.SATURATION -> saturation
    AdjustmentOption.HIGHLIGHTS -> highlights
    AdjustmentOption.SHADOWS -> shadows
    AdjustmentOption.TEMPERATURE -> temperature
}
