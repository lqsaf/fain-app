package cc.liqs.fain.data.model

import cc.liqs.fain.domain.IsoTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.jsonPrimitive

/** id в news.json бывает и строкой, и числом (как в веб-валидаторе). */
object LenientIdSerializer : KSerializer<String> {
    override val descriptor = PrimitiveSerialDescriptor("LenientId", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        return jsonDecoder.decodeJsonElement().jsonPrimitive.content
    }

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}

@Serializable
data class NewsItem(
    @Serializable(with = LenientIdSerializer::class) val id: String,
    val title: String,
    val url: String,
    val source: String,
    val publishedAt: String,
    val summary: String,
    @SerialName("title_ru") val titleRu: String? = null,
    @SerialName("summary_ru") val summaryRu: String? = null,
    val analysis: String? = null,
    val lang: String? = null,
    val tag: String? = null,
) {
    /** Русская версия по умолчанию, fallback на оригинал из RSS. */
    val displayTitle: String
        get() = titleRu?.takeIf { it.isNotBlank() } ?: title

    val displaySummary: String
        get() = summaryRu?.takeIf { it.isNotBlank() } ?: summary

    val publishedAtMillis: Long?
        get() = IsoTime.parseToMillis(publishedAt)

    /** Те же требования, что у isValidNewsItem в вебе. */
    fun isValid(): Boolean = id.isNotBlank() &&
        title.isNotBlank() &&
        url.isNotBlank() &&
        source.isNotBlank() &&
        publishedAt.isNotBlank()
}

data class NewsFeed(
    val updatedAt: String?,
    val sources: List<String>,
    val items: List<NewsItem>,
)

@Serializable
data class CachedFeed(
    @SerialName("updated_at") val updatedAt: String? = null,
    val items: List<NewsItem> = emptyList(),
)
