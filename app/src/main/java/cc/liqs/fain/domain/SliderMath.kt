package cc.liqs.fain.domain

import kotlin.math.roundToInt

/**
 * Значение ползунка по доле [0..1]. При steps > 0 значение привязывается
 * к ближайшему делению (steps + 2 возможных значений, включая края).
 */
fun snapSliderValue(
    fraction: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    val span = range.endInclusive - range.start
    if (span <= 0f) return range.start
    if (steps <= 0) return range.start + clamped * span

    // Привязка через целочисленный индекс деления, а не через float-шаг:
    // это исключает дрейф вида 102% вместо 100/105%.
    val stepCount = steps + 1
    val index = (clamped * stepCount).roundToInt()
    return range.start + span * index / stepCount
}
