package com.ixeken.nierika.feature.viewer.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedText
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme

/**
 * Cápsula interactiva unificada que exhibe la fecha y hora de captura bajo Material 3 Expressive.
 *
 * Se integran la fecha y la hora en una sola superficie continua en lugar de botones segmentados,
 * permitiendo que el contenedor adapte su anchura dinámicamente al texto localizado sin cortes.
 * Al presionar, ejecuta un morphing espacial elástico en sus esquinas y dispara la vista de detalles.
 */
@Composable
private fun DateTimeCapsule(
    dateText: String,
    timeText: String,
    isLandscape: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (dateText.isEmpty() && timeText.isEmpty()) return

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val cornerPercent by animateIntAsState(
        targetValue = if (isPressed) 35 else 50,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "dateTimeCapsuleCorner"
    )
    val shape = RoundedCornerShape(cornerPercent)
    val haptic = LocalHapticFeedback.current
    val capsuleHeight = if (isLandscape) 40.dp else 48.dp

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp,
        modifier = modifier
            .height(capsuleHeight)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick?.invoke()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = if (isLandscape) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val baseLabelStyle = MaterialTheme.typography.labelLarge
            val dateStyle = remember(baseLabelStyle, isLandscape) {
                baseLabelStyle.copy(
                    fontSize = if (isLandscape) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            }
            val timeStyle = remember(baseLabelStyle, isLandscape) {
                baseLabelStyle.copy(
                    fontSize = if (isLandscape) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            }
            if (dateText.isNotEmpty()) {
                NierikaSegmentedText(
                    text = dateText,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = dateStyle
                )
            }
            if (dateText.isNotEmpty() && timeText.isNotEmpty()) {
                Text(
                    text = "•",
                    color = MaterialTheme.colorScheme.outlineVariant,
                    fontSize = if (isLandscape) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            if (timeText.isNotEmpty()) {
                NierikaSegmentedText(
                    text = timeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = timeStyle
                )
            }
        }
    }
}

/**
 * Barra superior de navegación e información del visor multimedia.
 * Presenta el botón de retroceso, la cápsula unificada de fecha y hora con
 * morphing elástico y el menú de opciones contextuales.
 */
@Composable
fun MediaViewerTopBar(
    isVisible: Boolean,
    isDraggingToDismiss: Boolean,
    isLandscape: Boolean,
    isCompactLandscape: Boolean,
    isInfoSheetVisible: Boolean,
    screenWidthDp: Int,
    adaptiveHorizontalPadding: Dp,
    dateLine1: String,
    timeLine2: String,
    compactDateTimeLine: String,
    onBackClick: () -> Unit,
    onDateClick: (() -> Unit)? = null,
    onTimeClick: (() -> Unit)? = null,
    onDateTimeClick: (() -> Unit)? = null,
    actionsContent: (@Composable () -> Unit)? = null,
    menuContent: (@Composable () -> Unit)? = null,
    uiMorphProgressProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val onCapsuleClick = onDateTimeClick ?: onDateClick ?: onTimeClick

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            animationSpec = motionScheme.fastSpatialSpec(),
            initialOffsetY = { -it * 2 }
        ),
        exit = slideOutVertically(
            animationSpec = motionScheme.fastSpatialSpec(),
            targetOffsetY = { -it * 2 }
        ),
        modifier = modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val progress = uiMorphProgressProvider().coerceIn(0f, 1.15f)
                    translationY = -size.height * 1.5f * progress
                }
                .statusBarsPadding()
                .padding(
                    horizontal = adaptiveHorizontalPadding,
                    vertical = if (isLandscape) 4.dp else if (screenWidthDp >= 600) 16.dp else 12.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NierikaPlainTooltipBox(
                    tooltipText = stringResource(R.string.tooltip_back)
                ) {
                    IconButtonWithAnimatedShape(
                        onClick = onBackClick,
                        buttonSize = if (isLandscape) 40.dp else 48.dp,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shadowElevation = 4.dp
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.ArrowBack),
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(if (isLandscape) 20.dp else 24.dp)
                        )
                    }
                }

                if (isCompactLandscape && !isInfoSheetVisible) {
                    DateTimeCapsule(
                        dateText = dateLine1,
                        timeText = timeLine2,
                        isLandscape = isLandscape,
                        onClick = onCapsuleClick
                    )
                }
            }

            if (!isCompactLandscape && !isInfoSheetVisible) {
                DateTimeCapsule(
                    dateText = dateLine1,
                    timeText = timeLine2,
                    isLandscape = isLandscape,
                    onClick = onCapsuleClick
                )
            }

            if (!isInfoSheetVisible) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actionsContent?.invoke()
                    menuContent?.invoke()
                }
            }
        }
    }
}
