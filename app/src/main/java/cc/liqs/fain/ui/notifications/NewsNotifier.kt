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
import cc.liqs.fain.MainActivity
import cc.liqs.fain.R
import cc.liqs.fain.data.model.NewsItem

/**
 * Локальные уведомления о новых новостях. Разрешение POST_NOTIFICATIONS
 * (API 33+) запрашивается в MainActivity; без него уведомления тихо пропускаются.
 */
class NewsNotifier(private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = CHANNEL_DESCRIPTION }
        )
    }

    fun notifyNewItems(items: List<NewsItem>) {
        if (items.isEmpty()) return
        if (!canNotify()) return
        ensureChannel()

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
        ensureChannel()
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
        private const val CHANNEL_NAME = "Новости fain"
        private const val CHANNEL_DESCRIPTION = "Уведомления о новых новостях в ленте"
        private const val GROUP_ID = "fain_news_group"
        private const val MAX_NOTIFICATIONS_PER_SYNC = 3
    }
}
