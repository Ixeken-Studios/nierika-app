package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Tira sin estado de miniaturas de video para [VideoTimelineTrimmer].
 * Consume la lista cacheada de [ImageBitmap] en `EditorViewModel` evitando re-decodificaciones
 * al alternar pestanas y consumiendo los tokens de Nivel 3 `tokens.editor`.
 */
@Composable
fun VideoThumbnailFilmstrip(
    thumbnails: List<ImageBitmap>,
    handleWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val editorTokens = MaterialTheme.tokens.editor

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = handleWidthDp)
            .background(editorTokens.filmstripBackground)
    ) {
        if (thumbnails.isNotEmpty()) {
            thumbnails.forEachIndexed { index, imageBitmap ->
                key(index) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(editorTokens.filmstripPlaceholder)
            )
        }
    }
}
