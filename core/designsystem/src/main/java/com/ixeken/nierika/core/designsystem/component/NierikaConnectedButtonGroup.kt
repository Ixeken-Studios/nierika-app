package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation

private fun dpCornerSize(dpState: State<Dp>): CornerSize = object : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float =
        with(density) { dpState.value.toPx().coerceAtMost(shapeSize.minDimension / 2f) }
}

/**
 * Componente Material 3 Expressive Connected Button Group con morphing dinámico de forma.
 * Transiciona suavemente la forma del botón seleccionado a una píldora manteniendo
 * esquinas suavemente redondeadas en los elementos no seleccionados, según especificaciones M3 y MotionScheme.
 */
@Composable
fun <T> NierikaConnectedButtonGroup(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    iconProvider: ((T) -> Int)? = null,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    isVertical: Boolean = false,
    selectedContainerColor: Color = Color.Unspecified,
    selectedContentColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified,
    unselectedContentColor: Color = Color.Unspecified
) {
    val actualSelectedContainer = if (selectedContainerColor != Color.Unspecified) selectedContainerColor else MaterialTheme.colorScheme.primary
    val actualSelectedContent = if (selectedContentColor != Color.Unspecified) selectedContentColor else MaterialTheme.colorScheme.onPrimary
    val actualUnselectedContainer = if (unselectedContainerColor != Color.Unspecified) unselectedContainerColor else MaterialTheme.colorScheme.surfaceContainerHighest
    val actualUnselectedContent = if (unselectedContentColor != Color.Unspecified) unselectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant
    val isDenseGroup = items.size >= 4

    if (isVertical) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                key(item) {
                    ConnectedGroupItemBox(
                        item = item,
                        isSelected = item == selectedItem,
                        onItemSelected = onItemSelected,
                        labelProvider = labelProvider,
                        iconProvider = iconProvider,
                        isLarge = isLarge,
                        isDenseGroup = true,
                        selectedContainerColor = actualSelectedContainer,
                        selectedContentColor = actualSelectedContent,
                        unselectedContainerColor = actualUnselectedContainer,
                        unselectedContentColor = actualUnselectedContent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                key(item) {
                    ConnectedGroupItemBox(
                        item = item,
                        isSelected = item == selectedItem,
                        onItemSelected = onItemSelected,
                        labelProvider = labelProvider,
                        iconProvider = iconProvider,
                        isLarge = isLarge,
                        isDenseGroup = isDenseGroup,
                        selectedContainerColor = actualSelectedContainer,
                        selectedContentColor = actualSelectedContent,
                        unselectedContainerColor = actualUnselectedContainer,
                        unselectedContentColor = actualUnselectedContent,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> ConnectedGroupItemBox(
    item: T,
    isSelected: Boolean,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    iconProvider: ((T) -> Int)?,
    isLarge: Boolean,
    isDenseGroup: Boolean,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    unselectedContainerColor: Color,
    unselectedContentColor: Color,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val cornerRadiusState = animateDpAsState(
        targetValue = if (isSelected) 32.dp else 12.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "connectedButtonShapeMorph"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) selectedContainerColor else unselectedContainerColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "connectedButtonBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "connectedButtonFg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val itemShape = remember(cornerRadiusState) {
        RoundedCornerShape(dpCornerSize(cornerRadiusState))
    }
    var wasSelected by remember { mutableStateOf(isSelected) }
    var selectTwistTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(isSelected) {
        if (isSelected && !wasSelected) {
            selectTwistTrigger++
        }
        wasSelected = isSelected
    }

    Box(
        modifier = modifier
            .clip(itemShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onItemSelected(item) }
            )
            .background(containerColor)
            .padding(
                vertical = if (isLarge) 12.dp else 8.dp,
                horizontal = if (isDenseGroup) 4.dp else 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLarge) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (iconProvider != null) {
                    Icon(
                        painter = painterResource(iconProvider(item)),
                        contentDescription = labelProvider(item),
                        tint = contentColor,
                        modifier = Modifier
                            .size(if (isDenseGroup) 18.dp else 20.dp)
                            .nierikaImpulseRotation(trigger = selectTwistTrigger, kickDegrees = -18f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = labelProvider(item),
                    color = contentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (isDenseGroup) 11.sp else 12.sp,
                    lineHeight = if (isDenseGroup) 13.sp else 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isDenseGroup) 4.dp else 5.dp)
            ) {
                if (iconProvider != null) {
                    Icon(
                        painter = painterResource(iconProvider(item)),
                        contentDescription = labelProvider(item),
                        tint = contentColor,
                        modifier = Modifier
                            .size(16.dp)
                            .nierikaImpulseRotation(trigger = selectTwistTrigger, kickDegrees = -18f)
                    )
                }
                Text(
                    text = labelProvider(item),
                    color = contentColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Componente Material 3 Expressive Flow Connected Button Group para listas expandibles de filtros.
 * Organiza los botones en un FlowRow adaptable con morphing de forma dinámico (Píldora al seleccionar).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> NierikaConnectedFlowButtonGroup(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> Int)? = null,
    selectedContainerColor: Color = Color.Unspecified,
    selectedContentColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified,
    unselectedContentColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
    fontSize: TextUnit = 14.sp,
    iconSize: Dp = 18.dp
) {
    NierikaConnectedFlowButtonGroup(
        items = items,
        isSelected = { it == selectedItem },
        onItemSelected = onItemSelected,
        labelProvider = labelProvider,
        modifier = modifier,
        iconProvider = iconProvider,
        selectedContainerColor = selectedContainerColor,
        selectedContentColor = selectedContentColor,
        unselectedContainerColor = unselectedContainerColor,
        unselectedContentColor = unselectedContentColor,
        contentPadding = contentPadding,
        fontSize = fontSize,
        iconSize = iconSize
    )
}

/**
 * Sobrecarga reactiva de NierikaConnectedFlowButtonGroup que permite evaluar estados de selección
 * dinámicos mediante un predicado isSelected, así como acciones finales opcionales en el botón.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> NierikaConnectedFlowButtonGroup(
    items: List<T>,
    isSelected: (T) -> Boolean,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> Int?)? = null,
    trailingIconProvider: ((T) -> Int?)? = null,
    onTrailingIconClick: ((T) -> Unit)? = null,
    selectedContainerColor: Color = Color.Unspecified,
    selectedContentColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified,
    unselectedContentColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
    fontSize: TextUnit = 14.sp,
    iconSize: Dp = 18.dp
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val actualSelectedContainer = if (selectedContainerColor != Color.Unspecified) selectedContainerColor else MaterialTheme.colorScheme.primary
    val actualSelectedContent = if (selectedContentColor != Color.Unspecified) selectedContentColor else MaterialTheme.colorScheme.onPrimary
    val actualUnselectedContainer = if (unselectedContainerColor != Color.Unspecified) unselectedContainerColor else MaterialTheme.colorScheme.surfaceContainerHighest
    val actualUnselectedContent = if (unselectedContentColor != Color.Unspecified) unselectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            key(item) {
                val selected = isSelected(item)

                val cornerRadiusState = animateDpAsState(
                    targetValue = if (selected) 32.dp else 12.dp,
                    animationSpec = motionScheme.fastSpatialSpec(),
                    label = "connectedFlowButtonShapeMorph"
                )

                val containerColor by animateColorAsState(
                    targetValue = if (selected) actualSelectedContainer else actualUnselectedContainer,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "connectedFlowButtonBg"
                )

                val contentColor by animateColorAsState(
                    targetValue = if (selected) actualSelectedContent else actualUnselectedContent,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "connectedFlowButtonFg"
                )

                val interactionSource = remember { MutableInteractionSource() }

                val itemShape = remember(cornerRadiusState) {
                    RoundedCornerShape(dpCornerSize(cornerRadiusState))
                }

                Box(
                    modifier = Modifier
                        .clip(itemShape)
                        .background(containerColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onItemSelected(item) }
                        )
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (iconProvider != null) {
                            val iconRes = iconProvider(item)
                            if (iconRes != null) {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = labelProvider(item),
                                    tint = contentColor,
                                    modifier = Modifier.size(iconSize)
                                )
                            }
                        }
                        Text(
                            text = labelProvider(item),
                            color = contentColor,
                            fontSize = fontSize,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        if (trailingIconProvider != null) {
                            val trailingIcon = trailingIconProvider(item)
                            if (trailingIcon != null) {
                                Box(
                                    modifier = Modifier
                                        .size(iconSize + 2.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                if (onTrailingIconClick != null) {
                                                    onTrailingIconClick(item)
                                                } else {
                                                    onItemSelected(item)
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(trailingIcon),
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(iconSize - 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
