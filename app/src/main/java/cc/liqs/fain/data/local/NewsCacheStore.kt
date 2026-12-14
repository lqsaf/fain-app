package cc.liqs.fain.data.local

import cc.liqs.fain.data.model.CachedFeed
import kotlinx.serialization.json.Json
import java.io.File

/** Порт localStorage-кэша ленты: items + last updated, переживает перезапуск. */
interface NewsCacheRepository {
    fun load(): CachedFeed
    fun save(feed: CachedFeed)
}

class FileNewsCacheStore(private val file: File) : NewsCacheRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun load(): CachedFeed {
        if (!file.exists()) return CachedFeed()
        return runCatching {
            json.decodeFromString(CachedFeed.serializer(), file.readText())
        }.getOrElse { CachedFeed() }
    }

    override fun save(feed: CachedFeed) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(json.encodeToString(CachedFeed.serializer(), feed))
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }
}
