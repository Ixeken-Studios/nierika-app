package com.ixeken.nierika.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Bottom Sheet de información de privacidad siguiendo el lenguaje de diseño M3 Expressive.
 * Estructura consistente con PermissionsBottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyInfoBottomSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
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
                text = stringResource(R.string.privacy_bs_title),
                color = tokens.colors.onBackground,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.privacy_bs_subtitle),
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
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.Security),
                            contentDescription = null,
                            tint = tokens.colors.primary,
                            modifier = Modifier.size(tokens.spacing.sectionGap)
                        )
                        Text(
                            text = stringResource(R.string.privacy_card_header),
                            color = tokens.colors.onSurface,
                            style = tokens.typography.title,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Icon(
                        painter = painterResource(NierikaIcons.CheckCircle),
                        contentDescription = null,
                        tint = tokens.colors.primary,
                        modifier = Modifier.size(tokens.spacing.sectionGap)
                    )
                }

                Spacer(modifier = Modifier.height(tokens.spacing.mediumGap))

                Text(
                    text = stringResource(R.string.privacy_bs_body),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body
                )
            }
        }
    }
}

