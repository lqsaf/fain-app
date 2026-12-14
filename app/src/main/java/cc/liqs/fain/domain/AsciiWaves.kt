package cc.liqs.fain.domain

import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Порт отрисовки боковых ASCII-синусоид из js/ui.js. Фаза привязана
 * к системному времени, поэтому рисунок непрерывен между экранами.
 */
object AsciiWaves {
    const val WIDTH = 21
    private const val PRIMARY = '•'
    private const val SECONDARY = '·'

    fun phaseAt(epochMillis: Long): Float = (epochMillis % 3_600_000) * 0.0016f

    fun generate(rows: Int, phase: Float, rightSide: Boolean): String {
        val width = WIDTH
        val center = width / 2
        val amplitude = width / 2 - 2
        val out = StringBuilder(rows * (width + 1))

        for (y in 0 until rows) {
            val wave1 = if (rightSide) {
                (center + sin(y * 0.22 - phase) * amplitude)
            } else {
                (center + sin(y * 0.22 + phase) * amplitude)
            }.roundToInt()

            val wave2 = if (rightSide) {
                (center + sin(y * 0.13 + phase * 0.8f) * (amplitude * 0.6f))
            } else {
                (center + cos(y * 0.11 - phase * 0.7f) * (amplitude * 0.6f))
            }.roundToInt()

            for (x in 0 until width) {
                out.append(
                    when (x) {
                        wave1 -> PRIMARY
                        wave2 -> SECONDARY
                        else -> ' '
                    }
                )
            }
            if (y < rows - 1) out.append('\n')
        }
        return out.toString()
    }
}
