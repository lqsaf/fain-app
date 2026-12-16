package cc.liqs.fain.ui.i18n

import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.FainFont
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.domain.TimeBuckets

data class TimeForms(
    val justNow: String,
    val minutes: List<String>,
    val hours: List<String>,
    val days: List<String>,
)

data class SettingsStrings(
    val title: String,
    val backToFeed: String,
    val langLabel: String,
    val themeLabel: String,
    val interfaceSection: String,
    val languageSection: String,
    val themes: Map<FainTheme, String>,
    val asciiLabel: String,
    val uiScaleLabel: String,
    val fontLabel: String,
    val fonts: Map<FainFont, String>,
    val asciiOn: String,
    val asciiOff: String,
    val customColorsLabel: String,
    val customColorsHint: String,
    val colorLabels: Map<CustomColorToken, String>,
    val applyColors: String,
    val resetColors: String,
    val savedToast: String,
    val paletteTitle: String,
    val pickerDone: String,
    val pickerClear: String,
    val pickerHexLabel: String,
)

data class Strings(
    val feedTitle: String,
    val settingsAria: String,
    val syncing: String,
    val allRead: String,
    val emptyFeed: String,
    val updated: String,
    val time: TimeForms,
    val aiAnalysis: String,
    val analysisUnavailable: String,
    val clickToMarkRead: String,
    val source: String,
    val buckets: Map<TimeBuckets.Bucket, String>,
    val tags: Map<String, String>,
    val settings: SettingsStrings,
) {
    fun bucketLabel(bucket: TimeBuckets.Bucket): String =
        buckets[bucket] ?: buckets[TimeBuckets.Bucket.WEEK] ?: bucket.name.lowercase()

    fun tagLabel(raw: String): String = tags[raw.trim().lowercase()] ?: raw.trim()
}

fun stringsFor(language: FainLanguage): Strings = when (language) {
    FainLanguage.RU -> RU
    FainLanguage.EN -> EN
    FainLanguage.ZH -> ZH
}

private fun Map<TimeBuckets.Bucket, String>.withDefaults(): Map<TimeBuckets.Bucket, String> =
    TimeBuckets.Bucket.entries.associateWith { this[it] ?: it.name.lowercase() }

private val RU = Strings(
    feedTitle = "fain — free ai news",
    settingsAria = "Настройки",
    syncing = "синхронизация потока...",
    allRead = "все новости прочитаны",
    emptyFeed = "нет свежих новостей",
    updated = "обновлено:",
    time = TimeForms(
        justNow = "только что",
        minutes = listOf("минута назад", "минуты назад", "минут назад"),
        hours = listOf("час назад", "часа назад", "часов назад"),
        days = listOf("день назад", "дня назад", "дней назад"),
    ),
    aiAnalysis = "// ии-анализ",
    analysisUnavailable = "Анализ недоступен.",
    clickToMarkRead = "Нажмите, чтобы отметить прочитанным и скрыть",
    source = "источник",
    buckets = mapOf(
        TimeBuckets.Bucket.TODAY to "сегодня",
        TimeBuckets.Bucket.YESTERDAY to "вчера",
        TimeBuckets.Bucket.WEEK to "на этой неделе",
        TimeBuckets.Bucket.MONTH to "в этом месяце",
    ).withDefaults(),
    tags = mapOf(
        "#релиз" to "#релиз", "#анонс" to "#анонс", "#исследование" to "#исследование",
        "release" to "#релиз", "announce" to "#анонс", "research" to "#исследование",
    ),
    settings = SettingsStrings(
        title = "настройки — fain",
        backToFeed = "← назад",
        langLabel = "// язык",
        themeLabel = "// тема оформления",
        interfaceSection = "интерфейс",
        languageSection = "язык",
        themes = mapOf(
            FainTheme.DARK to "монохром",
            FainTheme.LIGHT to "газетная",
            FainTheme.AMBER to "янтарная",
            FainTheme.PHOSPHOR to "фосфор",
        ),
        asciiLabel = "// боковые ascii-волны",
        uiScaleLabel = "// масштаб интерфейса",
        fontLabel = "// шрифт",
        fonts = mapOf(
            FainFont.MONO to "моноширинный",
            FainFont.SANS to "системный",
            FainFont.SERIF to "с засечками",
            FainFont.CURSIVE to "рукописный",
        ),
        asciiOn = "вкл",
        asciiOff = "выкл",
        customColorsLabel = "// пользовательские цвета (в кэше)",
        customColorsHint = "Поля показывают палитру выбранной темы. Изменение любого поля делает тему пользовательской; цвета сохраняются локально.",
        colorLabels = mapOf(
            CustomColorToken.BACKGROUND to "фон",
            CustomColorToken.TEXT_MAIN to "основной текст",
            CustomColorToken.TEXT_MUTED to "приглушённый текст",
            CustomColorToken.TEXT_DIM to "тусклый текст",
            CustomColorToken.BORDER_SUBTLE to "границы",
            CustomColorToken.ANALYSIS_BG to "фон анализа",
            CustomColorToken.ANALYSIS_TEXT to "текст анализа",
            CustomColorToken.ASCII to "ascii-волны",
        ),
        applyColors = "применить",
        resetColors = "сбросить",
        savedToast = "сохранено",
        paletteTitle = "// палитра",
        pickerDone = "готово",
        pickerClear = "очистить",
        pickerHexLabel = "// hex",
    ),
)

private val EN = Strings(
    feedTitle = "fain — free ai news",
    settingsAria = "Settings",
    syncing = "synchronizing feed...",
    allRead = "all news read",
    emptyFeed = "no recent news",
    updated = "updated:",
    time = TimeForms(
        justNow = "just now",
        minutes = listOf("minutes ago"),
        hours = listOf("hours ago"),
        days = listOf("days ago"),
    ),
    aiAnalysis = "// ai-analysis",
    analysisUnavailable = "Analysis unavailable.",
    clickToMarkRead = "Click to mark as read and dismiss",
    source = "source",
    buckets = mapOf(
        TimeBuckets.Bucket.TODAY to "today",
        TimeBuckets.Bucket.YESTERDAY to "yesterday",
        TimeBuckets.Bucket.WEEK to "this week",
        TimeBuckets.Bucket.MONTH to "this month",
    ).withDefaults(),
    tags = mapOf(
        "#релиз" to "#release", "#анонс" to "#announce", "#исследование" to "#research",
        "release" to "#release", "announce" to "#announce", "research" to "#research",
    ),
    settings = SettingsStrings(
        title = "settings — fain",
        backToFeed = "← back",
        langLabel = "// language",
        themeLabel = "// color theme",
        interfaceSection = "interface",
        languageSection = "language",
        themes = mapOf(
            FainTheme.DARK to "monochrome",
            FainTheme.LIGHT to "e-ink",
            FainTheme.AMBER to "amber",
            FainTheme.PHOSPHOR to "phosphor",
        ),
        asciiLabel = "// side ascii waves",
        uiScaleLabel = "// interface scale",
        fontLabel = "// font",
        fonts = mapOf(
            FainFont.MONO to "monospace",
            FainFont.SANS to "system",
            FainFont.SERIF to "serif",
            FainFont.CURSIVE to "cursive",
        ),
        asciiOn = "on",
        asciiOff = "off",
        customColorsLabel = "// custom colors (cached)",
        customColorsHint = "Fields show the selected theme palette. Changing any field makes the theme custom; colors persist locally.",
        colorLabels = mapOf(
            CustomColorToken.BACKGROUND to "background",
            CustomColorToken.TEXT_MAIN to "main text",
            CustomColorToken.TEXT_MUTED to "muted text",
            CustomColorToken.TEXT_DIM to "dim text",
            CustomColorToken.BORDER_SUBTLE to "borders",
            CustomColorToken.ANALYSIS_BG to "analysis background",
            CustomColorToken.ANALYSIS_TEXT to "analysis text",
            CustomColorToken.ASCII to "ascii waves",
        ),
        applyColors = "apply",
        resetColors = "reset",
        savedToast = "saved",
        paletteTitle = "// palette",
        pickerDone = "done",
        pickerClear = "clear",
        pickerHexLabel = "// hex",
    ),
)

private val ZH = Strings(
    feedTitle = "fain — 免费 AI 资讯",
    settingsAria = "设置",
    syncing = "正在同步资讯流...",
    allRead = "所有资讯已读",
    emptyFeed = "暂无最新资讯",
    updated = "更新于:",
    time = TimeForms(
        justNow = "刚刚",
        minutes = listOf("分钟前"),
        hours = listOf("小时前"),
        days = listOf("天前"),
    ),
    aiAnalysis = "// ai 深度分析",
    analysisUnavailable = "暂无分析。",
    clickToMarkRead = "点击标记为已读并隐藏",
    source = "来源",
    buckets = mapOf(
        TimeBuckets.Bucket.TODAY to "今天",
        TimeBuckets.Bucket.YESTERDAY to "昨天",
        TimeBuckets.Bucket.WEEK to "本周",
        TimeBuckets.Bucket.MONTH to "本月",
    ).withDefaults(),
    tags = mapOf(
        "#релиз" to "#发布", "#анонс" to "#预告", "#исследование" to "#研究",
        "release" to "#发布", "announce" to "#预告", "research" to "#研究",
    ),
    settings = SettingsStrings(
        title = "设置 — fain",
        backToFeed = "← 返回",
        langLabel = "// 语言 / language",
        themeLabel = "// 界面主题",
        interfaceSection = "界面",
        languageSection = "语言",
        themes = mapOf(
            FainTheme.DARK to "黑白终端",
            FainTheme.LIGHT to "电子墨水",
            FainTheme.AMBER to "复古琥珀",
            FainTheme.PHOSPHOR to "荧光绿",
        ),
        asciiLabel = "// 侧边 ascii 波形",
        uiScaleLabel = "// 界面缩放",
        fontLabel = "// 字体",
        fonts = mapOf(
            FainFont.MONO to "等宽",
            FainFont.SANS to "系统",
            FainFont.SERIF to "衬线",
            FainFont.CURSIVE to "手写",
        ),
        asciiOn = "开启",
        asciiOff = "关闭",
        customColorsLabel = "// 自定义颜色 (本地缓存)",
        customColorsHint = "字段显示所选主题的调色板。修改任意字段后主题变为自定义；颜色保存在本地。",
        colorLabels = mapOf(
            CustomColorToken.BACKGROUND to "背景",
            CustomColorToken.TEXT_MAIN to "主要文字",
            CustomColorToken.TEXT_MUTED to "次要文字",
            CustomColorToken.TEXT_DIM to "暗淡文字",
            CustomColorToken.BORDER_SUBTLE to "边框",
            CustomColorToken.ANALYSIS_BG to "分析背景",
            CustomColorToken.ANALYSIS_TEXT to "分析文字",
            CustomColorToken.ASCII to "ascii 波形",
        ),
        applyColors = "应用",
        resetColors = "重置",
        savedToast = "已保存",
        paletteTitle = "// 调色板",
        pickerDone = "完成",
        pickerClear = "清除",
        pickerHexLabel = "// hex",
    ),
)
