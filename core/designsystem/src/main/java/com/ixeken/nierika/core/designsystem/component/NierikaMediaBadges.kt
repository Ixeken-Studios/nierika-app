package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.MediaBadgeTokens
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Variantes esteticas disponibles en designsystem para insignias sobre miniaturas.
 */
@Immutable
enum class BadgeVisualStyle {
    BLUR,
    SOLID_M3E,
    MINIMAL
}

/**
 * Escala uniforme de altura y cuerpo tipografico para todas las insignias de celda.
 */
@Immutable
enum class BadgeSizeScale {
    SMALL,
    MEDIUM,
    LARGE
}

/**
 * Esquina de anclaje en la celda donde se agrupan las insignias configuradas.
 */
@Immutable
enum class BadgeCornerAnchor {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END
}

/**
 * Rol posicional dentro de un Connected Badge Group para asignar curvaturas asimetricas.
 */
@Immutable
enum class ConnectedBadgeRole {
    SOLO,
    LEADING,
    MIDDLE,
    TRAILING
}

/**
 * Especificacion visual inmutable inyectada por CompositionLocal para evitar propagar
 * multiples preferencias de configuracion por cada firma de cuadricula.
 */
@Immutable
data class NierikaMediaBadgeSpec(
    val style: BadgeVisualStyle = BadgeVisualStyle.BLUR,
    val size: BadgeSizeScale = BadgeSizeScale.MEDIUM,
    val mediaTypeCorner: BadgeCornerAnchor = BadgeCornerAnchor.BOTTOM_START,
    val favoriteCorner: BadgeCornerAnchor = BadgeCornerAnchor.BOTTOM_END,
    val trashDaysCorner: BadgeCornerAnchor = BadgeCornerAnchor.TOP_END,
    val hazePerformanceMode: HazePerformanceMode = HazePerformanceMode.Default
)

val LocalMediaBadgeSpec = staticCompositionLocalOf { NierikaMediaBadgeSpec() }

/**
 * Metricas fisicas precomputadas por escala para eliminar asignaciones en cada celda.
 */
@Immutable
internal data class BadgeSizeMetrics(
    val height: Dp,
    val fontSize: TextUnit,
    val iconSize: Dp,
    val favIconSize: Dp,
    val horizontalPadding: Dp,
    val favGroupedHorizontalPadding: Dp,
    val cornerInset: Dp,
    val selectionShiftX: Dp
)

private val SmallBadgeMetrics = BadgeSizeMetrics(
    height = NierikaPrimitives.badgeHeightSmall,
    fontSize = 9.5.sp,
    iconSize = 10.dp,
    favIconSize = 11.dp,
    horizontalPadding = 5.dp,
    favGroupedHorizontalPadding = 4.5.dp,
    cornerInset = NierikaPrimitives.space4,
    selectionShiftX = 32.dp
)

private val MediumBadgeMetrics = BadgeSizeMetrics(
    height = NierikaPrimitives.badgeHeightMedium,
    fontSize = 10.5.sp,
    iconSize = 12.dp,
    favIconSize = 13.dp,
    horizontalPadding = 7.dp,
    favGroupedHorizontalPadding = 6.dp,
    cornerInset = NierikaPrimitives.space6,
    selectionShiftX = 34.dp
)

private val LargeBadgeMetrics = BadgeSizeMetrics(
    height = NierikaPrimitives.badgeHeightLarge,
    fontSize = 11.5.sp,
    iconSize = 14.dp,
    favIconSize = 15.dp,
    horizontalPadding = 8.dp,
    favGroupedHorizontalPadding = 7.dp,
    cornerInset = NierikaPrimitives.space6,
    selectionShiftX = 36.dp
)

/**
 * Resuelve la escala dimensional uniforme correspondiente a [size].
 */
internal fun resolveBadgeSizeMetrics(size: BadgeSizeScale): BadgeSizeMetrics = when (size) {
    BadgeSizeScale.SMALL -> SmallBadgeMetrics
    BadgeSizeScale.MEDIUM -> MediumBadgeMetrics
    BadgeSizeScale.LARGE -> LargeBadgeMetrics
}

/**
 * Calcula el rol posicional de una insignia dentro de su esquina para formar
 * un Connected Badge Group cuando dos o mas elementos comparten ubicacion.
 */
fun resolveConnectedBadgeRole(totalInCorner: Int, indexInCorner: Int): ConnectedBadgeRole = when {
    totalInCorner <= 1 -> ConnectedBadgeRole.SOLO
    indexInCorner <= 0 -> ConnectedBadgeRole.LEADING
    indexInCorner >= totalInCorner - 1 -> ConnectedBadgeRole.TRAILING
    else -> ConnectedBadgeRole.MIDDLE
}

/**
 * Resuelve la forma estatica preinstanciada del sistema de tokens segun [role].
 */
@ReadOnlyComposable
internal fun resolveConnectedBadgeShape(
    role: ConnectedBadgeRole,
    tokens: MediaBadgeTokens
): Shape = when (role) {
    ConnectedBadgeRole.SOLO -> tokens.soloShape
    ConnectedBadgeRole.LEADING -> tokens.leadingShape
    ConnectedBadgeRole.MIDDLE -> tokens.middleShape
    ConnectedBadgeRole.TRAILING -> tokens.trailingShape
}

/**
 * Formatea duraciones en milisegundos con aritmetica entera pura evitando asignaciones
 * y sobrecarga de formateadores por cada celda de la cuadricula.
 */
fun formatMediaDurationText(durationMillis: Long): String {
    if (durationMillis <= 0L) return ""
    val totalSeconds = durationMillis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return buildString(8) {
        if (hours > 0L) {
            append(hours)
            append(':')
            if (minutes < 10L) append('0')
        }
        append(minutes)
        append(':')
        if (seconds < 10L) append('0')
        append(seconds)
    }
}

private enum class ActiveBadgeKind {
    GIF,
    VIDEO,
    FAVORITE,
    TRASH_DAYS
}

/**
 * Capa unificada de insignias para celdas fotograficas, videos, GIFs y papelera.
 * Agrupa automaticamente las insignias coincidentes por esquina en un Connected Badge Group
 * de Material 3 Expressive, respeta el perfil de rendimiento de Haze y desplaza elementos en
 * esquina superior izquierda cuando el modo de seleccion multiple esta activo.
 */
@Composable
fun BoxScope.NierikaMediaBadgesOverlay(
    isVideo: Boolean,
    isGif: Boolean,
    durationMillis: Long,
    isFavorite: Boolean,
    trashDaysRemaining: Int? = null,
    isSelectionModeActive: Boolean = false,
    hazeState: HazeState? = null,
    spec: NierikaMediaBadgeSpec = LocalMediaBadgeSpec.current
) {
    val showGif = isGif && !isVideo
    val showVideo = isVideo
    val showTrash = trashDaysRemaining != null
    if (!showGif && !showVideo && !isFavorite && !showTrash) return

    val badgeTokens = MaterialTheme.tokens.mediaBadge
    val metrics = resolveBadgeSizeMetrics(spec.size)
    val motionScheme = MaterialTheme.nierikaMotionScheme

    var previousFavorite by remember { mutableStateOf(isFavorite) }
    val shouldPopFavorite = isFavorite && !previousFavorite
    LaunchedEffect(isFavorite) {
        previousFavorite = isFavorite
    }

    val badgeHazeStyle = if (spec.style == BadgeVisualStyle.BLUR && hazeState != null) {
        remember(badgeTokens.blurRadius, badgeTokens.blurContainerTint) {
            val darkTint = HazeColorEffect.tint(badgeTokens.blurContainerTint)
            HazeBlurStyle {
                blurRadius(badgeTokens.blurRadius)
                noiseFactor(0f)
                backgroundColor(Color.Transparent)
                colorEffects(listOf(darkTint))
                fallbackColorEffect(darkTint)
            }
        }
    } else {
        null
    }

    for (corner in BadgeCornerAnchor.entries) {
        val includeMedia = (showGif || showVideo) && spec.mediaTypeCorner == corner
        val includeTrash = showTrash && spec.trashDaysCorner == corner
        val includeFav = isFavorite && spec.favoriteCorner == corner
        val countInCorner = (if (includeMedia) 1 else 0) +
            (if (includeTrash) 1 else 0) +
            (if (includeFav) 1 else 0)

        if (countInCorner == 0) continue

        val cornerAlignment = when (corner) {
            BadgeCornerAnchor.TOP_START -> Alignment.TopStart
            BadgeCornerAnchor.TOP_END -> Alignment.TopEnd
            BadgeCornerAnchor.BOTTOM_START -> Alignment.BottomStart
            BadgeCornerAnchor.BOTTOM_END -> Alignment.BottomEnd
        }

        val shiftX by animateDpAsState(
            targetValue = if (corner == BadgeCornerAnchor.TOP_START && isSelectionModeActive) {
                metrics.selectionShiftX
            } else {
                0.dp
            },
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "badgeSelectionShift"
        )

        val itemGap = if (spec.style == BadgeVisualStyle.MINIMAL) {
            badgeTokens.minimalGap
        } else {
            badgeTokens.connectedGap
        }

        Row(
            modifier = Modifier
                .align(cornerAlignment)
                .offset { IntOffset(shiftX.roundToPx(), 0) }
                .padding(metrics.cornerInset),
            horizontalArrangement = Arrangement.spacedBy(itemGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            var slotIndex = 0

            if (includeMedia) {
                val role = resolveConnectedBadgeRole(countInCorner, slotIndex++)
                if (showGif) {
                    GifBadge(
                        role = role,
                        spec = spec,
                        metrics = metrics,
                        badgeTokens = badgeTokens,
                        hazeState = hazeState,
                        hazeBlurStyle = badgeHazeStyle
                    )
                } else {
                    VideoDurationBadge(
                        durationMillis = durationMillis,
                        role = role,
                        spec = spec,
                        metrics = metrics,
                        badgeTokens = badgeTokens,
                        hazeState = hazeState,
                        hazeBlurStyle = badgeHazeStyle
                    )
                }
            }

            if (includeTrash) {
                val role = resolveConnectedBadgeRole(countInCorner, slotIndex++)
                TrashDaysBadge(
                    daysRemaining = trashDaysRemaining,
                    role = role,
                    spec = spec,
                    metrics = metrics,
                    badgeTokens = badgeTokens,
                    hazeState = hazeState,
                    hazeBlurStyle = badgeHazeStyle
                )
            }

            if (includeFav) {
                val role = resolveConnectedBadgeRole(countInCorner, slotIndex)
                FavoriteBadge(
                    role = role,
                    spec = spec,
                    metrics = metrics,
                    badgeTokens = badgeTokens,
                    hazeState = hazeState,
                    hazeBlurStyle = badgeHazeStyle,
                    animatePop = shouldPopFavorite
                )
            }
        }
    }
}

/**
 * Insignia uniforme para identificar archivos GIF animados en cuadriculas.
 */
@Composable
fun GifBadge(
    modifier: Modifier = Modifier,
    role: ConnectedBadgeRole = ConnectedBadgeRole.SOLO,
    spec: NierikaMediaBadgeSpec = LocalMediaBadgeSpec.current
) {
    val badgeTokens = MaterialTheme.tokens.mediaBadge
    val metrics = resolveBadgeSizeMetrics(spec.size)
    GifBadge(
        role = role,
        spec = spec,
        metrics = metrics,
        badgeTokens = badgeTokens,
        hazeState = null,
        hazeBlurStyle = null,
        modifier = modifier
    )
}

@Composable
private fun GifBadge(
    role: ConnectedBadgeRole,
    spec: NierikaMediaBadgeSpec,
    metrics: BadgeSizeMetrics,
    badgeTokens: MediaBadgeTokens,
    hazeState: HazeState?,
    hazeBlurStyle: HazeBlurStyle?,
    modifier: Modifier = Modifier
) {
    val shape = resolveConnectedBadgeShape(role, badgeTokens)
    val contentColor = resolveBadgeContentColor(ActiveBadgeKind.GIF, spec.style, badgeTokens, daysRemaining = 0)
    val containerColor = resolveBadgeContainerColor(ActiveBadgeKind.GIF, spec.style, badgeTokens, daysRemaining = 0)
    val labelStyle = rememberBadgeLabelStyle(metrics.fontSize, FontWeight.Bold, spec.style, badgeTokens)

    Box(
        modifier = modifier
            .mediaBadgeSurface(
                height = metrics.height,
                width = null,
                horizontalPadding = metrics.horizontalPadding,
                shape = shape,
                style = spec.style,
                solidOrBlurColor = containerColor,
                haloColor = badgeTokens.minimalHaloColor,
                hazeState = hazeState,
                hazeBlurStyle = hazeBlurStyle,
                performanceMode = spec.hazePerformanceMode
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.badge_gif),
            color = contentColor,
            style = labelStyle,
            maxLines = 1
        )
    }
}

/**
 * Insignia uniforme para mostrar la duracion de videos con cifras tabulares.
 */
@Composable
fun VideoDurationBadge(
    durationMillis: Long = 0L,
    modifier: Modifier = Modifier,
    role: ConnectedBadgeRole = ConnectedBadgeRole.SOLO,
    spec: NierikaMediaBadgeSpec = LocalMediaBadgeSpec.current
) {
    val badgeTokens = MaterialTheme.tokens.mediaBadge
    val metrics = resolveBadgeSizeMetrics(spec.size)
    VideoDurationBadge(
        durationMillis = durationMillis,
        role = role,
        spec = spec,
        metrics = metrics,
        badgeTokens = badgeTokens,
        hazeState = null,
        hazeBlurStyle = null,
        modifier = modifier
    )
}

@Composable
private fun VideoDurationBadge(
    durationMillis: Long,
    role: ConnectedBadgeRole,
    spec: NierikaMediaBadgeSpec,
    metrics: BadgeSizeMetrics,
    badgeTokens: MediaBadgeTokens,
    hazeState: HazeState?,
    hazeBlurStyle: HazeBlurStyle?,
    modifier: Modifier = Modifier
) {
    val formattedTime = remember(durationMillis) { formatMediaDurationText(durationMillis) }
    val shape = resolveConnectedBadgeShape(role, badgeTokens)
    val contentColor = resolveBadgeContentColor(ActiveBadgeKind.VIDEO, spec.style, badgeTokens, daysRemaining = 0)
    val containerColor = resolveBadgeContainerColor(ActiveBadgeKind.VIDEO, spec.style, badgeTokens, daysRemaining = 0)
    val labelStyle = rememberBadgeLabelStyle(metrics.fontSize, FontWeight.SemiBold, spec.style, badgeTokens)

    Row(
        modifier = modifier
            .mediaBadgeSurface(
                height = metrics.height,
                width = null,
                horizontalPadding = metrics.horizontalPadding,
                shape = shape,
                style = spec.style,
                solidOrBlurColor = containerColor,
                haloColor = badgeTokens.minimalHaloColor,
                hazeState = hazeState,
                hazeBlurStyle = hazeBlurStyle,
                performanceMode = spec.hazePerformanceMode
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
    ) {
        Icon(
            painter = painterResource(NierikaIcons.PlayArrow),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(metrics.iconSize)
        )
        if (formattedTime.isNotEmpty()) {
            Text(
                text = formattedTime,
                color = contentColor,
                style = labelStyle,
                maxLines = 1
            )
        }
    }
}

/**
 * Insignia uniforme para elementos en papelera indicando dias restantes antes del borrado definitivo.
 */
@Composable
fun TrashDaysBadge(
    daysRemaining: Int,
    modifier: Modifier = Modifier,
    role: ConnectedBadgeRole = ConnectedBadgeRole.SOLO,
    spec: NierikaMediaBadgeSpec = LocalMediaBadgeSpec.current
) {
    val badgeTokens = MaterialTheme.tokens.mediaBadge
    val metrics = resolveBadgeSizeMetrics(spec.size)
    TrashDaysBadge(
        daysRemaining = daysRemaining,
        role = role,
        spec = spec,
        metrics = metrics,
        badgeTokens = badgeTokens,
        hazeState = null,
        hazeBlurStyle = null,
        modifier = modifier
    )
}

@Composable
private fun TrashDaysBadge(
    daysRemaining: Int,
    role: ConnectedBadgeRole,
    spec: NierikaMediaBadgeSpec,
    metrics: BadgeSizeMetrics,
    badgeTokens: MediaBadgeTokens,
    hazeState: HazeState?,
    hazeBlurStyle: HazeBlurStyle?,
    modifier: Modifier = Modifier
) {
    val shape = resolveConnectedBadgeShape(role, badgeTokens)
    val contentColor = resolveBadgeContentColor(ActiveBadgeKind.TRASH_DAYS, spec.style, badgeTokens, daysRemaining)
    val containerColor = resolveBadgeContainerColor(ActiveBadgeKind.TRASH_DAYS, spec.style, badgeTokens, daysRemaining)
    val iconTint = when {
        spec.style == BadgeVisualStyle.SOLID_M3E && daysRemaining > 3 -> MaterialTheme.tokens.colors.primary
        else -> contentColor
    }
    val labelStyle = rememberBadgeLabelStyle(metrics.fontSize, FontWeight.Bold, spec.style, badgeTokens)

    Row(
        modifier = modifier
            .mediaBadgeSurface(
                height = metrics.height,
                width = null,
                horizontalPadding = metrics.horizontalPadding,
                shape = shape,
                style = spec.style,
                solidOrBlurColor = containerColor,
                haloColor = badgeTokens.minimalHaloColor,
                hazeState = hazeState,
                hazeBlurStyle = hazeBlurStyle,
                performanceMode = spec.hazePerformanceMode
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
    ) {
        Icon(
            painter = painterResource(NierikaIcons.Schedule),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(metrics.iconSize)
        )
        Text(
            text = stringResource(R.string.badge_trash_days_format, daysRemaining),
            color = contentColor,
            style = labelStyle,
            maxLines = 1
        )
    }
}

/**
 * Insignia de favorito con altura uniforme y corazon fijo #E91E63 en los tres estilos visuales.
 */
@Composable
fun FavoriteBadge(
    modifier: Modifier = Modifier,
    role: ConnectedBadgeRole = ConnectedBadgeRole.SOLO,
    spec: NierikaMediaBadgeSpec = LocalMediaBadgeSpec.current
) {
    val badgeTokens = MaterialTheme.tokens.mediaBadge
    val metrics = resolveBadgeSizeMetrics(spec.size)
    FavoriteBadge(
        role = role,
        spec = spec,
        metrics = metrics,
        badgeTokens = badgeTokens,
        hazeState = null,
        hazeBlurStyle = null,
        animatePop = false,
        modifier = modifier
    )
}

@Composable
private fun FavoriteBadge(
    role: ConnectedBadgeRole,
    spec: NierikaMediaBadgeSpec,
    metrics: BadgeSizeMetrics,
    badgeTokens: MediaBadgeTokens,
    hazeState: HazeState?,
    hazeBlurStyle: HazeBlurStyle?,
    animatePop: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = resolveConnectedBadgeShape(role, badgeTokens)
    val containerColor = resolveBadgeContainerColor(ActiveBadgeKind.FAVORITE, spec.style, badgeTokens, daysRemaining = 0)
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val popScale = remember { Animatable(1f) }

    // Dispara rebote elastico solo cuando el usuario marca favorito sin animar el reciclaje en scroll
    LaunchedEffect(animatePop) {
        if (animatePop) {
            popScale.snapTo(0.75f)
            popScale.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec())
        }
    }

    val isSolo = role == ConnectedBadgeRole.SOLO

    Box(
        modifier = modifier
            .mediaBadgeSurface(
                height = metrics.height,
                width = if (isSolo) metrics.height else null,
                horizontalPadding = if (isSolo) 0.dp else metrics.favGroupedHorizontalPadding,
                shape = shape,
                style = spec.style,
                solidOrBlurColor = containerColor,
                haloColor = badgeTokens.minimalHaloColor,
                hazeState = hazeState,
                hazeBlurStyle = hazeBlurStyle,
                performanceMode = spec.hazePerformanceMode
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(NierikaIcons.Favorite),
            contentDescription = stringResource(R.string.action_favorite),
            tint = badgeTokens.favoriteHeartColor,
            modifier = Modifier
                .size(metrics.favIconSize)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
        )
    }
}

/**
 * Aplica superficie, recorte y fondo sin bordes manteniendo orden estricto de modificadores.
 * En modo MINIMAL evita contenedores y pinta un microhalo radial directo en fase DrawScope.
 */
private fun Modifier.mediaBadgeSurface(
    height: Dp,
    width: Dp?,
    horizontalPadding: Dp,
    shape: Shape,
    style: BadgeVisualStyle,
    solidOrBlurColor: Color,
    haloColor: Color,
    hazeState: HazeState?,
    hazeBlurStyle: HazeBlurStyle?,
    performanceMode: HazePerformanceMode
): Modifier {
    val sizedModifier = if (width != null) {
        this.size(width = width, height = height)
    } else {
        this.height(height)
    }
    val clippedModifier = sizedModifier.clip(shape)

    val surfacedModifier = when (style) {
        BadgeVisualStyle.BLUR -> {
            if (hazeState != null && hazeBlurStyle != null) {
                clippedModifier.hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = hazeBlurStyle,
                    performanceMode = performanceMode
                )
            } else {
                clippedModifier.background(solidOrBlurColor)
            }
        }
        BadgeVisualStyle.SOLID_M3E -> clippedModifier.background(solidOrBlurColor)
        BadgeVisualStyle.MINIMAL -> clippedModifier.drawWithCache {
            val radius = size.maxDimension * 0.72f
            val centerOffset = Offset(size.width * 0.5f, size.height * 0.5f)
            val brush = Brush.radialGradient(
                colors = listOf(haloColor, Color.Transparent),
                center = centerOffset,
                radius = radius
            )
            onDrawBehind {
                drawCircle(
                    brush = brush,
                    radius = radius,
                    center = centerOffset
                )
            }
        }
    }

    return if (horizontalPadding > 0.dp) {
        surfacedModifier.padding(horizontal = horizontalPadding)
    } else {
        surfacedModifier
    }
}

@Composable
@ReadOnlyComposable
private fun resolveBadgeContainerColor(
    kind: ActiveBadgeKind,
    style: BadgeVisualStyle,
    tokens: MediaBadgeTokens,
    daysRemaining: Int
): Color = when (style) {
    BadgeVisualStyle.BLUR -> tokens.blurContainerTint
    BadgeVisualStyle.MINIMAL -> Color.Transparent
    BadgeVisualStyle.SOLID_M3E -> when (kind) {
        ActiveBadgeKind.GIF, ActiveBadgeKind.VIDEO -> tokens.solidMediaContainer
        ActiveBadgeKind.FAVORITE -> tokens.solidFavoriteContainer
        ActiveBadgeKind.TRASH_DAYS -> if (daysRemaining <= 3) {
            MaterialTheme.tokens.colors.errorContainer
        } else {
            tokens.solidTrashContainer
        }
    }
}

@Composable
@ReadOnlyComposable
private fun resolveBadgeContentColor(
    kind: ActiveBadgeKind,
    style: BadgeVisualStyle,
    tokens: MediaBadgeTokens,
    daysRemaining: Int
): Color = when (style) {
    BadgeVisualStyle.BLUR -> tokens.blurContentColor
    BadgeVisualStyle.MINIMAL -> tokens.minimalContentColor
    BadgeVisualStyle.SOLID_M3E -> when (kind) {
        ActiveBadgeKind.GIF, ActiveBadgeKind.VIDEO -> tokens.solidMediaContent
        ActiveBadgeKind.FAVORITE -> tokens.favoriteHeartColor
        ActiveBadgeKind.TRASH_DAYS -> if (daysRemaining <= 3) {
            MaterialTheme.tokens.colors.onErrorContainer
        } else {
            tokens.solidTrashContent
        }
    }
}

@Composable
private fun rememberBadgeLabelStyle(
    fontSize: TextUnit,
    fontWeight: FontWeight,
    style: BadgeVisualStyle,
    badgeTokens: MediaBadgeTokens
): TextStyle {
    val haloColor = badgeTokens.minimalHaloColor
    return remember(fontSize, fontWeight, style, haloColor) {
        TextStyle(
            fontSize = fontSize,
            fontWeight = fontWeight,
            lineHeight = fontSize,
            fontFeatureSettings = "tnum",
            shadow = if (style == BadgeVisualStyle.MINIMAL) {
                Shadow(
                    color = haloColor,
                    offset = Offset.Zero,
                    blurRadius = 6f
                )
            } else {
                null
            }
        )
    }
}
