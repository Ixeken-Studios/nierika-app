package com.ixeken.nierika.core.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ixeken.nierika.core.designsystem.R

/**
 * Variantes de esquema de color oficiales de Material Design 3 y Material Color Utilities.
 * Desacopla la eleccion del estilo de paleta tonal de la semilla de color, permitiendo
 * generar esquemas Tonal Spot, Expresivos, Vibrantes, de Fidelidad o Arcoiris tanto desde
 * el fondo de pantalla dinamico del sistema como desde semillas estaticas.
 */
@Immutable
enum class PaletteStyle(
    val id: String,
    @get:StringRes val titleRes: Int,
    @get:StringRes val descRes: Int
) {
    TONAL_SPOT(
        id = "tonal_spot",
        titleRes = R.string.palette_style_tonal_spot_title,
        descRes = R.string.palette_style_tonal_spot_desc
    ),
    EXPRESSIVE(
        id = "expressive",
        titleRes = R.string.palette_style_expressive_title,
        descRes = R.string.palette_style_expressive_desc
    ),
    FIDELITY(
        id = "fidelity",
        titleRes = R.string.palette_style_fidelity_title,
        descRes = R.string.palette_style_fidelity_desc
    ),
    MONOCHROME(
        id = "monochrome",
        titleRes = R.string.palette_style_monochrome_title,
        descRes = R.string.palette_style_monochrome_desc
    );

    companion object {
        fun fromId(id: String): PaletteStyle {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TONAL_SPOT
        }
    }
}
