package com.ixeken.nierika.core.designsystem.component.walkthrough

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Ilustracion destacada que muestra la reticula cronologica con fotografias agrupadas.
 * Desacoplada para mantener modularidad y evitar sobrecargar la hoja modal principal.
 */
@Composable
fun HeroTimeline(
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Fila superior con dos muestras fotograficas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_landscape),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1.6f)
                    .fillMaxSize()
                    .clip(tokens.shapes.medium)
            )
            Image(
                painter = painterResource(R.drawable.walkthrough_sample_album),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxSize()
                    .clip(tokens.shapes.medium)
            )
        }

        // Fila inferior con tres muestras fotograficas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                painter = painterResource(R.drawable.walkthrough_sample_landscape),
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
                    .weight(1.3f)
                    .fillMaxSize()
                    .clip(tokens.shapes.medium)
            )
        }
    }
}
