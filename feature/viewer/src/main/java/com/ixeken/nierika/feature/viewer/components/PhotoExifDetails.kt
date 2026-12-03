package com.ixeken.nierika.feature.viewer.components

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Modelo inmutable que encapsula los metadatos EXIF analizados del medio audiovisual.
 * Se anota con Immutable para permitir la omisión inteligente de recomposiciones (Strong Skipping)
 * cuando la información técnica de la cámara, lente o geolocalización no sufre alteraciones.
 */
@Immutable
data class PhotoExifDetails(
    val cameraModel: String? = null,
    val lensModel: String? = null,
    val aperture: String? = null,
    val iso: String? = null,
    val focalLength: String? = null,
    val exposureTime: String? = null,
    val flash: String? = null,
    val software: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitude: Double? = null
) {
    val hasCameraData: Boolean
        get() = !cameraModel.isNullOrBlank() || !lensModel.isNullOrBlank() || aperture != null || iso != null || exposureTime != null || focalLength != null

    val hasGpsData: Boolean
        get() = latitude != null && longitude != null

    val hasAnyExifData: Boolean
        get() = hasCameraData || hasGpsData || !software.isNullOrBlank() || flash != null
}

/**
 * Normaliza la velocidad de obturador en un formato fotográfico estándar (ej. 1/250s o 2.5s).
 * Resuelve fracciones numéricas y evita cadenas crudas ambiguas en la tarjeta de detalles.
 */
fun formatExposureTime(exposure: String?): String? {
    if (exposure.isNullOrBlank()) return null
    return try {
        val seconds = exposure.toDoubleOrNull()
        when {
            seconds == null -> if (exposure.endsWith("s")) exposure else "${exposure}s"
            seconds >= 1.0 -> "${String.format(Locale.getDefault(), "%.1f", seconds)}s"
            seconds > 0.0 -> "1/${(1.0 / seconds).roundToInt()}s"
            else -> "${exposure}s"
        }
    } catch (_: Exception) {
        if (exposure.endsWith("s")) exposure else "${exposure}s"
    }
}

/**
 * Convierte el tamaño en bytes a una representación legible en KB o MB.
 * Proporciona precisión decimal para archivos de alta resolución en la galería.
 */
fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes <= 0) return "0 KB"
    val kb = sizeBytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.getDefault(), "%.2f MB", mb)
    } else {
        String.format(Locale.getDefault(), "%.2f KB", kb)
    }
}

/**
 * Calcula una etiqueta legible de relacion de aspecto cuando la fraccion irreducible
 * mantiene proporciones estandar de camara o pantalla sin exceder treinta y dos unidades.
 */
fun formatAspectRatioLabel(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    var a = width
    var b = height
    while (b != 0) {
        val next = a % b
        a = b
        b = next
    }
    val reducedW = width / a
    val reducedH = height / a
    return if (reducedW <= 32 && reducedH <= 32) "$reducedW:$reducedH" else null
}
