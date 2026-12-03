package com.ixeken.nierika.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.M3ExpressiveWavySlider
import com.ixeken.nierika.core.designsystem.component.MetrolistSquigglySlider
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedRadioItem
import com.ixeken.nierika.core.designsystem.component.SlimLinearSlider
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle

/**
 * Hoja modal M3 Expressive para la seleccion y personalizacion del estilo de slider del reproductor.
 * Emplea tarjetas segmentadas con metamorfosis de esquinas y vista previa en vivo dentro de una
 * subcapsula neutra para preservar el contraste de las pistas activas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSliderStyleBottomSheet(
    isVisible: Boolean,
    selectedStyle: PlayerSliderStyle,
    onStyleSelect: (PlayerSliderStyle) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    val selectAndDismiss: (PlayerSliderStyle) -> Unit = { style ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onStyleSelect(style)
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
                text = stringResource(R.string.settings_player_slider_style_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.settings_player_slider_style_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaSegmentedGroup(isSelectableGroup = true) {
                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.slider_style_squiggly),
                    subtitle = stringResource(R.string.slider_style_squiggly_desc),
                    isSelected = selectedStyle == PlayerSliderStyle.SQUIGGLY,
                    index = 0,
                    count = 3,
                    onClick = { selectAndDismiss(PlayerSliderStyle.SQUIGGLY) },
                    bottomContent = {
                        SliderPreviewCapsule {
                            MetrolistSquigglySlider(
                                activeFraction = 0.55f,
                                isPlaying = true,
                                isScrubbing = false,
                                isCompact = true,
                                activeColor = tokens.colors.primary,
                                inactiveColor = tokens.colors.primary.copy(alpha = 0.28f),
                                strokeOutlineColor = tokens.colors.onSurface.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                )

                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.slider_style_wavy),
                    subtitle = stringResource(R.string.slider_style_wavy_desc),
                    isSelected = selectedStyle == PlayerSliderStyle.WAVY,
                    index = 1,
                    count = 3,
                    onClick = { selectAndDismiss(PlayerSliderStyle.WAVY) },
                    bottomContent = {
                        SliderPreviewCapsule {
                            M3ExpressiveWavySlider(
                                activeFraction = 0.55f,
                                isPlaying = true,
                                isScrubbing = false,
                                isCompact = true,
                                activeColor = tokens.colors.primary,
                                inactiveColor = tokens.colors.primary.copy(alpha = 0.28f),
                                strokeOutlineColor = tokens.colors.onSurface.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                )

                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.slider_style_slim),
                    subtitle = stringResource(R.string.slider_style_slim_desc),
                    isSelected = selectedStyle == PlayerSliderStyle.SLIM,
                    index = 2,
                    count = 3,
                    onClick = { selectAndDismiss(PlayerSliderStyle.SLIM) },
                    bottomContent = {
                        SliderPreviewCapsule {
                            SlimLinearSlider(
                                activeFraction = 0.55f,
                                isScrubbing = false,
                                isCompact = true,
                                activeColor = tokens.colors.primary,
                                inactiveColor = tokens.colors.primary.copy(alpha = 0.28f),
                                strokeOutlineColor = tokens.colors.onSurface.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))
        }
    }
}

@Composable
private fun SliderPreviewCapsule(
    content: @Composable () -> Unit
) {
    val tokens = MaterialTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(tokens.shapes.medium)
            .background(tokens.colors.surface)
            .padding(horizontal = tokens.spacing.mediumGap, vertical = tokens.spacing.elementGap)
    ) {
        content()
    }
}
