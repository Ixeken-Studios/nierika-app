package com.ixeken.nierika.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedRadioItem
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile

/**
 * Hoja modal M3 Expressive para seleccionar el perfil de rendimiento y balance de Haze.
 * Reutiliza `NierikaSegmentedRadioItem` con metamorfosis de esquinas y badge squircle reactivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HazePerformanceBottomSheet(
    isVisible: Boolean,
    selectedProfile: HazePerformanceProfile,
    onProfileSelect: (HazePerformanceProfile) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    val selectAndDismiss: (HazePerformanceProfile) -> Unit = { profile ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onProfileSelect(profile)
        onDismiss()
    }

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.screen.horizontalMargin)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.settings_haze_performance_bs_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.settings_haze_performance_bs_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaSegmentedGroup(isSelectableGroup = true) {
                NierikaSegmentedRadioItem(
                    icon = NierikaIcons.HdrAuto,
                    title = stringResource(R.string.settings_haze_performance_auto_title),
                    subtitle = stringResource(R.string.settings_haze_performance_auto_desc),
                    isSelected = selectedProfile == HazePerformanceProfile.DEFAULT,
                    index = 0,
                    count = 4,
                    onClick = { selectAndDismiss(HazePerformanceProfile.DEFAULT) }
                )

                NierikaSegmentedRadioItem(
                    icon = NierikaIcons.Balance,
                    title = stringResource(R.string.settings_haze_performance_balanced_title),
                    subtitle = stringResource(R.string.settings_haze_performance_balanced_desc),
                    isSelected = selectedProfile == HazePerformanceProfile.BALANCED,
                    index = 1,
                    count = 4,
                    onClick = { selectAndDismiss(HazePerformanceProfile.BALANCED) }
                )

                NierikaSegmentedRadioItem(
                    icon = NierikaIcons.RocketLaunch,
                    title = stringResource(R.string.settings_haze_performance_speed_title),
                    subtitle = stringResource(R.string.settings_haze_performance_speed_desc),
                    isSelected = selectedProfile == HazePerformanceProfile.PERFORMANCE,
                    index = 2,
                    count = 4,
                    onClick = { selectAndDismiss(HazePerformanceProfile.PERFORMANCE) }
                )

                NierikaSegmentedRadioItem(
                    icon = NierikaIcons.HighQuality,
                    title = stringResource(R.string.settings_haze_performance_quality_title),
                    subtitle = stringResource(R.string.settings_haze_performance_quality_desc),
                    isSelected = selectedProfile == HazePerformanceProfile.QUALITY,
                    index = 3,
                    count = 4,
                    onClick = { selectAndDismiss(HazePerformanceProfile.QUALITY) }
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))
        }
    }
}
