package com.ixeken.nierika.feature.viewer.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle

/**
 * Deslizador de progreso de video interactivo y desacoplado de Nierika.
 * Delega en VideoScrubberCapsule para proporcionar metamorfosis reactiva hacia capsula de precision,
 * soporte de estilos Squiggly, Wavy y Slim, amortiguacion vertical de velocidad y lectura desacoplada a 120 FPS.
 */
@Composable
fun WavyVideoProgressBar(
    currentPositionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.SQUIGGLY,
    isCompact: Boolean = false,
    currentPositionProvider: () -> Long = { currentPositionMs },
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubbingDetailChanged: ((isScrubbing: Boolean, isFine: Boolean) -> Unit)? = null
) {
    VideoScrubberCapsule(
        currentPositionMs = currentPositionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        onSeek = onSeek,
        modifier = modifier,
        sliderStyle = sliderStyle,
        isCompact = isCompact,
        currentPositionProvider = currentPositionProvider,
        onScrubbingChanged = onScrubbingChanged,
        onScrubbingDetailChanged = onScrubbingDetailChanged
    )
}
