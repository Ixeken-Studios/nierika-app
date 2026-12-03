package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.feature.editor.model.EditVideoSubTool
import kotlin.math.roundToInt

/**
 * Suite unificada de edicion temporal y sonora de video bajo la pestana Edit.
 * Muestra la duracion del recorte activo junto a `Trim` para facilitar clips precisos como 5s
 * y comparte las miniaturas cacheadas en `EditorViewModel`.
 */
@Composable
fun EditorEditToolbar(
    thumbnails: List<ImageBitmap>,
    durationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    currentPositionMsProvider: () -> Long,
    onTrimRangeChange: (startMs: Long, endMs: Long) -> Unit,
    onSeekVideoTo: (Long) -> Unit,
    onScrubStart: (Boolean) -> Unit,
    onScrubEnd: (Boolean) -> Unit,
    volume: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: (Boolean) -> Unit,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    onGestureStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var activeSubTool by remember { mutableStateOf(EditVideoSubTool.TRIM) }

    val effectiveVolumePercent = if (isMuted) 0 else (volume * 100f).roundToInt()
    val safeEnd = if (trimEndMs > trimStartMs) trimEndMs else durationMs
    val isTrimmed = durationMs > 0L && (trimStartMs > 0L || (safeEnd in 1L until durationMs))
    val trimmedDurationMs = (safeEnd - trimStartMs).coerceAtLeast(0L)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = tokens.spacing.inlineGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NierikaConnectedButtonGroup(
            items = EditVideoSubTool.entries,
            selectedItem = activeSubTool,
            onItemSelected = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                activeSubTool = next
            },
            labelProvider = { subTool ->
                when (subTool) {
                    EditVideoSubTool.TRIM -> if (isTrimmed) {
                        "${context.getString(subTool.titleResId)} ${formatDurationMs(trimmedDurationMs)}"
                    } else {
                        context.getString(subTool.titleResId)
                    }
                    EditVideoSubTool.AUDIO -> "${context.getString(subTool.titleResId)} $effectiveVolumePercent%"
                    EditVideoSubTool.SPEED -> "${speed.formatSpeedCompact()}x"
                }
            },
            iconProvider = { subTool ->
                if (subTool == EditVideoSubTool.AUDIO && isMuted) NierikaIcons.VolumeOff else subTool.icon
            },
            unselectedContainerColor = tokens.colors.surfaceContainerHigh,
            unselectedContentColor = tokens.colors.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.screenPadding)
                .height(42.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        NierikaHorizontalAnimatedContent(
            targetState = activeSubTool,
            isForward = { initial, target -> target.ordinal >= initial.ordinal },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
            label = "editVideoSubToolAnimation"
        ) { subTool ->
            when (subTool) {
                EditVideoSubTool.TRIM -> {
                    VideoTimelineTrimmer(
                        thumbnails = thumbnails,
                        durationMs = durationMs,
                        trimStartMs = trimStartMs,
                        trimEndMs = trimEndMs,
                        currentPositionMsProvider = currentPositionMsProvider,
                        onTrimRangeChange = onTrimRangeChange,
                        onSeekTo = onSeekVideoTo,
                        onScrubStart = onScrubStart,
                        onScrubEnd = onScrubEnd
                    )
                }

                EditVideoSubTool.AUDIO -> {
                    VideoVolumeToolbar(
                        volume = volume,
                        isMuted = isMuted,
                        onVolumeChange = onVolumeChange,
                        onMuteToggle = onMuteToggle,
                        onGestureStart = onGestureStart
                    )
                }

                EditVideoSubTool.SPEED -> {
                    VideoSpeedToolbar(
                        speed = speed,
                        onSpeedChange = onSpeedChange
                    )
                }
            }
        }
    }
}

private fun Float.formatSpeedCompact(): String = when (this) {
    0.25f -> "0.25"
    0.5f -> "0.5"
    2.0f -> "2"
    4.0f -> "4"
    else -> "1"
}
