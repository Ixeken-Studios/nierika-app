package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.motionStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaPressNudge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Separación métrica contenida entre elementos adyacentes de un grupo segmentado.
 * Se define en 3 dp para erradicar las líneas divisorias artificiales continuas
 * y proporcionar contención visual inmediata alineada a Material 3 Expressive.
 */
val NierikaSegmentedGap: Dp = 3.dp

/**
 * Catálogo inmutable de formas segmentadas preinstanciadas estáticamente.
 * Se mantienen como objetos constantes para eliminar por completo la reserva
 * de instancias de RoundedCornerShape en los ciclos de composición y recomposición,
 * garantizando cero recolecciones de basura durante el scroll de listas extensas.
 */
@Immutable
object NierikaSegmentedShapes {
    val Single: Shape = RoundedCornerShape(16.dp)
    val Top: Shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    val Middle: Shape = RoundedCornerShape(4.dp)
    val Bottom: Shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)

    /**
     * Resuelve de forma determinista en tiempo constante la geometría de bordes
     * correspondiente a la posición ordinal del elemento dentro del grupo.
     */
    fun forIndex(index: Int, count: Int): Shape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index == count - 1 -> Bottom
        else -> Middle
    }
}

/**
 * Modificador reactivo que introduce una entrada en cascada escalonada a listas y tarjetas segmentadas.
 * Conforme a la arquitectura probada en Ulama y las especificaciones de Material 3 Expressive,
 * desacopla la traslación espacial de la opacidad en canales independientes y delega su lectura
 * estrictamente a la fase de dibujado en [Modifier.graphicsLayer] para erradicar recomposiciones.
 *
 * Cada elemento inicia con opacidad cero y un desplazamiento vertical. Al cumplirse el retardo escalonado
 * correspondiente a su posición ordinal dentro de la colección, dispara en paralelo:
 * - Animación de opacidad a 1.0 mediante [NierikaMotionScheme.fastEffectsSpec].
 * - Animación de traslación espacial a 0.0 mediante [NierikaMotionScheme.fastSpatialSpec].
 *
 * En modo Reducido o ante índices negativos, desactiva la animación para garantizar máxima accesibilidad.
 *
 * @param index Posición ordinal del elemento en la lista para calcular el retardo escalonado.
 * @param key Clave de estado para reiniciar la animación cuando el elemento o contenedor cambia de contexto.
 * @param initialOffsetY Desplazamiento inicial personalizado en el eje Y (opcional; si es nulo, se deduce de [motionStyle]).
 * @param motionStyle Configuración de movimiento a consultar, enlazada por defecto a [MaterialTheme.motionStyle].
 */
@Composable
fun Modifier.cascadeItemEntrance(
    index: Int,
    key: Any? = Unit,
    initialOffsetY: Dp? = null,
    motionStyle: MotionStyle = MaterialTheme.motionStyle
): Modifier {
    if (motionStyle == MotionStyle.REDUCED || index < 0) return this

    val translationProgress = remember(key) { Animatable(0f) }
    val alphaProgress = remember(key) { Animatable(0f) }
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val defaultOffsetY = when (motionStyle) {
        MotionStyle.EXPRESSIVE -> 32.dp
        MotionStyle.STANDARD -> 20.dp
        MotionStyle.REDUCED -> 0.dp
    }
    val startOffsetY = initialOffsetY ?: defaultOffsetY
    val startOffsetYPx = with(density) { startOffsetY.toPx() }

    val delayStep = when (motionStyle) {
        MotionStyle.EXPRESSIVE -> 45L
        MotionStyle.STANDARD -> 30L
        MotionStyle.REDUCED -> 0L
    }
    val maxDelayMs = when (motionStyle) {
        MotionStyle.EXPRESSIVE -> 280L
        MotionStyle.STANDARD -> 180L
        MotionStyle.REDUCED -> 0L
    }
    val delayMs = remember(index, motionStyle) {
        (index * delayStep).coerceAtMost(maxDelayMs)
    }

    LaunchedEffect(key) {
        if (delayMs > 0L) {
            delay(delayMs)
        }
        launch {
            alphaProgress.animateTo(
                targetValue = 1f,
                animationSpec = motionScheme.fastEffectsSpec()
            )
        }
        launch {
            translationProgress.animateTo(
                targetValue = 1f,
                animationSpec = motionScheme.fastSpatialSpec()
            )
        }
    }

    return this.graphicsLayer {
        alpha = alphaProgress.value.coerceIn(0f, 1f)
        translationY = (1f - translationProgress.value) * startOffsetYPx
    }
}

/**
 * Encabezado estructural para secciones de configuración segmentadas.
 * Estandariza la jerarquía tipográfica, el contraste tonal del subtítulo
 * y el espaciado perimetral en todas las pantallas del módulo de ajustes.
 */
@Composable
fun NierikaSegmentedSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = MaterialTheme.tokens
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
    ) {
        Text(
            text = title,
            color = tokens.colors.onSurfaceVariant,
            style = tokens.typography.title,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = tokens.spacing.inlineGap)
        )
        content()
    }
}

/**
 * Contenedor vertical de elementos de lista segmentada.
 * Agrupa filas independientes preservando una separación uniforme de 3 dp
 * sin imponer fondos agregados opacos ni divisores perimetrales intrusivos.
 */
@Composable
fun NierikaSegmentedGroup(
    modifier: Modifier = Modifier,
    isSelectableGroup: Boolean = false,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isSelectableGroup) Modifier.selectableGroup() else Modifier),
        verticalArrangement = Arrangement.spacedBy(NierikaSegmentedGap)
    ) {
        content()
    }
}

private fun State<Dp>.asCornerSize(): CornerSize = object : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = with(density) { value.toPx() }
}

/**
 * Fila segmentada seleccionable Material 3 Expressive con metamorfosis elastica de esquinas,
 * transicion tonal hacia `primaryContainer`, badge squircle animado e insignia de confirmacion.
 * Lee los radios animados exclusivamente en fase de contorno evitando recomposiciones por fotograma.
 */
@Composable
fun NierikaSegmentedRadioItem(
    title: String,
    isSelected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    titleFontFamily: FontFamily? = null,
    subtitleFontFamily: FontFamily? = null,
    cascadeIndex: Int = index,
    cascadeKey: Any? = Unit,
    bottomContent: (@Composable () -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens
    val segTokens = tokens.segmentedList
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val isSingle = count <= 1
    val isFirst = index == 0
    val isLast = index == count - 1

    val topCornerState = animateDpAsState(
        targetValue = when {
            isSelected -> segTokens.selectedCorner
            isSingle || isFirst -> segTokens.outerCorner
            else -> segTokens.innerCorner
        },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segRadioTopCorner"
    )
    val bottomCornerState = animateDpAsState(
        targetValue = when {
            isSelected -> segTokens.selectedCorner
            isSingle || isLast -> segTokens.outerCorner
            else -> segTokens.innerCorner
        },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segRadioBottomCorner"
    )
    val iconCornerState = animateDpAsState(
        targetValue = if (isSelected) segTokens.iconSelectedCorner else segTokens.iconRestCorner,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "segRadioIconCorner"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) segTokens.selectedContainerColor else segTokens.containerColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "segRadioBg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isSelected) segTokens.selectedContentColor else segTokens.contentColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "segRadioTitle"
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (isSelected) segTokens.selectedSubtitleColor else segTokens.subtitleColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "segRadioSub"
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (isSelected) segTokens.selectedIconContainerColor else segTokens.iconContainerColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "segRadioIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) segTokens.selectedIconTint else segTokens.iconTint,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "segRadioIconFg"
    )

    // Lee los estados de esquina solo en fase de contorno sin recomponer por fotograma
    val cardShape: Shape = remember(index, count) {
        val topCorner = topCornerState.asCornerSize()
        val bottomCorner = bottomCornerState.asCornerSize()
        RoundedCornerShape(
            topStart = topCorner,
            topEnd = topCorner,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner
        )
    }
    val iconBadgeShape: Shape = remember {
        RoundedCornerShape(iconCornerState.asCornerSize())
    }
    val cascadeMod = if (cascadeIndex >= 0) {
        Modifier.cascadeItemEntrance(index = cascadeIndex, key = cascadeKey)
    } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(cascadeMod)
            .clip(cardShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = isSelected }
            .background(containerColor)
            .padding(tokens.spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(tokens.spacing.touchTargetMin - tokens.spacing.elementGap)
                        .clip(iconBadgeShape)
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(tokens.spacing.mediumGap + tokens.spacing.elementGap)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap / 2)
            ) {
                Text(
                    text = title,
                    style = tokens.typography.title,
                    color = titleColor,
                    fontFamily = titleFontFamily,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                )
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        style = tokens.typography.body,
                        color = subtitleColor,
                        fontFamily = subtitleFontFamily
                    )
                }
            }

            AnimatedVisibility(
                visible = isSelected,
                enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()),
                exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec())
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.spacing.sectionGap)
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Check),
                        contentDescription = null,
                        tint = tokens.colors.onPrimary,
                        modifier = Modifier.size(tokens.spacing.inlineGap * 3.5f)
                    )
                }
            }
        }

        if (bottomContent != null) {
            bottomContent()
        }
    }
}

/**
 * Fila segmentada de navegación táctil para pantallas secundarias o selectores modales.
 * Confiere contención visual individual mediante la silueta segmentada provista,
 * confina la retroalimentación táctil de onda dentro de su perímetro geométrico
 * y suministra un blanco táctil accesible sin dependencias redundantes.
 */
@Composable
fun NierikaSegmentedNavigationItem(
    title: String,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    painter: Painter? = null,
    enabled: Boolean = true,
    cascadeIndex: Int = -1,
    cascadeKey: Any? = Unit,
    containerColor: Color = MaterialTheme.tokens.card.containerSurface,
    contentColor: Color = MaterialTheme.tokens.colors.onSurface,
    subtitleColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant,
    iconTint: Color = MaterialTheme.tokens.colors.primary
) {
    val tokens = MaterialTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cascadeMod = if (cascadeIndex >= 0) {
        Modifier.cascadeItemEntrance(index = cascadeIndex, key = cascadeKey)
    } else Modifier
    val effectiveAlpha = if (enabled) 1f else 0.45f

    ListItem(
        supportingContent = if (!subtitle.isNullOrEmpty()) {
            {
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    style = tokens.typography.body
                )
            }
        } else null,
        leadingContent = when {
            icon != null -> {
                {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(tokens.spacing.sectionGap)
                    )
                }
            }
            painter != null -> {
                {
                    Icon(
                        painter = painter,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(tokens.spacing.sectionGap)
                    )
                }
            }
            else -> null
        },
        trailingContent = {
            Icon(
                painter = painterResource(NierikaIcons.KeyboardArrowRight),
                contentDescription = null,
                tint = tokens.colors.onSurfaceVariant,
                modifier = Modifier
                    .size(tokens.spacing.sectionGap)
                    .nierikaPressNudge(isPressed = isPressed, offsetX = tokens.microMotion.nudgeDistance)
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = containerColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(cascadeMod)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .graphicsLayer { alpha = effectiveAlpha }
    ) {
        Text(
            text = title,
            color = contentColor,
            style = tokens.typography.title,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Fila segmentada con conmutador binario reactivo.
 * Integra SwitchWithThumbIcon en el extremo posterior y permite activar
 * el cambio de estado tanto desde el control deslizable como pulsando
 * cualquier coordenada de la superficie accesible de la tarjeta.
 */
@Composable
fun NierikaSegmentedSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    cascadeIndex: Int = -1,
    cascadeKey: Any? = Unit,
    containerColor: Color = MaterialTheme.tokens.card.containerSurface,
    contentColor: Color = MaterialTheme.tokens.colors.onSurface,
    iconTint: Color = MaterialTheme.tokens.colors.primary
) {
    val tokens = MaterialTheme.tokens
    val cascadeMod = if (cascadeIndex >= 0) {
        Modifier.cascadeItemEntrance(index = cascadeIndex, key = cascadeKey)
    } else Modifier

    ListItem(
        supportingContent = if (!subtitle.isNullOrEmpty()) {
            {
                Text(
                    text = subtitle,
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body
                )
            }
        } else null,
        leadingContent = if (icon != null) {
            {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(tokens.spacing.sectionGap)
                )
            }
        } else null,
        trailingContent = {
            SwitchWithThumbIcon(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = containerColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(cascadeMod)
            .clip(shape)
            .clickable { onCheckedChange(!checked) }
    ) {
        Text(
            text = title,
            color = contentColor,
            style = tokens.typography.title,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Tarjeta segmentada para componentes interactivos personalizados.
 * Permite alojar deslizadores continuos, selectores de escala o grupos de botones
 * dentro de la misma morfología de esquinas exteriores e interiores y cadencia de cascada.
 */
@Composable
fun NierikaSegmentedCustomItem(
    shape: Shape,
    modifier: Modifier = Modifier,
    cascadeIndex: Int = -1,
    cascadeKey: Any? = Unit,
    containerColor: Color = MaterialTheme.tokens.card.containerSurface,
    content: @Composable () -> Unit
) {
    val cascadeMod = if (cascadeIndex >= 0) {
        Modifier.cascadeItemEntrance(index = cascadeIndex, key = cascadeKey)
    } else Modifier
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(cascadeMod)
            .clip(shape)
            .background(containerColor)
    ) {
        content()
    }
}
