package cc.liqs.fain.ui.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import cc.liqs.fain.MainActivity
import cc.liqs.fain.R
import cc.liqs.fain.data.model.NewsItem

/**
 * Локальные уведомления о новых новостях. Разрешение POST_NOTIFICATIONS
 * (API 33+) запрашивается в MainActivity; без него уведомления тихо пропускаются.
 */
class NewsNotifier(private val context: Context) {

    fun ensureChannels() {
        ensureChannel(CHANNEL_ID, CHANNEL_NAME, CHANNEL_DESCRIPTION)
        ensureChannel(UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, UPDATE_CHANNEL_DESCRIPTION)
    }

    private fun ensureChannel(id: String, name: String, description: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(id) != null) return
        manager.createNotificationChannel(
            NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)
                .apply { this.description = description }
        )
    }

    /**
     * Уведомление о доступном обновлении приложения. Один раз на версию:
     * повторно закрытое уведомление не всплывает до следующей версии.
     */
    // Разрешение проверяется в canNotify().
    @SuppressLint("MissingPermission")
    fun notifyAppUpdate(version: String) {
        if (!canNotify()) return
        ensureChannel(UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, UPDATE_CHANNEL_DESCRIPTION)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_UPDATE_NOTIFIED, null) == version) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.fain_logo)
            .setContentTitle("доступно обновление fain $version")
            .setContentText("нажмите, чтобы открыть приложение и обновиться")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        prefs.edit { putString(KEY_LAST_UPDATE_NOTIFIED, version) }
    }

    fun notifyNewItems(items: List<NewsItem>) {
        if (items.isEmpty()) return
        if (!canNotify()) return
        ensureChannel(CHANNEL_ID, CHANNEL_NAME, CHANNEL_DESCRIPTION)

        items.take(MAX_NOTIFICATIONS_PER_SYNC).forEach { item ->
            notify(
                id = item.id.hashCode(),
                title = item.displayTitle,
                body = item.displaySummary,
                newsId = item.id,
            )
        }
    }

    /** Уведомление из UnifiedPush-сообщения (контент уже в payload). */
    fun notifyPush(title: String, body: String, newsId: String? = null) {
        if (!canNotify()) return
        ensureChannel(CHANNEL_ID, CHANNEL_NAME, CHANNEL_DESCRIPTION)
        notify(id = newsId?.hashCode() ?: title.hashCode(), title = title, body = body, newsId = newsId)
    }

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    // Разрешение проверяется в canNotify() у всех вызывающих.
    @SuppressLint("MissingPermission")
    private fun notify(id: Int, title: String, body: String, newsId: String? = null) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (newsId != null) putExtra(MainActivity.EXTRA_NEWS_ID, newsId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.fain_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setGroup(GROUP_ID)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "fain_news"
        const val UPDATE_CHANNEL_ID = "fain_updates"
        private const val CHANNEL_NAME = "Новости fain"
        private const val CHANNEL_DESCRIPTION = "Уведомления о новых новостях в ленте"
        private const val UPDATE_CHANNEL_NAME = "Обновления fain"
        private const val UPDATE_CHANNEL_DESCRIPTION = "Уведомления о новых версиях приложения"
        private const val GROUP_ID = "fain_news_group"
        private const val MAX_NOTIFICATIONS_PER_SYNC = 3
        private const val PREFS_NAME = "fain_notifications"
        private const val KEY_LAST_UPDATE_NOTIFIED = "last_update_notified"
        private const val UPDATE_NOTIFICATION_ID = 1
    }
}
