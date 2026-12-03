package com.ixeken.nierika.core.designsystem.component.walkthrough

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

/**
 * Modelo inmutable que define una diapositiva del recorrido de bienvenida interactivo.
 * Se desacopla en un archivo propio para evitar sobrecargar la clase principal de la hoja modal.
 */
@Immutable
data class WalkthroughPageData(
    val badgeRes: Int,
    val titleRes: Int,
    val descRes: Int,
    @param:DrawableRes val icon: Int,
    val pageType: WalkthroughPageType
)

/**
 * Tipos de pagina para desacoplar el renderizado de la tarjeta grafica destacada.
 */
enum class WalkthroughPageType {
    M3_EXPRESSIVE,
    TIMELINE,
    COLLECTIONS,
    ZIP_ARCHIVE,
    CUSTOMIZATION
}
