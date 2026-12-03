package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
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
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.model.TextStickerData

/**
 * Barra compacta de una sola fila para la suite de Texto flotante:
 * ofrece boton directo para agregar texto junto a chips interactivos de las capas activas,
 * eliminando el boton Done redundante.
 */
@Composable
fun TextToolbar(
    textStickers: List<TextStickerData>,
    onAddNewTextClick: () -> Unit,
    onEditTextSticker: (TextStickerData) -> Unit,
    onDeleteTextSticker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = tokens.spacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = tokens.shapes.pill,
            color = tokens.colors.primaryContainer,
            contentColor = tokens.colors.onPrimaryContainer,
            modifier = Modifier
                .height(tokens.button.minHeight)
                .clip(tokens.shapes.pill)
                .clickable(role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddNewTextClick()
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Add),
                    contentDescription = stringResource(R.string.text_add_button),
                    tint = tokens.colors.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.text_add_button),
                    style = tokens.typography.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        textStickers.forEach { sticker ->
            key(sticker.id) {
                Row(
                    modifier = Modifier
                        .height(tokens.button.minHeight)
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.surfaceContainerHigh)
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = sticker.text,
                        style = tokens.typography.label,
                        fontSize = 13.sp,
                        color = tokens.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 120.dp)
                            .clip(tokens.shapes.small)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEditTextSticker(sticker)
                            }
                            .padding(vertical = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(tokens.button.minHeight)
                            .clip(tokens.shapes.pill)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteTextSticker(sticker.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.Close),
                            contentDescription = stringResource(R.string.text_delete_button),
                            tint = tokens.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
