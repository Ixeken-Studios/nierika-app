package com.ixeken.nierika.core.designsystem.component.walkthrough

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Ilustracion destacada que replica las tarjetas de colecciones de la pantalla de albumes.
 * Desacoplada para mantener la modularidad y reducir complejidad ciclotematica.
 */
@Composable
fun HeroCollections(
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tarjeta de coleccion 1
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = tokens.spacing.inlineGap)
        ) {
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_album),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(tokens.shapes.medium)
            )
            Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
            Text(
                text = stringResource(R.string.walkthrough_hero_sample_album_1),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )
            Text(
                text = stringResource(R.string.walkthrough_hero_sample_count_1),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.outline
            )
        }

        // Tarjeta de coleccion 2
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = tokens.spacing.inlineGap)
        ) {
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_portrait),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(tokens.shapes.medium)
            )
            Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
            Text(
                text = stringResource(R.string.walkthrough_hero_sample_album_2),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )
            Text(
                text = stringResource(R.string.walkthrough_hero_sample_count_2),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.outline
            )
        }
    }
}
