package com.ixeken.nierika.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.motionStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Capsula flotante de aviso Material 3 Expressive anclada en la parte superior central.
 * Retiene el ultimo mensaje no nulo durante la salida espacial para evitar colapsos visuales
 * y usa un zIndex elevado para mostrarse por encima de visores inmersivos y hojas modales.
 */
@Composable
fun NierikaFloatingToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    zIndex: Float = 300f
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val motionStyle = MaterialTheme.motionStyle

    var displayedMessage by remember { mutableStateOf(message) }
    if (message != null) {
        displayedMessage = message
    }

    // Accion superpuesta follow-through de +60ms sobre el icono al aterrizar la capsula
    val iconScale = remember { Animatable(1f) }
    LaunchedEffect(message) {
        if (message != null) {
            if (motionStyle != MotionStyle.REDUCED) {
                launch {
                    iconScale.snapTo(0.32f)
                    delay(60L)
                    iconScale.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec())
                }
            } else {
                iconScale.snapTo(1f)
            }
            delay(2500L)
            onDismiss()
        }
    }

    val enterSpec = remember(motionScheme) {
        slideInVertically(
            animationSpec = motionScheme.fastSpatialSpec(),
            initialOffsetY = { -it * 2 }
        ) + scaleIn(
            animationSpec = motionScheme.fastSpatialSpec(),
            initialScale = 0.85f,
            transformOrigin = TOP_CENTER_TRANSFORM_ORIGIN
        )
    }
    val exitSpec = remember(motionScheme) {
        slideOutVertically(
            animationSpec = motionScheme.fastSpatialSpec(),
            targetOffsetY = { -it * 2 }
        ) + scaleOut(
            animationSpec = motionScheme.fastSpatialSpec(),
            targetScale = 0.85f,
            transformOrigin = TOP_CENTER_TRANSFORM_ORIGIN
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(zIndex)
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = enterSpec,
            exit = exitSpec,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(
                    top = tokens.spacing.screenPadding,
                    start = tokens.spacing.screenPadding,
                    end = tokens.spacing.screenPadding
                )
        ) {
            Surface(
                shape = tokens.floatingBar.corner,
                color = tokens.floatingBar.containerSurface,
                contentColor = tokens.floatingBar.contentColor,
                shadowElevation = tokens.spacing.elementGap,
                tonalElevation = tokens.spacing.inlineGap
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.mediumGap
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.CheckCircle),
                        contentDescription = null,
                        tint = tokens.colors.primary,
                        modifier = Modifier
                            .size(NierikaPrimitives.space20)
                            .graphicsLayer {
                                scaleX = iconScale.value
                                scaleY = iconScale.value
                            }
                    )
                    Text(
                        text = displayedMessage.orEmpty(),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.floatingBar.contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private val TOP_CENTER_TRANSFORM_ORIGIN = TransformOrigin(0.5f, 0f)
