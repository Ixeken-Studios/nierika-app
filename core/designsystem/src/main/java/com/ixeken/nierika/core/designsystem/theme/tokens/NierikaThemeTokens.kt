package com.ixeken.nierika.core.designsystem.theme.tokens

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Contenedor maestro de tokens que agrupa las tres capas de diseno de Nierika.
 * Marcado con Immutable para permitir Strong Skipping y evitar recomposiciones accidentales.
 */
@Immutable
data class NierikaTokens(
    val spacing: NierikaSemanticSpacing,
    val shapes: NierikaSemanticShapes,
    val colors: NierikaSemanticColors,
    val typography: NierikaSemanticTypography,
    val screen: ScreenTokens,
    val button: ButtonTokens,
    val card: CardTokens,
    val modalSheet: ModalSheetTokens,
    val topBar: TopBarTokens,
    val floatingBar: FloatingBarTokens,
    val badge: BadgeTokens,
    val mediaBadge: MediaBadgeTokens,
    val fastScroller: FastScrollerTokens,
    val glassScrim: GlassScrimTokens,
    val editor: EditorTokens,
    val textField: TextFieldTokens,
    val timePicker: TimePickerTokens,
    val segmentedList: SegmentedListTokens,
    val microMotion: MicroMotionTokens
)

/**
 * Fabrica pura que construye el arbol de tokens resolviendo Nivel 1 -> Nivel 2 -> Nivel 3.
 * Conecta el ColorScheme animado y la tipografia de Compose con el sistema de tokens de diseno.
 */
fun createNierikaTokens(
    colorScheme: ColorScheme,
    typography: Typography,
    blurIntensity: Float = 1.0f
): NierikaTokens {
    val spacing = NierikaSemanticSpacing()
    val shapes = NierikaSemanticShapes()
    val colors = NierikaSemanticColors.fromColorScheme(colorScheme)
    val semanticType = NierikaSemanticTypography.fromTypography(typography)

    val screen = ScreenTokens(
        scaffoldSurface = colors.background,
        horizontalMargin = spacing.screenPadding,
        sectionGap = spacing.sectionGap
    )

    val button = ButtonTokens(
        primaryFill = colors.primary,
        onPrimary = colors.onPrimary,
        tonalFill = colors.secondaryContainer,
        onTonal = colors.onSecondaryContainer,
        corner = shapes.pill,
        connectedCorner = shapes.small,
        horizontalPadding = spacing.screenPadding,
        minHeight = NierikaPrimitives.space48
    )

    val card = CardTokens(
        containerSurface = colors.surfaceContainer,
        contentColor = colors.onSurface,
        corner = shapes.medium,
        padding = spacing.screenPadding
    )

    val modalSheet = ModalSheetTokens(
        containerSurface = colors.surfaceContainerLow,
        topCorner = shapes.large,
        contentPadding = spacing.screenPadding,
        handleGap = spacing.elementGap
    )

    val topBar = TopBarTokens(
        containerSurface = colors.background,
        scrolledSurface = colors.surfaceContainer,
        titleColor = colors.onBackground,
        subtitleColor = colors.onSurfaceVariant,
        titleStyle = semanticType.headline,
        height = NierikaPrimitives.space64,
        horizontalPadding = spacing.screenPadding
    )

    val floatingBar = FloatingBarTokens(
        containerSurface = colors.surfaceContainerHighest,
        contentColor = colors.onSurface,
        corner = shapes.pill,
        height = NierikaPrimitives.space64
    )

    val badge = BadgeTokens(
        containerSurface = colors.error,
        contentColor = colors.onError,
        corner = shapes.pill
    )

    val glass = NierikaSemanticGlass.fromColorScheme(colorScheme, blurIntensity)

    val mediaBadge = MediaBadgeTokens(
        blurContainerTint = NierikaPrimitives.badgeBlurScrimColor,
        blurContentColor = Color.White,
        blurRadius = NierikaPrimitives.blurRadiusBadge * glass.blurIntensity,
        solidMediaContainer = colors.secondaryContainer,
        solidMediaContent = colors.onSecondaryContainer,
        solidFavoriteContainer = colors.surfaceContainerHighest,
        solidTrashContainer = colors.tertiaryContainer,
        solidTrashContent = colors.onTertiaryContainer,
        minimalContentColor = Color.White,
        minimalHaloColor = NierikaPrimitives.badgeMinimalHaloColor,
        favoriteHeartColor = NierikaPrimitives.badgeFavoriteHeartColor,
        soloShape = shapes.pill,
        leadingShape = NierikaPrimitives.shapeConnectedBadgeLeading,
        middleShape = NierikaPrimitives.shapeConnectedBadgeMiddle,
        trailingShape = NierikaPrimitives.shapeConnectedBadgeTrailing,
        connectedGap = NierikaPrimitives.space2,
        minimalGap = NierikaPrimitives.space4,
        heightSmall = NierikaPrimitives.badgeHeightSmall,
        heightMedium = NierikaPrimitives.badgeHeightMedium,
        heightLarge = NierikaPrimitives.badgeHeightLarge
    )

    val fastScroller = FastScrollerTokens(
        handleContainerColor = colors.surfaceContainerHigh,
        handleContentColor = colors.onSurfaceVariant,
        activeHandleContainerColor = colors.primaryContainer,
        activeHandleContentColor = colors.onPrimaryContainer,
        badgeContainerColor = colors.tertiaryContainer,
        badgeContentColor = colors.onTertiaryContainer,
        handleShape = shapes.fastScrollerHandle,
        badgeShape = shapes.pill,
        handleWidth = NierikaPrimitives.space28,
        handleHeight = NierikaPrimitives.space46,
        handleEndMargin = NierikaPrimitives.space2,
        iconSize = NierikaPrimitives.space18,
        touchTargetSize = spacing.touchTargetMin,
        badgeHorizontalPadding = NierikaPrimitives.space14,
        badgeVerticalPadding = spacing.elementGap,
        badgeEndGap = spacing.elementGap
    )

    val glassScrim = GlassScrimTokens(
        topScrimTint = glass.tintTop,
        bottomScrimTint = glass.tintBottom,
        blurRadius = glass.blurRadius,
        noiseFactor = glass.noiseFactor,
        isEnabled = true,
        blurIntensity = blurIntensity
    )

    val editor = EditorTokens(
        cropScrim = NierikaPrimitives.editorCropScrimColor,
        cropBorder = NierikaPrimitives.editorCropBorderColor,
        cropGridLine = NierikaPrimitives.editorCropGridLineColor,
        cropHandleShadow = NierikaPrimitives.editorCropHandleShadowColor,
        trimmerScrim = NierikaPrimitives.editorTrimmerScrimColor,
        filmstripBackground = colors.surfaceContainerHighest,
        filmstripPlaceholder = colors.surfaceContainerLow,
        stickerSemiTransparentBg = NierikaPrimitives.editorTrimmerScrimColor,
        connectedLeadingShape = NierikaPrimitives.shapeConnectedBadgeLeading,
        connectedTrailingShape = NierikaPrimitives.shapeConnectedBadgeTrailing,
        trimmerLeftHandleShape = NierikaPrimitives.shapeTrimmerLeftHandle,
        trimmerRightHandleShape = NierikaPrimitives.shapeTrimmerRightHandle,
        stickerCornerShape = NierikaPrimitives.shape12,
        connectedGap = NierikaPrimitives.space3,
        trimmerHeight = NierikaPrimitives.space68,
        filmstripHeight = NierikaPrimitives.space56,
        trimmerHandleWidth = NierikaPrimitives.space20,
        sliderTrackHeight = NierikaPrimitives.space40,
        actionTileHeight = NierikaPrimitives.space54,
        iconSizeCompact = NierikaPrimitives.space18,
        iconSizeStandard = NierikaPrimitives.space20,
        slimRightEdgeWidth = NierikaPrimitives.space64,
        verticalSliderTrackWidth = NierikaPrimitives.space36,
        compactTrimmerHeight = NierikaPrimitives.space52,
        inspectorTabletWidth = NierikaPrimitives.space280,
        inspectorDesktopWidth = NierikaPrimitives.space300,
        expandedRailWidth = NierikaPrimitives.space164,
        compactLabelStyle = typography.labelSmall,
        tabularLabelStyle = typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        transparentBackdropLight = colors.surfaceContainerLow,
        transparentBackdropDark = colors.surfaceContainerLowest,
        swatchSelectedBorder = colors.primary,
        swatchBorder = colors.outlineVariant,
        swatchSize = NierikaPrimitives.space28,
        swatchSelectedSize = NierikaPrimitives.space32
    )

    val textField = TextFieldTokens(
        filledContainer = colors.surfaceContainer,
        textColor = colors.onSurface,
        placeholderColor = colors.onSurfaceVariant.copy(alpha = 0.7f),
        supportingColor = colors.onSurfaceVariant,
        errorColor = colors.error,
        cursorColor = colors.primary,
        fieldShape = shapes.compactMedium,
        searchPillShape = shapes.pill,
        minHeight = NierikaPrimitives.space56,
        iconSize = NierikaPrimitives.space24,
        contentGap = spacing.mediumGap
    )

    val timePicker = TimePickerTokens(
        dialogSurface = colors.surfaceContainerHigh,
        panelSurface = colors.surfaceContainerHighest,
        panelShape = shapes.mediumLarge,
        timeFieldShape = shapes.medium,
        periodSelectorShape = shapes.small,
        dialogPadding = NierikaPrimitives.space20,
        panelPadding = spacing.screenPadding
    )

    val segmentedList = SegmentedListTokens(
        containerColor = colors.surfaceContainer,
        selectedContainerColor = colors.primaryContainer,
        contentColor = colors.onSurface,
        selectedContentColor = colors.onPrimaryContainer,
        subtitleColor = colors.onSurfaceVariant,
        selectedSubtitleColor = colors.onPrimaryContainer.copy(alpha = 0.82f),
        iconContainerColor = colors.surfaceContainerHigh,
        selectedIconContainerColor = colors.primary,
        iconTint = colors.primary,
        selectedIconTint = colors.onPrimary,
        outerCorner = NierikaPrimitives.space16,
        innerCorner = NierikaPrimitives.space4,
        selectedCorner = NierikaPrimitives.space24,
        iconRestCorner = NierikaPrimitives.space20,
        iconSelectedCorner = NierikaPrimitives.space14,
        gap = NierikaPrimitives.space3
    )

    val microMotion = MicroMotionTokens(
        favoriteHeartColor = NierikaPrimitives.microFavoriteHeartColor,
        favoriteSparkPrimary = NierikaPrimitives.microFavoriteHeartColor,
        favoriteSparkSecondary = NierikaPrimitives.microFavoriteSparkSecondary,
        ocrBeamColor = colors.primary,
        reticleColor = Color.White,
        detentTickColor = colors.primary,
        copySuccessColor = colors.primary,
        nudgeDistance = NierikaPrimitives.microNudgeDistance,
        shakeAmplitude = NierikaPrimitives.microShakeAmplitude,
        gridSelectedScale = NierikaPrimitives.microGridSelectedScale,
        gridSelectedCorner = NierikaPrimitives.microGridSelectedCorner,
        peekCardScale = NierikaPrimitives.microPeekCardScale,
        peekCoverScale = NierikaPrimitives.microPeekCoverScale,
        burstRadius = NierikaPrimitives.microBurstRadius,
        burstParticleLarge = NierikaPrimitives.microBurstParticleLarge,
        burstParticleSmall = NierikaPrimitives.microBurstParticleSmall,
        reticleSize = NierikaPrimitives.microReticleSize,
        reticleStroke = NierikaPrimitives.microReticleStroke,
        scanBeamThickness = NierikaPrimitives.microScanBeamThickness,
        dragLiftScale = NierikaPrimitives.microDragLiftScale
    )

    return NierikaTokens(
        spacing = spacing,
        shapes = shapes,
        colors = colors,
        typography = semanticType,
        screen = screen,
        button = button,
        card = card,
        modalSheet = modalSheet,
        topBar = topBar,
        floatingBar = floatingBar,
        badge = badge,
        mediaBadge = mediaBadge,
        fastScroller = fastScroller,
        glassScrim = glassScrim,
        editor = editor,
        textField = textField,
        timePicker = timePicker,
        segmentedList = segmentedList,
        microMotion = microMotion
    )
}

val LocalNierikaTokens = staticCompositionLocalOf<NierikaTokens> {
    error("LocalNierikaTokens no fue provisto. Asegurate de envolver la UI con NierikaTheme.")
}

/**
 * Extension ergonómica para consultar los tokens de diseno desde cualquier Composable.
 */
val MaterialTheme.tokens: NierikaTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalNierikaTokens.current
