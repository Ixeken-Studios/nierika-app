package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.feature.editor.model.CanvasBackgroundMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameFinish
import com.ixeken.nierika.feature.editor.model.DeviceFrameFitMode
import com.ixeken.nierika.feature.editor.model.DeviceFrameOrientation
import com.ixeken.nierika.feature.editor.model.DeviceFrameType
import com.ixeken.nierika.feature.editor.model.resolveDeviceFrameColors
import kotlin.math.roundToInt

internal enum class CanvasSubOption(val labelResId: Int, val iconRes: Int) {
    DEVICE(R.string.canvas_tab_device, NierikaIcons.Smartphone),
    AXIS_X(R.string.canvas_tab_x, NierikaIcons.SwapHoriz),
    AXIS_Y(R.string.canvas_tab_y, NierikaIcons.SwapVert),
    BACKDROP(R.string.canvas_tab_backdrop, NierikaIcons.FormatColorFill)
}

/**
 * Paleta de colores predeterminados para el fondo solido del lienzo extendido.
 */
internal val solidColorPalette = listOf(
    Color.Black,
    Color.White,
    Color(0xFF1E1E1E),
    Color(0xFFF5F5F5),
    Color(0xFF2C3E50),
    Color(0xFF8E44AD),
    Color(0xFF27AE60),
    Color(0xFFD35400),
    Color(0xFFC0392B)
)

/**
 * Panel inline Studio Canvas M3E para marcos de dispositivo estilo Pixel, expansion de lienzo
 * por ejes y seleccion de fondo transparente, desenfoque o color solido.
 */
@Composable
fun CanvasExpansionToolbar(
    paddingX: Float,
    paddingY: Float,
    bgMode: CanvasBackgroundMode,
    blurRadius: Float,
    selectedSolidColor: Color,
    deviceFrameType: DeviceFrameType,
    deviceFrameOrientation: DeviceFrameOrientation,
    deviceFrameFitMode: DeviceFrameFitMode,
    deviceFrameFinish: DeviceFrameFinish,
    onPaddingXChange: (Float) -> Unit,
    onPaddingYChange: (Float) -> Unit,
    onSelectBgMode: (CanvasBackgroundMode) -> Unit,
    onBlurRadiusChange: (Float) -> Unit,
    onSolidColorChange: (Color) -> Unit,
    onSelectDeviceFrameType: (DeviceFrameType) -> Unit,
    onToggleDeviceOrientation: () -> Unit,
    onToggleDeviceFitMode: () -> Unit,
    onSelectDeviceFinish: (DeviceFrameFinish) -> Unit,
    onGestureStart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current
    var activeSubOption by remember { mutableStateOf(CanvasSubOption.DEVICE) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spacing.screenPadding, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NierikaConnectedButtonGroup(
            items = CanvasSubOption.entries,
            selectedItem = activeSubOption,
            onItemSelected = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                activeSubOption = next
            },
            labelProvider = { option -> context.getString(option.labelResId) },
            iconProvider = { option -> option.iconRes },
            unselectedContainerColor = tokens.colors.surfaceContainerHigh,
            unselectedContentColor = tokens.colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(tokens.spacing.elementGap))

        NierikaHorizontalAnimatedContent(
            targetState = activeSubOption,
            isForward = { initial, target -> target.ordinal >= initial.ordinal },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
            label = "canvasInlineControl"
        ) { option ->
            when (option) {
                CanvasSubOption.DEVICE -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DeviceFrameTypeRow(
                            selectedType = deviceFrameType,
                            onSelectType = onSelectDeviceFrameType
                        )
                        AnimatedVisibility(
                            visible = deviceFrameType != DeviceFrameType.NONE,
                            enter = expandVertically(motionScheme.fastSpatialSpec()),
                            exit = shrinkVertically(motionScheme.fastEffectsSpec())
                        ) {
                            DeviceFrameOptionsRow(
                                orientation = deviceFrameOrientation,
                                fitMode = deviceFrameFitMode,
                                finish = deviceFrameFinish,
                                onToggleOrientation = onToggleDeviceOrientation,
                                onToggleFitMode = onToggleDeviceFitMode,
                                onSelectFinish = onSelectDeviceFinish,
                                modifier = Modifier.padding(top = tokens.spacing.elementGap)
                            )
                        }
                    }
                }

                CanvasSubOption.AXIS_X -> {
                    EditorExpressiveSlider(
                        label = stringResource(R.string.canvas_axis_x),
                        formattedValue = "${(paddingX * 100).roundToInt()}%",
                        value = paddingX,
                        onValueChange = onPaddingXChange,
                        valueRange = 0f..1f,
                        onGestureStart = onGestureStart,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                CanvasSubOption.AXIS_Y -> {
                    EditorExpressiveSlider(
                        label = stringResource(R.string.canvas_axis_y),
                        formattedValue = "${(paddingY * 100).roundToInt()}%",
                        value = paddingY,
                        onValueChange = onPaddingYChange,
                        valueRange = 0f..1f,
                        onGestureStart = onGestureStart,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                CanvasSubOption.BACKDROP -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CanvasBackdropSelectorRow(
                            selectedMode = bgMode,
                            onSelectMode = onSelectBgMode
                        )
                        NierikaHorizontalAnimatedContent(
                            targetState = bgMode,
                            isForward = { initial, target -> target.ordinal >= initial.ordinal },
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (bgMode == CanvasBackgroundMode.NONE) 0.dp else tokens.spacing.elementGap),
                            label = "canvasBackdropDetail"
                        ) { mode ->
                            when (mode) {
                                CanvasBackgroundMode.NONE -> Spacer(modifier = Modifier.height(0.dp))
                                CanvasBackgroundMode.BLUR -> {
                                    EditorExpressiveSlider(
                                        label = stringResource(R.string.canvas_blur_radius),
                                        formattedValue = "${blurRadius.roundToInt()} px",
                                        value = blurRadius,
                                        onValueChange = onBlurRadiusChange,
                                        valueRange = 1f..50f,
                                        onGestureStart = onGestureStart,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                CanvasBackgroundMode.SOLID -> {
                                    CanvasSolidColorRow(
                                        selectedSolidColor = selectedSolidColor,
                                        onSolidColorChange = onSolidColorChange
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeviceFrameTypeRow(
    selectedType: DeviceFrameType,
    onSelectType: (DeviceFrameType) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    NierikaConnectedButtonGroup(
        items = DeviceFrameType.entries,
        selectedItem = selectedType,
        onItemSelected = { next ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSelectType(next)
        },
        labelProvider = { type -> context.getString(type.labelResId) },
        iconProvider = { type ->
            when (type) {
                DeviceFrameType.NONE -> NierikaIcons.Block
                DeviceFrameType.PIXEL_PHONE -> NierikaIcons.Smartphone
                DeviceFrameType.PIXEL_FOLD -> NierikaIcons.ViewCarousel
            }
        },
        unselectedContainerColor = tokens.colors.surfaceContainerHigh,
        unselectedContentColor = tokens.colors.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
internal fun DeviceFrameOptionsRow(
    orientation: DeviceFrameOrientation,
    fitMode: DeviceFrameFitMode,
    finish: DeviceFrameFinish,
    onToggleOrientation: () -> Unit,
    onToggleFitMode: () -> Unit,
    onSelectFinish: (DeviceFrameFinish) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactFrameTogglePill(
            iconRes = NierikaIcons.ScreenRotation,
            label = stringResource(orientation.labelResId),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleOrientation()
            }
        )
        CompactFrameTogglePill(
            iconRes = if (fitMode == DeviceFrameFitMode.FIT) NierikaIcons.FitScreen else NierikaIcons.AspectRatio,
            label = stringResource(fitMode.labelResId),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleFitMode()
            }
        )
        DeviceFrameFinish.entries.forEach { item ->
            key(item) {
                val swatchColor = resolveDeviceFrameColors(item).swatchPreviewColor
                CanvasCircleSwatch(
                    color = swatchColor,
                    isSelected = finish == item,
                    contentDescription = stringResource(item.labelResId),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectFinish(item)
                    }
                )
            }
        }
    }
}

@Composable
internal fun CanvasBackdropSelectorRow(
    selectedMode: CanvasBackgroundMode,
    onSelectMode: (CanvasBackgroundMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    NierikaConnectedButtonGroup(
        items = CanvasBackgroundMode.entries,
        selectedItem = selectedMode,
        onItemSelected = { mode ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSelectMode(mode)
        },
        labelProvider = { mode ->
            val res = when (mode) {
                CanvasBackgroundMode.NONE -> R.string.canvas_bg_none
                CanvasBackgroundMode.BLUR -> R.string.canvas_bg_blur
                CanvasBackgroundMode.SOLID -> R.string.canvas_bg_solid
            }
            context.getString(res)
        },
        iconProvider = { mode ->
            when (mode) {
                CanvasBackgroundMode.NONE -> NierikaIcons.Block
                CanvasBackgroundMode.BLUR -> NierikaIcons.LensBlur
                CanvasBackgroundMode.SOLID -> NierikaIcons.FormatColorFill
            }
        },
        unselectedContainerColor = tokens.colors.surfaceContainerHigh,
        unselectedContentColor = tokens.colors.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
internal fun CanvasSolidColorRow(
    selectedSolidColor: Color,
    onSolidColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(tokens.button.minHeight)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(tokens.editor.connectedGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        solidColorPalette.forEach { color ->
            key(color.value) {
                CanvasCircleSwatch(
                    color = color,
                    isSelected = selectedSolidColor == color,
                    contentDescription = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSolidColorChange(color)
                    }
                )
            }
        }
    }
}

@Composable
private fun CompactFrameTogglePill(
    iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    val tokens = MaterialTheme.tokens
    Row(
        modifier = Modifier
            .height(tokens.editor.sliderTrackHeight)
            .clip(tokens.shapes.pill)
            .clickable(role = Role.Button, onClick = onClick)
            .background(tokens.colors.secondaryContainer)
            .padding(horizontal = tokens.spacing.elementGap),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = tokens.colors.onSecondaryContainer,
            modifier = Modifier.size(tokens.editor.iconSizeCompact)
        )
        Text(
            text = label,
            style = tokens.editor.compactLabelStyle,
            fontWeight = FontWeight.SemiBold,
            color = tokens.colors.onSecondaryContainer,
            maxLines = 1
        )
    }
}

@Composable
internal fun CanvasCircleSwatch(
    color: Color,
    isSelected: Boolean,
    contentDescription: String?,
    onClick: () -> Unit
) {
    val tokens = MaterialTheme.tokens
    val tickColor = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = Modifier
            .size(tokens.button.minHeight)
            .clip(tokens.shapes.pill)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) tokens.editor.swatchSelectedSize else tokens.editor.swatchSize)
                .clip(tokens.shapes.pill)
                .background(color)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) tokens.editor.swatchSelectedBorder else tokens.editor.swatchBorder,
                    shape = tokens.shapes.pill
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(NierikaIcons.Check),
                    contentDescription = contentDescription,
                    tint = tickColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
