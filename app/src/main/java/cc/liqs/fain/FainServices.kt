package cc.liqs.fain

import android.content.Context
import cc.liqs.fain.data.NewsRepository
import cc.liqs.fain.data.local.FileNewsCacheStore
import cc.liqs.fain.data.local.SettingsStore
import cc.liqs.fain.data.local.SharedPrefsBookmarksStore
import cc.liqs.fain.data.local.SharedPrefsReadIdsStore
import cc.liqs.fain.data.remote.HttpNewsApi
import java.io.File

/**
 * Простой ручной Service Locator: приложение маленькое, DI-фреймворк
 * не даёт практической пользы. Живёт в Application/Activity-скоупе.
 */
class FainServices(context: Context) {
    private val appContext = context.applicationContext

    val settingsStore: SettingsStore = SettingsStore(appContext)
    val bookmarksStore: SharedPrefsBookmarksStore = SharedPrefsBookmarksStore(appContext)
    val repository: NewsRepository = NewsRepository(
        source = HttpNewsApi(),
        cache = FileNewsCacheStore(File(appContext.filesDir, "news_cache.json")),
        readIds = SharedPrefsReadIdsStore(appContext),
    )
}
