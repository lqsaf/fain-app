package cc.liqs.fain.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Чистая HSV-математика для нативного color picker.
 * Hue: 0..360, saturation/value: 0..1. ARGB — с непрозрачной альфой.
 */
data class HsvColor(
    val hue: Float,
    val saturation: Float,
    val value: Float,
) {
    val normalizedHue: Float get() = ((hue % 360f) + 360f) % 360f
    val normalizedSaturation: Float get() = saturation.coerceIn(0f, 1f)
    val normalizedValue: Float get() = value.coerceIn(0f, 1f)

    fun toArgb(): Int {
        val h = normalizedHue / 60f
        val s = normalizedSaturation
        val v = normalizedValue
        val chroma = v * s
        val x = chroma * (1f - abs(h % 2f - 1f))
        val m = v - chroma
        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(chroma, x, 0f)
            1 -> Triple(x, chroma, 0f)
            2 -> Triple(0f, chroma, x)
            3 -> Triple(0f, x, chroma)
            4 -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        fun channel(c: Float) = ((c + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }

    companion object {
        fun fromArgb(argb: Int): HsvColor {
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val delta = max - min

            val hue = when {
                delta == 0f -> 0f
                max == r -> 60f * (((g - b) / delta) % 6f)
                max == g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }

            return HsvColor(
                hue = ((hue % 360f) + 360f) % 360f,
                saturation = if (max == 0f) 0f else delta / max,
                value = max,
            )
        }
    }
}
