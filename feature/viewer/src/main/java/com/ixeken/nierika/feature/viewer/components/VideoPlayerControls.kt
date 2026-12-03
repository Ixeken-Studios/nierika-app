package com.ixeken.nierika.feature.viewer.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaHorizontalShake
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle

/**
 * Posicion ordinal del segmento dentro del grupo conectado de controles de video.
 */
private enum class PlayerConnectedPosition {
    SOLO,
    LEADING,
    MIDDLE,
    TRAILING
}

/**
 * Genera la geometria asimetrica para los botones conectados de video bajo Material 3 Expressive.
 * Aplica 50% en extremos exteriores y 18% en uniones interiores enfrentadas,
 * ejecutando un morphing suave hacia 38% y 10% respectivamente al presionar.
 */
@Composable
private fun rememberPlayerConnectedShape(
    position: PlayerConnectedPosition,
    isPressed: Boolean
): Shape {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val innerPercent by animateIntAsState(
        targetValue = if (isPressed) 10 else 18,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "playerInnerCorner"
    )
    val outerPercent by animateIntAsState(
        targetValue = if (isPressed) 38 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "playerOuterCorner"
    )

    return when (position) {
        PlayerConnectedPosition.SOLO -> CircleShape
        PlayerConnectedPosition.LEADING -> RoundedCornerShape(
            topStartPercent = outerPercent,
            bottomStartPercent = outerPercent,
            topEndPercent = innerPercent,
            bottomEndPercent = innerPercent
        )
        PlayerConnectedPosition.MIDDLE -> RoundedCornerShape(innerPercent)
        PlayerConnectedPosition.TRAILING -> RoundedCornerShape(
            topStartPercent = innerPercent,
            bottomStartPercent = innerPercent,
            topEndPercent = outerPercent,
            bottomEndPercent = outerPercent
        )
    }
}

/**
 * Boton individual para los grupos conectados auxiliares de controles de video.
 * Respeta el orden de modificadores de diseno con clip antes de click y respuesta haptica.
 */
@Composable
private fun PlayerConnectedButton(
    onClick: () -> Unit,
    position: PlayerConnectedPosition,
    contentDescription: String,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 36.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = rememberPlayerConnectedShape(position = position, isPressed = isPressed)

    Surface(
        shape = shape,
        color = containerColor,
        shadowElevation = 4.dp,
        modifier = modifier
            .size(buttonSize)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
}

/**
 * Capa de controles flotantes transparentes para el reproductor de video de Nierika.
 * Diseñada siguiendo estrictamente las directrices de Material 3 Expressive y Ponytail:
 * - Fondo 100% transparente sin contenedor envolvente invasivo.
 * - Fila superior con barra ondulada (wiggle) y tiempo transcurrido (duración oculta).
 * - Fila inferior con botón de velocidad cíclica a la izquierda, trío de reproducción central
 *   (Replay5, Play/Pause prominente con morphing, Forward5) con separación física entre botones,
 *   y botón de silencio en el extremo derecho.
 * - Posicionamiento vertical responsivo que flota directamente sobre el carrusel heroico de miniaturas.
 */
@Composable
fun VideoPlayerControls(
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    isMuted: Boolean,
    isControlsVisible: Boolean,
    isLandscape: Boolean,
    hasCarousel: Boolean,
    screenWidthDp: Int,
    onPlayPauseClick: () -> Unit,
    onSeek: (Long) -> Unit,
    onSpeedClick: () -> Unit,
    onMuteClick: () -> Unit,
    onSkip5s: (Boolean) -> Unit,
    onSaveFrameClick: (() -> Unit)? = null,
    onPipClick: (() -> Unit)? = null,
    onRotateClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.SQUIGGLY,
    currentPositionProvider: () -> Long = { currentPositionMs },
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubbingDetailChanged: ((Boolean, Boolean) -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current

    val adaptiveHorizontalPadding = remember(screenWidthDp) {
        when {
            screenWidthDp >= 840 -> 32.dp
            screenWidthDp >= 600 -> 24.dp
            else -> 16.dp
        }
    }

    val speedText = when (playbackSpeed) {
        0.5f -> "0.5x"
        1.5f -> "1.5x"
        2.0f -> "2.0x"
        else -> "1x"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = adaptiveHorizontalPadding.coerceAtLeast(0.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Fila Superior: Barra de progreso y capsula de precision expandible
        WavyVideoProgressBar(
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            isPlaying = isPlaying,
            onSeek = onSeek,
            sliderStyle = sliderStyle,
            isCompact = isLandscape,
            currentPositionProvider = currentPositionProvider,
            onScrubbingChanged = onScrubbingChanged,
            onScrubbingDetailChanged = onScrubbingDetailChanged,
            modifier = Modifier.fillMaxWidth()
        )

        // 2. Fila Inferior: Botones flotantes con trío central estrictamente centrado en toda la pantalla
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
                val auxButtonSize = if (isLandscape) 36.dp else 40.dp
                val auxIconSize = if (isLandscape) 18.dp else 20.dp
                val isExpanded = isLandscape || screenWidthDp >= 600

                // Grupo Izquierdo: Velocidad o Grupo Conectado [Velocidad | Captura | PiP]
                if (isExpanded) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        NierikaPlainTooltipBox(tooltipText = stringResource(R.string.video_cd_speed)) {
                            PlayerConnectedButton(
                                onClick = onSpeedClick,
                                position = PlayerConnectedPosition.LEADING,
                                contentDescription = stringResource(R.string.video_cd_speed),
                                buttonSize = auxButtonSize
                            ) {
                                Text(
                                    text = speedText,
                                    style = TextStyle(
                                        fontSize = if (isLandscape) 11.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.colors.onSurface
                                    )
                                )
                            }
                        }

                        if (onSaveFrameClick != null) {
                            NierikaPlainTooltipBox(tooltipText = stringResource(R.string.menu_save_frame)) {
                                PlayerConnectedButton(
                                    onClick = onSaveFrameClick,
                                    position = PlayerConnectedPosition.MIDDLE,
                                    contentDescription = stringResource(R.string.menu_save_frame),
                                    buttonSize = auxButtonSize
                                ) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.PhotoCamera),
                                        contentDescription = stringResource(R.string.menu_save_frame),
                                        modifier = Modifier.size(auxIconSize)
                                    )
                                }
                            }
                        }

                        if (onPipClick != null) {
                            NierikaPlainTooltipBox(tooltipText = stringResource(R.string.video_cd_pip)) {
                                PlayerConnectedButton(
                                    onClick = onPipClick,
                                    position = PlayerConnectedPosition.TRAILING,
                                    contentDescription = stringResource(R.string.video_cd_pip),
                                    buttonSize = auxButtonSize
                                ) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.PictureInPictureAlt),
                                        contentDescription = stringResource(R.string.video_cd_pip),
                                        modifier = Modifier.size(auxIconSize)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    CompositionLocalProvider(
                        LocalMinimumInteractiveComponentSize provides 48.dp
                    ) {
                        Box(modifier = Modifier.align(Alignment.CenterStart)) {
                            NierikaPlainTooltipBox(tooltipText = stringResource(R.string.video_cd_speed)) {
                                PlayerConnectedButton(
                                    onClick = onSpeedClick,
                                    position = PlayerConnectedPosition.SOLO,
                                    contentDescription = stringResource(R.string.video_cd_speed),
                                    buttonSize = auxButtonSize
                                ) {
                                    Text(
                                        text = speedText,
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.colors.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Trío Central perfectamente centrado respecto a toda la pantalla
                VideoPlayerCentralTrio(
                    isPlaying = isPlaying,
                    isLandscape = isLandscape,
                    onPlayPauseClick = onPlayPauseClick,
                    onSkip5s = onSkip5s,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(if (isLandscape) 240.dp else 200.dp)
                )

                // Grupo Derecho: Silenciar o Grupo Conectado [Rotar | Mutear]
                var muteShakeTrigger by remember { mutableIntStateOf(0) }
                var unmutePopTrigger by remember { mutableIntStateOf(0) }
                val handleMuteClick: () -> Unit = {
                    if (!isMuted) muteShakeTrigger++ else unmutePopTrigger++
                    onMuteClick()
                }
                val muteIconModifier = Modifier
                    .size(auxIconSize)
                    .nierikaHorizontalShake(trigger = muteShakeTrigger, amplitudeDp = 4.dp)
                    .nierikaPopScale(trigger = unmutePopTrigger, initialScale = 0.72f)

                if (isExpanded) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (onRotateClick != null) {
                            NierikaPlainTooltipBox(tooltipText = stringResource(R.string.menu_rotate)) {
                                PlayerConnectedButton(
                                    onClick = onRotateClick,
                                    position = PlayerConnectedPosition.LEADING,
                                    contentDescription = stringResource(R.string.menu_rotate),
                                    buttonSize = auxButtonSize
                                ) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.ScreenRotation),
                                        contentDescription = stringResource(R.string.menu_rotate),
                                        modifier = Modifier.size(auxIconSize)
                                    )
                                }
                            }
                        }

                        val mutePosition = if (onRotateClick != null) PlayerConnectedPosition.TRAILING else PlayerConnectedPosition.SOLO
                        NierikaPlainTooltipBox(
                            tooltipText = stringResource(if (isMuted) R.string.video_cd_unmute else R.string.video_cd_mute)
                        ) {
                            PlayerConnectedButton(
                                onClick = handleMuteClick,
                                position = mutePosition,
                                contentDescription = stringResource(if (isMuted) R.string.video_cd_unmute else R.string.video_cd_mute),
                                buttonSize = auxButtonSize,
                                contentColor = if (isMuted) tokens.colors.error else tokens.colors.onSurface
                            ) {
                                Icon(
                                    painter = painterResource(if (isMuted) NierikaIcons.VolumeOff else NierikaIcons.VolumeUp),
                                    contentDescription = stringResource(if (isMuted) R.string.video_cd_unmute else R.string.video_cd_mute),
                                    modifier = muteIconModifier
                                )
                            }
                        }
                    }
                } else {
                    CompositionLocalProvider(
                        LocalMinimumInteractiveComponentSize provides 48.dp
                    ) {
                        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                            NierikaPlainTooltipBox(
                                tooltipText = stringResource(if (isMuted) R.string.video_cd_unmute else R.string.video_cd_mute)
                            ) {
                                PlayerConnectedButton(
                                    onClick = handleMuteClick,
                                    position = PlayerConnectedPosition.SOLO,
                                    contentDescription = stringResource(if (isMuted) R.string.video_cd_unmute else R.string.video_cd_mute),
                                    buttonSize = auxButtonSize,
                                    contentColor = if (isMuted) tokens.colors.error else tokens.colors.onSurface
                                ) {
                                    Icon(
                                        painter = painterResource(if (isMuted) NierikaIcons.VolumeOff else NierikaIcons.VolumeUp),
                                        contentDescription = stringResource(if (isMuted) R.string.video_cd_unmute else R.string.video_cd_mute),
                                        modifier = muteIconModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }
}
