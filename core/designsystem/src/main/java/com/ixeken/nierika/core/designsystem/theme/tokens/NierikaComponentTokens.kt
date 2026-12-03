package com.ixeken.nierika.core.designsystem.theme.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/**
 * Tokens de componente de Nivel 3 para botones de accion y elementos interactivos.
 */
@Immutable
data class ButtonTokens(
    val primaryFill: Color,
    val onPrimary: Color,
    val tonalFill: Color,
    val onTonal: Color,
    val corner: Shape,
    val connectedCorner: Shape,
    val horizontalPadding: Dp,
    val minHeight: Dp
)

/**
 * Tokens de componente de Nivel 3 para tarjetas de contenido y cuadriculas multimedia.
 */
@Immutable
data class CardTokens(
    val containerSurface: Color,
    val contentColor: Color,
    val corner: Shape,
    val padding: Dp
)

/**
 * Tokens de componente de Nivel 3 para hojas modales de seleccion y paneles inferiores.
 */
@Immutable
data class ModalSheetTokens(
    val containerSurface: Color,
    val topCorner: Shape,
    val contentPadding: Dp,
    val handleGap: Dp
)

/**
 * Tokens de componente de Nivel 3 para la barra superior prominente de navegacion.
 */
@Immutable
data class TopBarTokens(
    val containerSurface: Color,
    val scrolledSurface: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val titleStyle: TextStyle,
    val height: Dp,
    val horizontalPadding: Dp
)

/**
 * Tokens de componente de Nivel 3 para barras flotantes y herramientas contextuales.
 */
@Immutable
data class FloatingBarTokens(
    val containerSurface: Color,
    val contentColor: Color,
    val corner: Shape,
    val height: Dp
)

/**
 * Tokens de componente de Nivel 3 para insignias numericas y contadores de estado.
 */
@Immutable
data class BadgeTokens(
    val containerSurface: Color,
    val contentColor: Color,
    val corner: Shape
)

/**
 * Tokens de componente de Nivel 3 para pantallas completas y contenedores scaffold.
 */
@Immutable
data class ScreenTokens(
    val scaffoldSurface: Color,
    val horizontalMargin: Dp,
    val sectionGap: Dp
)

/**
 * Tokens de componente de Nivel 3 para el deslizador rapido cronologico NierikaFastScroller.
 */
@Immutable
data class FastScrollerTokens(
    val handleContainerColor: Color,
    val handleContentColor: Color,
    val activeHandleContainerColor: Color,
    val activeHandleContentColor: Color,
    val badgeContainerColor: Color,
    val badgeContentColor: Color,
    val handleShape: Shape,
    val badgeShape: Shape,
    val handleWidth: Dp,
    val handleHeight: Dp,
    val handleEndMargin: Dp,
    val iconSize: Dp,
    val touchTargetSize: Dp,
    val badgeHorizontalPadding: Dp,
    val badgeVerticalPadding: Dp,
    val badgeEndGap: Dp
)

/**
 * Tokens de componente de Nivel 3 para velos protectores de cristal esmerilado progresivo.
 * Provee la definicion de estilo para la cabecera superior y la base de navegacion flotante.
 */
@Immutable
data class GlassScrimTokens(
    val topScrimTint: Color,
    val bottomScrimTint: Color,
    val blurRadius: Dp,
    val noiseFactor: Float,
    val isEnabled: Boolean = true,
    val blurIntensity: Float = 1.0f
)

/**
 * Tokens de componente de Nivel 3 para insignias multimedia unificadas y papelera.
 * Centraliza paletas M3 Expressive reactivas al tema, tinte de cristal Haze sin bordes,
 * halo minimalista y las cuatro geometrias preinstanciadas para grupos conectados.
 */
@Immutable
data class MediaBadgeTokens(
    val blurContainerTint: Color,
    val blurContentColor: Color,
    val blurRadius: Dp,
    val solidMediaContainer: Color,
    val solidMediaContent: Color,
    val solidFavoriteContainer: Color,
    val solidTrashContainer: Color,
    val solidTrashContent: Color,
    val minimalContentColor: Color,
    val minimalHaloColor: Color,
    val favoriteHeartColor: Color,
    val soloShape: Shape,
    val leadingShape: Shape,
    val middleShape: Shape,
    val trailingShape: Shape,
    val connectedGap: Dp,
    val minimalGap: Dp,
    val heightSmall: Dp,
    val heightMedium: Dp,
    val heightLarge: Dp
)

/**
 * Tokens de componente de Nivel 3 para el editor multimedia Studio Canvas M3 Expressive.
 * Centraliza scrims de recorte y trimmer, superficies de filmstrip, formas estaticas preinstanciadas,
 * dimensiones estructurales y estilos tipograficos compactos/tabulares.
 */
@Immutable
data class EditorTokens(
    val cropScrim: Color,
    val cropBorder: Color,
    val cropGridLine: Color,
    val cropHandleShadow: Color,
    val trimmerScrim: Color,
    val filmstripBackground: Color,
    val filmstripPlaceholder: Color,
    val stickerSemiTransparentBg: Color,
    val connectedLeadingShape: Shape,
    val connectedTrailingShape: Shape,
    val trimmerLeftHandleShape: Shape,
    val trimmerRightHandleShape: Shape,
    val stickerCornerShape: Shape,
    val connectedGap: Dp,
    val trimmerHeight: Dp,
    val filmstripHeight: Dp,
    val trimmerHandleWidth: Dp,
    val sliderTrackHeight: Dp,
    val actionTileHeight: Dp,
    val iconSizeCompact: Dp,
    val iconSizeStandard: Dp,
    val slimRightEdgeWidth: Dp,
    val verticalSliderTrackWidth: Dp,
    val compactTrimmerHeight: Dp,
    val inspectorTabletWidth: Dp,
    val inspectorDesktopWidth: Dp,
    val expandedRailWidth: Dp,
    val compactLabelStyle: TextStyle,
    val tabularLabelStyle: TextStyle,
    val transparentBackdropLight: Color,
    val transparentBackdropDark: Color,
    val swatchSelectedBorder: Color,
    val swatchBorder: Color,
    val swatchSize: Dp,
    val swatchSelectedSize: Dp
)

/**
 * Tokens de componente de Nivel 3 para campos de texto Material 3 Expressive.
 * Centraliza superficie tonal, roles semanticos de lectura/error, esquinas y dimensiones tactiles.
 */
@Immutable
data class TextFieldTokens(
    val filledContainer: Color,
    val textColor: Color,
    val placeholderColor: Color,
    val supportingColor: Color,
    val errorColor: Color,
    val cursorColor: Color,
    val fieldShape: Shape,
    val searchPillShape: Shape,
    val minHeight: Dp,
    val iconSize: Dp,
    val contentGap: Dp
)

/**
 * Tokens de componente de Nivel 3 para selectores modales de fecha y hora con TimeScroll vibrante.
 */
@Immutable
data class TimePickerTokens(
    val dialogSurface: Color,
    val panelSurface: Color,
    val panelShape: Shape,
    val timeFieldShape: Shape,
    val periodSelectorShape: Shape,
    val dialogPadding: Dp,
    val panelPadding: Dp
)

/**
 * Tokens de componente de Nivel 3 para tarjetas segmentadas seleccionables con metamorfosis elastica.
 */
@Immutable
data class SegmentedListTokens(
    val containerColor: Color,
    val selectedContainerColor: Color,
    val contentColor: Color,
    val selectedContentColor: Color,
    val subtitleColor: Color,
    val selectedSubtitleColor: Color,
    val iconContainerColor: Color,
    val selectedIconContainerColor: Color,
    val iconTint: Color,
    val selectedIconTint: Color,
    val outerCorner: Dp,
    val innerCorner: Dp,
    val selectedCorner: Dp,
    val iconRestCorner: Dp,
    val iconSelectedCorner: Dp,
    val gap: Dp
)

/**
 * Tokens de componente de Nivel 3 para microanimaciones, particulas de favorito y gestos tactiles.
 * Centraliza amplitudes fisicas y colores reactivos al tema para garantizar paridad Claro/Oscuro/AMOLED.
 */
@Immutable
data class MicroMotionTokens(
    val favoriteHeartColor: Color,
    val favoriteSparkPrimary: Color,
    val favoriteSparkSecondary: Color,
    val ocrBeamColor: Color,
    val reticleColor: Color,
    val detentTickColor: Color,
    val copySuccessColor: Color,
    val nudgeDistance: Dp,
    val shakeAmplitude: Dp,
    val gridSelectedScale: Float,
    val gridSelectedCorner: Dp,
    val peekCardScale: Float,
    val peekCoverScale: Float,
    val burstRadius: Dp,
    val burstParticleLarge: Dp,
    val burstParticleSmall: Dp,
    val reticleSize: Dp,
    val reticleStroke: Dp,
    val scanBeamThickness: Dp,
    val dragLiftScale: Float
)
