package com.ixeken.nierika.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedRadioItem
import com.ixeken.nierika.core.designsystem.theme.ColorSchemeStyle
import com.ixeken.nierika.core.designsystem.theme.PaletteStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.resolveThemeColorScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PALETTE_SWATCH_LOBES = 8
private const val PALETTE_SWATCH_STEPS = 64

/**
 * Hoja modal M3 Expressive para seleccionar la variante de paleta tonal de Material Design 3.
 * Muestra tarjetas segmentadas con metamorfosis de esquinas, contenedor tonal reactivo y una
 * mini escena estructural junto a una triada geometrica en vivo para distinguir contraste,
 * superficies y acentos en tiempo real.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteStyleBottomSheet(
    isVisible: Boolean,
    selectedStyle: PaletteStyle,
    currentThemeStyle: ColorSchemeStyle,
    isDarkTheme: Boolean,
    isPureBlack: Boolean = false,
    useDynamicColor: Boolean = true,
    onStyleSelect: (PaletteStyle) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val styles = PaletteStyle.entries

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
                text = stringResource(R.string.palette_style_bs_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.palette_style_bs_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            val context = LocalContext.current
            NierikaSegmentedGroup(isSelectableGroup = true) {
                styles.forEachIndexed { index, style ->
                    key(style.id) {
                        val isSelected = selectedStyle == style
                        val previewScheme = remember(
                            style,
                            currentThemeStyle,
                            isDarkTheme,
                            isPureBlack,
                            useDynamicColor,
                            context
                        ) {
                            resolveThemeColorScheme(
                                context = context,
                                themeStyle = currentThemeStyle,
                                darkTheme = isDarkTheme,
                                paletteStyle = style,
                                pureBlack = isPureBlack,
                                dynamicColor = useDynamicColor
                            )
                        }

                        NierikaSegmentedRadioItem(
                            title = stringResource(style.titleRes),
                            subtitle = stringResource(style.descRes),
                            icon = style.resolveIcon(),
                            isSelected = isSelected,
                            index = index,
                            count = styles.size,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStyleSelect(style)
                            },
                            bottomContent = {
                                PaletteMiniScenePreview(
                                    previewScheme = previewScheme,
                                    isSelected = isSelected
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))
        }
    }
}

/**
 * Mini escena Material 3 Expressive que expone juntas la jerarquia estructural
 * de background, surfaceContainer y primaryContainer junto a una triada geometrica
 * con morphing polar de 8 lobulos, capsula secundaria y acento terciario.
 */
@Composable
private fun PaletteMiniScenePreview(
    previewScheme: ColorScheme,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val morphProgressState: State<Float> = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "paletteTriadMorph"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(tokens.shapes.medium)
            .background(previewScheme.background)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Bloque estructural: tarjeta surfaceContainer, texto tonal y chips de acento
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(tokens.shapes.small)
                .background(previewScheme.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(7.dp)
                        .clip(tokens.shapes.pill)
                        .background(previewScheme.onSurface.copy(alpha = 0.85f))
                )
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height(5.dp)
                        .clip(tokens.shapes.pill)
                        .background(previewScheme.onSurfaceVariant.copy(alpha = 0.55f))
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(20.dp)
                        .clip(tokens.shapes.pill)
                        .background(previewScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(previewScheme.onPrimaryContainer)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(20.dp)
                        .clip(tokens.shapes.small)
                        .background(previewScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(previewScheme.onPrimary)
                    )
                }
            }
        }

        // Triada geometrica expresiva: flor festoneada primary, capsula secondaryContainer y squircle tertiary
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val primaryColor = previewScheme.primary
            Spacer(
                modifier = Modifier
                    .size(34.dp)
                    .drawWithCache {
                        val flowerPath = Path()
                        onDrawBehind {
                            buildPaletteScallopedPath(
                                path = flowerPath,
                                canvasSize = this.size,
                                morphProgress = morphProgressState.value.coerceIn(0f, 1.15f)
                            )
                            drawPath(path = flowerPath, color = primaryColor)
                        }
                    }
            )

            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(32.dp)
                    .clip(tokens.shapes.pill)
                    .background(previewScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Spacer(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(previewScheme.onSecondaryContainer)
                )
            }

            Spacer(
                modifier = Modifier
                    .size(28.dp)
                    .clip(tokens.shapes.small)
                    .background(previewScheme.tertiary)
            )
        }
    }
}

@DrawableRes private fun PaletteStyle.resolveIcon(): Int = when (this) {
    PaletteStyle.TONAL_SPOT -> NierikaIcons.ColorLens
    PaletteStyle.EXPRESSIVE -> NierikaIcons.AutoAwesome
    PaletteStyle.FIDELITY -> NierikaIcons.Colorize
    PaletteStyle.MONOCHROME -> NierikaIcons.FilterBAndW
}

private fun buildPaletteScallopedPath(
    path: Path,
    canvasSize: Size,
    morphProgress: Float
) {
    path.reset()
    val cx = canvasSize.width * 0.5f
    val cy = canvasSize.height * 0.5f
    val maxRadius = minOf(cx, cy) * 0.94f
    val amplitude = maxRadius * 0.095f * morphProgress
    val baseRadius = maxRadius - amplitude * 0.45f

    for (step in 0 until PALETTE_SWATCH_STEPS) {
        val angle = (step.toFloat() / PALETTE_SWATCH_STEPS) * (2f * PI.toFloat())
        val r = baseRadius + amplitude * cos(angle * PALETTE_SWATCH_LOBES)
        val x = cx + r * cos(angle)
        val y = cy + r * sin(angle)
        if (step == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()
}
