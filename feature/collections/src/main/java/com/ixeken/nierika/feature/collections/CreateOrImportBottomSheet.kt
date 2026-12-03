package com.ixeken.nierika.feature.collections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedNavigationItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Hoja modal inferior Material 3 Expressive para iniciar la creacion o importacion de albumes.
 * Delega las opciones a un grupo segmentado canonico para ofrecer contencion interactiva limpia
 * sin contenedores redundantes alrededor de cada icono y preservando el tirador accesible superior.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrImportBottomSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onCreateNewAlbumClick: () -> Unit,
    onImportZipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        containerColor = tokens.modalSheet.containerSurface,
        shape = tokens.modalSheet.topCorner,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = tokens.spacing.sectionGap)
                .padding(bottom = tokens.spacing.sectionGap)
        ) {
            Text(
                text = stringResource(R.string.create_or_import_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface,
                modifier = Modifier.padding(bottom = tokens.spacing.screenPadding)
            )

            NierikaSegmentedGroup {
                NierikaSegmentedNavigationItem(
                    title = stringResource(R.string.action_create_new_album_title),
                    subtitle = stringResource(R.string.action_create_new_album_desc),
                    icon = NierikaIcons.AddPhotoAlternate,
                    shape = NierikaSegmentedShapes.forIndex(0, 2),
                    containerColor = tokens.colors.surfaceContainerHigh,
                    iconTint = tokens.colors.primary,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                        onCreateNewAlbumClick()
                    }
                )

                NierikaSegmentedNavigationItem(
                    title = stringResource(R.string.action_import_album_zip),
                    subtitle = stringResource(R.string.action_import_album_zip_desc),
                    icon = NierikaIcons.FolderZip,
                    shape = NierikaSegmentedShapes.forIndex(1, 2),
                    containerColor = tokens.colors.surfaceContainerHigh,
                    iconTint = tokens.colors.primary,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                        onImportZipClick()
                    }
                )
            }
        }
    }
}
