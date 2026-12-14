package cc.liqs.fain.domain

import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.ui.i18n.stringsFor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class RelativeTimeTest {

    private lateinit var previousZone: TimeZone

    @Before
    fun useUtc() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(previousZone)
    }

    private val now = IsoTime.parseToMillis("2026-12-14T12:00:00.000Z")!!
    private val ru = stringsFor(FainLanguage.RU)
    private val en = stringsFor(FainLanguage.EN)

    private fun iso(offsetMinutes: Long): String =
        java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = now - offsetMinutes * 60_000
        }.let { cal ->
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(cal.time)
        }

    @Test
    fun justNowUnderOneMinute() {
        assertEquals("только что", RelativeTime.format(iso(0), now, FainLanguage.RU, ru.time))
    }

    @Test
    fun russianPluralForms() {
        assertEquals("1 минута назад", RelativeTime.format(iso(1), now, FainLanguage.RU, ru.time))
        assertEquals("2 минуты назад", RelativeTime.format(iso(2), now, FainLanguage.RU, ru.time))
        assertEquals("5 минут назад", RelativeTime.format(iso(5), now, FainLanguage.RU, ru.time))
        assertEquals("21 минута назад", RelativeTime.format(iso(21), now, FainLanguage.RU, ru.time))
        assertEquals("11 минут назад", RelativeTime.format(iso(11), now, FainLanguage.RU, ru.time))
    }

    @Test
    fun hoursAndDays() {
        assertEquals("2 часа назад", RelativeTime.format(iso(120), now, FainLanguage.RU, ru.time))
        assertEquals("3 дня назад", RelativeTime.format(iso(3 * 24 * 60), now, FainLanguage.RU, ru.time))
        assertEquals("2 hours ago", RelativeTime.format(iso(120), now, FainLanguage.EN, en.time))
    }

    @Test
    fun olderThanThirtyDaysFallsBackToDate() {
        val result = RelativeTime.format(iso(40L * 24 * 60), now, FainLanguage.RU, ru.time)
        assertEquals("04.11.2026 12:00", result)
    }

    @Test
    fun invalidOrMissingDateReturnsNull() {
        assertNull(RelativeTime.format(null, now, FainLanguage.RU, ru.time))
        assertNull(RelativeTime.format("не дата", now, FainLanguage.RU, ru.time))
    }
}
