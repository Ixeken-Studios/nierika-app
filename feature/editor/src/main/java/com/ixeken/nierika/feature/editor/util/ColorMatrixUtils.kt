package com.ixeken.nierika.feature.editor.util

import androidx.compose.ui.graphics.ColorMatrix
import kotlin.math.abs

/**
 * Utilidad encargada de calcular matrices de color nativas para Compose y OpenGL en Media3.
 * Procesa brillo, contraste, saturacion, altas luces, sombras y temperatura en una sola pasada.
 */
object ColorMatrixUtils {

    /**
     * Determina si todos los parametros de color permanecen en su estado neutro para evitar
     * asignaciones de matriz y copias de bitmap innecesarias.
     */
    fun isNeutral(
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        highlights: Float = 0f,
        shadows: Float = 0f,
        temperature: Float = 0f
    ): Boolean = abs(brightness) <= 0.001f &&
        abs(contrast - 1f) <= 0.001f &&
        abs(saturation - 1f) <= 0.001f &&
        abs(highlights) <= 0.001f &&
        abs(shadows) <= 0.001f &&
        abs(temperature) <= 0.001f

    /**
     * Genera una matriz de color combinada acelerada por hardware.
     */
    fun createColorMatrix(
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        highlights: Float = 0f,
        shadows: Float = 0f,
        temperature: Float = 0f
    ): ColorMatrix {
        val satMatrix = ColorMatrix().apply {
            setToSaturation(saturation)
        }

        val c = contrast * (1f + highlights * 0.15f)
        val shadowOffset = shadows * 35f
        val translate = (0.5f * (1f - c) * 255f) + (brightness * 255f) + shadowOffset

        val rScale = if (temperature > 0f) 1f + (temperature * 0.15f) else 1f - (abs(temperature) * 0.1f)
        val gScale = 1f
        val bScale = if (temperature < 0f) 1f + (abs(temperature) * 0.15f) else 1f - (temperature * 0.1f)

        val transformMatrix = ColorMatrix(
            floatArrayOf(
                c * rScale, 0f, 0f, 0f, translate,
                0f, c * gScale, 0f, 0f, translate,
                0f, 0f, c * bScale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )

        return multiplyMatrices(transformMatrix, satMatrix)
    }

    /**
     * Convierte una [ColorMatrix] 4x5 en orden por filas de Android a una matriz 4x4 en orden
     * por columnas compatible con `RgbMatrix` de Media3 OpenGL sobre el vector `(R, G, B, 1)`.
     */
    fun toOpenGlRgbMatrix4x4(colorMatrix: ColorMatrix): FloatArray {
        val m = colorMatrix.values
        return floatArrayOf(
            m[0], m[5], m[10], 0f,
            m[1], m[6], m[11], 0f,
            m[2], m[7], m[12], 0f,
            m[4] / 255f, m[9] / 255f, m[14] / 255f, 1f
        )
    }

    private fun multiplyMatrices(m1: ColorMatrix, m2: ColorMatrix): ColorMatrix {
        val a = m1.values
        val b = m2.values
        val result = FloatArray(20)

        for (row in 0..3) {
            for (col in 0..3) {
                var sum = 0f
                for (i in 0..3) {
                    sum += a[row * 5 + i] * b[i * 5 + col]
                }
                result[row * 5 + col] = sum
            }
            var transSum = a[row * 5 + 4]
            for (i in 0..3) {
                transSum += a[row * 5 + i] * b[i * 5 + 4]
            }
            result[row * 5 + 4] = transSum
        }
        return ColorMatrix(result)
    }
}
