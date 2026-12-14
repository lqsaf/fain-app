package cc.liqs.fain.domain

import cc.liqs.fain.newsItem
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsMergerTest {

    private val now = IsoTime.parseToMillis("2026-12-14T12:00:00.000Z")!!

    @Test
    fun remoteWinsOverCacheForSameId() {
        val cached = newsItem("a", title = "old")
        val remote = newsItem("a", title = "new")
        val merged = NewsMerger.merge(listOf(cached), listOf(remote), now)
        assertEquals(listOf("new"), merged.map { it.title })
    }

    @Test
    fun keepsCachedItemsMissingFromRemote() {
        val merged = NewsMerger.merge(
            listOf(newsItem("cached")),
            listOf(newsItem("remote")),
            now,
        )
        assertEquals(setOf("cached", "remote"), merged.map { it.id }.toSet())
    }

    @Test
    fun dropsItemsOlderThanThirtyDaysAndInvalidDates() {
        val fresh = newsItem("fresh", publishedAt = "2026-12-13T12:00:00.000Z")
        val stale = newsItem("stale", publishedAt = "2026-11-01T12:00:00.000Z")
        val broken = newsItem("broken", publishedAt = "не дата")
        val merged = NewsMerger.merge(emptyList(), listOf(fresh, stale, broken), now)
        assertEquals(listOf("fresh"), merged.map { it.id })
    }

    @Test
    fun sortsByPublishedAtDescending() {
        val merged = NewsMerger.merge(
            emptyList(),
            listOf(
                newsItem("oldest", publishedAt = "2026-12-10T00:00:00.000Z"),
                newsItem("newest", publishedAt = "2026-12-14T00:00:00.000Z"),
                newsItem("middle", publishedAt = "2026-12-12T00:00:00.000Z"),
            ),
            now,
        )
        assertEquals(listOf("newest", "middle", "oldest"), merged.map { it.id })
    }

    @Test
    fun dropsItemsWithBlankRequiredFields() {
        val invalid = newsItem("bad", url = " ")
        assertEquals(emptyList<Any>(), NewsMerger.merge(emptyList(), listOf(invalid), now))
    }

    @Test
    fun cleanReadIdsDropsEntriesOlderThanThirtyDays() {
        val cleaned = NewsMerger.cleanReadIds(
            mapOf("recent" to now - 1000, "old" to now - 31L * 24 * 60 * 60 * 1000),
            now,
        )
        assertEquals(setOf("recent"), cleaned.keys)
    }
}
