package com.ixeken.nierika.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.component.FilledTonalButtonWithAnimatedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Bottom Sheet para la gestión transparente de permisos de la galería en Nierika.
 * Solicita únicamente el permiso de Fotos y Videos con su respectiva justificación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsBottomSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = MaterialTheme.tokens

    var isMediaPermissionGranted by remember { mutableStateOf(false) }

    val updatePermissionsState = {
        isMediaPermissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updatePermissionsState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        updatePermissionsState()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.screen.horizontalMargin)
                .padding(bottom = tokens.screen.sectionGap)
        ) {
            Text(
                text = stringResource(R.string.permissions_bs_title),
                color = tokens.colors.onBackground,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.permissions_bs_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.mediumGap + tokens.spacing.elementGap))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(tokens.shapes.large)
                    .background(tokens.colors.surfaceContainerHighest)
                    .padding(tokens.spacing.screenPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.PhotoLibrary),
                            contentDescription = null,
                            tint = tokens.colors.primary,
                            modifier = Modifier.size(tokens.spacing.sectionGap)
                        )
                        Text(
                            text = stringResource(R.string.permissions_photos_and_videos),
                            color = tokens.colors.onSurface,
                            style = tokens.typography.title,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isMediaPermissionGranted) {
                        Icon(
                            painter = painterResource(NierikaIcons.CheckCircle),
                            contentDescription = null,
                            tint = tokens.colors.primary,
                            modifier = Modifier.size(tokens.spacing.sectionGap)
                        )
                    } else {
                        FilledTonalButtonWithAnimatedShape(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = tokens.button.primaryFill,
                                contentColor = tokens.button.onPrimary
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.action_grant),
                                style = tokens.typography.body,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                Text(
                    text = stringResource(R.string.permissions_photos_desc),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body
                )
            }
        }
    }
}
