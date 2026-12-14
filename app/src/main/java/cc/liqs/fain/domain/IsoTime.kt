package cc.liqs.fain.domain

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import java.util.regex.Pattern

/**
 * Разбор ISO-8601 из news.json без java.time (minSdk 24, без desugaring).
 * Поддерживает `YYYY-MM-DDTHH:MM[:SS[.fff]][Z|±HH:MM]`.
 */
object IsoTime {
    private val ISO_REGEX = Pattern.compile(
        "^(\\d{4})-(\\d{2})-(\\d{2})[T ](\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.(\\d{1,9}))?)?(Z|[+-]\\d{2}:?\\d{2})?$"
    )

    fun parseToMillis(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val matcher = ISO_REGEX.matcher(value.trim())
        if (!matcher.matches()) return null

        val year = matcher.group(1)!!.toInt()
        val month = matcher.group(2)!!.toInt()
        val day = matcher.group(3)!!.toInt()
        val hour = matcher.group(4)!!.toInt()
        val minute = matcher.group(5)!!.toInt()
        val second = matcher.group(6)?.toInt() ?: 0
        val millis = matcher.group(7)?.let { fraction ->
            fraction.padEnd(3, '0').substring(0, 3).toInt()
        } ?: 0

        val zoneOffset = matcher.group(8)
        val zone: TimeZone = when {
            zoneOffset == null || zoneOffset == "Z" -> TimeZone.getTimeZone("UTC")
            else -> {
                val sign = if (zoneOffset.startsWith("-")) -1 else 1
                val digits = zoneOffset.drop(1).replace(":", "")
                val hours = digits.take(2).toIntOrNull() ?: return null
                val minutes = digits.drop(2).take(2).toIntOrNull() ?: 0
                TimeZone.getTimeZone(
                    String.format(Locale.US, "GMT%+03d:%02d", sign * hours, minutes)
                )
            }
        }

        return try {
            val calendar = GregorianCalendar(zone).apply {
                isLenient = false
                clear()
                set(year, month - 1, day, hour, minute, second)
                set(Calendar.MILLISECOND, millis)
            }
            calendar.timeInMillis
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
