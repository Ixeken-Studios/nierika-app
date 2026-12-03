package com.ixeken.nierika.core.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.ixeken.nierika.core.designsystem.R

/**
 * Variantes de personalidad y física de movimiento basadas en Material 3 Expressive Motion.
 * Permite modular el comportamiento de los resortes espaciales y de efectos en toda la jerarquía Compose:
 * - EXPRESSIVE: Física vivaz con rebote elástico acentuado para resaltar microinteracciones y transiciones.
 * - STANDARD: Comportamiento equilibrado y ágil con respuesta física sobria y sobreimpulso sutil.
 * - REDUCED: Supresión drástica de rebotes y aceleración casi instantánea para optimizar el rendimiento y accesibilidad.
 */
@Immutable
enum class MotionStyle(
    val id: String,
    @get:StringRes val titleRes: Int,
    @get:StringRes val descRes: Int
) {
    REDUCED(
        id = "reduced",
        titleRes = R.string.motion_style_reduced_title,
        descRes = R.string.motion_style_reduced_desc
    ),
    STANDARD(
        id = "standard",
        titleRes = R.string.motion_style_standard_title,
        descRes = R.string.motion_style_standard_desc
    ),
    EXPRESSIVE(
        id = "expressive",
        titleRes = R.string.motion_style_expressive_title,
        descRes = R.string.motion_style_expressive_desc
    );

    companion object {
        /**
         * Resuelve la variante persistida en DataStore con respaldo seguro en STANDARD.
         */
        fun fromId(id: String?): MotionStyle = when (id?.lowercase()) {
            "expressive" -> EXPRESSIVE
            "reduced" -> REDUCED
            else -> STANDARD
        }
    }
}

/**
 * CompositionLocal para desacoplar el estilo de movimiento activo en la jerarquía visual
 * y permitir que componentes subordinados sincronicen animaciones escalonadas sin recomposiciones.
 */
val LocalMotionStyle = staticCompositionLocalOf {
    MotionStyle.STANDARD
}

/**
 * Extensión de conveniencia para acceder directamente a la personalidad de movimiento activa en Compose.
 */
val MaterialTheme.motionStyle: MotionStyle
    @Composable
    get() = LocalMotionStyle.current

