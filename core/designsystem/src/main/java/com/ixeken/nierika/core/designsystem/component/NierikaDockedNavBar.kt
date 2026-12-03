package com.ixeken.nierika.core.designsystem.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Barra de navegación anclada oficial de Material 3 para pantallas compactas.
 * Emplea NavigationBar y NavigationBarItem con RowScope oficial de AndroidX Compose,
 * garantizando la distribución equitativa de las 3 pestañas principales (Librería, Colecciones y Búsqueda)
 * en celulares en modo vertical, adaptándose limpiamente como NavigationRail en modo apaisado.
 */
@Composable
fun <T> ShortNavigationBarWithHorizontalItems(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    onSearchClick: () -> Unit = {},
    showSearchButton: Boolean = true,
    isCompactPreview: Boolean = false,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.tokens.colors.surfaceContainer,
    indicatorColor: Color = MaterialTheme.tokens.colors.primaryContainer,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimaryContainer,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    val tokens = MaterialTheme.tokens

    NavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = backgroundColor,
        windowInsets = if (isCompactPreview) WindowInsets(0, 0, 0, 0) else NavigationBarDefaults.windowInsets
    ) {
        items.forEach { item ->
            key(item.destination) {
                val isSelected = item.destination == selectedDestination
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onItemSelect(item.destination) },
                    icon = {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = item.label,
                            modifier = Modifier.size(if (isCompactPreview) NierikaPrimitives.space18 else NierikaPrimitives.space24)
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            style = tokens.typography.label,
                            fontSize = if (isCompactPreview) 11.sp else 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selectedContentColor,
                        selectedTextColor = tokens.colors.primary,
                        indicatorColor = indicatorColor,
                        unselectedIconColor = unselectedContentColor,
                        unselectedTextColor = unselectedContentColor
                    )
                )
            }
        }

        if (showSearchButton) {
            NavigationBarItem(
                selected = false,
                onClick = onSearchClick,
                icon = {
                    Icon(
                        painter = painterResource(NierikaIcons.Search),
                        contentDescription = stringResource(R.string.action_search),
                        modifier = Modifier.size(if (isCompactPreview) NierikaPrimitives.space18 else NierikaPrimitives.space24)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.action_search),
                        style = tokens.typography.label,
                        fontSize = if (isCompactPreview) 11.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = selectedContentColor,
                    selectedTextColor = tokens.colors.primary,
                    indicatorColor = indicatorColor,
                    unselectedIconColor = unselectedContentColor,
                    unselectedTextColor = unselectedContentColor
                )
            )
        }
    }
}

/**
 * Alias semántico para la barra de navegación de ancho completo no flotante.
 */
@Composable
fun <T> NierikaFullWidthNavBar(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    onSearchClick: () -> Unit = {},
    showSearchButton: Boolean = true,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.tokens.colors.surfaceContainer,
    indicatorColor: Color = MaterialTheme.tokens.colors.primaryContainer,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimaryContainer,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    ShortNavigationBarWithHorizontalItems(
        items = items,
        selectedDestination = selectedDestination,
        onItemSelect = onItemSelect,
        onSearchClick = onSearchClick,
        showSearchButton = showSearchButton,
        modifier = modifier,
        backgroundColor = backgroundColor,
        indicatorColor = indicatorColor,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor
    )
}
