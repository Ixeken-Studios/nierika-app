package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlin.math.abs

private enum class SpeedPreset(val factor: Float, val labelResId: Int) {
    QUARTER(0.25f, R.string.video_speed_025),
    HALF(0.5f, R.string.video_speed_05),
    NORMAL(1.0f, R.string.video_speed_1),
    DOUBLE(2.0f, R.string.video_speed_2),
    QUAD(4.0f, R.string.video_speed_4)
}

/**
 * Selector de velocidad de reproduccion de video reutilizable en orientacion horizontal y vertical
 * delegando directamente a `NierikaConnectedButtonGroup(isVertical = ...)`.
 */
@Composable
fun VideoSpeedToolbar(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    isVertical: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    val items = remember(isVertical) {
        if (isVertical) SpeedPreset.entries.asReversed() else SpeedPreset.entries
    }
    val selectedPreset = SpeedPreset.entries.minBy { abs(it.factor - speed) }

    NierikaConnectedButtonGroup(
        items = items,
        selectedItem = selectedPreset,
        onItemSelected = { preset ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSpeedChange(preset.factor)
        },
        labelProvider = { preset -> context.getString(preset.labelResId) },
        isVertical = isVertical,
        unselectedContainerColor = tokens.colors.surfaceContainerHigh,
        unselectedContentColor = tokens.colors.onSurface,
        modifier = if (isVertical) {
            modifier
        } else {
            modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.screenPadding, vertical = 6.dp)
                .height(tokens.button.minHeight)
        }
    )
}
