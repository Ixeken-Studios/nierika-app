package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.feature.editor.util.EditorGifExporter
import com.ixeken.nierika.feature.editor.util.GifExportConfig
import kotlin.math.min

private enum class GifClipRangeOption {
    TRIM_RANGE,
    QUICK_5S
}

private enum class GifFpsOption(val fps: Int, val labelResId: Int) {
    FPS_10(10, R.string.editor_export_gif_fps_10),
    FPS_15(15, R.string.editor_export_gif_fps_15)
}

private enum class GifResolutionOption(val maxDimPx: Int, val labelResId: Int) {
    RES_360(360, R.string.editor_export_gif_res_360),
    RES_480(480, R.string.editor_export_gif_res_480)
}

/**
 * Hoja modal compacta M3 Expressive para configurar la exportacion de video a GIF89a.
 * Ofrece seleccion directa de clip de 5 segundos desde el cabezal o el recorte activo hasta 10s,
 * junto con fluidez y resolucion sin dependencias externas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GifExportOptionsSheet(
    isVisible: Boolean,
    videoDurationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    currentPositionMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (GifExportConfig) -> Unit
) {
    val tokens = MaterialTheme.tokens
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val safeDuration = videoDurationMs.coerceAtLeast(1000L)
    val safeEnd = if (trimEndMs > trimStartMs) trimEndMs.coerceAtMost(safeDuration) else safeDuration
    val rawTrimDuration = (safeEnd - trimStartMs).coerceAtLeast(500L)
    val clampedTrimDuration = min(rawTrimDuration, EditorGifExporter.MAX_GIF_DURATION_MS)
    val shouldDefaultTo5s = rawTrimDuration > EditorGifExporter.MAX_GIF_DURATION_MS

    var selectedRange by remember(isVisible, shouldDefaultTo5s) {
        mutableStateOf(if (shouldDefaultTo5s) GifClipRangeOption.QUICK_5S else GifClipRangeOption.TRIM_RANGE)
    }
    var selectedFps by remember { mutableStateOf(GifFpsOption.FPS_15) }
    var selectedResolution by remember { mutableStateOf(GifResolutionOption.RES_480) }

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = tokens.spacing.screenPadding)
                .padding(bottom = tokens.spacing.sectionGap),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
        ) {
            Text(
                text = stringResource(R.string.editor_export_gif_sheet_title),
                style = tokens.typography.title,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )

            if (rawTrimDuration > EditorGifExporter.QUICK_CLIP_DURATION_MS) {
                Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)) {
                    Text(
                        text = stringResource(R.string.editor_export_gif_clip_range),
                        style = tokens.typography.label,
                        color = tokens.colors.onSurfaceVariant
                    )
                    NierikaConnectedButtonGroup(
                        items = GifClipRangeOption.entries,
                        selectedItem = selectedRange,
                        onItemSelected = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedRange = it
                        },
                        labelProvider = { option ->
                            when (option) {
                                GifClipRangeOption.TRIM_RANGE -> context.getString(
                                    R.string.editor_export_gif_clip_trim,
                                    formatDurationMs(clampedTrimDuration)
                                )
                                GifClipRangeOption.QUICK_5S -> context.getString(R.string.editor_export_gif_clip_5s)
                            }
                        },
                        unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                        unselectedContentColor = tokens.colors.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)) {
                Text(
                    text = stringResource(R.string.editor_export_gif_fps),
                    style = tokens.typography.label,
                    color = tokens.colors.onSurfaceVariant
                )
                NierikaConnectedButtonGroup(
                    items = GifFpsOption.entries,
                    selectedItem = selectedFps,
                    onItemSelected = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedFps = it
                    },
                    labelProvider = { context.getString(it.labelResId) },
                    unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                    unselectedContentColor = tokens.colors.onSurface
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)) {
                Text(
                    text = stringResource(R.string.editor_export_gif_resolution),
                    style = tokens.typography.label,
                    color = tokens.colors.onSurfaceVariant
                )
                NierikaConnectedButtonGroup(
                    items = GifResolutionOption.entries,
                    selectedItem = selectedResolution,
                    onItemSelected = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedResolution = it
                    },
                    labelProvider = { context.getString(it.labelResId) },
                    unselectedContainerColor = tokens.colors.surfaceContainerHigh,
                    unselectedContentColor = tokens.colors.onSurface
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            ButtonWithAnimatedShape(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val (startMs, endMs) = when (selectedRange) {
                        GifClipRangeOption.QUICK_5S -> {
                            val clampedStart = currentPositionMs
                                .coerceIn(trimStartMs, (safeEnd - 500L).coerceAtLeast(trimStartMs))
                            val targetEnd = (clampedStart + EditorGifExporter.QUICK_CLIP_DURATION_MS)
                                .coerceAtMost(safeEnd)
                            Pair(clampedStart, targetEnd)
                        }
                        GifClipRangeOption.TRIM_RANGE -> {
                            Pair(trimStartMs, (trimStartMs + clampedTrimDuration).coerceAtMost(safeEnd))
                        }
                    }
                    onConfirm(
                        GifExportConfig(
                            startMs = startMs,
                            endMs = endMs,
                            fps = selectedFps.fps,
                            maxDimensionPx = selectedResolution.maxDimPx
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.colors.primary,
                    contentColor = tokens.colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tokens.button.minHeight)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Gif),
                    contentDescription = null,
                    modifier = Modifier.size(tokens.editor.iconSizeStandard)
                )
                Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                Text(
                    text = stringResource(R.string.editor_export_gif_confirm),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
