package com.ixeken.nierika.core.designsystem.component.walkthrough

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Ilustracion destacada que replica la barra flotante Nierika con fotos reales de fondo.
 * Desacoplada de la hoja modal para mantener limites de tamano de archivo estrictos.
 */
@Composable
fun HeroM3Expressive(
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(tokens.shapes.large),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Fondo con fotografias reales y velo oscuro para asegurar contraste accesible
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = tokens.spacing.mediumGap),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
        ) {
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_landscape),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(tokens.shapes.medium)
            )
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_portrait),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(tokens.shapes.medium)
            )
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_album),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(tokens.shapes.medium)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Replica proporcional de NierikaFloatingNavBar
        Row(
            modifier = Modifier.padding(bottom = tokens.spacing.screenPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
        ) {
            Surface(
                shape = tokens.shapes.pill,
                color = tokens.colors.surfaceContainerHighest,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = tokens.shapes.pill,
                        color = tokens.colors.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.PhotoLibrary),
                                contentDescription = null,
                                tint = tokens.colors.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.nav_tab_library),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.colors.onPrimaryContainer
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.nav_tab_collections),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }

            Surface(
                shape = tokens.shapes.pill,
                color = tokens.colors.surfaceContainerHighest,
                shadowElevation = 8.dp,
                modifier = Modifier.size(42.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Search),
                        contentDescription = null,
                        tint = tokens.colors.onSurface,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
