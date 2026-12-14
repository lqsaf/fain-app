package cc.liqs.fain.domain

import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.ui.i18n.TimeForms
import java.text.SimpleDateFormat
import java.util.Date

/** Порт getRelativeTime/plural из js/feed.js. */
object RelativeTime {

    /** Русская плюрализация: 1 минута, 2 минуты, 5 минут. */
    fun pluralRu(n: Int, forms: List<String>): String {
        val mod10 = n % 10
        val mod100 = n % 100
        return when {
            mod100 in 11..14 -> forms.getOrElse(2) { forms.last() }
            mod10 == 1 -> forms.getOrElse(0) { forms.first() }
            mod10 in 2..4 -> forms.getOrElse(1) { forms.first() }
            else -> forms.getOrElse(2) { forms.last() }
        }
    }

    fun format(
        isoDate: String?,
        now: Long,
        language: FainLanguage,
        forms: TimeForms,
        datePattern: String = "dd.MM.yyyy HH:mm",
    ): String? {
        val timestamp = IsoTime.parseToMillis(isoDate) ?: return null
        val diffMs = now - timestamp
        val diffMin = (diffMs / 60_000).toInt().coerceAtLeast(0)
        val diffHour = diffMin / 60
        val diffDay = diffHour / 24

        if (diffMin < 1) return forms.justNow
        if (diffMin < 60) return withCount(diffMin, forms.minutes, language)
        if (diffHour < 24) return withCount(diffHour, forms.hours, language)
        if (diffDay <= 30) return withCount(diffDay, forms.days, language)

        return SimpleDateFormat(datePattern, language.locale).format(Date(timestamp))
    }

    private fun withCount(n: Int, forms: List<String>, language: FainLanguage): String =
        if (language == FainLanguage.RU) {
            "$n ${pluralRu(n, forms)}"
        } else {
            "$n ${forms.firstOrNull() ?: ""}".trim()
        }
}
