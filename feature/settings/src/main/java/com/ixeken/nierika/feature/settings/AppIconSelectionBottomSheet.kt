package com.ixeken.nierika.feature.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedFlowButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.domain.model.AppIconStyle
import com.ixeken.nierika.core.domain.model.AppLabelOption
import com.ixeken.nierika.core.domain.model.AppLauncherAlias

import com.ixeken.nierika.feature.settings.util.getDrawableRes
import com.ixeken.nierika.feature.settings.util.getTitleRes
import com.ixeken.nierika.feature.settings.util.getLabelRes
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Bottom Sheet modal de Material 3 Expressive que permite personalizar el icono y la etiqueta
 * del Launcher de manera independiente con previsualización en vivo.
 *
 * Mantiene un estado borrador local (draftIcon y draftLabel) durante la interacción del usuario
 * para evitar que la hoja se cierre prematuramente, ya que invocar setComponentEnabledSetting
 * en el PackageManager de Android invalida la pila de tareas del Launcher al instante. La persistencia
 * y cambio de alias únicamente se consolidan tras pulsar el botón de confirmación explícito.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppIconSelectionBottomSheet(
    isVisible: Boolean,
    currentAlias: AppLauncherAlias,
    onAliasSelected: (AppLauncherAlias) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val tokens = MaterialTheme.tokens

    val initialIcon = currentAlias.iconStyle
    val initialLabel = if (currentAlias.labelOption == AppLabelOption.CAMERA) {
        AppLabelOption.PHOTOS
    } else {
        currentAlias.labelOption
    }

    var draftIcon by remember(currentAlias) { mutableStateOf(initialIcon) }
    var draftLabel by remember(currentAlias) { mutableStateOf(initialLabel) }

    val allIcons = remember { AppIconStyle.entries }
    val allLabels = remember { AppLabelOption.entries.filter { it != AppLabelOption.CAMERA } }

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.screen.horizontalMargin)
                .padding(bottom = tokens.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
        ) {
            // Cabecera compacta
            Column {
                Text(
                    text = stringResource(R.string.app_icon_bs_title),
                    color = tokens.colors.onSurface,
                    style = tokens.typography.title,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(tokens.spacing.inlineGap / 2))

                Text(
                    text = stringResource(R.string.app_icon_bs_subtitle),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.label
                )
            }

            // Previsualización en Vivo compacta
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.spacing.touchTargetMin + tokens.spacing.elementGap)
                        .clip(tokens.shapes.medium)
                        .background(tokens.colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = draftIcon.getDrawableRes()),
                        contentDescription = null,
                        modifier = Modifier.size(tokens.spacing.touchTargetMin - tokens.spacing.elementGap)
                    )
                }

                Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

                Text(
                    text = stringResource(draftLabel.getLabelRes()),
                    color = tokens.colors.onSurface,
                    style = tokens.typography.body,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            // Sección 1: Selector de Icono compacto (solo glifo)
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)) {
                Text(
                    text = stringResource(R.string.app_icon_section_icon),
                    color = tokens.colors.primary,
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = tokens.spacing.inlineGap)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap + tokens.spacing.inlineGap / 2),
                    contentPadding = PaddingValues(horizontal = tokens.spacing.inlineGap / 2)
                ) {
                    items(
                        items = allIcons,
                        key = { it.id },
                        contentType = { "app_icon_card" }
                    ) { iconStyle ->
                        val isSelected = iconStyle == draftIcon
                        val borderWidth by animateDpAsState(
                            targetValue = if (isSelected) 2.5.dp else 0.dp,
                            animationSpec = motionScheme.fastSpatialSpec(),
                            label = "iconBorder"
                        )
                        val cardScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.05f else 1.0f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                            label = "iconScale"
                        )

                        val shape = tokens.shapes.medium

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(tokens.spacing.touchTargetMin + tokens.spacing.elementGap)
                                .scale(cardScale)
                                .clip(shape)
                                .border(
                                    width = borderWidth,
                                    color = if (isSelected) tokens.colors.primary else Color.Transparent,
                                    shape = shape
                                )
                                .background(
                                    if (isSelected) {
                                        tokens.colors.primaryContainer.copy(alpha = 0.5f)
                                    } else {
                                        tokens.colors.surfaceContainerHighest.copy(alpha = 0.5f)
                                    }
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    val newLabel = when (iconStyle) {
                                        AppIconStyle.NEPO -> if (draftLabel == AppLabelOption.NEPO) AppLabelOption.NEPO else AppLabelOption.CALCULATOR
                                        AppIconStyle.DRAFTO -> if (draftLabel == AppLabelOption.DRAFTO) AppLabelOption.DRAFTO else AppLabelOption.NOTES
                                        else -> if (draftLabel.isCamouflage) AppLabelOption.NIERIKA else draftLabel
                                    }
                                    draftIcon = iconStyle
                                    draftLabel = newLabel
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(tokens.spacing.touchTargetMin - tokens.spacing.inlineGap)
                                    .clip(tokens.shapes.small)
                                    .background(tokens.colors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = iconStyle.getDrawableRes()),
                                    contentDescription = stringResource(iconStyle.getTitleRes()),
                                    modifier = Modifier.size(tokens.spacing.sectionGap + tokens.spacing.elementGap)
                                )
                            }
                        }
                    }
                }
            }

            // Sección 2: Selector de Etiqueta (Nombre) con Flow Button Group compacto
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)) {
                Text(
                    text = stringResource(R.string.app_icon_section_label),
                    color = tokens.colors.primary,
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = tokens.spacing.inlineGap)
                )

                NierikaConnectedFlowButtonGroup(
                    items = allLabels,
                    selectedItem = draftLabel,
                    onItemSelected = { labelOption ->
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        val newIcon = when (labelOption) {
                            AppLabelOption.CALCULATOR, AppLabelOption.NEPO -> AppIconStyle.NEPO
                            AppLabelOption.NOTES, AppLabelOption.DRAFTO -> AppIconStyle.DRAFTO
                            else -> if (draftIcon.isCamouflage) AppIconStyle.PHOTO_RAINBOW else draftIcon
                        }
                        draftIcon = newIcon
                        draftLabel = labelOption
                    },
                    labelProvider = { labelOption ->
                        context.getString(labelOption.getLabelRes())
                    },
                    iconProvider = { labelOption ->
                        when (labelOption) {
                            AppLabelOption.NIERIKA -> NierikaIcons.AutoAwesome
                            AppLabelOption.GALLERY -> NierikaIcons.GalleryThumbnail
                            AppLabelOption.PHOTOS -> NierikaIcons.Photo
                            AppLabelOption.LIBRARY -> NierikaIcons.PermMedia
                            AppLabelOption.CAMERA -> NierikaIcons.PhotoCamera
                            AppLabelOption.CALCULATOR, AppLabelOption.NEPO -> NierikaIcons.Calculate
                            AppLabelOption.NOTES, AppLabelOption.DRAFTO -> NierikaIcons.EditNote
                        }
                    },
                    contentPadding = PaddingValues(vertical = tokens.spacing.inlineGap + tokens.spacing.inlineGap / 2, horizontal = tokens.spacing.mediumGap),
                    fontSize = 12.sp,
                    iconSize = 15.dp
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap / 2))

            // Botón de Confirmación para aplicar los cambios de alias sin cierres prematuros
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val targetAlias = AppLauncherAlias.resolveAlias(draftIcon, draftLabel)
                    if (targetAlias != currentAlias) {
                        onAliasSelected(targetAlias)
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tokens.button.minHeight),
                shape = tokens.button.corner,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.button.primaryFill,
                    contentColor = tokens.button.onPrimary
                )
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Check),
                    contentDescription = null,
                    modifier = Modifier.size(tokens.spacing.mediumGap + tokens.spacing.inlineGap + tokens.spacing.inlineGap / 2)
                )
                Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                Text(
                    text = stringResource(R.string.app_icon_action_confirm),
                    style = tokens.typography.body,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
