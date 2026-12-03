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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NavItemData
import com.ixeken.nierika.core.designsystem.component.NierikaExperimentalPillNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaExperimentalSplitPillNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaFloatingNavBar
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedRadioItem
import com.ixeken.nierika.core.designsystem.component.ShortNavigationBarWithHorizontalItems
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.NavigationBarStyle

/**
 * Hoja modal M3 Expressive para seleccionar el estilo de barra de navegacion inferior.
 * Presenta tarjetas segmentadas con metamorfosis elastica de esquinas y vista previa en vivo
 * alojada en subcapsula neutra para preservar contraste sobre `primaryContainer`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationBarStyleBottomSheet(
    isVisible: Boolean,
    selectedStyle: NavigationBarStyle,
    onStyleSelect: (NavigationBarStyle) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val libraryTitle = stringResource(R.string.nav_tab_library)
    val collectionsTitle = stringResource(R.string.nav_tab_collections)

    val previewItems = remember(libraryTitle, collectionsTitle) {
        listOf(
            NavItemData(0, libraryTitle, NierikaIcons.PhotoLibrary),
            NavItemData(1, collectionsTitle, NierikaIcons.CollectionsBookmark)
        )
    }

    val selectAndDismiss: (NavigationBarStyle) -> Unit = { style ->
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
                text = stringResource(R.string.settings_navbar_style_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.settings_navbar_style_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaSegmentedGroup(isSelectableGroup = true) {
                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.navbar_style_floating_pill),
                    subtitle = stringResource(R.string.navbar_style_floating_pill_desc),
                    isSelected = selectedStyle == NavigationBarStyle.FLOATING_PILL,
                    index = 0,
                    count = 4,
                    onClick = { selectAndDismiss(NavigationBarStyle.FLOATING_PILL) },
                    bottomContent = {
                        NavBarPreviewCapsule {
                            NierikaFloatingNavBar(
                                items = previewItems,
                                selectedDestination = 0,
                                onItemSelect = { selectAndDismiss(NavigationBarStyle.FLOATING_PILL) },
                                onSearchClick = { selectAndDismiss(NavigationBarStyle.FLOATING_PILL) },
                                isCompactPreview = true
                            )
                        }
                    }
                )

                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.navbar_style_experimental_pill),
                    subtitle = stringResource(R.string.navbar_style_experimental_pill_desc),
                    isSelected = selectedStyle == NavigationBarStyle.EXPERIMENTAL_PILL,
                    index = 1,
                    count = 4,
                    onClick = { selectAndDismiss(NavigationBarStyle.EXPERIMENTAL_PILL) },
                    bottomContent = {
                        NavBarPreviewCapsule {
                            NierikaExperimentalPillNavBar(
                                items = previewItems,
                                selectedDestination = 0,
                                onItemSelect = { selectAndDismiss(NavigationBarStyle.EXPERIMENTAL_PILL) },
                                onSearchClick = { selectAndDismiss(NavigationBarStyle.EXPERIMENTAL_PILL) },
                                isCompactPreview = true
                            )
                        }
                    }
                )

                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.navbar_style_experimental_split_pill),
                    subtitle = stringResource(R.string.navbar_style_experimental_split_pill_desc),
                    isSelected = selectedStyle == NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL,
                    index = 2,
                    count = 4,
                    onClick = { selectAndDismiss(NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL) },
                    bottomContent = {
                        NavBarPreviewCapsule {
                            NierikaExperimentalSplitPillNavBar(
                                items = previewItems,
                                selectedDestination = 0,
                                onItemSelect = { selectAndDismiss(NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL) },
                                onSearchClick = { selectAndDismiss(NavigationBarStyle.EXPERIMENTAL_SPLIT_PILL) },
                                isCompactPreview = true
                            )
                        }
                    }
                )

                NierikaSegmentedRadioItem(
                    title = stringResource(R.string.navbar_style_docked_bar),
                    subtitle = stringResource(R.string.navbar_style_docked_bar_desc),
                    isSelected = selectedStyle == NavigationBarStyle.DOCKED_BAR,
                    index = 3,
                    count = 4,
                    onClick = { selectAndDismiss(NavigationBarStyle.DOCKED_BAR) },
                    bottomContent = {
                        NavBarPreviewCapsule {
                            ShortNavigationBarWithHorizontalItems(
                                items = previewItems,
                                selectedDestination = 0,
                                onItemSelect = { selectAndDismiss(NavigationBarStyle.DOCKED_BAR) },
                                onSearchClick = { selectAndDismiss(NavigationBarStyle.DOCKED_BAR) },
                                isCompactPreview = true,
                                modifier = Modifier.clip(tokens.shapes.medium)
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
private fun NavBarPreviewCapsule(
    content: @Composable () -> Unit
) {
    val tokens = MaterialTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(tokens.shapes.medium)
            .background(tokens.colors.surface)
            .padding(tokens.spacing.elementGap),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
