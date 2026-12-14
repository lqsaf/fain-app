package cc.liqs.fain.data

import cc.liqs.fain.data.local.NewsCacheRepository
import cc.liqs.fain.data.local.ReadIdsRepository
import cc.liqs.fain.data.model.CachedFeed
import cc.liqs.fain.data.remote.NewsSource
import cc.liqs.fain.domain.IsoTime
import cc.liqs.fain.newsItem
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class NewsRepositoryTest {

    private val now = IsoTime.parseToMillis("2026-12-14T12:00:00.000Z")!!

    private class InMemoryCache(var stored: CachedFeed = CachedFeed()) : NewsCacheRepository {
        override fun load(): CachedFeed = stored
        override fun save(feed: CachedFeed) {
            stored = feed
        }
    }

    private class InMemoryReadIds(val ids: MutableMap<String, Long> = mutableMapOf()) : ReadIdsRepository {
        override fun load(now: Long): Map<String, Long> = ids.filterValues { now - it <= 30L * 24 * 60 * 60 * 1000 }
        override fun markRead(id: String, at: Long) {
            ids[id] = at
        }
    }

    private fun json(vararg ids: String): String {
        val items = ids.joinToString(",") { id ->
            """{"id":"$id","title":"T $id","url":"https://example.com/$id","source":"S",
               "publishedAt":"2026-12-14T10:00:00.000Z","summary":"Sum $id"}"""
        }
        return """{"updated_at":"2026-12-14T11:00:00.000Z","sources":["S"],"items":[$items]}"""
    }

    @Test
    fun refreshMergesRemoteWithCacheAndPersists() = runTest {
        val cache = InMemoryCache(CachedFeed(updatedAt = "2026-12-13T00:00:00.000Z", items = listOf(newsItem("cached"))))
        val repository = NewsRepository(
            source = NewsSource { json("remote") },
            cache = cache,
            readIds = InMemoryReadIds(),
            now = { now },
        )

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        assertEquals(setOf("cached", "remote"), result.getOrThrow().items.map { it.id }.toSet())
        assertEquals("2026-12-14T11:00:00.000Z", result.getOrThrow().lastUpdated)
        assertEquals(result.getOrThrow().items, cache.stored.items)
    }

    @Test
    fun refreshFailureDoesNotTouchCache() = runTest {
        val cached = CachedFeed(updatedAt = "2026-12-13T00:00:00.000Z", items = listOf(newsItem("cached")))
        val cache = InMemoryCache(cached)
        val repository = NewsRepository(
            source = NewsSource { throw IOException("нет сети") },
            cache = cache,
            readIds = InMemoryReadIds(),
            now = { now },
        )

        val result = repository.refresh()

        assertTrue(result.isFailure)
        assertEquals(cached, cache.stored)
    }

    @Test
    fun invalidJsonIsFailureNotCrash() = runTest {
        val cache = InMemoryCache()
        val repository = NewsRepository(
            source = NewsSource { "<html>404</html>" },
            cache = cache,
            readIds = InMemoryReadIds(),
            now = { now },
        )

        val result = repository.refresh()

        assertTrue(result.isFailure)
        assertEquals(CachedFeed(), cache.stored)
    }

    @Test
    fun loadCachedFiltersTtlSortsAndCleansReadIds() {
        val cache = InMemoryCache(
            CachedFeed(
                updatedAt = "2026-12-14T11:00:00.000Z",
                items = listOf(
                    newsItem("old", publishedAt = "2026-11-01T10:00:00.000Z"),
                    newsItem("new", publishedAt = "2026-12-14T10:00:00.000Z"),
                    newsItem("mid", publishedAt = "2026-12-10T10:00:00.000Z"),
                ),
            )
        )
        val readIds = InMemoryReadIds(
            mutableMapOf(
                "recent" to now - 1000,
                "stale" to now - 31L * 24 * 60 * 60 * 1000,
            )
        )
        val repository = NewsRepository(
            source = NewsSource { json() },
            cache = cache,
            readIds = readIds,
            now = { now },
        )

        val snapshot = repository.loadCached()

        assertEquals(listOf("new", "mid"), snapshot.items.map { it.id })
        assertEquals("2026-12-14T11:00:00.000Z", snapshot.lastUpdated)
        assertEquals(setOf("recent"), snapshot.readIds.keys)
    }

    @Test
    fun markReadIsVisibleInNextSnapshot() {
        val readIds = InMemoryReadIds()
        val repository = NewsRepository(
            source = NewsSource { json() },
            cache = InMemoryCache(),
            readIds = readIds,
            now = { now },
        )

        repository.markRead("news-1")

        assertEquals(mapOf("news-1" to now), repository.readIdsNow())
        assertFalse(repository.readIdsNow().isEmpty())
    }
}
