package cc.liqs.fain.push

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Endpoint UnifiedPush: хранится в SharedPreferences и публикуется StateFlow,
 * чтобы экран настроек обновлялся сразу после ответа distributor'а.
 */
object PushEndpointStore {
    const val INSTANCE = "fain_news"

    private const val PREFS_NAME = "fain_push"
    private const val KEY_ENDPOINT = "endpoint"

    private val _endpoint = MutableStateFlow<String?>(null)
    val endpoint: StateFlow<String?> = _endpoint.asStateFlow()

    fun refresh(context: Context) {
        _endpoint.value = read(context)
    }

    fun read(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ENDPOINT, null)

    fun save(context: Context, endpoint: String?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            if (endpoint.isNullOrBlank()) remove(KEY_ENDPOINT) else putString(KEY_ENDPOINT, endpoint)
        }
        _endpoint.value = endpoint?.takeIf { it.isNotBlank() }
    }
}
