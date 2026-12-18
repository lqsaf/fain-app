package cc.liqs.fain.domain

import cc.liqs.fain.data.model.NewsItem

/** Чистая логика отображения ленты: фильтры, отложенные обновления, индексы. */
object FeedView {

    /**
     * Что видно в ленте: режим закладок показывает сохранённое (включая
     * прочитанное), обычный режим — только непрочитанное.
     */
    fun visibleItems(
        items: List<NewsItem>,
        readIds: Map<String, Long>,
        bookmarks: Set<String>,
        bookmarksOnly: Boolean,
    ): List<NewsItem> = if (bookmarksOnly) {
        items.filter { it.id in bookmarks }
    } else {
        items.filter { !readIds.containsKey(it.id) }
    }

    /** Слияние отложенных автообновлений с текущим списком без дублей. */
    fun mergePending(items: List<NewsItem>, pending: List<NewsItem>): List<NewsItem> {
        val byId = LinkedHashMap<String, NewsItem>()
        items.forEach { byId[it.id] = it }
        pending.forEach { byId[it.id] = it }
        return byId.values.sortedByDescending { it.publishedAtMillis ?: Long.MIN_VALUE }
    }

    /**
     * Индекс элемента в LazyColumn для deep link.
     * Раскладка: [leadingItems] служебных элементов, далее для каждой группы
     * разделитель + её элементы. null, если id не найден.
     */
    fun lazyIndexFor(
        groups: List<Pair<TimeBuckets.Bucket, List<NewsItem>>>,
        itemId: String,
        leadingItems: Int,
    ): Int? {
        var index = leadingItems
        for ((_, groupItems) in groups) {
            index++ // разделитель группы
            val position = groupItems.indexOfFirst { it.id == itemId }
            if (position >= 0) return index + position
            index += groupItems.size
        }
        return null
    }
}
