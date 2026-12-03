package com.ixeken.nierika.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedRadioItem
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import java.util.Locale

/**
 * Representa una opcion de idioma en el selector.
 */
data class LanguageOption(
    val code: String,
    @param:DrawableRes val icon: Int,
    val systemDefaultTitleRes: Int? = null,
    val systemDefaultSubtitleRes: Int? = null
)

val supportedLanguages = listOf(
    LanguageOption(
        code = "",
        icon = NierikaIcons.Language,
        systemDefaultTitleRes = R.string.language_system_default,
        systemDefaultSubtitleRes = R.string.language_system_default_subtitle
    ),
    LanguageOption(
        code = "es",
        icon = NierikaIcons.Translate
    ),
    LanguageOption(
        code = "en",
        icon = NierikaIcons.Translate
    )
)

/**
 * Bottom Sheet modal de Material 3 Expressive para seleccionar el idioma de la aplicacion.
 * Muestra endonimo y exonimo dentro de tarjetas segmentadas con metamorfosis de esquinas y badge squircle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionBottomSheet(
    isVisible: Boolean,
    selectedLanguageCode: String,
    onLanguageSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val currentLocale = configuration.locales[0] ?: Locale.getDefault()
    val tokens = MaterialTheme.tokens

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
        ) {
            Text(
                text = stringResource(R.string.language_bs_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.language_bs_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaSegmentedGroup(
                isSelectableGroup = true,
                modifier = Modifier.padding(bottom = tokens.screen.sectionGap)
            ) {
                supportedLanguages.forEachIndexed { index, option ->
                    key(option.code) {
                        val isSelected = selectedLanguageCode == option.code

                        val (nativeTitle, localizedSubtitle) = remember(option.code, currentLocale) {
                            if (option.code.isEmpty()) {
                                null to null
                            } else {
                                val targetLocale = Locale.forLanguageTag(option.code)
                                val nativeName = targetLocale.getDisplayName(targetLocale).replaceFirstChar {
                                    if (it.isLowerCase()) it.titlecase(targetLocale) else it.toString()
                                }
                                val translatedName = targetLocale.getDisplayName(currentLocale).lowercase(currentLocale)
                                nativeName to translatedName
                            }
                        }

                        val finalTitle = nativeTitle ?: stringResource(option.systemDefaultTitleRes ?: R.string.language_system_default)
                        val finalSubtitle = localizedSubtitle ?: stringResource(option.systemDefaultSubtitleRes ?: R.string.language_system_default_subtitle)

                        NierikaSegmentedRadioItem(
                            title = finalTitle,
                            subtitle = finalSubtitle,
                            icon = option.icon,
                            isSelected = isSelected,
                            index = index,
                            count = supportedLanguages.size,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLanguageSelect(option.code)
                            }
                        )
                    }
                }
            }
        }
    }
}
