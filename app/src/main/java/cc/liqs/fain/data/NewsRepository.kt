package cc.liqs.fain.data

import cc.liqs.fain.data.local.NewsCacheRepository
import cc.liqs.fain.data.local.ReadIdsRepository
import cc.liqs.fain.data.model.CachedFeed
import cc.liqs.fain.data.model.NewsItem
import cc.liqs.fain.data.remote.NewsSource
import cc.liqs.fain.domain.NewsMerger
import cc.liqs.fain.domain.NewsParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Единственная точка работы с лентой: кэш, сеть, слияние, ошибки.
 * Наружу не бросает исключения (кроме отмены корутины) — только Result.
 */
class NewsRepository(
    private val source: NewsSource,
    private val cache: NewsCacheRepository,
    private val readIds: ReadIdsRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    data class Snapshot(
        val items: List<NewsItem>,
        val lastUpdated: String?,
        val readIds: Map<String, Long>,
    )

    data class SyncResult(val items: List<NewsItem>, val lastUpdated: String?)

    fun loadCached(): Snapshot {
        val nowMs = now()
        val cached = cache.load()
        val items = NewsMerger.filterRecent(cached.items, nowMs)
            .sortedByDescending { it.publishedAtMillis ?: Long.MIN_VALUE }
        return Snapshot(items = items, lastUpdated = cached.updatedAt, readIds = readIds.load(nowMs))
    }

    suspend fun refresh(): Result<SyncResult> = withContext(ioDispatcher) {
        try {
            val nowMs = now()
            val cached = cache.load()
            val feed = NewsParser.parse(source.fetch())
            val merged = NewsMerger.merge(cached.items, feed.items, nowMs)
            val lastUpdated = feed.updatedAt ?: cached.updatedAt
            cache.save(CachedFeed(updatedAt = lastUpdated, items = merged))
            Result.success(SyncResult(items = merged, lastUpdated = lastUpdated))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun markRead(id: String) {
        readIds.markRead(id, now())
    }

    fun readIdsNow(): Map<String, Long> = readIds.load(now())
}
