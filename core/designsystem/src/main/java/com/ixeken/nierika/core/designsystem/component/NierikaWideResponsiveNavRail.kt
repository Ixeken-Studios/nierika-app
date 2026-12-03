package com.ixeken.nierika.core.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Riel de navegacion oficial de Material 3 para pantallas grandes, tabletas y celulares en modo apaisado.
 * Implementa NavigationRail y NavigationRailItem oficiales de AndroidX Compose, centrando los destinos
 * verticalmente mediante espaciadores flexibles para optimizar la ergonomia del pulgar y eliminando
 * cualquier cabecera o boton superfluo que interfiera con la superficie util de la aplicacion.
 */
@Composable
fun <T> NierikaWideResponsiveNavRail(
    items: List<NavItemData<T>>,
    selectedDestination: T,
    onItemSelect: (T) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.tokens.colors.surfaceContainer,
    indicatorColor: Color = MaterialTheme.tokens.colors.primaryContainer,
    selectedContentColor: Color = MaterialTheme.tokens.colors.onPrimaryContainer,
    selectedTextColor: Color = MaterialTheme.tokens.colors.primary,
    unselectedContentColor: Color = MaterialTheme.tokens.colors.onSurfaceVariant
) {
    val tokens = MaterialTheme.tokens

    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = containerColor,
        windowInsets = NavigationRailDefaults.windowInsets
    ) {
        Spacer(modifier = Modifier.weight(1f))

        items.forEach { item ->
            key(item.destination) {
                val isSelected = item.destination == selectedDestination
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onItemSelect(item.destination) },
                    icon = {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = item.label,
                            modifier = Modifier.size(NierikaPrimitives.space24)
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            style = tokens.typography.label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = selectedContentColor,
                        selectedTextColor = selectedTextColor,
                        indicatorColor = indicatorColor,
                        unselectedIconColor = unselectedContentColor,
                        unselectedTextColor = unselectedContentColor
                    )
                )
            }
        }

        NavigationRailItem(
            selected = false,
            onClick = onSearchClick,
            icon = {
                Icon(
                    painter = painterResource(NierikaIcons.Search),
                    contentDescription = stringResource(R.string.action_search),
                    modifier = Modifier.size(NierikaPrimitives.space24)
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.action_search),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            },
            alwaysShowLabel = true,
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = selectedContentColor,
                selectedTextColor = selectedTextColor,
                indicatorColor = indicatorColor,
                unselectedIconColor = unselectedContentColor,
                unselectedTextColor = unselectedContentColor
            )
        )

        Spacer(modifier = Modifier.weight(1f))
    }
}
