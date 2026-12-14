package cc.liqs.fain.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AsciiWavesTest {

    @Test
    fun generatesExactRowCount() {
        val text = AsciiWaves.generate(rows = 40, phase = 1.25f, rightSide = false)
        assertEquals(40, text.split("\n").size)
    }

    @Test
    fun everyRowHasFixedWidth() {
        val text = AsciiWaves.generate(rows = 30, phase = 0.5f, rightSide = true)
        text.split("\n").forEach { row -> assertEquals(AsciiWaves.WIDTH, row.length) }
    }

    @Test
    fun containsPrimaryOrSecondaryDots() {
        val text = AsciiWaves.generate(rows = 30, phase = 0.5f, rightSide = false)
        assertTrue(text.any { it == '•' || it == '·' })
    }

    @Test
    fun phaseIsTimeBoundWithinAnHour() {
        assertEquals(0f, AsciiWaves.phaseAt(0), 0.0001f)
        assertTrue(AsciiWaves.phaseAt(1_000) > AsciiWaves.phaseAt(500))
        assertEquals(AsciiWaves.phaseAt(1234), AsciiWaves.phaseAt(3_600_000 + 1234), 0.0001f)
    }

    @Test
    fun leftAndRightSidesDiffer() {
        val left = AsciiWaves.generate(rows = 30, phase = 0.9f, rightSide = false)
        val right = AsciiWaves.generate(rows = 30, phase = 0.9f, rightSide = true)
        assertTrue(left != right)
    }
}
