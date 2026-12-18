package cc.liqs.fain.push

import android.content.Context
import android.util.Log
import cc.liqs.fain.ui.notifications.NewsNotifier
import org.json.JSONObject
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.MessagingReceiver
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import java.nio.charset.StandardCharsets

/**
 * Принимает UnifiedPush-сообщения от distributor'а (Sunup, ntfy, …).
 * Payload отправителя: {"version":1,"id":"…","title":"…","body":"…"}.
 */
class FainPushReceiver : MessagingReceiver() {

    override fun onNewEndpoint(context: Context, endpoint: PushEndpoint, instance: String) {
        if (instance != PushEndpointStore.INSTANCE) return
        PushEndpointStore.save(context, endpoint.url)
    }

    override fun onMessage(context: Context, message: PushMessage, instance: String) {
        if (instance != PushEndpointStore.INSTANCE) return
        val payload = runCatching {
            JSONObject(String(message.content, StandardCharsets.UTF_8))
        }.getOrNull() ?: return

        val title = payload.optString("title").takeIf { it.isNotBlank() } ?: return
        val body = payload.optString("body")
        val newsId = payload.optString("id").takeIf { it.isNotBlank() }
        NewsNotifier(context.applicationContext).notifyPush(title = title, body = body, newsId = newsId)
    }

    override fun onRegistrationFailed(context: Context, reason: FailedReason, instance: String) {
        Log.w("FainPush", "registration failed: $reason")
    }

    override fun onUnregistered(context: Context, instance: String) {
        if (instance == PushEndpointStore.INSTANCE) PushEndpointStore.save(context, null)
    }
}
