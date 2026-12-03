package com.ixeken.nierika.core.designsystem.component.walkthrough

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.ColorSchemeStyle
import com.ixeken.nierika.core.designsystem.theme.PaletteStyle
import com.ixeken.nierika.core.designsystem.theme.getM3ColorScheme
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlinx.coroutines.delay

@Immutable
private data class CustomizationHighlightItem(
    @param:DrawableRes val icon: Int,
    @param:StringRes val labelRes: Int
)

private val PREVIEW_THEME_STYLES = listOf(
    ColorSchemeStyle.PURPLE,
    ColorSchemeStyle.ROSE,
    ColorSchemeStyle.ORANGE,
    ColorSchemeStyle.TEAL,
    ColorSchemeStyle.BLUE,
    ColorSchemeStyle.GREEN
)

private val CUSTOMIZATION_HIGHLIGHTS = listOf(
    CustomizationHighlightItem(
        icon = NierikaIcons.ColorLens,
        labelRes = R.string.walkthrough_hero_custom_palettes
    ),
    CustomizationHighlightItem(
        icon = NierikaIcons.Brightness6,
        labelRes = R.string.walkthrough_hero_custom_theme_mode
    ),
    CustomizationHighlightItem(
        icon = NierikaIcons.ViewCarousel,
        labelRes = R.string.walkthrough_hero_custom_carousel
    ),
    CustomizationHighlightItem(
        icon = NierikaIcons.DashboardCustomize,
        labelRes = R.string.walkthrough_hero_custom_layout
    )
)

/**
 * Ilustracion destacada del recorrido inicial centrada en la personalizacion de la interfaz.
 * Reutiliza las semillas M3 reales del tema y anima las muestras solo cuando la pagina esta activa.
 */
@Composable
fun HeroCustomization(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val isDark = tokens.colors.background.luminance() <= 0.5f
    var activeSwatchIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        while (true) {
            delay(1400L)
            activeSwatchIndex = (activeSwatchIndex + 1) % PREVIEW_THEME_STYLES.size
        }
    }

    val previewColors = remember(isDark, tokens.colors.primary) {
        PREVIEW_THEME_STYLES.mapIndexed { index, style ->
            if (index == 0) {
                tokens.colors.primary to tokens.colors.onPrimary
            } else {
                val scheme = getM3ColorScheme(
                    style = style,
                    darkTheme = isDark,
                    paletteStyle = PaletteStyle.EXPRESSIVE
                )
                scheme.primary to scheme.onPrimary
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = tokens.spacing.inlineGap),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap, Alignment.CenterVertically)
    ) {
        // Fila superior con semillas reales M3 Expressive e indicadores de modo claro y oscuro
        Surface(
            shape = tokens.shapes.pill,
            color = tokens.colors.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.spacing.mediumGap, vertical = tokens.spacing.elementGap),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap + 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    previewColors.forEachIndexed { index, (swatchColor, dotColor) ->
                        key(PREVIEW_THEME_STYLES[index].id) {
                            val isSelected = index == activeSwatchIndex
                            val swatchScaleState = animateFloatAsState(
                                targetValue = if (isSelected) 1.22f else 0.92f,
                                animationSpec = motionScheme.fastSpatialSpec(),
                                label = "walkthroughSwatchScale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        val scale = swatchScaleState.value
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(CircleShape)
                                    .background(swatchColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = tokens.shapes.pill,
                    color = tokens.colors.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = tokens.spacing.elementGap, vertical = tokens.spacing.inlineGap),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.Flare),
                            contentDescription = null,
                            tint = tokens.colors.onPrimaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                        Icon(
                            painter = painterResource(NierikaIcons.DarkMode),
                            contentDescription = null,
                            tint = tokens.colors.onPrimaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        Grid(
            config = {
                repeat(2) { column(1.fr) }
                flow = GridFlow.Row
                gap(tokens.spacing.elementGap)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            CUSTOMIZATION_HIGHLIGHTS.forEach { item ->
                key(item.labelRes) {
                    CustomizationHighlightCard(item = item)
                }
            }
        }
    }
}

@NonRestartableComposable
@Composable
private fun CustomizationHighlightCard(
    item: CustomizationHighlightItem,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    Surface(
        shape = tokens.shapes.medium,
        color = tokens.colors.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tokens.colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(item.icon),
                    contentDescription = null,
                    tint = tokens.colors.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = stringResource(item.labelRes),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
