package com.ixeken.nierika.core.designsystem.theme.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Constantes fisicas puras de Nivel 1 para la aplicacion Nierika.
 * Centraliza las medidas absolutas de espaciado, tipografia y formas preinstanciadas
 * para que ninguna vista cree instancias redundantes en cada ciclo de recomposicion.
 */
object NierikaPrimitives {

    // Espaciados primitivos basados en la cuadricula unificada de 8dp y microespaciado de 4dp
    val space0: Dp = 0.dp
    val space2: Dp = 2.dp
    val space3: Dp = 3.dp
    val space4: Dp = 4.dp
    val space6: Dp = 6.dp
    val space8: Dp = 8.dp
    val space10: Dp = 10.dp
    val space12: Dp = 12.dp
    val space14: Dp = 14.dp
    val space16: Dp = 16.dp
    val space18: Dp = 18.dp
    val space20: Dp = 20.dp
    val space24: Dp = 24.dp
    val space28: Dp = 28.dp
    val space32: Dp = 32.dp
    val space36: Dp = 36.dp
    val space40: Dp = 40.dp
    val space44: Dp = 44.dp
    val space46: Dp = 46.dp
    val space48: Dp = 48.dp
    val space52: Dp = 52.dp
    val space54: Dp = 54.dp
    val space56: Dp = 56.dp
    val space64: Dp = 64.dp
    val space68: Dp = 68.dp
    val space80: Dp = 80.dp
    val space164: Dp = 164.dp
    val space280: Dp = 280.dp
    val space300: Dp = 300.dp

    // Formas estaticas preinstanciadas para evitar recoleccion de basura constante en Compose
    val shapeNone: Shape = RectangleShape
    val shape4: Shape = RoundedCornerShape(4.dp)
    val shape8: Shape = RoundedCornerShape(8.dp)
    val shape12: Shape = RoundedCornerShape(12.dp)
    val shape16: Shape = RoundedCornerShape(16.dp)
    val shape20: Shape = RoundedCornerShape(20.dp)
    val shape24: Shape = RoundedCornerShape(24.dp)
    val shape28: Shape = RoundedCornerShape(28.dp)
    val shape32: Shape = RoundedCornerShape(32.dp)
    val shape48: Shape = RoundedCornerShape(48.dp)
    val shapePill: Shape = CircleShape
    val shapeFastScrollerHandle: Shape = RoundedCornerShape(
        topStart = 23.dp,
        bottomStart = 23.dp,
        topEnd = 6.dp,
        bottomEnd = 6.dp
    )

    // Escalas de texto absolutas para construccion de estilos tipograficos
    val font10: TextUnit = 10.sp
    val font11: TextUnit = 11.sp
    val font12: TextUnit = 12.sp
    val font14: TextUnit = 14.sp
    val font16: TextUnit = 16.sp
    val font18: TextUnit = 18.sp
    val font20: TextUnit = 20.sp
    val font24: TextUnit = 24.sp
    val font28: TextUnit = 28.sp
    val font32: TextUnit = 32.sp
    val font40: TextUnit = 40.sp

    // Parametros fisicos puros de vidrio esmerilado y desenfoque optico progresivo
    val blurRadiusGlass: Dp = 24.dp
    val blurRadiusGlassSubtle: Dp = 16.dp
    val blurRadiusBadge: Dp = 12.dp
    val noiseFactorGlass: Float = 0.04f
    val glassAlphaLight: Float = 0.65f
    val glassAlphaDark: Float = 0.50f
    val blurFactorMin: Float = 0.25f
    val blurFactorMax: Float = 1.00f

    // Insignias multimedia: alturas uniformes, formas conectadas preinstanciadas y acento fijo de favorito
    val badgeHeightSmall: Dp = 18.dp
    val badgeHeightMedium: Dp = 22.dp
    val badgeHeightLarge: Dp = 26.dp
    val badgeFavoriteHeartColor: Color = Color(0xFFE91E63)
    val badgeBlurScrimColor: Color = Color(0xFF0E0F12).copy(alpha = 0.52f)
    val badgeMinimalHaloColor: Color = Color.Black.copy(alpha = 0.46f)
    val shapeConnectedBadgeLeading: Shape = RoundedCornerShape(
        topStartPercent = 50,
        bottomStartPercent = 50,
        topEndPercent = 18,
        bottomEndPercent = 18
    )
    val shapeConnectedBadgeMiddle: Shape = RoundedCornerShape(percent = 18)
    val shapeConnectedBadgeTrailing: Shape = RoundedCornerShape(
        topStartPercent = 18,
        bottomStartPercent = 18,
        topEndPercent = 50,
        bottomEndPercent = 50
    )

    // Primitivos fisicos de editor multimedia para velos de recorte, trimmer y manijas estaticas
    val editorCropScrimColor: Color = Color.Black.copy(alpha = 0.55f)
    val editorCropBorderColor: Color = Color.White.copy(alpha = 0.65f)
    val editorCropGridLineColor: Color = Color.White.copy(alpha = 0.45f)
    val editorCropHandleShadowColor: Color = Color.Black.copy(alpha = 0.60f)
    val editorTrimmerScrimColor: Color = Color.Black.copy(alpha = 0.65f)
    val shapeTrimmerLeftHandle: Shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
    val shapeTrimmerRightHandle: Shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)

    // Primitivos fisicos de microanimaciones y retroalimentacion tactil
    val microNudgeDistance: Dp = 3.dp
    val microShakeAmplitude: Dp = 8.dp
    val microGridSelectedCorner: Dp = 12.dp
    val microGridSelectedScale: Float = 0.89f
    val microPeekCardScale: Float = 0.96f
    val microPeekCoverScale: Float = 1.07f
    val microBurstRadius: Dp = 32.dp
    val microBurstParticleLarge: Dp = 3.5.dp
    val microBurstParticleSmall: Dp = 2.2.dp
    val microReticleSize: Dp = 48.dp
    val microReticleStroke: Dp = 2.5.dp
    val microScanBeamThickness: Dp = 3.dp
    val microFavoriteHeartColor: Color = Color(0xFFE53935)
    val microFavoriteSparkSecondary: Color = Color(0xFFFF8A80)
    val microDragLiftScale: Float = 1.03f
}
