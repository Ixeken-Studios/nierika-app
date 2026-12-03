package com.ixeken.nierika.feature.timeline.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.component.NavItemData
import com.ixeken.nierika.core.designsystem.component.NierikaExperimentalPillNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaExperimentalSplitPillNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaFloatingNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaVerticalFloatingNavBar
import com.ixeken.nierika.core.designsystem.component.ShortNavigationBarWithHorizontalItems
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.NavigationBarStyle
import com.ixeken.nierika.feature.timeline.GalleryTab

/**
 * Orquestador desacoplado de la barra de navegacion para TimelineScreen.
 * Resuelve la variante activa mediante when sobre NavigationBarStyle y coordina
 * las transiciones espaciales simetricas para pantallas compactas y anchas.
 *
 * En pantallas anchas reubica la capsula flotante en el lateral izquierdo para despejar
 * por completo el carril de desplazamiento rapido NierikaFastScroller en el extremo derecho.
 */
@Composable
fun BoxScope.TimelineNavigationBarSection(
    isVisible: Boolean,
    isWideScreen: Boolean,
    isCollectionsDetailActive: Boolean,
    navigationBarStyle: NavigationBarStyle,
    navItems: List<NavItemData<GalleryTab>>,
    selectedTab: GalleryTab,
    onTabSelect: (GalleryTab) -> Unit,
    onSearchClick: () -> Unit,
    isCollapsed: Boolean = false,
    onExpandNavBar: () -> Unit = {}
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    // Variante Floating Pill en Pantalla Ancha: Reubicada al lateral izquierdo para erradicar colisiones
    AnimatedVisibility(
        visible = isVisible && isWideScreen && navigationBarStyle == NavigationBarStyle.FLOATING_PILL,
        enter = slideInHorizontally(initialOffsetX = { -it * 2 }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutHorizontally(targetOffsetX = { -it * 2 }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier
            .align(Alignment.BottomStart)
            .navigationBarsPadding()
            .padding(start = tokens.spacing.screenPadding, bottom = tokens.spacing.sectionGap)
            .zIndex(if (isCollectionsDetailActive) 0f else 100f)
    ) {
        NierikaVerticalFloatingNavBar(
            items = navItems,
            selectedDestination = selectedTab,
            onItemSelect = onTabSelect,
            onSearchClick = onSearchClick
        )
    }

    // Variante Experimental Split Pill en Pantalla Ancha: Reubicada a BottomStart para liberar FastScroller
    AnimatedVisibility(
        visible = isVisible && isWideScreen && navigationBarStyle == NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL,
        enter = slideInHorizontally(initialOffsetX = { -it * 2 }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutHorizontally(targetOffsetX = { -it * 2 }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier
            .align(Alignment.BottomStart)
            .navigationBarsPadding()
            .padding(start = tokens.spacing.screenPadding, bottom = tokens.spacing.screenPadding)
            .zIndex(if (isCollectionsDetailActive) 0f else 100f)
    ) {
        NierikaExperimentalSplitPillNavBar(
            items = navItems,
            selectedDestination = selectedTab,
            onItemSelect = onTabSelect,
            onSearchClick = onSearchClick,
            isCollapsed = isCollapsed,
            onExpandRequest = onExpandNavBar,
            isWideScreen = true
        )
    }

    // Variante Experimental Pill Unificada en Pantalla Ancha
    AnimatedVisibility(
        visible = isVisible && isWideScreen && navigationBarStyle == NavigationBarStyle.EXPERIMENTAL_PILL,
        enter = slideInVertically(initialOffsetY = { it * 3 }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutVertically(targetOffsetY = { it * 3 }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = tokens.spacing.screenPadding)
            .zIndex(if (isCollectionsDetailActive) 0f else 100f)
    ) {
        NierikaExperimentalPillNavBar(
            items = navItems,
            selectedDestination = selectedTab,
            onItemSelect = onTabSelect,
            onSearchClick = onSearchClick,
            isCollapsed = isCollapsed,
            onExpandRequest = onExpandNavBar
        )
    }

    // Variantes en Pantalla Compacta
    AnimatedVisibility(
        visible = isVisible && !isWideScreen,
        enter = slideInVertically(initialOffsetY = { it * 3 }, animationSpec = motionScheme.defaultSpatialSpec()),
        exit = slideOutVertically(targetOffsetY = { it * 3 }, animationSpec = motionScheme.defaultSpatialSpec()),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .zIndex(if (isCollectionsDetailActive) 0f else 10f)
            .then(
                if (navigationBarStyle.isFloating) {
                    Modifier
                        .navigationBarsPadding()
                        .padding(bottom = tokens.spacing.screenPadding)
                } else {
                    Modifier.fillMaxWidth()
                }
            )
    ) {
        when (navigationBarStyle) {
            NavigationBarStyle.FLOATING_PILL -> NierikaFloatingNavBar(
                items = navItems,
                selectedDestination = selectedTab,
                onItemSelect = onTabSelect,
                onSearchClick = onSearchClick
            )
            NavigationBarStyle.DOCKED_BAR -> ShortNavigationBarWithHorizontalItems(
                items = navItems,
                selectedDestination = selectedTab,
                onItemSelect = onTabSelect,
                onSearchClick = onSearchClick,
                showSearchButton = true
            )
            NavigationBarStyle.EXPERIMENTAL_PILL -> NierikaExperimentalPillNavBar(
                items = navItems,
                selectedDestination = selectedTab,
                onItemSelect = onTabSelect,
                onSearchClick = onSearchClick,
                isCollapsed = isCollapsed,
                onExpandRequest = onExpandNavBar
            )
            NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL -> NierikaExperimentalSplitPillNavBar(
                items = navItems,
                selectedDestination = selectedTab,
                onItemSelect = onTabSelect,
                onSearchClick = onSearchClick,
                isCollapsed = isCollapsed,
                onExpandRequest = onExpandNavBar
            )
        }
    }
}
