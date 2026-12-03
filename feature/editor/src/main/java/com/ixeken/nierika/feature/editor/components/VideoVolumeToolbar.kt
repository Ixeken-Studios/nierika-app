package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlin.math.roundToInt

/**
 * Barra inline de una sola fila para volumen de audio del video con interruptor de silencio de 48dp
 * y deslizador expresivo escala M.
 */
@Composable
fun VideoVolumeToolbar(
    volume: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: (Boolean) -> Unit,
    onGestureStart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val effectiveVolume = if (isMuted) 0f else volume
    val muteTooltip = stringResource(if (isMuted) R.string.video_unmute else R.string.video_mute)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spacing.screenPadding, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
    ) {
        NierikaPlainTooltipBox(tooltipText = muteTooltip) {
            Box(
                modifier = Modifier
                    .size(tokens.button.minHeight)
                    .clip(tokens.shapes.pill)
                    .clickable(role = Role.Switch) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMuteToggle(!isMuted)
                    }
                    .background(
                        if (isMuted) tokens.colors.errorContainer else tokens.colors.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (isMuted) NierikaIcons.VolumeOff else NierikaIcons.VolumeUp),
                    contentDescription = muteTooltip,
                    tint = if (isMuted) tokens.colors.onErrorContainer else tokens.colors.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        EditorExpressiveSlider(
            label = stringResource(R.string.video_volume),
            formattedValue = "${(effectiveVolume * 100f).roundToInt()}%",
            value = effectiveVolume,
            onValueChange = { next ->
                if (isMuted) onMuteToggle(false)
                onVolumeChange(next)
            },
            valueRange = 0f..1f,
            onGestureStart = onGestureStart,
            modifier = Modifier.weight(1f)
        )
    }
}
