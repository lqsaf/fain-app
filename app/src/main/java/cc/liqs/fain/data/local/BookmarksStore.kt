package cc.liqs.fain.data.local

import android.content.Context
import androidx.core.content.edit

/** Закладки: сохранённые id новостей, живут дольше TTL ленты. */
interface BookmarksRepository {
    fun load(): Set<String>
    fun toggle(id: String): Set<String>
}

class SharedPrefsBookmarksStore(context: Context) : BookmarksRepository {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): Set<String> = prefs.getStringSet(KEY_IDS, null)?.toSet() ?: emptySet()

    override fun toggle(id: String): Set<String> {
        val current = load()
        val next = if (id in current) current - id else current + id
        prefs.edit { putStringSet(KEY_IDS, next) }
        return next
    }

    companion object {
        const val PREFS_NAME = "fain_bookmarks"
        private const val KEY_IDS = "ids"
    }
}
