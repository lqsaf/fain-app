package cc.liqs.fain.data.model

import java.util.Locale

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
    }
}

data class UserSettings(
    val language: FainLanguage,
    val theme: FainTheme = FainTheme.DARK,
    val asciiWaves: Boolean = true,
    val customColors: CustomColors = CustomColors(),
    val accordionSections: Set<String> = setOf(SECTION_INTERFACE),
) {
    companion object {
        const val SECTION_INTERFACE = "interface"
        const val SECTION_LANGUAGE = "language"
        const val SECTION_OTHER = "other"
        val SECTION_IDS = setOf(SECTION_INTERFACE, SECTION_LANGUAGE, SECTION_OTHER)

        fun defaults(systemLanguage: FainLanguage): UserSettings = UserSettings(language = systemLanguage)

        fun sanitizeSections(sections: Set<String>): Set<String> {
            val filtered = sections.filter { it in SECTION_IDS }.toSet()
            return if (filtered.isEmpty()) setOf(SECTION_INTERFACE) else filtered
        }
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
