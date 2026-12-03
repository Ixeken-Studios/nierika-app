package com.ixeken.nierika.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.BadgeCornerAnchor
import com.ixeken.nierika.core.designsystem.component.BadgeSizeScale
import com.ixeken.nierika.core.designsystem.component.BadgeVisualStyle
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaMediaBadgeSpec
import com.ixeken.nierika.core.designsystem.component.NierikaMediaBadgesOverlay
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedCustomItem
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.HazePerformanceProfile
import com.ixeken.nierika.core.domain.model.MediaBadgeCorner
import com.ixeken.nierika.core.domain.model.MediaBadgeDisplay
import com.ixeken.nierika.core.domain.model.MediaBadgeSize
import com.ixeken.nierika.core.domain.model.MediaBadgeStyle
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Mapea el perfil de rendimiento de dominio hacia el modo de muestreo nativo de Haze 2.1.
 */
fun HazePerformanceProfile.toHazePerformanceMode(): HazePerformanceMode = when (this) {
    HazePerformanceProfile.DEFAULT -> HazePerformanceMode.Default
    HazePerformanceProfile.BALANCED -> HazePerformanceMode.Balanced
    HazePerformanceProfile.PERFORMANCE -> HazePerformanceMode.Performance
    HazePerformanceProfile.QUALITY -> HazePerformanceMode.Quality
}

/**
 * Convierte la configuracion persistida de dominio en la especificacion visual de insignias
 * consumida por `core:designsystem` evitando acoplar el sistema de diseno a `core:domain`.
 */
fun MediaBadgeDisplay.toNierikaBadgeSpec(
    hazePerformanceProfile: HazePerformanceProfile
): NierikaMediaBadgeSpec = NierikaMediaBadgeSpec(
    style = when (style) {
        MediaBadgeStyle.BLUR -> BadgeVisualStyle.BLUR
        MediaBadgeStyle.SOLID_M3E -> BadgeVisualStyle.SOLID_M3E
        MediaBadgeStyle.MINIMAL -> BadgeVisualStyle.MINIMAL
    },
    size = when (size) {
        MediaBadgeSize.SMALL -> BadgeSizeScale.SMALL
        MediaBadgeSize.MEDIUM -> BadgeSizeScale.MEDIUM
        MediaBadgeSize.LARGE -> BadgeSizeScale.LARGE
    },
    mediaTypeCorner = mediaTypeCorner.toCornerAnchor(),
    favoriteCorner = favoriteCorner.toCornerAnchor(),
    trashDaysCorner = trashDaysCorner.toCornerAnchor(),
    hazePerformanceMode = hazePerformanceProfile.toHazePerformanceMode()
)

private fun MediaBadgeCorner.toCornerAnchor(): BadgeCornerAnchor = when (this) {
    MediaBadgeCorner.TOP_START -> BadgeCornerAnchor.TOP_START
    MediaBadgeCorner.TOP_END -> BadgeCornerAnchor.TOP_END
    MediaBadgeCorner.BOTTOM_START -> BadgeCornerAnchor.BOTTOM_START
    MediaBadgeCorner.BOTTOM_END -> BadgeCornerAnchor.BOTTOM_END
}

/**
 * Hoja modal M3 Expressive para personalizar estilo, tamano uniforme y esquinas de
 * agrupacion conectada para insignias de GIF, duracion de video, favorito y papelera.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaBadgesStyleBottomSheet(
    isVisible: Boolean,
    display: MediaBadgeDisplay,
    hazePerformanceProfile: HazePerformanceProfile,
    onDisplayChange: (MediaBadgeDisplay) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val tokens = MaterialTheme.tokens
    val previewSpec = remember(display, hazePerformanceProfile) {
        display.toNierikaBadgeSpec(hazePerformanceProfile)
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
                text = stringResource(R.string.settings_media_badges_bs_title),
                color = tokens.colors.onSurface,
                style = tokens.typography.headline,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

            Text(
                text = stringResource(R.string.settings_media_badges_bs_subtitle),
                color = tokens.colors.onSurfaceVariant,
                style = tokens.typography.body
            )

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            MediaBadgesLivePreviewStrip(spec = previewSpec)

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            NierikaSegmentedGroup {
                NierikaSegmentedCustomItem(
                    shape = NierikaSegmentedShapes.forIndex(index = 0, count = 2),
                    cascadeIndex = 0
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = tokens.spacing.screenPadding,
                                vertical = tokens.spacing.mediumGap
                            )
                    ) {
                        Text(
                            text = stringResource(R.string.badge_style_label),
                            color = tokens.colors.onSurface,
                            style = tokens.typography.title,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
                        val blurLabel = stringResource(R.string.badge_style_blur)
                        val solidLabel = stringResource(R.string.badge_style_solid)
                        val minimalLabel = stringResource(R.string.badge_style_minimal)
                        NierikaConnectedButtonGroup(
                            items = MediaBadgeStyle.entries,
                            selectedItem = display.style,
                            onItemSelected = { style -> onDisplayChange(display.copy(style = style)) },
                            labelProvider = { style ->
                                when (style) {
                                    MediaBadgeStyle.BLUR -> blurLabel
                                    MediaBadgeStyle.SOLID_M3E -> solidLabel
                                    MediaBadgeStyle.MINIMAL -> minimalLabel
                                }
                            },
                            iconProvider = { style ->
                                when (style) {
                                    MediaBadgeStyle.BLUR -> NierikaIcons.BlurOn
                                    MediaBadgeStyle.SOLID_M3E -> NierikaIcons.Palette
                                    MediaBadgeStyle.MINIMAL -> NierikaIcons.AutoFixHigh
                                }
                            },
                            isLarge = true
                        )
                    }
                }

                NierikaSegmentedCustomItem(
                    shape = NierikaSegmentedShapes.forIndex(index = 1, count = 2),
                    cascadeIndex = 1
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = tokens.spacing.screenPadding,
                                vertical = tokens.spacing.mediumGap
                            )
                    ) {
                        Text(
                            text = stringResource(R.string.badge_size_label),
                            color = tokens.colors.onSurface,
                            style = tokens.typography.title,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
                        val smallLabel = stringResource(R.string.badge_size_small)
                        val mediumLabel = stringResource(R.string.badge_size_medium)
                        val largeLabel = stringResource(R.string.badge_size_large)
                        NierikaConnectedButtonGroup(
                            items = MediaBadgeSize.entries,
                            selectedItem = display.size,
                            onItemSelected = { size -> onDisplayChange(display.copy(size = size)) },
                            labelProvider = { size ->
                                when (size) {
                                    MediaBadgeSize.SMALL -> smallLabel
                                    MediaBadgeSize.MEDIUM -> mediumLabel
                                    MediaBadgeSize.LARGE -> largeLabel
                                }
                            },
                            iconProvider = { size ->
                                when (size) {
                                    MediaBadgeSize.SMALL -> NierikaIcons.TextDecrease
                                    MediaBadgeSize.MEDIUM -> NierikaIcons.Tune
                                    MediaBadgeSize.LARGE -> NierikaIcons.TextIncrease
                                }
                            },
                            isLarge = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

            Text(
                text = stringResource(R.string.badge_positions_label),
                color = tokens.colors.primary,
                style = tokens.typography.label,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = tokens.spacing.elementGap)
            )

            NierikaSegmentedGroup {
                CornerSelectorCard(
                    title = stringResource(R.string.badge_pos_media_type),
                    selectedCorner = display.mediaTypeCorner,
                    onCornerSelected = { corner -> onDisplayChange(display.copy(mediaTypeCorner = corner)) },
                    index = 0,
                    count = 3
                )
                CornerSelectorCard(
                    title = stringResource(R.string.badge_pos_favorite),
                    selectedCorner = display.favoriteCorner,
                    onCornerSelected = { corner -> onDisplayChange(display.copy(favoriteCorner = corner)) },
                    index = 1,
                    count = 3
                )
                CornerSelectorCard(
                    title = stringResource(R.string.badge_pos_trash),
                    selectedCorner = display.trashDaysCorner,
                    onCornerSelected = { corner -> onDisplayChange(display.copy(trashDaysCorner = corner)) },
                    index = 2,
                    count = 3
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacing.sectionGap))
        }
    }
}

private val TopBadgeCorners = listOf(MediaBadgeCorner.TOP_START, MediaBadgeCorner.TOP_END)
private val BottomBadgeCorners = listOf(MediaBadgeCorner.BOTTOM_START, MediaBadgeCorner.BOTTOM_END)

@Composable
private fun CornerSelectorCard(
    title: String,
    selectedCorner: MediaBadgeCorner,
    onCornerSelected: (MediaBadgeCorner) -> Unit,
    index: Int,
    count: Int
) {
    val tokens = MaterialTheme.tokens
    val topStart = stringResource(R.string.badge_corner_top_start)
    val topEnd = stringResource(R.string.badge_corner_top_end)
    val bottomStart = stringResource(R.string.badge_corner_bottom_start)
    val bottomEnd = stringResource(R.string.badge_corner_bottom_end)
    val cornerLabel: (MediaBadgeCorner) -> String = { corner ->
        when (corner) {
            MediaBadgeCorner.TOP_START -> topStart
            MediaBadgeCorner.TOP_END -> topEnd
            MediaBadgeCorner.BOTTOM_START -> bottomStart
            MediaBadgeCorner.BOTTOM_END -> bottomEnd
        }
    }

    NierikaSegmentedCustomItem(
        shape = NierikaSegmentedShapes.forIndex(index = index, count = count),
        cascadeIndex = index + 2
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = tokens.spacing.screenPadding,
                    vertical = tokens.spacing.mediumGap
                )
        ) {
            Text(
                text = title,
                color = tokens.colors.onSurface,
                style = tokens.typography.title,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
            NierikaConnectedButtonGroup(
                items = TopBadgeCorners,
                selectedItem = selectedCorner,
                onItemSelected = onCornerSelected,
                labelProvider = cornerLabel,
                iconProvider = null
            )
            Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))
            NierikaConnectedButtonGroup(
                items = BottomBadgeCorners,
                selectedItem = selectedCorner,
                onItemSelected = onCornerSelected,
                labelProvider = cornerLabel,
                iconProvider = null
            )
        }
    }
}

@Composable
private fun MediaBadgesLivePreviewStrip(spec: NierikaMediaBadgeSpec) {
    val tokens = MaterialTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(tokens.shapes.medium)
            .background(tokens.colors.surfaceContainer)
            .padding(tokens.spacing.elementGap),
        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
    ) {
        PreviewBadgeTile(
            isGif = true,
            isVideo = false,
            durationMillis = 0L,
            isFavorite = true,
            trashDaysRemaining = null,
            paletteA = tokens.colors.primaryContainer,
            paletteB = tokens.colors.tertiaryContainer,
            spec = spec,
            modifier = Modifier.weight(1f)
        )
        PreviewBadgeTile(
            isGif = false,
            isVideo = true,
            durationMillis = 21_000L,
            isFavorite = true,
            trashDaysRemaining = null,
            paletteA = tokens.colors.secondaryContainer,
            paletteB = tokens.colors.primary,
            spec = spec,
            modifier = Modifier.weight(1f)
        )
        PreviewBadgeTile(
            isGif = false,
            isVideo = true,
            durationMillis = 12_000L,
            isFavorite = false,
            trashDaysRemaining = 29,
            paletteA = tokens.colors.surfaceContainerHighest,
            paletteB = tokens.colors.secondary,
            spec = spec,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PreviewBadgeTile(
    isGif: Boolean,
    isVideo: Boolean,
    durationMillis: Long,
    isFavorite: Boolean,
    trashDaysRemaining: Int?,
    paletteA: Color,
    paletteB: Color,
    spec: NierikaMediaBadgeSpec,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val hazeState = remember(spec.style == BadgeVisualStyle.BLUR) {
        if (spec.style == BadgeVisualStyle.BLUR) HazeState() else null
    }
    val gradient = remember(paletteA, paletteB) {
        Brush.linearGradient(colors = listOf(paletteA, paletteB))
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(tokens.shapes.small)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier)
        ) {
            drawRect(brush = gradient)
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = size.minDimension * 0.26f,
                center = Offset(size.width * 0.35f, size.height * 0.35f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.25f),
                radius = size.minDimension * 0.32f,
                center = Offset(size.width * 0.72f, size.height * 0.78f)
            )
        }

        NierikaMediaBadgesOverlay(
            isVideo = isVideo,
            isGif = isGif,
            durationMillis = durationMillis,
            isFavorite = isFavorite,
            trashDaysRemaining = trashDaysRemaining,
            isSelectionModeActive = false,
            hazeState = hazeState,
            spec = spec
        )
    }
}
