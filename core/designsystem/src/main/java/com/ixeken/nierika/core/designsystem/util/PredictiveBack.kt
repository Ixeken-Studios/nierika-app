package com.ixeken.nierika.core.designsystem.util

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Titular reactivo recordado para capturar el progreso del gesto predictivo hacia atras.
 * Permite ejecutar logica previa en [onGestureStart] y restauracion en [onGestureCancel]
 * para blindar subsistemas del sistema operativo como Picture-in-Picture.
 */
@Composable
fun rememberPredictiveBackProgress(
    enabled: Boolean = true,
    onGestureStart: () -> Unit = {},
    onGestureCancel: () -> Unit = {},
    onBack: () -> Unit
): Float {
    var progress by remember { mutableFloatStateOf(0f) }
    var isCommitted by remember { mutableStateOf(false) }
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val scope = rememberCoroutineScope()

    LaunchedEffect(enabled) {
        if (enabled) {
            isCommitted = false
            progress = 0f
        }
    }

    // Si onBack no desmonto ni deshabilito la pantalla destino (por ejemplo al restaurar
    // orientacion manual), liberamos el progreso para que el visor no quede escalado.
    LaunchedEffect(isCommitted, enabled) {
        if (isCommitted && enabled) {
            delay(100L)
            isCommitted = false
            progress = 0f
        }
    }

    PredictiveBackHandler(enabled = enabled && !isCommitted) { progressFlow ->
        onGestureStart()
        try {
            progressFlow.collect { event ->
                progress = event.progress
            }
            isCommitted = true
            onBack()
        } catch (_: CancellationException) {
            // Conservamos progress tras confirmar salida para empalmar sin saltos con la
            // animacion de cierre; solo animamos el retorno a 0 cuando el usuario cancela.
            if (!isCommitted) {
                scope.launch {
                    val anim = Animatable(progress)
                    anim.animateTo(0f, motionScheme.defaultSpatialSpec()) {
                        progress = value
                    }
                    progress = 0f
                    onGestureCancel()
                }
            }
        }
    }
    return progress
}

/**
 * Aplica una transformacion de escala y esquinas redondeadas en fase de dibujo mediante [graphicsLayer]
 * respondiendo al gesto predictivo hacia atras sin inducir recomposiciones ciclicas en Compose.
 */
@Composable
fun Modifier.predictiveBackScale(
    enabled: Boolean = true,
    maxScaleReduction: Float = 0.10f,
    onBack: () -> Unit
): Modifier {
    var progress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var isCommitted by remember { mutableStateOf(false) }
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val scope = rememberCoroutineScope()

    LaunchedEffect(enabled) {
        if (enabled) {
            isCommitted = false
        }
    }

    PredictiveBackHandler(enabled = enabled && !isCommitted) { progressFlow ->
        try {
            progressFlow.collect { event ->
                progress = event.progress
                swipeEdge = event.swipeEdge
            }
            isCommitted = true
            onBack()
        } catch (_: CancellationException) {
            scope.launch {
                val anim = Animatable(progress)
                anim.animateTo(0f, motionScheme.defaultSpatialSpec()) {
                    progress = value
                }
                progress = 0f
            }
        } finally {
            progress = 0f
        }
    }

    return this.graphicsLayer {
        val currentProgress = progress
        if (currentProgress > 0f) {
            val scale = (1f - (currentProgress * maxScaleReduction)).coerceIn(0.70f, 1f)
            scaleX = scale
            scaleY = scale
            val pivotX = if (swipeEdge == BackEventCompat.EDGE_LEFT) 0.05f else 0.95f
            transformOrigin = TransformOrigin(pivotX, 0.5f)
            clip = true
            shape = NierikaPrimitives.shape28
        }
    }
}

/**
 * Aplica un desplazamiento horizontal y ligera escala respondiendo al gesto predictivo hacia atras.
 * Disenado para subpantallas modulares de ajustes y categorias secundarias.
 */
@Composable
fun Modifier.predictiveBackSlide(
    enabled: Boolean = true,
    slideDistanceFraction: Float = 0.85f,
    onBack: () -> Unit
): Modifier {
    var progress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var isCommitted by remember { mutableStateOf(false) }
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val scope = rememberCoroutineScope()

    LaunchedEffect(enabled) {
        if (enabled) {
            isCommitted = false
        }
    }

    PredictiveBackHandler(enabled = enabled && !isCommitted) { progressFlow ->
        try {
            progressFlow.collect { event ->
                progress = event.progress
                swipeEdge = event.swipeEdge
            }
            isCommitted = true
            onBack()
        } catch (_: CancellationException) {
            scope.launch {
                val anim = Animatable(progress)
                anim.animateTo(0f, motionScheme.defaultSpatialSpec()) {
                    progress = value
                }
                progress = 0f
            }
        } finally {
            progress = 0f
        }
    }

    return this.graphicsLayer {
        val currentProgress = progress
        if (currentProgress > 0f) {
            val sign = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
            translationX = sign * currentProgress * size.width * slideDistanceFraction
            val scale = (1f - (currentProgress * 0.06f)).coerceIn(0.85f, 1f)
            scaleX = scale
            scaleY = scale
            clip = true
            shape = NierikaPrimitives.shape28
        }
    }
}
