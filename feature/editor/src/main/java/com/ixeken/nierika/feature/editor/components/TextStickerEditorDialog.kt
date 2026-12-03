package com.ixeken.nierika.feature.editor.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.model.TextBackgroundStyle
import com.ixeken.nierika.feature.editor.model.TextStickerData

private val textColors = listOf(
    Color.White,
    Color.Black,
    Color(0xFFE53935),
    Color(0xFFFFB300),
    Color(0xFF43A047),
    Color(0xFF1E88E5),
    Color(0xFFE91E63),
    Color(0xFF8E24AA)
)

/**
 * Dialogo de pantalla completa M3 Expressive para redactar y estilizar capas de texto flotante.
 * Adapta su scrim y controles al tema activo respetando blancos tactiles de 48dp y gesto de retroceso.
 */
@Composable
fun TextStickerEditorDialog(
    initialSticker: TextStickerData? = null,
    onDismiss: () -> Unit,
    onConfirm: (TextStickerData) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val textState = remember(initialSticker) { TextFieldState(initialSticker?.text ?: "") }
    var selectedColor by remember(initialSticker) { mutableStateOf(initialSticker?.color ?: Color.White) }
    var bgStyle by remember(initialSticker) { mutableStateOf(initialSticker?.bgStyle ?: TextBackgroundStyle.SEMI_TRANSPARENT) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.colors.background.copy(alpha = 0.92f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.button.minHeight)
                        .clip(tokens.shapes.pill)
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDismiss()
                        }
                        .background(tokens.colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Close),
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = tokens.colors.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(tokens.button.minHeight)
                        .clip(tokens.shapes.pill)
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            bgStyle = when (bgStyle) {
                                TextBackgroundStyle.TRANSPARENT -> TextBackgroundStyle.SEMI_TRANSPARENT
                                TextBackgroundStyle.SEMI_TRANSPARENT -> TextBackgroundStyle.SOLID
                                TextBackgroundStyle.SOLID -> TextBackgroundStyle.TRANSPARENT
                            }
                        }
                        .background(
                            when (bgStyle) {
                                TextBackgroundStyle.TRANSPARENT -> tokens.colors.surfaceContainerHigh
                                TextBackgroundStyle.SEMI_TRANSPARENT -> tokens.colors.secondaryContainer
                                TextBackgroundStyle.SOLID -> tokens.colors.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.FormatColorFill),
                        contentDescription = stringResource(R.string.text_style_button),
                        tint = when (bgStyle) {
                            TextBackgroundStyle.TRANSPARENT -> tokens.colors.onSurface
                            TextBackgroundStyle.SEMI_TRANSPARENT -> tokens.colors.onSecondaryContainer
                            TextBackgroundStyle.SOLID -> tokens.colors.onPrimaryContainer
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                val canConfirm = textState.text.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(tokens.button.minHeight)
                        .clip(tokens.shapes.pill)
                        .clickable(enabled = canConfirm, role = Role.Button) {
                            val trimmed = textState.text.toString().trim()
                            if (trimmed.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val sticker = (initialSticker ?: TextStickerData(text = trimmed)).copy(
                                    text = trimmed,
                                    color = selectedColor,
                                    bgStyle = bgStyle
                                )
                                onConfirm(sticker)
                            }
                        }
                        .background(
                            if (canConfirm) tokens.colors.primary else tokens.colors.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Check),
                        contentDescription = stringResource(R.string.action_done),
                        tint = if (canConfirm) tokens.colors.onPrimary else tokens.colors.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                val backgroundShape = tokens.shapes.medium
                val backgroundColor = when (bgStyle) {
                    TextBackgroundStyle.TRANSPARENT -> Color.Transparent
                    TextBackgroundStyle.SEMI_TRANSPARENT -> Color.Black.copy(alpha = 0.6f)
                    TextBackgroundStyle.SOLID -> if (selectedColor == Color.White) Color.White else selectedColor.copy(alpha = 0.9f)
                }
                val actualTextColor = when (bgStyle) {
                    TextBackgroundStyle.SOLID -> if (selectedColor == Color.White) Color.Black else Color.White
                    else -> selectedColor
                }

                BasicTextField(
                    state = textState,
                    textStyle = TextStyle(
                        color = actualTextColor,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(tokens.colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = {
                        val trimmed = textState.text.toString().trim()
                        if (trimmed.isNotEmpty()) {
                            val sticker = (initialSticker ?: TextStickerData(text = trimmed)).copy(
                                text = trimmed,
                                color = selectedColor,
                                bgStyle = bgStyle
                            )
                            onConfirm(sticker)
                        }
                    },
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .clip(backgroundShape)
                        .background(backgroundColor)
                        .padding(horizontal = tokens.spacing.screenPadding, vertical = 10.dp),
                    decorator = { innerTextField ->
                        if (textState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.text_input_placeholder),
                                color = tokens.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        innerTextField()
                    }
                )
            }

            Surface(
                shape = tokens.shapes.pill,
                color = tokens.colors.surfaceContainerHigh,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.screenPadding)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    textColors.forEach { color ->
                        key(color.value) {
                            val isSelected = selectedColor == color
                            Box(
                                modifier = Modifier
                                    .size(tokens.button.minHeight)
                                    .clip(tokens.shapes.pill)
                                    .clickable(role = Role.RadioButton) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedColor = color
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 30.dp else 22.dp)
                                        .clip(tokens.shapes.pill)
                                        .background(color)
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(2.5.dp, tokens.colors.primary, tokens.shapes.pill)
                                                color == Color.Black -> Modifier.border(1.dp, tokens.colors.outlineVariant, tokens.shapes.pill)
                                                else -> Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
