package cc.liqs.fain

import cc.liqs.fain.data.model.NewsItem

fun newsItem(
    id: String,
    title: String = "Title $id",
    url: String = "https://example.com/$id",
    publishedAt: String = "2026-12-14T10:00:00.000Z",
    summary: String = "Summary $id",
    analysis: String? = null,
    titleRu: String? = null,
    summaryRu: String? = null,
    tag: String? = null,
    source: String = "Source",
) = NewsItem(
    id = id,
    title = title,
    url = url,
    source = source,
    publishedAt = publishedAt,
    summary = summary,
    analysis = analysis,
    titleRu = titleRu,
    summaryRu = summaryRu,
    tag = tag,
)
