package com.ixeken.nierika.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale

/**
 * Modelo inmutable para elementos de las barras de navegacion de Nierika.
 * Anotado con Immutable para garantizar omision inteligente durante recomposiciones.
 */
@Immutable
data class NavItemData<T>(
    val destination: T,
    val label: String,
    @param:DrawableRes val icon: Int
)

/**
 * Barra de navegacion flotante inspirada en Material 3 Expressive.
 * Muestra las pestanas en una capsula central con pildora de color, icono y texto en la seleccionada
 * y unicamente texto en las inactivas, acompanada de un boton satelite circular de busqueda.
 */
@Composable
fun <T> NierikaFloatingNavBar(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    showSearchButton: Boolean = true,
    isCompactPreview: Boolean = false,
    backgroundColor: Color = MaterialTheme.tokens.colors.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.tokens.colors.primary,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimary,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val capsuleHeight = if (isCompactPreview) 44.dp else 52.dp
    val itemHeight = if (isCompactPreview) 34.dp else 40.dp

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = tokens.shapes.pill,
            color = backgroundColor,
            shadowElevation = 6.dp,
            tonalElevation = 6.dp,
            modifier = Modifier.height(capsuleHeight)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    key(item.destination) {
                        val isSelected = item.destination == selectedDestination

                        NierikaExpressiveFloatingNavItem(
                            label = item.label,
                            icon = item.icon,
                            isSelected = isSelected,
                            itemHeight = itemHeight,
                            isCompactPreview = isCompactPreview,
                            onClick = { onItemSelect(item.destination) },
                            indicatorColor = indicatorColor,
                            selectedContentColor = selectedContentColor,
                            unselectedContentColor = unselectedContentColor
                        )
                    }
                }
            }
        }

        if (showSearchButton) {
            val searchInteractionSource = remember { MutableInteractionSource() }
            val isSearchPressed by searchInteractionSource.collectIsPressedAsState()
            var searchTapTrigger by remember { mutableIntStateOf(0) }
            val animatedCornerPercent by animateIntAsState(
                targetValue = if (isSearchPressed) 26 else 50,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "searchSatMorph"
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
                        .size(capsuleHeight)
                        .clip(satShape)
                        .clickable(
                            interactionSource = searchInteractionSource,
                            indication = ripple(),
                            onClick = {
                                searchTapTrigger++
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
                                .size(if (isCompactPreview) 20.dp else 24.dp)
                                .nierikaImpulseRotation(trigger = searchTapTrigger, kickDegrees = -18f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NierikaExpressiveFloatingNavItem(
    label: String,
    @DrawableRes icon: Int,
    isSelected: Boolean,
    itemHeight: Dp,
    isCompactPreview: Boolean,
    onClick: () -> Unit,
    indicatorColor: Color,
    selectedContentColor: Color,
    unselectedContentColor: Color
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val smoothDpSpec = motionScheme.fastSpatialSpec<Dp>()
    val smoothIntSizeSpec = motionScheme.fastSpatialSpec<IntSize>()

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) indicatorColor else Color.Transparent,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "navItemBgColor"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "navItemTextColor"
    )

    val horizontalPadding by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 14.dp,
        animationSpec = smoothDpSpec,
        label = "navItemPadding"
    )

    val interactionSource = remember { MutableInteractionSource() }
    var wasSelected by remember { mutableStateOf(isSelected) }
    var selectTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(isSelected) {
        if (isSelected && !wasSelected && !isCompactPreview) {
            selectTrigger++
        }
        wasSelected = isSelected
    }

    Box(
        modifier = Modifier
            .height(itemHeight)
            .clip(tokens.shapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .background(containerColor)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = isSelected,
                enter = expandHorizontally(
                    expandFrom = Alignment.Start,
                    animationSpec = smoothIntSizeSpec
                ),
                exit = shrinkHorizontally(
                    shrinkTowards = Alignment.Start,
                    animationSpec = smoothIntSizeSpec
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = label,
                        tint = selectedContentColor,
                        modifier = Modifier
                            .size(if (isCompactPreview) 18.dp else 20.dp)
                            .nierikaPopScale(trigger = selectTrigger, initialScale = 0.74f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }

            Text(
                text = label,
                color = textColor,
                fontSize = if (isCompactPreview) 13.sp else 15.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/**
 * Capsula de navegacion flotante vertical para pantallas anchas, plegables y tabletas.
 * Se ubica en la esquina inferior derecha en zona de alcance del pulgar con morfismo espacial M3 Expressive.
 */
@Composable
fun <T> NierikaVerticalFloatingNavBar(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    showSearchButton: Boolean = true,
    backgroundColor: Color = MaterialTheme.tokens.colors.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.tokens.colors.primary,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimary,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = backgroundColor,
            shadowElevation = 6.dp,
            tonalElevation = 6.dp,
            modifier = Modifier.width(52.dp)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
            ) {
                items.forEach { item ->
                    key(item.destination) {
                        val isSelected = item.destination == selectedDestination

                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) indicatorColor else Color.Transparent,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "verticalNavItemBgColor"
                        )

                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "verticalNavItemContentColor"
                        )

                        val interactionSource = remember { MutableInteractionSource() }

                        NierikaPlainTooltipBox(tooltipText = item.label) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = ripple(),
                                        onClick = { onItemSelect(item.destination) }
                                    )
                                    .background(containerColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(item.icon),
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSearchButton) {
            val searchInteractionSource = remember { MutableInteractionSource() }
            val isSearchPressed by searchInteractionSource.collectIsPressedAsState()
            val animatedCornerPercent by animateIntAsState(
                targetValue = if (isSearchPressed) 26 else 50,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "verticalSearchSatMorph"
            )
            val satShape = remember(animatedCornerPercent) { RoundedCornerShape(animatedCornerPercent) }

            NierikaPlainTooltipBox(tooltipText = stringResource(R.string.tooltip_search)) {
                Surface(
                    shape = satShape,
                    color = backgroundColor,
                    shadowElevation = 6.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(satShape)
                        .clickable(
                            interactionSource = searchInteractionSource,
                            indication = ripple(),
                            onClick = onSearchClick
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
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
