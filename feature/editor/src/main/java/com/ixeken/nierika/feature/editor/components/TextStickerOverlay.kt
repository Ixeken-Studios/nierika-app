package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.model.TextBackgroundStyle
import com.ixeken.nierika.feature.editor.model.TextStickerData
import kotlin.math.roundToInt

/**
 * Capa interactiva multitactil para stickers de texto sobre fotos y videos.
 * Condiciona estrictamente los gestos a [isTextMode], usa `key(sticker.id)` para preservar
 * identidad de corrutinas tactiles, registra un unico punto Undo al iniciar el arrastre y
 * consume tokens de Nivel 3 con blancos tactiles accesibles de 48dp.
 */
@Composable
fun TextStickerOverlay(
    stickers: List<TextStickerData>,
    bounds: Rect,
    isTextMode: Boolean,
    onGestureStart: () -> Unit,
    onUpdateStickerTransient: (TextStickerData) -> Unit,
    onEditSticker: (TextStickerData) -> Unit,
    onDeleteSticker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val editorTokens = tokens.editor
    var selectedStickerId by remember { mutableStateOf<String?>(stickers.lastOrNull()?.id) }

    val safeBounds = if (bounds.width > 0f && bounds.height > 0f) bounds else Rect(0f, 0f, 1000f, 1000f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isTextMode) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onTap = { selectedStickerId = null })
                    }
                } else {
                    Modifier
                }
            )
    ) {
        stickers.forEach { sticker ->
            key(sticker.id) {
                val isSelected = isTextMode && (selectedStickerId == sticker.id)

                val currentSticker by rememberUpdatedState(sticker)
                val currentOnGestureStart by rememberUpdatedState(onGestureStart)
                val currentOnUpdateTransient by rememberUpdatedState(onUpdateStickerTransient)
                val currentOnEdit by rememberUpdatedState(onEditSticker)
                val currentOnDelete by rememberUpdatedState(onDeleteSticker)

                val posX = safeBounds.left + currentSticker.positionNorm.x * safeBounds.width
                val posY = safeBounds.top + currentSticker.positionNorm.y * safeBounds.height

                val actualTextColor = when (currentSticker.bgStyle) {
                    TextBackgroundStyle.SOLID -> if (currentSticker.color == Color.White) Color.Black else Color.White
                    TextBackgroundStyle.TRANSPARENT,
                    TextBackgroundStyle.SEMI_TRANSPARENT -> currentSticker.color
                }

                val backgroundColor = when (currentSticker.bgStyle) {
                    TextBackgroundStyle.TRANSPARENT -> Color.Transparent
                    TextBackgroundStyle.SEMI_TRANSPARENT -> editorTokens.stickerSemiTransparentBg
                    TextBackgroundStyle.SOLID -> if (currentSticker.color == Color.White) {
                        Color.White
                    } else {
                        currentSticker.color.copy(alpha = 0.95f)
                    }
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                        .graphicsLayer {
                            translationX = -size.width / 2f
                            translationY = -size.height / 2f
                            scaleX = currentSticker.scale
                            scaleY = currentSticker.scale
                            rotationZ = currentSticker.rotationDegrees
                        }
                        .zIndex(if (isSelected) 5f else 1f)
                        .then(
                            if (isTextMode) {
                                Modifier
                                    .pointerInput(sticker.id, safeBounds) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            var didCheckpoint = false
                                            var moved = false

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val pressed = event.changes.any { it.pressed }
                                                if (!pressed) break

                                                val pan = event.calculatePan()
                                                val zoom = event.calculateZoom()
                                                val rotation = event.calculateRotation()
                                                val hasTransform = pan != Offset.Zero || zoom != 1f || rotation != 0f

                                                if (hasTransform) {
                                                    if (!didCheckpoint) {
                                                        didCheckpoint = true
                                                        selectedStickerId = currentSticker.id
                                                        currentOnGestureStart()
                                                    }
                                                    moved = true
                                                    event.changes.forEach { it.consume() }
                                                    // Evita jitter cuando hay un centroide no valido
                                                    if (event.calculateCentroid(useCurrent = false) != Offset.Unspecified) {
                                                        val deltaNormX = pan.x / safeBounds.width.coerceAtLeast(1f)
                                                        val deltaNormY = pan.y / safeBounds.height.coerceAtLeast(1f)
                                                        val newNormX = (currentSticker.positionNorm.x + deltaNormX).coerceIn(0.02f, 0.98f)
                                                        val newNormY = (currentSticker.positionNorm.y + deltaNormY).coerceIn(0.02f, 0.98f)
                                                        val newScale = (currentSticker.scale * zoom).coerceIn(0.35f, 5.0f)
                                                        val newRotation = (currentSticker.rotationDegrees + rotation) % 360f

                                                        currentOnUpdateTransient(
                                                            currentSticker.copy(
                                                                positionNorm = Offset(newNormX, newNormY),
                                                                scale = newScale,
                                                                rotationDegrees = newRotation
                                                            )
                                                        )
                                                    }
                                                }
                                            }

                                            if (!moved) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (selectedStickerId == currentSticker.id) {
                                                    currentOnEdit(currentSticker)
                                                } else {
                                                    selectedStickerId = currentSticker.id
                                                }
                                            }
                                        }
                                    }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .clip(editorTokens.stickerCornerShape)
                            .background(backgroundColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = tokens.colors.primary,
                                        shape = editorTokens.stickerCornerShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = tokens.spacing.screenPadding, vertical = 10.dp)
                    ) {
                        Text(
                            text = currentSticker.text,
                            color = actualTextColor,
                            fontSize = currentSticker.fontSize.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (isSelected) {
                        // Blanco tactil de 48dp en Borrar y Editar cumpliendo accesibilidad M3
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = (-22).dp, y = (-22).dp)
                                .size(tokens.spacing.touchTargetMin)
                                .zIndex(10f)
                                .clip(tokens.shapes.pill)
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnDelete(currentSticker.id)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = tokens.shapes.pill,
                                color = tokens.colors.error,
                                contentColor = tokens.colors.onError,
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.Close),
                                        contentDescription = stringResource(R.string.text_delete_button),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 22.dp, y = (-22).dp)
                                .size(tokens.spacing.touchTargetMin)
                                .zIndex(10f)
                                .clip(tokens.shapes.pill)
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnEdit(currentSticker)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = tokens.shapes.pill,
                                color = tokens.colors.primary,
                                contentColor = tokens.colors.onPrimary,
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.Edit),
                                        contentDescription = stringResource(R.string.text_edit_button),
                                        modifier = Modifier.size(16.dp)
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
