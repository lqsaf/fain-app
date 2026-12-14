package cc.liqs.fain.data.local

import android.content.Context
import androidx.core.content.edit
import cc.liqs.fain.domain.NewsMerger
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Порт `fain_read_ids_v1`: id → время прочтения, TTL 30 дней. */
interface ReadIdsRepository {
    fun load(now: Long): Map<String, Long>
    fun markRead(id: String, at: Long)
}

class SharedPrefsReadIdsStore(context: Context) : ReadIdsRepository {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = MapSerializer(String.serializer(), Long.serializer())

    override fun load(now: Long): Map<String, Long> {
        val raw = prefs.getString(KEY_READ_IDS, null) ?: return emptyMap()
        val stored = runCatching { json.decodeFromString(serializer, raw) }.getOrNull() ?: return emptyMap()
        return NewsMerger.cleanReadIds(stored, now)
    }

    override fun markRead(id: String, at: Long) {
        val next = load(at) + (id to at)
        prefs.edit { putString(KEY_READ_IDS, json.encodeToString(serializer, next)) }
    }

    companion object {
        const val PREFS_NAME = "fain_read_ids"
        private const val KEY_READ_IDS = "read_ids"
    }
}
