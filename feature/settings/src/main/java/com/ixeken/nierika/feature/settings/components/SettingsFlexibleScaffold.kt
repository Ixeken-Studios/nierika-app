package com.ixeken.nierika.feature.settings.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.ixeken.nierika.core.designsystem.component.NierikaBackButton
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Contenedor estructural exclusivo de `feature:settings` basado en `LargeFlexibleTopAppBar`
 * con `exitUntilCollapsedScrollBehavior` y transicion tonal al hacer scroll hacia `surfaceContainer`.
 * Aplica la fisica tripartita de `MaterialTheme.nierikaMotionScheme` en el snap de colapso.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsCollapsibleScaffold(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = rememberTopAppBarState(),
        snapAnimationSpec = motionScheme.defaultSpatialSpec()
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = tokens.screen.scaffoldSurface,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                subtitle = subtitle?.let { sub ->
                    {
                        Text(
                            text = sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    NierikaBackButton(
                        onClick = onBackClick,
                        modifier = Modifier.padding(start = tokens.spacing.elementGap)
                    )
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.topBar.containerSurface,
                    scrolledContainerColor = tokens.topBar.scrolledSurface,
                    navigationIconContentColor = tokens.topBar.titleColor,
                    titleContentColor = tokens.topBar.titleColor,
                    actionIconContentColor = tokens.topBar.titleColor,
                    subtitleContentColor = tokens.topBar.subtitleColor
                ),
                scrollBehavior = scrollBehavior
            )
        },
        content = content
    )
}
