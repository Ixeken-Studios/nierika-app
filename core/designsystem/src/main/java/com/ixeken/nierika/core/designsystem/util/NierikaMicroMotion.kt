package com.ixeken.nierika.core.designsystem.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.motionStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.MicroMotionTokens
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Eje espacial sobre el cual gira un icono en [nierikaContinuousAngle].
 */
@Immutable
enum class MicroRotationAxis {
    Z,
    Y,
    X
}

internal const val FAVORITE_BURST_PARTICLE_COUNT: Int = 8

/**
 * Vectores unitarios precalculados para las 8 chispas radiales de Favorito.
 * Evita llamadas a cos/sin y asignaciones de memoria dentro de DrawScope a 120 FPS.
 */
internal val FAVORITE_BURST_UNIT_VECTORS: FloatArray = FloatArray(FAVORITE_BURST_PARTICLE_COUNT * 2).also { table ->
    val angleStep = (2.0 * PI) / FAVORITE_BURST_PARTICLE_COUNT
    val phaseOffset = -PI / 8.0
    for (i in 0 until FAVORITE_BURST_PARTICLE_COUNT) {
        val angle = angleStep * i + phaseOffset
        table[i * 2] = cos(angle).toFloat()
        table[i * 2 + 1] = sin(angle).toFloat()
    }
}

/**
 * Aplica un impulso rotacional elastico que retorna a 0 grados en fase de dibujo.
 * Reutilizable en controles de salto de video, Undo/Redo, papelera, navegacion y estados vacios.
 */
@Composable
fun Modifier.nierikaImpulseRotation(
    trigger: Int,
    kickDegrees: Float
): Modifier {
    val motionStyle = MaterialTheme.motionStyle
    if (motionStyle == MotionStyle.REDUCED) return this

    val motionScheme = MaterialTheme.nierikaMotionScheme
    val angle = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            angle.snapTo(kickDegrees)
            angle.animateTo(
                targetValue = 0f,
                animationSpec = motionScheme.fastSpatialSpec()
            )
        }
    }

    return this.graphicsLayer {
        rotationZ = angle.value
    }
}

/**
 * Aplica rotacion acumulativa continua sobre eje Z, Y o X en fase de dibujo con distancia de camara.
 * Reutilizable en engranaje de Ajustes, rotacion de 90 grados y espejos 3D del editor.
 */
@Composable
fun Modifier.nierikaContinuousAngle(
    stepCount: Int,
    stepDegrees: Float,
    axis: MicroRotationAxis = MicroRotationAxis.Z
): Modifier {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val density = LocalDensity.current.density
    val targetAngle = stepCount * stepDegrees
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "nierikaContinuousAngle"
    )

    return this.graphicsLayer {
        when (axis) {
            MicroRotationAxis.Z -> rotationZ = animatedAngle
            MicroRotationAxis.Y -> {
                cameraDistance = 12f * density
                rotationY = animatedAngle
            }
            MicroRotationAxis.X -> {
                cameraDistance = 12f * density
                rotationX = animatedAngle
            }
        }
    }
}

/**
 * Aplica sacudida horizontal amortiguada por velocidad inicial en resorte espacial.
 * Reutilizable en silencio de audio, errores de PIN en boveda y fallos de desbloqueo.
 */
@Composable
fun Modifier.nierikaHorizontalShake(
    trigger: Int,
    amplitudeDp: Dp = MaterialTheme.tokens.microMotion.shakeAmplitude
): Modifier {
    val motionStyle = MaterialTheme.motionStyle
    if (motionStyle == MotionStyle.REDUCED) return this

    val motionScheme = MaterialTheme.nierikaMotionScheme
    val density = LocalDensity.current
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            val amplitudePx = with(density) { amplitudeDp.toPx() }
            offsetX.snapTo(amplitudePx)
            offsetX.animateTo(
                targetValue = 0f,
                initialVelocity = -amplitudePx * 24f,
                animationSpec = motionScheme.fastSpatialSpec()
            )
        }
    }

    return this.graphicsLayer {
        translationX = offsetX.value
    }
}

/**
 * Desplaza direccionalmente un icono o chevron al mantener presionado su contenedor interactivo.
 * Reutilizable en NierikaBackButton y filas de navegacion de ajustes.
 */
@Composable
fun Modifier.nierikaPressNudge(
    isPressed: Boolean,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 0.dp
): Modifier {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val progress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "nierikaPressNudge"
    )

    return this.graphicsLayer {
        translationX = offsetX.toPx() * progress
        translationY = offsetY.toPx() * progress
    }
}

/**
 * Ejecuta un pulso elastico de escala en fase de dibujo para confirmaciones o cambios de estado.
 * Reutilizable en copiado exitoso, retencion magnetica en 0, reactivacion de audio y badges.
 */
@Composable
fun Modifier.nierikaPopScale(
    trigger: Int,
    initialScale: Float = 0.72f
): Modifier {
    val motionStyle = MaterialTheme.motionStyle
    if (motionStyle == MotionStyle.REDUCED) return this

    val motionScheme = MaterialTheme.nierikaMotionScheme
    val scale = remember { Animatable(1f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            scale.snapTo(initialScale)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = motionScheme.fastSpatialSpec()
            )
        }
    }

    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Aplica latido asimetrico squash-and-stretch al marcar favorito y compresion breve al desmarcar.
 */
@Composable
fun Modifier.nierikaHeartBeat(
    likeTrigger: Int,
    unlikeTrigger: Int
): Modifier {
    val motionStyle = MaterialTheme.motionStyle
    if (motionStyle == MotionStyle.REDUCED) return this

    val motionScheme = MaterialTheme.nierikaMotionScheme
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }

    LaunchedEffect(likeTrigger) {
        if (likeTrigger > 0) {
            scaleXAnim.snapTo(0.68f)
            scaleYAnim.snapTo(1.34f)
            launch { scaleXAnim.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec()) }
            launch { scaleYAnim.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec()) }
        }
    }

    LaunchedEffect(unlikeTrigger) {
        if (unlikeTrigger > 0) {
            scaleXAnim.snapTo(0.84f)
            scaleYAnim.snapTo(0.84f)
            launch { scaleXAnim.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec()) }
            launch { scaleYAnim.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec()) }
        }
    }

    return this.graphicsLayer {
        scaleX = scaleXAnim.value
        scaleY = scaleYAnim.value
    }
}

/**
 * Dibuja 8 chispas radiales geometricas y un aro expansivo sin recorte sobre el contenedor exterior
 * del boton de favorito. Debe aplicarse fuera de cualquier Modifier.clip para garantizar visibilidad total.
 */
@Composable
fun Modifier.nierikaFavoriteBurst(
    trigger: Int,
    tokens: MicroMotionTokens = MaterialTheme.tokens.microMotion
): Modifier {
    val motionStyle = MaterialTheme.motionStyle
    if (motionStyle == MotionStyle.REDUCED) return this

    val motionScheme = MaterialTheme.nierikaMotionScheme
    val progress = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0.01f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = motionScheme.defaultEffectsSpec()
            )
            progress.snapTo(0f)
        }
    }

    return this.drawWithContent {
        drawContent()
        val p = progress.value
        if (p <= 0.005f || p >= 0.995f) return@drawWithContent

        val centerX = size.width * 0.5f
        val centerY = size.height * 0.5f
        val maxRadius = tokens.burstRadius.toPx()
        val largeDotPx = tokens.burstParticleLarge.toPx()
        val smallDotPx = tokens.burstParticleSmall.toPx()

        // Desaceleracion espacial cuadratica y contraccion de radio a cero al final del viaje
        val eased = 1f - (1f - p) * (1f - p)
        val sizeFactor = (1f - p).coerceIn(0f, 1f)

        // Aro sutil inicial que refuerza el impulso del estallido
        val ringStroke = (2.2.dp.toPx() * sizeFactor).coerceAtLeast(0f)
        if (ringStroke > 0.25f) {
            val ringRadius = maxRadius * (0.35f + 0.62f * eased)
            drawCircle(
                color = tokens.favoriteSparkSecondary.copy(alpha = 0.55f * sizeFactor),
                radius = ringRadius,
                center = Offset(centerX, centerY),
                style = Stroke(width = ringStroke)
            )
        }

        // 8 chispas radiales alternando radio y tono primario/secundario
        for (i in 0 until FAVORITE_BURST_PARTICLE_COUNT) {
            val isMajor = (i and 1) == 0
            val reach = if (isMajor) 1.12f else 0.92f
            val dist = maxRadius * (0.34f + reach * eased)
            val dotRadius = (if (isMajor) largeDotPx else smallDotPx) * sizeFactor
            if (dotRadius > 0.25f) {
                val ux = FAVORITE_BURST_UNIT_VECTORS[i * 2]
                val uy = FAVORITE_BURST_UNIT_VECTORS[i * 2 + 1]
                drawCircle(
                    color = if (isMajor) tokens.favoriteSparkPrimary else tokens.favoriteSparkSecondary,
                    radius = dotRadius,
                    center = Offset(centerX + ux * dist, centerY + uy * dist)
                )
            }
        }
    }
}

/**
 * Icono vectorial que transforma fluidamente el triangulo de Play en dos barras de Pausa en Canvas.
 * Reutiliza un unico Path recordado para evitar asignaciones de memoria durante la animacion.
 */
@Composable
fun NierikaPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val morph by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "nierikaPlayPauseMorph"
    )
    val leftPath = remember { Path() }
    val rightPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val t = morph.coerceIn(0f, 1f)
        val w = this.size.width
        val h = this.size.height

        fun sx(playFrac: Float, pauseFrac: Float): Float = w * (playFrac + (pauseFrac - playFrac) * t)
        fun sy(playFrac: Float, pauseFrac: Float): Float = h * (playFrac + (pauseFrac - playFrac) * t)

        // Mitad izquierda: lado izquierdo del triangulo -> barra izquierda de pausa
        leftPath.reset()
        leftPath.moveTo(sx(0.28f, 0.22f), sy(0.20f, 0.20f))
        leftPath.lineTo(sx(0.54f, 0.43f), sy(0.35f, 0.20f))
        leftPath.lineTo(sx(0.54f, 0.43f), sy(0.65f, 0.80f))
        leftPath.lineTo(sx(0.28f, 0.22f), sy(0.80f, 0.80f))
        leftPath.close()

        // Mitad derecha: punta del triangulo -> barra derecha de pausa
        rightPath.reset()
        rightPath.moveTo(sx(0.54f, 0.57f), sy(0.35f, 0.20f))
        rightPath.lineTo(sx(0.80f, 0.78f), sy(0.50f, 0.20f))
        rightPath.lineTo(sx(0.80f, 0.78f), sy(0.50f, 0.80f))
        rightPath.lineTo(sx(0.54f, 0.57f), sy(0.65f, 0.80f))
        rightPath.close()

        drawPath(path = leftPath, color = tint)
        drawPath(path = rightPath, color = tint)
    }
}

/**
 * Trazo vectorial progresivo de palomita Check dibujado en Canvas sin asignaciones por cuadro.
 * Usado en seleccion de celdas de cuadricula cuando no se muestra indice numerico.
 */
@Composable
fun NierikaAnimatedCheckmark(
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val motionStyle = MaterialTheme.motionStyle
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val progress = remember { Animatable(if (motionStyle == MotionStyle.REDUCED) 1f else 0f) }
    val checkPath = remember { Path() }

    LaunchedEffect(Unit) {
        if (motionStyle != MotionStyle.REDUCED) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = motionScheme.fastSpatialSpec()
            )
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val p = progress.value.coerceIn(0f, 1f)
        if (p <= 0.01f) return@Canvas

        val w = this.size.width
        val h = this.size.height
        val x0 = w * 0.20f
        val y0 = h * 0.52f
        val x1 = w * 0.42f
        val y1 = h * 0.74f
        val x2 = w * 0.82f
        val y2 = h * 0.28f

        checkPath.reset()
        checkPath.moveTo(x0, y0)
        if (p <= 0.42f) {
            val seg = p / 0.42f
            checkPath.lineTo(x0 + (x1 - x0) * seg, y0 + (y1 - y0) * seg)
        } else {
            val seg = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
            checkPath.lineTo(x1, y1)
            checkPath.lineTo(x1 + (x2 - x1) * seg, y1 + (y2 - y1) * seg)
        }

        drawPath(
            path = checkPath,
            color = tint,
            style = Stroke(
                width = (this.size.minDimension * 0.14f).coerceAtLeast(1.8.dp.toPx()),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
