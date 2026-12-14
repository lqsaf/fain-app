package cc.liqs.fain.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HsvColorTest {

    @Test
    fun knownColorsConvertToArgb() {
        assertEquals(0xFFFF0000.toInt(), HsvColor(0f, 1f, 1f).toArgb())
        assertEquals(0xFF00FF00.toInt(), HsvColor(120f, 1f, 1f).toArgb())
        assertEquals(0xFF0000FF.toInt(), HsvColor(240f, 1f, 1f).toArgb())
        assertEquals(0xFFFFFFFF.toInt(), HsvColor(0f, 0f, 1f).toArgb())
        assertEquals(0xFF000000.toInt(), HsvColor(0f, 0f, 0f).toArgb())
    }

    @Test
    fun hueWrapsAndComponentsAreClamped() {
        assertEquals(0xFFFF0000.toInt(), HsvColor(360f, 1f, 1f).toArgb())
        assertEquals(0xFFFF0000.toInt(), HsvColor(-360f, 2f, 2f).toArgb())
    }

    @Test
    fun fromArgbExtractsKnownHues() {
        assertEquals(0f, HsvColor.fromArgb(0xFFFF0000.toInt()).hue, 0.01f)
        assertEquals(120f, HsvColor.fromArgb(0xFF00FF00.toInt()).hue, 0.01f)
        assertEquals(240f, HsvColor.fromArgb(0xFF0000FF.toInt()).hue, 0.01f)
        assertEquals(0f, HsvColor.fromArgb(0xFFFFFFFF.toInt()).saturation, 0.01f)
        assertEquals(0f, HsvColor.fromArgb(0xFF000000.toInt()).value, 0.01f)
    }

    @Test
    fun roundTripKeepsArgb() {
        val samples = listOf(
            0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFF4F4F0.toInt(), 0xFFFFB000.toInt(),
            0xFF33FF66.toInt(), 0xFF8BE9FD.toInt(), 0xFFBD93F9.toInt(), 0xFF123456.toInt(),
        )
        samples.forEach { argb ->
            assertEquals(argb, HsvColor.fromArgb(argb).toArgb())
        }
    }

    @Test
    fun grayscaleHasZeroSaturation() {
        val gray = HsvColor.fromArgb(0xFF808080.toInt())
        assertEquals(0f, gray.saturation, 0.01f)
        assertTrue(gray.value > 0.49f && gray.value < 0.51f)
    }
}
