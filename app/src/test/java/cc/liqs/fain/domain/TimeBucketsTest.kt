package cc.liqs.fain.domain

import cc.liqs.fain.newsItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TimeBucketsTest {

    private val utc: Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, hour, 0)
        }.timeInMillis

    private val now = at(2026, 12, 14)

    @Test
    fun bucketsMatchWebBoundaries() {
        assertEquals(TimeBuckets.Bucket.TODAY, TimeBuckets.bucketOf(at(2026, 12, 14, 0), now, utc))
        assertEquals(TimeBuckets.Bucket.TODAY, TimeBuckets.bucketOf(at(2026, 12, 14, 11), now, utc))
        assertEquals(TimeBuckets.Bucket.YESTERDAY, TimeBuckets.bucketOf(at(2026, 12, 13, 12), now, utc))
        assertEquals(TimeBuckets.Bucket.WEEK, TimeBuckets.bucketOf(at(2026, 12, 10, 12), now, utc))
        assertEquals(TimeBuckets.Bucket.MONTH, TimeBuckets.bucketOf(at(2026, 12, 1, 12), now, utc))
    }

    @Test
    fun groupUnreadFiltersReadItemsAndKeepsBucketOrder() {
        val items = listOf(
            newsItem("old", publishedAt = "2026-12-01T12:00:00.000Z"),
            newsItem("read", publishedAt = "2026-12-14T11:00:00.000Z"),
            newsItem("today", publishedAt = "2026-12-14T11:00:00.000Z"),
            newsItem("yesterday", publishedAt = "2026-12-13T12:00:00.000Z"),
        )
        val groups = TimeBuckets.groupUnread(items, mapOf("read" to now), now)

        assertEquals(
            listOf(TimeBuckets.Bucket.TODAY, TimeBuckets.Bucket.YESTERDAY, TimeBuckets.Bucket.MONTH),
            groups.map { it.first },
        )
        assertEquals(listOf("today"), groups.first().second.map { it.id })
    }

    @Test
    fun groupUnreadSkipsItemsWithInvalidDates() {
        val groups = TimeBuckets.groupUnread(
            listOf(newsItem("broken", publishedAt = "не дата")),
            emptyMap(),
            now,
        )
        assertEquals(emptyList<Any>(), groups)
    }
}
