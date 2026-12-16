package cc.liqs.fain.data.model

import java.util.Locale
import kotlin.math.roundToInt

enum class FainTheme(val storageValue: String) {
    DARK("dark"),
    LIGHT("light"),
    AMBER("amber"),
    PHOSPHOR("phosphor");

    companion object {
        fun fromStorage(value: String?): FainTheme =
            entries.firstOrNull { it.storageValue == value } ?: DARK
    }
}

/** Семейство шрифта интерфейса: только системные generic-семейства. */
enum class FainFont(val storageValue: String) {
    MONO("mono"),
    SANS("sans"),
    SERIF("serif"),
    CURSIVE("cursive");

    companion object {
        fun fromStorage(value: String?): FainFont =
            entries.firstOrNull { it.storageValue == value } ?: MONO
    }
}

enum class FainLanguage(val code: String, val locale: Locale) {
    RU("ru", Locale.Builder().setLanguage("ru").setRegion("RU").build()),
    EN("en", Locale.US),
    ZH("zh", Locale.SIMPLIFIED_CHINESE);

    companion object {
        fun fromCode(value: String?): FainLanguage? = entries.firstOrNull { it.code == value }

        /** Как getUserLang в вебе: ru/uk/be/kk → ru, zh → zh, en → en, иначе en. */
        fun fromLocale(locale: Locale): FainLanguage {
            return when (locale.language.lowercase()) {
                "ru", "uk", "be", "kk" -> RU
                "zh" -> ZH
                "en" -> EN
                else -> EN
            }
        }
    }
}

/**
 * Пользовательские цвета поверх темы — нативный эквивалент пользовательского
 * CSS из веба. Хранятся как нормализованные hex-строки (#RRGGBB).
 */
/** Цветовые токены, доступные в нативном редакторе кастомизации. */
enum class CustomColorToken { BACKGROUND, TEXT_MAIN, TEXT_MUTED, TEXT_DIM, BORDER_SUBTLE, ANALYSIS_BG, ANALYSIS_TEXT, ASCII }

data class CustomColors(
    val background: String? = null,
    val textMain: String? = null,
    val textMuted: String? = null,
    val textDim: String? = null,
    val borderSubtle: String? = null,
    val analysisBg: String? = null,
    val analysisText: String? = null,
    val asciiColor: String? = null,
) {
    val isEmpty: Boolean
        get() = listOf(
            background, textMain, textMuted, textDim, borderSubtle, analysisBg, analysisText, asciiColor
        ).all { it == null }

    fun valueFor(token: CustomColorToken): String? = when (token) {
        CustomColorToken.BACKGROUND -> background
        CustomColorToken.TEXT_MAIN -> textMain
        CustomColorToken.TEXT_MUTED -> textMuted
        CustomColorToken.TEXT_DIM -> textDim
        CustomColorToken.BORDER_SUBTLE -> borderSubtle
        CustomColorToken.ANALYSIS_BG -> analysisBg
        CustomColorToken.ANALYSIS_TEXT -> analysisText
        CustomColorToken.ASCII -> asciiColor
    }

    fun with(token: CustomColorToken, value: String?): CustomColors = when (token) {
        CustomColorToken.BACKGROUND -> copy(background = value)
        CustomColorToken.TEXT_MAIN -> copy(textMain = value)
        CustomColorToken.TEXT_MUTED -> copy(textMuted = value)
        CustomColorToken.TEXT_DIM -> copy(textDim = value)
        CustomColorToken.BORDER_SUBTLE -> copy(borderSubtle = value)
        CustomColorToken.ANALYSIS_BG -> copy(analysisBg = value)
        CustomColorToken.ANALYSIS_TEXT -> copy(analysisText = value)
        CustomColorToken.ASCII -> copy(asciiColor = value)
    }

    fun toMap(): Map<CustomColorToken, String> = CustomColorToken.entries
        .mapNotNull { token -> valueFor(token)?.let { token to it } }
        .toMap()

    companion object {
        /** Некорректные hex-значения отбрасываются, остальные нормализуются. */
        fun fromMap(values: Map<CustomColorToken, String?>): CustomColors {
            var result = CustomColors()
            values.forEach { (token, raw) ->
                HexColor.normalize(raw)?.let { result = result.with(token, it) }
            }
            return result
        }

        /**
         * Override-цвета как разница между значениями редактора и палитрой
         * темы: поле, равное теме, override-ом не считается; любое отличие
         * делает тему пользовательской.
         */
        fun fromHexDelta(
            themeValues: Map<CustomColorToken, String>,
            values: Map<CustomColorToken, String?>,
        ): CustomColors {
            var result = CustomColors()
            CustomColorToken.entries.forEach { token ->
                val value = HexColor.normalize(values[token]) ?: return@forEach
                val base = HexColor.normalize(themeValues[token]) ?: return@forEach
                if (value != base) result = result.with(token, value)
            }
            return result
        }
    }
}

data class UserSettings(
    val language: FainLanguage,
    val theme: FainTheme = FainTheme.DARK,
    val asciiWaves: Boolean = true,
    val customColors: CustomColors = CustomColors(),
    val uiScale: Float = DEFAULT_UI_SCALE,
    val font: FainFont = FainFont.MONO,
) {
    companion object {
        const val MIN_UI_SCALE = 0.8f
        const val MAX_UI_SCALE = 1.4f
        const val UI_SCALE_STEP = 0.05f
        const val UI_SCALE_STEPS = 11 // 12 интервалов по 5%
        const val DEFAULT_UI_SCALE = 1f

        /** Привязка к сетке 80..140 с шагом 5% (защита от float-дрейфа). */
        fun sanitizeUiScale(value: Float): Float {
            val clamped = value.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
            val index = ((clamped - MIN_UI_SCALE) / UI_SCALE_STEP).roundToInt()
            return (MIN_UI_SCALE + index * UI_SCALE_STEP).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
        }

        /** Точный процент для подписи: всегда кратен 5. */
        fun uiScalePercent(value: Float): Int {
            val clamped = value.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
            val index = ((clamped - MIN_UI_SCALE) / UI_SCALE_STEP).roundToInt()
            return 80 + index * 5
        }

        fun defaults(systemLanguage: FainLanguage): UserSettings = UserSettings(language = systemLanguage)
    }
}

/** Чистый парсер hex-цветов: JVM-тестируемый, без android.graphics. */
object HexColor {
    private val HEX_REGEX = Regex("^#?([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")

    /** Возвращает ARGB int (альфа 0xFF) или null для некорректного значения. */
    fun parse(value: String?): Int? {
        val match = HEX_REGEX.matchEntire(value?.trim() ?: return null) ?: return null
        val hex = match.groupValues[1].let {
            if (it.length == 3) it.map { ch -> "$ch$ch" }.joinToString("") else it
        }
        return (0xFF000000 or hex.toLong(16)).toInt()
    }

    /** Нормализованная строка #RRGGBB или null. */
    fun normalize(value: String?): String? {
        val argb = parse(value) ?: return null
        return String.format("#%06X", argb and 0xFFFFFF)
    }
}
