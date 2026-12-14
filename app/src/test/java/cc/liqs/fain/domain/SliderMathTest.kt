package cc.liqs.fain.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderMathTest {

    private val uiScale = 0.8f..1.4f
    private val uiScaleSteps = 11 // 12 интервалов по 0.05

    @Test
    fun edgesAreExact() {
        assertEquals(0.8f, snapSliderValue(0f, uiScale, uiScaleSteps), 0.0001f)
        assertEquals(1.4f, snapSliderValue(1f, uiScale, uiScaleSteps), 0.0001f)
    }

    @Test
    fun snapsToNearestStep() {
        assertEquals(1.0f, snapSliderValue(1f / 3f, uiScale, uiScaleSteps), 0.0001f)
        // 0.38 → 1.028, ближе к 1.05, чем к 1.0
        assertEquals(1.05f, snapSliderValue(0.38f, uiScale, uiScaleSteps), 0.0001f)
        assertEquals(1.15f, snapSliderValue(0.6f, uiScale, uiScaleSteps), 0.0001f)
    }

    @Test
    fun clampsOutOfRangeFractions() {
        assertEquals(0.8f, snapSliderValue(-1f, uiScale, uiScaleSteps), 0.0001f)
        assertEquals(1.4f, snapSliderValue(2f, uiScale, uiScaleSteps), 0.0001f)
    }

    @Test
    fun continuousWithoutSteps() {
        assertEquals(1.1f, snapSliderValue(0.5f, uiScale, steps = 0), 0.0001f)
    }

    @Test
    fun degenerateRangeReturnsStart() {
        assertEquals(1f, snapSliderValue(0.5f, 1f..1f, steps = 5), 0.0001f)
    }
}
