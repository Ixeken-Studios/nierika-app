package com.ixeken.nierika.feature.timeline.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.FilledTonalButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Barra flotante inferior de acciones rápidas para la vista de Papelera en Timeline.
 * Proporciona botones simétricos de Material 3 Expressive para restaurar la totalidad de elementos
 * o vaciar permanentemente la papelera, integrando elevación tonal y animaciones espaciales.
 */
@Composable
fun TimelineTrashBottomBar(
    isVisible: Boolean,
    onRestoreAll: () -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { it * 3 },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { it * 3 },
            animationSpec = motionScheme.defaultSpatialSpec()
        ),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = tokens.spacing.sectionGap)
    ) {
        Surface(
            shape = tokens.shapes.extraLarge,
            color = tokens.colors.surfaceContainerHighest,
            shadowElevation = tokens.spacing.inlineGap + 2.dp,
            tonalElevation = tokens.spacing.inlineGap + 2.dp,
            modifier = Modifier.padding(horizontal = tokens.spacing.screenPadding)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = tokens.spacing.screenPadding - 2.dp, vertical = tokens.spacing.elementGap),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButtonWithAnimatedShape(
                    onClick = onRestoreAll,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.colors.primaryContainer,
                        contentColor = tokens.colors.onPrimaryContainer
                    ),
                    modifier = Modifier.height(NierikaPrimitives.space48 - 4.dp)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.RestoreFromTrash),
                        contentDescription = null,
                        modifier = Modifier.size(NierikaPrimitives.space20 - 2.dp)
                    )
                    Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                    Text(
                        text = stringResource(R.string.action_restore_all),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }

                ButtonWithAnimatedShape(
                    onClick = onEmptyTrash,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.colors.error,
                        contentColor = tokens.colors.onError
                    ),
                    modifier = Modifier.height(NierikaPrimitives.space48 - 4.dp)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Delete),
                        contentDescription = null,
                        modifier = Modifier.size(NierikaPrimitives.space20 - 2.dp)
                    )
                    Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                    Text(
                        text = stringResource(R.string.action_empty_trash),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
