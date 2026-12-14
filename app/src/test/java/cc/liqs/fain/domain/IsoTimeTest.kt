package cc.liqs.fain.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class IsoTimeTest {

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int, ms: Int = 0): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
            set(Calendar.MILLISECOND, ms)
        }.timeInMillis

    @Test
    fun parsesIsoWithMillisAndZ() {
        assertEquals(
            utcMillis(2026, 12, 14, 14, 56, 39, 0),
            IsoTime.parseToMillis("2026-12-14T14:56:39.000Z"),
        )
    }

    @Test
    fun parsesWithoutSecondsOrFraction() {
        assertEquals(utcMillis(2026, 1, 2, 3, 4, 0), IsoTime.parseToMillis("2026-01-02T03:04Z"))
    }

    @Test
    fun appliesNumericOffset() {
        val withOffset = IsoTime.parseToMillis("2026-12-14T17:56:39+03:00")
        assertEquals(utcMillis(2026, 12, 14, 14, 56, 39), withOffset)
    }

    @Test
    fun rejectsGarbageAndNullOrEmpty() {
        assertNull(IsoTime.parseToMillis(null))
        assertNull(IsoTime.parseToMillis(""))
        assertNull(IsoTime.parseToMillis("не дата"))
        assertNull(IsoTime.parseToMillis("2026-13-40T99:99:99Z"))
    }
}
