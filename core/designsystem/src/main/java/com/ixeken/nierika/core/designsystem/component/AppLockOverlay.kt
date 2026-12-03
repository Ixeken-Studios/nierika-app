package com.ixeken.nierika.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaHorizontalShake
import com.ixeken.nierika.core.designsystem.util.nierikaImpulseRotation
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale

/**
 * Superposicion inmersiva de bloqueo de la aplicacion que solicita autenticacion biometrica o PIN.
 * Incorpora fisica elastica en el candado ante toques, errores de autenticacion y apertura exitosa.
 */
@Composable
fun AppLockOverlay(
    onRequestUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    authErrorTrigger: Int = 0,
    isUnlocking: Boolean = false
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    var lockTapTrigger by remember { mutableIntStateOf(0) }
    var unlockTiltTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onRequestUnlock()
    }

    LaunchedEffect(authErrorTrigger) {
        if (authErrorTrigger > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
        }
    }

    LaunchedEffect(isUnlocking) {
        if (isUnlocking) {
            unlockTiltTrigger++
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = tokens.colors.background
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(tokens.spacing.sectionGap)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .nierikaHorizontalShake(trigger = authErrorTrigger)
                    .clip(tokens.shapes.pill)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        lockTapTrigger++
                        onRequestUnlock()
                    }
                    .background(tokens.colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (isUnlocking) NierikaIcons.LockOpen else NierikaIcons.Lock),
                    contentDescription = null,
                    tint = tokens.colors.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .nierikaPopScale(trigger = lockTapTrigger, initialScale = 0.80f)
                        .nierikaImpulseRotation(trigger = unlockTiltTrigger, kickDegrees = -14f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.app_lock_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

            Text(
                text = stringResource(R.string.app_lock_subtitle),
                fontSize = 14.sp,
                color = tokens.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = tokens.spacing.screenPadding)
            )

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = onRequestUnlock,
                shape = tokens.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.colors.primary,
                    contentColor = tokens.colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(56.dp)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Fingerprint),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.size(tokens.spacing.mediumGap))
                Text(
                    text = stringResource(R.string.app_lock_action_unlock),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
