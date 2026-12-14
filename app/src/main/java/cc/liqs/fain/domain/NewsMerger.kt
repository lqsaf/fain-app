package cc.liqs.fain.domain

import cc.liqs.fain.data.model.NewsItem

/** Порт mergeNewsItems/filterRecentItems из js/data.js. */
object NewsMerger {
    const val THIRTY_DAYS_MS = 30L * 24 * 60 * 60 * 1000

    fun filterRecent(items: List<NewsItem>, now: Long): List<NewsItem> =
        items.filter { item ->
            if (!item.isValid()) return@filter false
            val timestamp = item.publishedAtMillis ?: return@filter false
            now - timestamp <= THIRTY_DAYS_MS
        }

    /**
     * Слияние кэша и сервера по id (серверные значения перекрывают кэш),
     * TTL 30 дней и сортировка по publishedAt по убыванию.
     */
    fun merge(cached: List<NewsItem>, remote: List<NewsItem>, now: Long): List<NewsItem> {
        val byId = LinkedHashMap<String, NewsItem>()
        cached.filter { it.isValid() }.forEach { byId[it.id] = it }
        remote.filter { it.isValid() }.forEach { byId[it.id] = it }
        return filterRecent(byId.values.toList(), now)
            .sortedByDescending { it.publishedAtMillis ?: Long.MIN_VALUE }
    }

    /** Карта прочитанных id с TTL 30 дней (порт cleanOldReadIds). */
    fun cleanReadIds(readIds: Map<String, Long>, now: Long): Map<String, Long> =
        readIds.filterValues { now - it <= THIRTY_DAYS_MS }
}
