package com.ixeken.nierika.feature.viewer.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Titular de estado reactivo para desacoplar los controles flotantes de video
 * de la instancia concreta de ExoPlayer en la pagina activa del paginador.
 *
 * Razon de arquitectura y diseno:
 * Permite que los controles permanezcan en la capa superior de superposicion (MediaViewerControlsOverlay)
 * sin que salgan ni entren verticalmente al deslizar horizontalmente entre videos continuos.
 * Inicializa isPlaying en true porque el visor auto-reproduce el video al entrar,
 * garantizando que el boton central entre directamente en su silueta circular al 50%.
 */
@Stable
class VideoPlaybackState {
    var isPlaying by mutableStateOf(true)
    var currentPositionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var playbackSpeed by mutableFloatStateOf(1.0f)
    var isMuted by mutableStateOf(false)
    var currentPositionProvider: () -> Long by mutableStateOf({ 0L })
    var onPlayPauseClick: () -> Unit by mutableStateOf({})
    var onSeek: (Long) -> Unit by mutableStateOf({})
    var onSpeedClick: () -> Unit by mutableStateOf({})
    var onSkip5s: (Boolean) -> Unit by mutableStateOf({})
    var onScrubbingDetailChanged: (Boolean, Boolean) -> Unit by mutableStateOf({ _, _ -> })
}

/**
 * Crea y recuerda una instancia de [VideoPlaybackState] a nivel de pantalla.
 */
@Composable
fun rememberVideoPlaybackState(): VideoPlaybackState {
    return remember { VideoPlaybackState() }
}
