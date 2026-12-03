package com.ixeken.nierika.core.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ixeken.nierika.core.designsystem.R

/**
 * Estilos de paleta de color oficial de Material Design 3 (Dynamic + 13 semillas tonales de Material Theme Builder).
 */
@Immutable
enum class ColorSchemeStyle(
    val id: String,
    @get:StringRes val titleRes: Int
) {
    DYNAMIC("dynamic", R.string.theme_name_dynamic),
    MONOCHROME("monochrome", R.string.theme_name_monochrome),
    PINK("pink", R.string.theme_name_pink),
    ROSE("rose", R.string.theme_name_rose),
    RED("red", R.string.theme_name_red),
    ORANGE("orange", R.string.theme_name_orange),
    YELLOW("yellow", R.string.theme_name_yellow),
    CHARTREUSE("chartreuse", R.string.theme_name_chartreuse),
    GREEN("green", R.string.theme_name_green),
    TEAL("teal", R.string.theme_name_teal),
    CYAN("cyan", R.string.theme_name_cyan),
    BLUE("blue", R.string.theme_name_blue),
    INDIGO("indigo", R.string.theme_name_indigo),
    PURPLE("purple", R.string.theme_name_purple);

    companion object {
        fun fromId(id: String): ColorSchemeStyle {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DYNAMIC
        }
    }
}
