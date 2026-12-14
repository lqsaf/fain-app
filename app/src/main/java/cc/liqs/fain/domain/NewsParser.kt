package cc.liqs.fain.domain

import cc.liqs.fain.data.model.NewsFeed
import cc.liqs.fain.data.model.NewsItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Разбор news.json. Корень обязан быть объектом с массивом `items`
 * (иначе FormatException, как в вебе), а каждый item разбирается отдельно:
 * некорректный пропускается, остальные остаются.
 */
object NewsParser {
    class FormatException(message: String) : Exception(message)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun parse(raw: String): NewsFeed {
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull()
            as? JsonObject ?: throw FormatException("Некорректный формат data/news.json")

        val itemsElement = root["items"] as? JsonArray
            ?: throw FormatException("Некорректный формат data/news.json")

        val items = itemsElement.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            runCatching { json.decodeFromJsonElement(NewsItem.serializer(), obj) }
                .getOrNull()
                ?.takeIf { it.isValid() }
        }

        val updatedAt = (root["updated_at"] as? JsonPrimitive)
            ?.takeUnless { it is kotlinx.serialization.json.JsonNull }
            ?.content
            ?.takeIf { it.isNotBlank() }
        val sources = (root["sources"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.content }
            ?: emptyList()

        return NewsFeed(updatedAt = updatedAt, sources = sources, items = items)
    }

    /** Пустая лента-сид: {"updated_at": null, "sources": [], "items": []}. */
    fun parseSeed(): NewsFeed = NewsFeed(updatedAt = null, sources = emptyList(), items = emptyList())
}
