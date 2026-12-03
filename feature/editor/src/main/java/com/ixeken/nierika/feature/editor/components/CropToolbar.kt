package com.ixeken.nierika.feature.editor.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.ixeken.nierika.core.designsystem.component.percentCornerSize
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.MicroRotationAxis
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.core.designsystem.util.nierikaContinuousAngle
import com.ixeken.nierika.feature.editor.model.CropAspectRatio

/**
 * Barra contextual de recorte Studio Canvas M3 Expressive sin boton Apply redundante.
 * Reutiliza [NierikaBackButton], [percentCornerSize] y [Grid] 1.fr de Compose 1.13.0 con
 * blancos tactiles de 48dp en todas las proporciones y registro unico en Undo al elegir ratio custom.
 */
@Composable
fun CropToolbar(
    selectedAspectRatio: CropAspectRatio,
    customAspectRatioPair: Pair<Float, Float>? = null,
    onSelectAspectRatio: (CropAspectRatio) -> Unit,
    onSelectCustomAspectRatio: (Pair<Float, Float>) -> Unit = {},
    onRotateClick: () -> Unit,
    onFlipHorizontalClick: () -> Unit,
    onFlipVerticalClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    var isPickingAspectRatio by remember { mutableStateOf(false) }
    var isCustomDialogVisible by remember { mutableStateOf(false) }

    BackHandler(enabled = isPickingAspectRatio) {
        isPickingAspectRatio = false
    }

    if (isCustomDialogVisible) {
        CustomAspectRatioDialog(
            initialPair = customAspectRatioPair,
            onDismiss = { isCustomDialogVisible = false },
            onConfirm = { pair ->
                isCustomDialogVisible = false
                // setCustomAspectRatio ya fija CropAspectRatio.OTHER en un solo paso de Undo
                onSelectCustomAspectRatio(pair)
            }
        )
    }

    NierikaHorizontalAnimatedContent(
        targetState = isPickingAspectRatio,
        isForward = { _, target -> target },
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        label = "cropToolbarPanelAnimation"
    ) { pickingRatio ->
        if (pickingRatio) {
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
                            isPickingAspectRatio = false
                        },
                        buttonSize = tokens.button.minHeight,
                        containerColor = tokens.colors.surfaceContainerHigh,
                        contentColor = tokens.colors.onSurface,
                        contentDescription = stringResource(R.string.tooltip_back)
                    )
                }

                Grid(
                    config = {
                        repeat(5) { column(1.fr) }
                        flow = GridFlow.Row
                        gap(tokens.spacing.inlineGap)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    CropAspectRatio.entries.forEach { ratio ->
                        key(ratio) {
                            val isSelected = selectedAspectRatio == ratio
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) tokens.colors.primary else tokens.colors.surfaceContainerHigh,
                                animationSpec = MaterialTheme.nierikaMotionScheme.fastEffectsSpec(),
                                label = "cropRatioTileBg"
                            )
                            val fgColor by animateColorAsState(
                                targetValue = if (isSelected) tokens.colors.onPrimary else tokens.colors.onSurface,
                                animationSpec = MaterialTheme.nierikaMotionScheme.fastEffectsSpec(),
                                label = "cropRatioTileFg"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(tokens.button.minHeight)
                                    .clip(if (isSelected) tokens.shapes.pill else tokens.shapes.medium)
                                    .clickable(role = Role.RadioButton) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (ratio == CropAspectRatio.OTHER) {
                                            isCustomDialogVisible = true
                                        } else {
                                            onSelectAspectRatio(ratio)
                                        }
                                    }
                                    .background(bgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(ratio.labelResId),
                                    style = editorTokens.compactLabelStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val isCustomOrLockedRatio = selectedAspectRatio != CropAspectRatio.FREE
            val ratioLabel = if (isCustomOrLockedRatio) {
                stringResource(selectedAspectRatio.labelResId)
            } else {
                stringResource(R.string.crop_action_ratio)
            }

            var rotateSteps by remember { mutableIntStateOf(0) }
            var flipHSteps by remember { mutableIntStateOf(0) }
            var flipVSteps by remember { mutableIntStateOf(0) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.spacing.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(editorTokens.connectedGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConnectedCropActionButton(
                    iconRes = NierikaIcons.RotateRight,
                    label = stringResource(R.string.crop_action_rotate_90),
                    contentDescriptionText = stringResource(R.string.action_rotate),
                    position = 0,
                    totalCount = 4,
                    isHighlighted = false,
                    iconModifier = Modifier.nierikaContinuousAngle(
                        stepCount = rotateSteps,
                        stepDegrees = 90f,
                        axis = MicroRotationAxis.Z
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        rotateSteps++
                        onRotateClick()
                    },
                    modifier = Modifier.weight(1f)
                )

                ConnectedCropActionButton(
                    iconRes = NierikaIcons.Flip,
                    label = stringResource(R.string.crop_action_flip_h),
                    contentDescriptionText = stringResource(R.string.action_flip_horizontal),
                    position = 1,
                    totalCount = 4,
                    isHighlighted = false,
                    iconModifier = Modifier.nierikaContinuousAngle(
                        stepCount = flipHSteps,
                        stepDegrees = 180f,
                        axis = MicroRotationAxis.Y
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        flipHSteps++
                        onFlipHorizontalClick()
                    },
                    modifier = Modifier.weight(1f)
                )

                ConnectedCropActionButton(
                    iconRes = NierikaIcons.SwapVert,
                    label = stringResource(R.string.crop_action_flip_v),
                    contentDescriptionText = stringResource(R.string.action_flip_vertical),
                    position = 2,
                    totalCount = 4,
                    isHighlighted = false,
                    iconModifier = Modifier.nierikaContinuousAngle(
                        stepCount = flipVSteps,
                        stepDegrees = 180f,
                        axis = MicroRotationAxis.X
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        flipVSteps++
                        onFlipVerticalClick()
                    },
                    modifier = Modifier.weight(1f)
                )

                ConnectedCropActionButton(
                    iconRes = NierikaIcons.AspectRatio,
                    label = ratioLabel,
                    contentDescriptionText = stringResource(R.string.crop_action_ratio),
                    position = 3,
                    totalCount = 4,
                    isHighlighted = isCustomOrLockedRatio,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isPickingAspectRatio = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ConnectedCropActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    contentDescriptionText: String,
    position: Int,
    totalCount: Int,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val outerPercentState = animateIntAsState(
        targetValue = if (isPressed) 32 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "cropOuterCorner"
    )
    val innerPercentState = animateIntAsState(
        targetValue = if (isPressed) 10 else 18,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "cropInnerCorner"
    )
    val shape = remember(position, totalCount, outerPercentState, innerPercentState) {
        val outer = percentCornerSize(outerPercentState)
        val inner = percentCornerSize(innerPercentState)
        when (position) {
            0 -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
            totalCount - 1 -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
            else -> RoundedCornerShape(inner)
        }
    }

    val containerColor: Color = if (isHighlighted) tokens.colors.primaryContainer else tokens.colors.surfaceContainerHigh
    val contentColor: Color = if (isHighlighted) tokens.colors.onPrimaryContainer else tokens.colors.onSurface

    Box(modifier = modifier) {
        NierikaPlainTooltipBox(tooltipText = contentDescriptionText) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = tokens.button.minHeight)
                    .height(editorTokens.actionTileHeight)
                    .clip(shape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onClick
                    )
                    .background(containerColor)
                    .padding(horizontal = tokens.spacing.inlineGap),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .size(editorTokens.iconSizeCompact)
                            .then(iconModifier)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = editorTokens.compactLabelStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
