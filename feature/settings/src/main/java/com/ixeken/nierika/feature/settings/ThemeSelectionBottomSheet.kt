package com.ixeken.nierika.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.cascadeItemEntrance
import com.ixeken.nierika.core.designsystem.theme.ColorSchemeStyle
import com.ixeken.nierika.core.designsystem.theme.PaletteStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.resolveThemeColorScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.rememberLastNonNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SEED_THEMES = ColorSchemeStyle.entries.filter {
    it != ColorSchemeStyle.DYNAMIC && it != ColorSchemeStyle.MONOCHROME
}
private const val SWATCH_LOBES = 8
private const val SWATCH_PATH_STEPS = 64

/**
 * Hoja modal Material 3 Expressive para seleccionar el tema visual de Nierika.
 * Separa los modos del sistema (Dynamic y Monochrome) de las semillas cromaticas
 * y anima cada swatch mediante morphing polar en fase de dibujo respetando
 * PaletteStyle y Negro Puro OLED.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSelectionBottomSheet(
    isVisible: Boolean,
    selectedStyle: ColorSchemeStyle,
    onStyleSelect: (ColorSchemeStyle) -> Unit,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean = true,
    paletteStyle: PaletteStyle = PaletteStyle.TONAL_SPOT,
    isPureBlack: Boolean = false,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    val selectTheme: (ColorSchemeStyle) -> Unit = remember(onStyleSelect, haptic) {
        { style ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onStyleSelect(style)
        }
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)) {
                Text(
                    text = stringResource(R.string.theme_bs_title),
                    color = tokens.colors.onSurface,
                    style = tokens.typography.headline,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.theme_bs_subtitle),
                    color = tokens.colors.onSurfaceVariant,
                    style = tokens.typography.body
                )
            }

            SystemThemeModeGroup(
                selectedStyle = selectedStyle,
                isDarkTheme = isDarkTheme,
                paletteStyle = paletteStyle,
                isPureBlack = isPureBlack,
                onSelect = selectTheme,
                modifier = Modifier.cascadeItemEntrance(index = 0)
            )

            val gridGap = tokens.spacing.elementGap
            Grid(
                config = {
                    val cols = if (constraints.maxWidth >= 540.dp.roundToPx()) 6 else 4
                    repeat(cols) { column(1.fr) }
                    flow = GridFlow.Row
                    gap(gridGap)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                SEED_THEMES.forEachIndexed { index, style ->
                    key(style.id) {
                        ThemeSeedCard(
                            style = style,
                            isSelected = selectedStyle == style,
                            isDarkTheme = isDarkTheme,
                            paletteStyle = paletteStyle,
                            isPureBlack = isPureBlack,
                            onClick = { selectTheme(style) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .cascadeItemEntrance(index = (index / 4) + 1)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
        }
    }
}

/**
 * Grupo conectado superior dedicado a los modos de sistema Dynamic y Monochrome.
 * Mantiene esquinas interiores contenidas y realiza morphing hacia pildora completa
 * al activarse cualquiera de los dos modos.
 */
@Composable
private fun SystemThemeModeGroup(
    selectedStyle: ColorSchemeStyle,
    isDarkTheme: Boolean,
    paletteStyle: PaletteStyle,
    isPureBlack: Boolean,
    onSelect: (ColorSchemeStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SystemThemeModeCard(
            style = ColorSchemeStyle.DYNAMIC,
            subtitle = stringResource(R.string.theme_dynamic_subtitle),
            badgeIcon = NierikaIcons.Colors,
            isSelected = selectedStyle == ColorSchemeStyle.DYNAMIC,
            isStartItem = true,
            isDarkTheme = isDarkTheme,
            paletteStyle = paletteStyle,
            isPureBlack = isPureBlack,
            onClick = { onSelect(ColorSchemeStyle.DYNAMIC) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        SystemThemeModeCard(
            style = ColorSchemeStyle.MONOCHROME,
            subtitle = stringResource(R.string.theme_monochrome_subtitle),
            badgeIcon = NierikaIcons.FilterBAndW,
            isSelected = selectedStyle == ColorSchemeStyle.MONOCHROME,
            isStartItem = false,
            isDarkTheme = isDarkTheme,
            paletteStyle = paletteStyle,
            isPureBlack = isPureBlack,
            onClick = { onSelect(ColorSchemeStyle.MONOCHROME) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun SystemThemeModeCard(
    style: ColorSchemeStyle,
    subtitle: String,
    @DrawableRes badgeIcon: Int,
    isSelected: Boolean,
    isStartItem: Boolean,
    isDarkTheme: Boolean,
    paletteStyle: PaletteStyle,
    isPureBlack: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current

    val previewScheme = remember(style, isDarkTheme, paletteStyle, isPureBlack, context) {
        resolveThemeColorScheme(
            context = context,
            themeStyle = style,
            darkTheme = isDarkTheme,
            paletteStyle = paletteStyle,
            pureBlack = isPureBlack
        )
    }

    val outerCornerState = animateDpAsState(
        targetValue = if (isSelected) 24.dp else 16.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "systemModeOuterCorner"
    )
    val innerCornerState = animateDpAsState(
        targetValue = if (isSelected) 24.dp else 6.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "systemModeInnerCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) tokens.colors.primaryContainer else tokens.colors.surfaceContainer,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "systemModeBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) tokens.colors.onPrimaryContainer else tokens.colors.onSurface,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "systemModeFg"
    )

    val cardShape = remember(isStartItem) {
        val outerCorner = outerCornerState.asCornerSize()
        val innerCorner = innerCornerState.asCornerSize()
        if (isStartItem) {
            RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = innerCorner,
                bottomEnd = innerCorner
            )
        } else {
            RoundedCornerShape(
                topStart = innerCorner,
                bottomStart = innerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner
            )
        }
    }

    Row(
        modifier = modifier
            .clip(cardShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = isSelected }
            .background(containerColor)
            .padding(horizontal = tokens.spacing.mediumGap, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TripartiteMorphSwatch(
            scheme = previewScheme,
            isSelected = isSelected,
            badgeIcon = badgeIcon,
            size = 44.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(style.titleRes),
                color = contentColor,
                style = tokens.typography.label,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = contentColor.copy(alpha = 0.75f),
                style = tokens.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ThemeSeedCard(
    style: ColorSchemeStyle,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    paletteStyle: PaletteStyle,
    isPureBlack: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val context = LocalContext.current

    val previewScheme = remember(style, isDarkTheme, paletteStyle, isPureBlack, context) {
        resolveThemeColorScheme(
            context = context,
            themeStyle = style,
            darkTheme = isDarkTheme,
            paletteStyle = paletteStyle,
            pureBlack = isPureBlack
        )
    }

    val cornerState = animateDpAsState(
        targetValue = if (isSelected) 22.dp else 14.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "seedCardCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) tokens.colors.primaryContainer else tokens.colors.surfaceContainer,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "seedCardBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) tokens.colors.onPrimaryContainer else tokens.colors.onSurface,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "seedCardFg"
    )

    // Lee cornerState solo en fase de contorno evitando recomposiciones por frame de resorte
    val cardShape = remember {
        RoundedCornerShape(cornerState.asCornerSize())
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(cardShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = isSelected }
            .background(containerColor)
            .padding(vertical = 10.dp, horizontal = tokens.spacing.inlineGap)
    ) {
        TripartiteMorphSwatch(
            scheme = previewScheme,
            isSelected = isSelected,
            badgeIcon = null,
            size = 46.dp
        )
        Text(
            text = stringResource(style.titleRes),
            color = contentColor,
            style = tokens.typography.label,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Muestra la triada tonal (primary, secondaryContainer y tertiary) dentro de una silueta
 * que se transforma de circulo a flor festoneada de 8 lobulos en fase de dibujo sin
 * asignaciones de memoria durante la animacion.
 */
@Composable
private fun TripartiteMorphSwatch(
    scheme: ColorScheme,
    isSelected: Boolean,
    @DrawableRes badgeIcon: Int?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    val morphProgressState: State<Float> = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "swatchMorphProgress"
    )

    val topColor = scheme.primary
    val bottomLeftColor = scheme.secondaryContainer
    val bottomRightColor = scheme.tertiary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val clipShapePath = Path()
                    onDrawBehind {
                        val progress = morphProgressState.value.coerceIn(0f, 1.15f)
                        buildScallopedMorphPath(
                            path = clipShapePath,
                            canvasSize = this.size,
                            morphProgress = progress
                        )
                        val w = this.size.width
                        val h = this.size.height
                        val halfW = w * 0.5f
                        val splitY = h * 0.52f

                        clipPath(clipShapePath) {
                            drawRect(
                                color = topColor,
                                topLeft = Offset.Zero,
                                size = Size(w, splitY)
                            )
                            drawRect(
                                color = bottomLeftColor,
                                topLeft = Offset(0f, splitY),
                                size = Size(halfW, h - splitY)
                            )
                            drawRect(
                                color = bottomRightColor,
                                topLeft = Offset(halfW, splitY),
                                size = Size(w - halfW, h - splitY)
                            )
                        }
                    }
                }
        )

        AnimatedVisibility(
            visible = isSelected,
            enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()),
            exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec())
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(tokens.modalSheet.containerSurface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Check),
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        val displayedBadgeIcon = rememberLastNonNull(badgeIcon)
        AnimatedVisibility(
            visible = !isSelected && badgeIcon != null,
            enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()),
            exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec())
        ) {
            if (displayedBadgeIcon != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(displayedBadgeIcon),
                        contentDescription = null,
                        tint = scheme.onSurface,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

private fun State<Dp>.asCornerSize(): CornerSize = object : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = with(density) { value.toPx() }
}

private fun buildScallopedMorphPath(
    path: Path,
    canvasSize: Size,
    morphProgress: Float
) {
    path.reset()
    val cx = canvasSize.width * 0.5f
    val cy = canvasSize.height * 0.5f
    val maxRadius = minOf(cx, cy) * 0.94f
    val amplitude = maxRadius * 0.085f * morphProgress
    val baseRadius = maxRadius - amplitude * 0.45f

    for (step in 0 until SWATCH_PATH_STEPS) {
        val angle = (step.toFloat() / SWATCH_PATH_STEPS) * (2f * PI.toFloat())
        val r = baseRadius + amplitude * cos(angle * SWATCH_LOBES)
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
