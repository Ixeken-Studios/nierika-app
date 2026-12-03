package com.ixeken.nierika.core.designsystem.util

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.ixeken.nierika.core.designsystem.theme.NierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import kotlin.math.roundToInt

/**
 * Factor de salida extendida al 118% para que el contenido saliente permanezca siempre
 * por delante del entrante y no rebote de vuelta dentro del viewport en modo Expresivo.
 */
private const val EXIT_OVERSHOOT_CLEARANCE = 1.18f

/**
 * Construye una transicion horizontal bidireccional al 100% del ancho con recorte estricto,
 * holgura de salida para evitar rebotes dentro del contenedor y redimensionamiento sincronizado.
 */
fun nierikaHorizontalSlideTransform(
    motionScheme: NierikaMotionScheme<Any>,
    forward: Boolean,
    clipSize: Boolean = true
): ContentTransform {
    val enterOffset: (Int) -> Int = if (forward) { { it } } else { { -it } }
    val exitOffset: (Int) -> Int = if (forward) {
        { -(it * EXIT_OVERSHOOT_CLEARANCE).roundToInt() }
    } else {
        { (it * EXIT_OVERSHOOT_CLEARANCE).roundToInt() }
    }
    return ContentTransform(
        targetContentEnter = slideInHorizontally(
            animationSpec = motionScheme.fastSpatialSpec(),
            initialOffsetX = enterOffset
        ),
        initialContentExit = slideOutHorizontally(
            animationSpec = motionScheme.fastSpatialSpec(),
            targetOffsetX = exitOffset
        ),
        sizeTransform = SizeTransform(clip = clipSize) { _, _ ->
            motionScheme.fastEffectsSpec()
        }
    )
}

/**
 * Construye una transicion vertical bidireccional al 100% de la altura con recorte estricto,
 * holgura de salida para evitar rebotes dentro del contenedor y redimensionamiento sincronizado.
 */
fun nierikaVerticalSlideTransform(
    motionScheme: NierikaMotionScheme<Any>,
    forward: Boolean,
    clipSize: Boolean = true
): ContentTransform {
    val enterOffset: (Int) -> Int = if (forward) { { it } } else { { -it } }
    val exitOffset: (Int) -> Int = if (forward) {
        { -(it * EXIT_OVERSHOOT_CLEARANCE).roundToInt() }
    } else {
        { (it * EXIT_OVERSHOOT_CLEARANCE).roundToInt() }
    }
    return ContentTransform(
        targetContentEnter = slideInVertically(
            animationSpec = motionScheme.fastSpatialSpec(),
            initialOffsetY = enterOffset
        ),
        initialContentExit = slideOutVertically(
            animationSpec = motionScheme.fastSpatialSpec(),
            targetOffsetY = exitOffset
        ),
        sizeTransform = SizeTransform(clip = clipSize) { _, _ ->
            motionScheme.fastEffectsSpec()
        }
    )
}

/**
 * Contenedor animado horizontal reutilizable que asegura desplazamiento completo al 100%,
 * reversion direccional al retroceder, recorte por limites y SizeTransform sin rebote en altura.
 */
@Composable
fun <S> NierikaHorizontalAnimatedContent(
    targetState: S,
    isForward: (initialState: S, targetState: S) -> Boolean,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    label: String = "NierikaHorizontalAnimatedContent",
    contentKey: (targetState: S) -> Any? = { it },
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            nierikaHorizontalSlideTransform(
                motionScheme = motionScheme,
                forward = isForward(initialState, targetState)
            )
        },
        modifier = modifier.clipToBounds(),
        contentAlignment = contentAlignment,
        label = label,
        contentKey = contentKey,
        content = content
    )
}

/**
 * Contenedor animado vertical reutilizable que asegura desplazamiento completo al 100%,
 * reversion direccional, recorte por limites y SizeTransform sincronizado al tema.
 */
@Composable
fun <S> NierikaVerticalAnimatedContent(
    targetState: S,
    isForward: (initialState: S, targetState: S) -> Boolean,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    label: String = "NierikaVerticalAnimatedContent",
    contentKey: (targetState: S) -> Any? = { it },
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            nierikaVerticalSlideTransform(
                motionScheme = motionScheme,
                forward = isForward(initialState, targetState)
            )
        },
        modifier = modifier.clipToBounds(),
        contentAlignment = contentAlignment,
        label = label,
        contentKey = contentKey,
        content = content
    )
}

/**
 * Retiene en memoria la ultima instancia no nula de un estado condicional para mantener
 * visible el contenido durante toda la animacion de salida de AnimatedVisibility.
 */
@Composable
fun <T : Any> rememberLastNonNull(value: T?): T? {
    var retained by remember { mutableStateOf(value) }
    if (value != null) {
        retained = value
    }
    return retained
}
