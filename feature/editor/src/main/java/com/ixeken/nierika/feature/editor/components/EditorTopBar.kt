package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaLoadingIndicator
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.percentCornerSize
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation

/**
 * Barra superior flotante Studio Canvas M3 Expressive del editor multimedia.
 * Reutiliza [percentCornerSize] de `core:designsystem` y expone dentro del `SplitButtonLayout`
 * de Guardar las acciones secundarias contextuales: Exportar como GIF, Guardar fotograma y Restablecer.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditorTopBar(
    isVideo: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    hasUnsavedChanges: Boolean,
    isComparingOriginal: Boolean,
    isBusy: Boolean,
    onCloseClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onCompareChange: (Boolean) -> Unit,
    onResetClick: () -> Unit,
    onSaveClick: () -> Unit,
    onExportGifClick: () -> Unit = {},
    onCaptureFrameClick: () -> Unit = {},
    isCompactHeight: Boolean = false,
    centerStatusProvider: (() -> String)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    var isSaveMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .displayCutoutPadding()
            .padding(
                horizontal = tokens.spacing.screenPadding,
                vertical = if (isCompactHeight) 4.dp else 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
    ) {
        EditorTopMorphIconButton(
            iconRes = NierikaIcons.Close,
            contentDescriptionText = stringResource(R.string.action_back),
            isLeading = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCloseClick()
            }
        )

        var undoTrigger by remember { mutableIntStateOf(0) }
        var redoTrigger by remember { mutableIntStateOf(0) }
        AnimatedVisibility(
            visible = canUndo || canRedo,
            enter = expandHorizontally(motionScheme.fastSpatialSpec()) + scaleIn(motionScheme.fastSpatialSpec()),
            exit = shrinkHorizontally(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.fastEffectsSpec()),
            modifier = Modifier.clipToBounds()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(editorTokens.connectedGap)
            ) {
                NierikaPlainTooltipBox(tooltipText = stringResource(R.string.draw_action_undo)) {
                    EditorTopMorphIconButton(
                        iconRes = NierikaIcons.Undo,
                        contentDescriptionText = stringResource(R.string.draw_action_undo),
                        enabled = canUndo,
                        isLeading = true,
                        iconModifier = Modifier.nierikaImpulseRotation(trigger = undoTrigger, kickDegrees = -24f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            undoTrigger++
                            onUndoClick()
                        }
                    )
                }

                NierikaPlainTooltipBox(tooltipText = stringResource(R.string.draw_action_redo)) {
                    EditorTopMorphIconButton(
                        iconRes = NierikaIcons.Redo,
                        contentDescriptionText = stringResource(R.string.draw_action_redo),
                        enabled = canRedo,
                        isLeading = false,
                        iconModifier = Modifier.nierikaImpulseRotation(trigger = redoTrigger, kickDegrees = 24f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            redoTrigger++
                            onRedoClick()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (centerStatusProvider != null) {
            EditorTopBarStatusLabel(provider = centerStatusProvider)
            Spacer(modifier = Modifier.weight(1f))
        }

        AnimatedVisibility(
            visible = hasUnsavedChanges,
            enter = expandHorizontally(motionScheme.fastSpatialSpec()) + scaleIn(motionScheme.fastSpatialSpec()),
            exit = shrinkHorizontally(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.fastEffectsSpec()),
            modifier = Modifier.clipToBounds()
        ) {
            val compareLabel = stringResource(R.string.editor_action_compare)
            NierikaPlainTooltipBox(tooltipText = compareLabel) {
                Box(
                    modifier = Modifier
                        .size(tokens.button.minHeight)
                        .clip(tokens.shapes.pill)
                        .background(
                            if (isComparingOriginal) tokens.colors.primaryContainer
                            else tokens.colors.surfaceContainerHigh
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = compareLabel
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCompareChange(true)
                                waitForUpOrCancellation()
                                onCompareChange(false)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val compareScale by animateFloatAsState(
                        targetValue = if (isComparingOriginal) 0.88f else 1f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "editorCompareScale"
                    )
                    Icon(
                        painter = painterResource(NierikaIcons.Compare),
                        contentDescription = compareLabel,
                        tint = if (isComparingOriginal) tokens.colors.onPrimaryContainer else tokens.colors.onSurface,
                        modifier = Modifier
                            .size(editorTokens.iconSizeStandard)
                            .graphicsLayer {
                                scaleX = compareScale
                                scaleY = compareScale
                            }
                    )
                }
            }
        }

        Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveClick()
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.colors.primary,
                            contentColor = tokens.colors.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(tokens.button.minHeight)
                    ) {
                        if (isBusy) {
                            NierikaLoadingIndicator(
                                size = editorTokens.iconSizeStandard,
                                color = tokens.colors.onPrimary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.action_save),
                                style = tokens.typography.label,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                        checked = isSaveMenuExpanded,
                        onCheckedChange = { expanded ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isSaveMenuExpanded = expanded
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.colors.primary,
                            contentColor = tokens.colors.onPrimary
                        ),
                        modifier = Modifier.height(tokens.button.minHeight)
                    ) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (isSaveMenuExpanded) 180f else 0f,
                            animationSpec = motionScheme.defaultEffectsSpec(),
                            label = "editorSaveChevronRotation"
                        )
                        Icon(
                            painter = painterResource(NierikaIcons.KeyboardArrowDown),
                            contentDescription = stringResource(R.string.editor_save_options_cd),
                            modifier = Modifier
                                .size(SplitButtonDefaults.TrailingIconSize)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
                    }
                }
            )

            DropdownMenu(
                expanded = isSaveMenuExpanded,
                onDismissRequest = { isSaveMenuExpanded = false },
                offset = DpOffset(0.dp, tokens.spacing.inlineGap),
                containerColor = tokens.colors.surfaceContainerHigh,
                shape = tokens.shapes.large
            ) {
                if (isVideo) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.editor_export_gif_action),
                                style = tokens.typography.label,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(NierikaIcons.Gif),
                                contentDescription = null,
                                modifier = Modifier.size(editorTokens.iconSizeStandard)
                            )
                        },
                        enabled = !isBusy,
                        onClick = {
                            isSaveMenuExpanded = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onExportGifClick()
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.editor_capture_frame_action),
                                style = tokens.typography.label,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(NierikaIcons.PhotoCamera),
                                contentDescription = null,
                                modifier = Modifier.size(editorTokens.iconSizeStandard)
                            )
                        },
                        enabled = !isBusy,
                        onClick = {
                            isSaveMenuExpanded = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCaptureFrameClick()
                        }
                    )
                }

                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.action_reset),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(NierikaIcons.RestartAlt),
                            contentDescription = null,
                            modifier = Modifier.size(editorTokens.iconSizeStandard)
                        )
                    },
                    enabled = hasUnsavedChanges && !isBusy,
                    onClick = {
                        isSaveMenuExpanded = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun EditorTopMorphIconButton(
    iconRes: Int,
    contentDescriptionText: String,
    isLeading: Boolean?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val outerPercentState = animateIntAsState(
        targetValue = if (isPressed) 38 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "editorTopOuterCornerMorph"
    )
    val innerPercentState = animateIntAsState(
        targetValue = when {
            isLeading == null && isPressed -> 26
            isLeading == null -> 50
            isPressed -> 10
            else -> 18
        },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "editorTopInnerCornerMorph"
    )

    val shape = remember(isLeading, outerPercentState, innerPercentState) {
        val outerCorner = percentCornerSize(outerPercentState)
        val innerCorner = percentCornerSize(innerPercentState)
        when (isLeading) {
            true -> RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = innerCorner,
                bottomEnd = innerCorner
            )
            false -> RoundedCornerShape(
                topStart = innerCorner,
                bottomStart = innerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner
            )
            null -> RoundedCornerShape(innerCorner)
        }
    }

    val containerAlpha = if (enabled) 1f else 0.42f
    val iconColor = if (enabled) tokens.colors.onSurface else tokens.colors.onSurface.copy(alpha = 0.38f)

    Box(
        modifier = modifier
            .size(tokens.button.minHeight)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .background(tokens.colors.surfaceContainerHigh.copy(alpha = containerAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescriptionText,
            tint = iconColor,
            modifier = Modifier
                .size(tokens.editor.iconSizeStandard)
                .then(iconModifier)
        )
    }
}

/**
 * Composable hoja aislado para leer el reloj del reproductor en TopBar sin recomponer EditorScreen.
 */
@Composable
private fun EditorTopBarStatusLabel(provider: () -> String) {
    val tokens = MaterialTheme.tokens
    Text(
        text = provider(),
        style = tokens.editor.tabularLabelStyle,
        color = tokens.colors.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}
