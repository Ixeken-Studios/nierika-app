package com.ixeken.nierika.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Barra de navegacion flotante experimental en capsula unificada inspirada en Material 3 Expressive.
 * Coordina la contraccion y expansion mediante un unico progreso espacial continuo gobernado por
 * defaultSpatialSpec para transformar simultaneamente ancho, altura, centrado de icono y escala
 * de etiqueta en un solo movimiento elastico sin pasos intermedios ni saltos de layout.
 */
@Composable
fun <T> NierikaExperimentalPillNavBar(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    showSearchButton: Boolean = true,
    isCollapsed: Boolean = false,
    onExpandRequest: () -> Unit = {},
    isCompactPreview: Boolean = false,
    backgroundColor: Color = MaterialTheme.tokens.colors.surfaceContainerHigh,
    indicatorColor: Color = MaterialTheme.tokens.colors.primary,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimary,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    val effectiveCollapsed = isCollapsed && !isCompactPreview

    val expandFraction by animateFloatAsState(
        targetValue = if (effectiveCollapsed) 0f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "expPillExpandFraction"
    )

    val springFraction = expandFraction.coerceIn(-0.08f, 1.08f)
    val barHeight = if (isCompactPreview) {
        NierikaPrimitives.space56
    } else {
        lerp(NierikaPrimitives.space48, tokens.floatingBar.height, springFraction)
    }

    val searchLabel = stringResource(R.string.action_search)
    val totalCount = items.size + if (showSearchButton) 1 else 0
    val selectedIndex = remember(items, selectedDestination) {
        items.indexOfFirst { it.destination == selectedDestination }.coerceAtLeast(0)
    }

    var scrubbedIndex by remember { mutableStateOf<Int?>(null) }
    val activeIndex = (scrubbedIndex ?: selectedIndex).coerceIn(0, (totalCount - 1).coerceAtLeast(0))

    val itemBounds = remember(totalCount) { IntArray(totalCount * 2) }
    val animatedIndex = remember { Animatable(selectedIndex.toFloat()) }
    val spatialSpec = motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(activeIndex) {
        animatedIndex.animateTo(activeIndex.toFloat(), spatialSpec)
    }

    val indicatorCornerPercent by animateIntAsState(
        targetValue = if (scrubbedIndex != null) 28 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "expPillScrubCorner"
    )

    val currentItems by rememberUpdatedState(items)
    val currentSelectedDestination by rememberUpdatedState(selectedDestination)
    val currentOnItemSelect by rememberUpdatedState(onItemSelect)
    val currentOnSearchClick by rememberUpdatedState(onSearchClick)
    val currentOnExpandRequest by rememberUpdatedState(onExpandRequest)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)

    Surface(
        shape = tokens.shapes.pill,
        color = backgroundColor,
        shadowElevation = 6.dp,
        tonalElevation = 6.dp,
        modifier = modifier.height(barHeight)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .drawBehind {
                    if (totalCount > 0) {
                        val maxSegmentStart = (totalCount - 2).coerceAtLeast(0)
                        val lower = floor(animatedIndex.value).toInt().coerceIn(0, maxSegmentStart)
                        val upper = (lower + 1).coerceAtMost(totalCount - 1)
                        val fraction = if (upper > lower) animatedIndex.value - lower else 0f

                        val lowerLeft = itemBounds[lower * 2].toFloat()
                        val lowerRight = itemBounds[lower * 2 + 1].toFloat()
                        val upperLeft = itemBounds[upper * 2].toFloat()
                        val upperRight = itemBounds[upper * 2 + 1].toFloat()

                        val left = lowerLeft + (upperLeft - lowerLeft) * fraction
                        val right = lowerRight + (upperRight - lowerRight) * fraction
                        val width = right - left

                        if (width > 0f) {
                            val cornerPx = size.height * (indicatorCornerPercent / 100f)
                            drawRoundRect(
                                color = indicatorColor,
                                topLeft = Offset(left, 0f),
                                size = Size(width, size.height),
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )
                        }
                    }
                }
                .then(
                    if (!isCompactPreview && totalCount > 1) {
                        Modifier.pointerInput(totalCount, showSearchButton) {
                            fun resolveIndexAt(x: Float): Int {
                                for (i in 0 until totalCount) {
                                    val left = itemBounds[i * 2]
                                    val right = itemBounds[i * 2 + 1]
                                    if (right > left && x >= left && x <= right) {
                                        return i
                                    }
                                }
                                var closestIndex = 0
                                var minDistance = Float.MAX_VALUE
                                for (i in 0 until totalCount) {
                                    val left = itemBounds[i * 2]
                                    val right = itemBounds[i * 2 + 1]
                                    if (right > left) {
                                        val center = (left + right) * 0.5f
                                        val dist = abs(x - center)
                                        if (dist < minDistance) {
                                            minDistance = dist
                                            closestIndex = i
                                        }
                                    }
                                }
                                return closestIndex
                            }

                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    currentOnExpandRequest()
                                    val startIndex = resolveIndexAt(startOffset.x)
                                    scrubbedIndex = startIndex
                                    if (startIndex != currentSelectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    val committedIndex = scrubbedIndex
                                    scrubbedIndex = null
                                    currentOnExpandRequest()
                                    if (committedIndex != null) {
                                        when {
                                            committedIndex in currentItems.indices -> {
                                                val targetDest = currentItems[committedIndex].destination
                                                if (targetDest != currentSelectedDestination) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    currentOnItemSelect(targetDest)
                                                }
                                            }
                                            showSearchButton && committedIndex == currentItems.size -> {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                currentOnSearchClick()
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scrubbedIndex = null
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val newIndex = resolveIndexAt(change.position.x)
                                    if (newIndex != scrubbedIndex) {
                                        scrubbedIndex = newIndex
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                ),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                key(item.destination) {
                    val isSelected = index == activeIndex

                    ExperimentalVerticalPillItem(
                        label = item.label,
                        icon = item.icon,
                        itemIndex = index,
                        isSelected = isSelected,
                        expandFraction = expandFraction,
                        isCompactPreview = isCompactPreview,
                        selectedContentColor = selectedContentColor,
                        unselectedContentColor = unselectedContentColor,
                        onClick = {
                            onExpandRequest()
                            onItemSelect(item.destination)
                        },
                        modifier = Modifier.onPlaced { coords ->
                            val left = coords.positionInParent().x.roundToInt()
                            val right = left + coords.size.width
                            itemBounds[index * 2] = left
                            itemBounds[index * 2 + 1] = right
                        }
                    )
                }
            }

            if (showSearchButton) {
                val searchIndex = items.size
                val isSearchHighlighted = searchIndex == activeIndex
                Box(
                    modifier = Modifier.onPlaced { coords ->
                        val left = coords.positionInParent().x.roundToInt()
                        val right = left + coords.size.width
                        itemBounds[searchIndex * 2] = left
                        itemBounds[searchIndex * 2 + 1] = right
                    }
                ) {
                    NierikaPlainTooltipBox(
                        tooltipText = stringResource(R.string.tooltip_search)
                    ) {
                        ExperimentalVerticalPillItem(
                            label = searchLabel,
                            icon = NierikaIcons.Search,
                            itemIndex = searchIndex,
                            isSelected = isSearchHighlighted,
                            expandFraction = expandFraction,
                            isCompactPreview = isCompactPreview,
                            selectedContentColor = selectedContentColor,
                            unselectedContentColor = unselectedContentColor,
                            onClick = {
                                onExpandRequest()
                                onSearchClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Barra de navegacion flotante dividida basada en la pildora experimental M3 Expressive.
 * Separa la capsula de pestanas principales hacia el extremo izquierdo y el boton satelite
 * circular de busqueda hacia el extremo derecho, sincronizando su contraccion espacial
 * ante el scroll mediante el mismo progreso continuo de altura.
 */
@Composable
fun <T> NierikaExperimentalSplitPillNavBar(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    showSearchButton: Boolean = true,
    isCollapsed: Boolean = false,
    onExpandRequest: () -> Unit = {},
    isCompactPreview: Boolean = false,
    isWideScreen: Boolean = false,
    backgroundColor: Color = MaterialTheme.tokens.colors.surfaceContainerHigh,
    indicatorColor: Color = MaterialTheme.tokens.colors.primary,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimary,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val effectiveCollapsed = isCollapsed && !isCompactPreview

    val expandFraction by animateFloatAsState(
        targetValue = if (effectiveCollapsed) 0f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "splitPillExpandFraction"
    )

    val springFraction = expandFraction.coerceIn(-0.08f, 1.08f)
    val barHeight = if (isCompactPreview) {
        NierikaPrimitives.space56
    } else {
        lerp(NierikaPrimitives.space48, tokens.floatingBar.height, springFraction)
    }

    val horizontalEdgePadding = if (isCompactPreview || isWideScreen) {
        0.dp
    } else {
        tokens.spacing.screenPadding
    }

    Row(
        modifier = if (isWideScreen) modifier else modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalEdgePadding),
        horizontalArrangement = if (isWideScreen) {
            Arrangement.spacedBy(tokens.spacing.elementGap)
        } else {
            Arrangement.SpaceBetween
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        NierikaExperimentalPillNavBar(
            items = items,
            selectedDestination = selectedDestination,
            onItemSelect = onItemSelect,
            showSearchButton = false,
            isCollapsed = isCollapsed,
            onExpandRequest = onExpandRequest,
            isCompactPreview = isCompactPreview,
            backgroundColor = backgroundColor,
            indicatorColor = indicatorColor,
            selectedContentColor = selectedContentColor,
            unselectedContentColor = unselectedContentColor
        )

        if (showSearchButton) {
            val searchInteractionSource = remember { MutableInteractionSource() }
            val isSearchPressed by searchInteractionSource.collectIsPressedAsState()
            var searchTapTrigger by remember { mutableIntStateOf(0) }
            val animatedCornerPercent by animateIntAsState(
                targetValue = if (isSearchPressed) 26 else 50,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "splitPillSearchCornerMorph"
            )
            val satShape = remember(animatedCornerPercent) { RoundedCornerShape(animatedCornerPercent) }

            NierikaPlainTooltipBox(
                tooltipText = stringResource(R.string.tooltip_search)
            ) {
                Surface(
                    shape = satShape,
                    color = backgroundColor,
                    shadowElevation = 6.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .size(barHeight)
                        .clip(satShape)
                        .clickable(
                            interactionSource = searchInteractionSource,
                            indication = ripple(),
                            onClick = {
                                searchTapTrigger++
                                onExpandRequest()
                                onSearchClick()
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.Search),
                            contentDescription = stringResource(R.string.action_search),
                            tint = tokens.colors.onSurface,
                            modifier = Modifier
                                .size(if (isCompactPreview) NierikaPrimitives.space20 else NierikaPrimitives.space24)
                                .nierikaImpulseRotation(trigger = searchTapTrigger, kickDegrees = -18f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Elemento individual con layout personalizado interpolado por expandFraction en una sola fase.
 * Evita que el ancho intrinseco del texto bloquee la contraccion horizontal de la capsula,
 * interpolando ancho, alto, posicion vertical del icono y escala espacial de la etiqueta al unisono.
 */
@Composable
private fun ExperimentalVerticalPillItem(
    label: String,
    @DrawableRes icon: Int,
    itemIndex: Int,
    isSelected: Boolean,
    expandFraction: Float,
    isCompactPreview: Boolean,
    selectedContentColor: Color,
    unselectedContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var wasSelected by remember { mutableStateOf(isSelected) }
    var selectTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(isSelected) {
        if (isSelected && !wasSelected && !isCompactPreview) {
            selectTrigger++
        }
        wasSelected = isSelected
    }

    val animatedCornerPercent by animateIntAsState(
        targetValue = if (isPressed) 28 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "expPillCornerMorph"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "expPillContentColor"
    )

    val itemShape = remember(animatedCornerPercent) { RoundedCornerShape(animatedCornerPercent) }
    val iconKineticModifier = when (itemIndex) {
        0 -> Modifier.nierikaImpulseRotation(trigger = selectTrigger, kickDegrees = -10f)
        1 -> Modifier.nierikaPopScale(trigger = selectTrigger, initialScale = 0.76f)
        else -> Modifier.nierikaImpulseRotation(trigger = selectTrigger, kickDegrees = -18f)
    }

    Layout(
        content = {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(
                        if (isCompactPreview) {
                            NierikaPrimitives.space16 + NierikaPrimitives.space2
                        } else {
                            NierikaPrimitives.space20 + NierikaPrimitives.space2
                        }
                    )
                    .then(iconKineticModifier)
            )
            Text(
                text = label,
                color = contentColor,
                style = tokens.typography.label,
                fontSize = if (isCompactPreview) NierikaPrimitives.font11 else NierikaPrimitives.font12,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        },
        modifier = modifier
            .clip(itemShape)
            .clipToBounds()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) { measurables, _ ->
        val p = if (isCompactPreview) 1f else expandFraction.coerceIn(-0.08f, 1.08f)
        val scaleP = if (isCompactPreview) 1f else expandFraction.coerceIn(0f, 1f)
        val unconfined = Constraints()
        val iconPlaceable = measurables[0].measure(unconfined)
        val textPlaceable = measurables[1].measure(unconfined)

        val expandedPadPx = (if (isCompactPreview) 14.dp else 22.dp).roundToPx()
        val expandedMinWidthPx = (if (isCompactPreview) 64.dp else 80.dp).roundToPx()
        val collapsedWidthPx = 48.dp.roundToPx()

        val expandedHeightPx = (if (isCompactPreview) 44.dp else 52.dp).roundToPx()
        val collapsedHeightPx = 36.dp.roundToPx()
        val gapPx = 2.dp.roundToPx()

        val fullExpandedWidth = max(
            expandedMinWidthPx,
            max(iconPlaceable.width, textPlaceable.width) + expandedPadPx * 2
        )

        val currentWidth = (collapsedWidthPx + (fullExpandedWidth - collapsedWidthPx) * p)
            .roundToInt()
            .coerceAtLeast(36.dp.roundToPx())
        val currentHeight = (collapsedHeightPx + (expandedHeightPx - collapsedHeightPx) * p)
            .roundToInt()
            .coerceAtLeast(28.dp.roundToPx())

        val collapsedIconY = (currentHeight - iconPlaceable.height) / 2f
        val expandedTotalContentHeight = iconPlaceable.height + gapPx + textPlaceable.height
        val expandedIconY = (currentHeight - expandedTotalContentHeight) / 2f
        val iconY = (collapsedIconY + (expandedIconY - collapsedIconY) * p).roundToInt()
        val iconX = (currentWidth - iconPlaceable.width) / 2

        val textX = (currentWidth - textPlaceable.width) / 2
        val textY = iconY + iconPlaceable.height + gapPx

        layout(currentWidth, currentHeight) {
            iconPlaceable.placeRelative(iconX, iconY)
            if (scaleP > 0.01f) {
                textPlaceable.placeRelativeWithLayer(textX, textY) {
                    scaleX = scaleP
                    scaleY = scaleP
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
            }
        }
    }
}
