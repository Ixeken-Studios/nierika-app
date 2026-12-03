package com.ixeken.nierika.core.domain.model

import androidx.compose.runtime.Immutable

/**
 * Configuracion recordada e inmutable de lienzo y marco de dispositivo en el editor.
 * Conserva la ultima seleccion de orientacion, encuadre, acabado y fondo entre sesiones
 * sin activar automaticamente el marco sobre fotografias nuevas.
 */
@Immutable
data class EditorCanvasPreferences(
    val phoneOrientation: String = DEFAULT_PHONE_ORIENTATION,
    val foldOrientation: String = DEFAULT_FOLD_ORIENTATION,
    val fitMode: String = DEFAULT_FIT_MODE,
    val finish: String = DEFAULT_FINISH,
    val bgMode: String = DEFAULT_BG_MODE,
    val blurRadius: Float = DEFAULT_BLUR_RADIUS,
    val solidColorArgb: Long = DEFAULT_SOLID_COLOR_ARGB
) {
    companion object {
        const val DEFAULT_PHONE_ORIENTATION = "PORTRAIT"
        const val DEFAULT_FOLD_ORIENTATION = "LANDSCAPE"
        const val DEFAULT_FIT_MODE = "FIT"
        const val DEFAULT_FINISH = "BLACK"
        const val DEFAULT_BG_MODE = "BLUR"
        const val DEFAULT_BLUR_RADIUS = 25f
        const val DEFAULT_SOLID_COLOR_ARGB = 0xFF000000L
    }
}
