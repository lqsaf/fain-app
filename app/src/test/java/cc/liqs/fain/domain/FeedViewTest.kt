package cc.liqs.fain.domain

import cc.liqs.fain.newsItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeedViewTest {

    private val items = listOf(
        newsItem("a", publishedAt = "2026-12-18T10:00:00.000Z"),
        newsItem("b", publishedAt = "2026-12-18T09:00:00.000Z"),
        newsItem("c", publishedAt = "2026-12-18T08:00:00.000Z"),
    )

    @Test
    fun normalModeHidesReadItems() {
        assertEquals(
            listOf("a", "c"),
            FeedView.visibleItems(items, mapOf("b" to 1L), emptySet(), bookmarksOnly = false).map { it.id },
        )
    }

    @Test
    fun bookmarksModeShowsSavedItemsIncludingRead() {
        assertEquals(
            listOf("b"),
            FeedView.visibleItems(items, mapOf("b" to 1L), setOf("b"), bookmarksOnly = true).map { it.id },
        )
    }

    @Test
    fun mergePendingDedupesAndSortsByDate() {
        val merged = FeedView.mergePending(
            listOf(items[2]),
            listOf(items[0], items[1], items[0]),
        )
        assertEquals(listOf("a", "b", "c"), merged.map { it.id })
    }

    @Test
    fun lazyIndexAccountsForLeadingItemsAndDividers() {
        val groups = listOf(
            TimeBuckets.Bucket.TODAY to listOf(items[0], items[1]),
            TimeBuckets.Bucket.YESTERDAY to listOf(items[2]),
        )
        // 0 header, 1 filter, 2 разделитель, 3 a, 4 b, 5 разделитель, 6 c
        assertEquals(3, FeedView.lazyIndexFor(groups, "a", leadingItems = 2))
        assertEquals(4, FeedView.lazyIndexFor(groups, "b", leadingItems = 2))
        assertEquals(6, FeedView.lazyIndexFor(groups, "c", leadingItems = 2))
        assertNull(FeedView.lazyIndexFor(groups, "missing", leadingItems = 2))
    }
}
