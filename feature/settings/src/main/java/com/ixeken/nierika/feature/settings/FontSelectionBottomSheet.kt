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
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedRadioItem
import com.ixeken.nierika.core.designsystem.theme.availableFontNames
import com.ixeken.nierika.core.designsystem.theme.getAppFontFamilyByName
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Bottom Sheet M3 Expressive Modal para la seleccion y vista previa de tipografia en Nierika.
 * Emplea tarjetas segmentadas con metamorfosis de esquinas y vista previa real por fuente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontSelectionBottomSheet(
    isVisible: Boolean,
    selectedFontName: String,
    onFontSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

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
                text = stringResource(R.string.font_bs_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.font_bs_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaSegmentedGroup(
                isSelectableGroup = true,
                modifier = Modifier.padding(bottom = tokens.screen.sectionGap)
            ) {
                availableFontNames.forEachIndexed { index, fontName ->
                    key(fontName) {
                        val isSelected = when (fontName) {
                            "Google Sans Flex" -> selectedFontName == "Google Sans Flex" || selectedFontName == "default" || selectedFontName.isEmpty()
                            "System font" -> selectedFontName == "System font"
                            else -> selectedFontName.equals(fontName, ignoreCase = true)
                        }
                        val font = if (fontName == "System font") FontFamily.Default else getAppFontFamilyByName(fontName)

                        NierikaSegmentedRadioItem(
                            title = if (fontName == "System font") stringResource(R.string.font_system_font) else fontName,
                            subtitle = stringResource(R.string.font_bs_preview_sample),
                            isSelected = isSelected,
                            index = index,
                            count = availableFontNames.size,
                            titleFontFamily = font,
                            subtitleFontFamily = font,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFontSelect(fontName)
                            }
                        )
                    }
                }
            }
        }
    }
}
