package com.ixeken.nierika.feature.editor.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.ixeken.nierika.core.designsystem.R

/**
 * Siluetas disponibles de marcos de dispositivo estilo Pixel para mockups y banners.
 */
@Immutable
enum class DeviceFrameType(@param:StringRes val labelResId: Int) {
    NONE(R.string.canvas_device_none),
    PIXEL_PHONE(R.string.canvas_device_pixel),
    PIXEL_FOLD(R.string.canvas_device_fold)
}

/**
 * Orientacion fisica del chasis del dispositivo independiente de la foto contenida.
 */
@Immutable
enum class DeviceFrameOrientation(@param:StringRes val labelResId: Int) {
    PORTRAIT(R.string.canvas_device_portrait),
    LANDSCAPE(R.string.canvas_device_landscape)
}

/**
 * Modo de encuadre de la imagen dentro de la pantalla del dispositivo.
 */
@Immutable
enum class DeviceFrameFitMode(@param:StringRes val labelResId: Int) {
    FIT(R.string.canvas_device_fit),
    FILL(R.string.canvas_device_fill)
}

/**
 * Acabados minimalistas disponibles para el chasis exterior del dispositivo.
 */
@Immutable
enum class DeviceFrameFinish(@param:StringRes val labelResId: Int) {
    BLACK(R.string.canvas_device_finish_black),
    WHITE(R.string.canvas_device_finish_white)
}

/**
 * Colores fisicos para el marco metalico exterior, reflejos especulares, botones y cristal negro.
 */
@Immutable
data class DeviceFrameColors(
    val railStartColor: Color,
    val railMidColor: Color,
    val railEndColor: Color,
    val rimHighlightColor: Color,
    val rimShadowColor: Color,
    val buttonStartColor: Color,
    val buttonEndColor: Color,
    val glassTopColor: Color,
    val glassBottomColor: Color,
    val swatchPreviewColor: Color
)

/**
 * Color negro casi puro del cristal OLED interior para integrar barras en modo Fit sin costuras.
 */
val DeviceScreenGlassColor = Color(0xFF050507)

/**
 * Resuelve los tonos metalicos del marco exterior y el cristal frontal casi negro puro.
 */
fun resolveDeviceFrameColors(finish: DeviceFrameFinish): DeviceFrameColors = when (finish) {
    DeviceFrameFinish.BLACK -> DeviceFrameColors(
        railStartColor = Color(0xFF343740),
        railMidColor = Color(0xFF1B1D22),
        railEndColor = Color(0xFF282B32),
        rimHighlightColor = Color(0x55FFFFFF),
        rimShadowColor = Color(0x66000000),
        buttonStartColor = Color(0xFF3C404A),
        buttonEndColor = Color(0xFF1F2127),
        glassTopColor = Color(0xFF0A0B0E),
        glassBottomColor = DeviceScreenGlassColor,
        swatchPreviewColor = Color(0xFF181A1F)
    )

    DeviceFrameFinish.WHITE -> DeviceFrameColors(
        railStartColor = Color(0xFFFFFFFF),
        railMidColor = Color(0xFFDADCE2),
        railEndColor = Color(0xFFF2F2F6),
        rimHighlightColor = Color(0xAAFFFFFF),
        rimShadowColor = Color(0x33000000),
        buttonStartColor = Color(0xFFF6F6F9),
        buttonEndColor = Color(0xFFC8CBD3),
        glassTopColor = Color(0xFF0B0C0F),
        glassBottomColor = DeviceScreenGlassColor,
        swatchPreviewColor = Color(0xFFF3F3F6)
    )
}
