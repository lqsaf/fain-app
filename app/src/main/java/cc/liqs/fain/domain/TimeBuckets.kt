package cc.liqs.fain.domain

import java.util.Calendar

/** Порт getTimeBucketKey из js/feed.js: сегодня / вчера / неделя / месяц. */
object TimeBuckets {
    enum class Bucket { TODAY, YESTERDAY, WEEK, MONTH }

    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun bucketOf(timestampMillis: Long, now: Long, calendar: Calendar = Calendar.getInstance()): Bucket {
        calendar.timeInMillis = now
        val startOfToday = Calendar.getInstance(calendar.timeZone).apply {
            clear()
            set(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis

        return when {
            timestampMillis >= startOfToday -> Bucket.TODAY
            timestampMillis >= startOfToday - DAY_MS -> Bucket.YESTERDAY
            timestampMillis >= startOfToday - 7 * DAY_MS -> Bucket.WEEK
            else -> Bucket.MONTH
        }
    }

    /** Группировка в фиксированном порядке бакетов (без фильтрации). */
    fun group(
        items: List<cc.liqs.fain.data.model.NewsItem>,
        now: Long,
    ): List<Pair<Bucket, List<cc.liqs.fain.data.model.NewsItem>>> {
        val grouped = LinkedHashMap<Bucket, MutableList<cc.liqs.fain.data.model.NewsItem>>()
        items.forEach { item ->
            val ts = item.publishedAtMillis ?: return@forEach
            grouped.getOrPut(bucketOf(ts, now)) { mutableListOf() }.add(item)
        }
        return Bucket.entries.mapNotNull { bucket ->
            grouped[bucket]?.let { bucket to it.toList() }
        }
    }

    /** Только непрочитанные, сгруппированные в фиксированном порядке бакетов. */
    fun groupUnread(
        items: List<cc.liqs.fain.data.model.NewsItem>,
        readIds: Map<String, Long>,
        now: Long,
    ): List<Pair<Bucket, List<cc.liqs.fain.data.model.NewsItem>>> =
        group(items.filter { !readIds.containsKey(it.id) }, now)
}
