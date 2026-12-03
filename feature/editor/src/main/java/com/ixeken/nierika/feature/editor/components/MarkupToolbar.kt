package com.ixeken.nierika.feature.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.feature.editor.model.DrawBrushMode
import com.ixeken.nierika.feature.editor.model.MarkupSubTool
import com.ixeken.nierika.feature.editor.model.TextStickerData

/**
 * Suite compacta Studio Canvas M3E para Markup (Marcado):
 * Combina selector conectado Draw/Text y boton de limpieza aislado en la fila superior
 * con los paneles contextuales de dibujo y texto debajo.
 */
@Composable
fun MarkupToolbar(
    selectedSubTool: MarkupSubTool,
    onSelectSubTool: (MarkupSubTool) -> Unit,
    isVideo: Boolean,
    brushMode: DrawBrushMode,
    strokeWidth: Float,
    brushColor: Color,
    hasStrokes: Boolean,
    onSelectBrushMode: (DrawBrushMode) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onSelectColor: (Color) -> Unit,
    onClearClick: () -> Unit,
    textStickers: List<TextStickerData>,
    onAddNewTextClick: () -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    onDeleteTextSticker: (String) -> Unit,
    onGestureStart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val canClearStrokes = selectedSubTool == MarkupSubTool.DRAW && hasStrokes

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.screenPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
        ) {
            NierikaConnectedButtonGroup(
                items = MarkupSubTool.entries,
                selectedItem = selectedSubTool,
                onItemSelected = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectSubTool(next)
                },
                labelProvider = { subTool ->
                    when (subTool) {
                        MarkupSubTool.DRAW -> context.getString(R.string.editor_tool_draw)
                        MarkupSubTool.TEXT -> context.getString(R.string.editor_tool_text)
                    }
                },
                iconProvider = { it.icon },
                unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                unselectedContentColor = tokens.colors.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(tokens.button.minHeight)
            )

            AnimatedVisibility(
                visible = selectedSubTool == MarkupSubTool.DRAW,
                enter = expandHorizontally(motionScheme.fastSpatialSpec()) + scaleIn(motionScheme.fastSpatialSpec()),
                exit = shrinkHorizontally(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.fastEffectsSpec()),
                modifier = Modifier.clipToBounds()
            ) {
                NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_clear_canvas_title)) {
                    Box(
                        modifier = Modifier
                            .size(tokens.button.minHeight)
                            .clip(tokens.shapes.pill)
                            .clickable(
                                enabled = canClearStrokes,
                                role = Role.Button
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClearClick()
                            }
                            .background(
                                if (canClearStrokes) tokens.colors.errorContainer
                                else tokens.colors.surfaceContainerHigh.copy(alpha = 0.5f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.DeleteSweep),
                            contentDescription = stringResource(R.string.draw_action_clear),
                            tint = if (canClearStrokes) {
                                tokens.colors.onErrorContainer
                            } else {
                                tokens.colors.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        NierikaHorizontalAnimatedContent(
            targetState = selectedSubTool,
            isForward = { initial, target -> target.ordinal >= initial.ordinal },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
            label = "markupSubToolAnimation"
        ) { subTool ->
            when (subTool) {
                MarkupSubTool.DRAW -> {
                    DrawingToolbar(
                        brushMode = brushMode,
                        strokeWidth = strokeWidth,
                        selectedColor = brushColor,
                        isVideo = isVideo,
                        onSelectBrushMode = onSelectBrushMode,
                        onStrokeWidthChange = onStrokeWidthChange,
                        onSelectColor = onSelectColor,
                        onGestureStart = onGestureStart
                    )
                }

                MarkupSubTool.TEXT -> {
                    TextToolbar(
                        textStickers = textStickers,
                        onAddNewTextClick = onAddNewTextClick,
                        onEditTextSticker = onEditTextSticker,
                        onDeleteTextSticker = onDeleteTextSticker
                    )
                }
            }
        }
    }
}
