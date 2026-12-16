package cc.liqs.fain.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import cc.liqs.fain.data.model.CustomColors
import cc.liqs.fain.data.model.FainFont
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.data.model.HexColor
import cc.liqs.fain.data.model.UserSettings
import java.util.Locale

/**
 * Настройки в SharedPreferences. Веб-ключи (`fain_lang_v1` и т.п.)
 * по смыслу те же, но приложение хранит их в собственном префс-файле.
 */
class SettingsStore(
    context: Context,
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    private val systemLocale: Locale = Locale.getDefault(),
) {
    fun load(): UserSettings {
        val savedLanguage = FainLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null))
        val language = savedLanguage ?: FainLanguage.fromLocale(systemLocale)
        return UserSettings(
            language = language,
            theme = FainTheme.fromStorage(prefs.getString(KEY_THEME, null)),
            asciiWaves = prefs.getBoolean(KEY_ASCII, true),
            customColors = loadCustomColors(),
            uiScale = UserSettings.sanitizeUiScale(
                prefs.getFloat(KEY_UI_SCALE, UserSettings.DEFAULT_UI_SCALE)
            ),
            font = FainFont.fromStorage(prefs.getString(KEY_FONT, null)),
        )
    }

    fun save(settings: UserSettings) {
        prefs.edit {
            putString(KEY_LANGUAGE, settings.language.code)
            putString(KEY_THEME, settings.theme.storageValue)
            putBoolean(KEY_ASCII, settings.asciiWaves)
            putFloat(KEY_UI_SCALE, UserSettings.sanitizeUiScale(settings.uiScale))
            putString(KEY_FONT, settings.font.storageValue)
            writeCustomColors(this, settings.customColors)
        }
    }

    private fun loadCustomColors(): CustomColors = CustomColors(
        background = prefs.getString(KEY_COLOR_PREFIX + "background", null),
        textMain = prefs.getString(KEY_COLOR_PREFIX + "text_main", null),
        textMuted = prefs.getString(KEY_COLOR_PREFIX + "text_muted", null),
        textDim = prefs.getString(KEY_COLOR_PREFIX + "text_dim", null),
        borderSubtle = prefs.getString(KEY_COLOR_PREFIX + "border_subtle", null),
        analysisBg = prefs.getString(KEY_COLOR_PREFIX + "analysis_bg", null),
        analysisText = prefs.getString(KEY_COLOR_PREFIX + "analysis_text", null),
        asciiColor = prefs.getString(KEY_COLOR_PREFIX + "ascii", null),
    )

    private fun writeCustomColors(editor: SharedPreferences.Editor, colors: CustomColors) {
        val values = mapOf(
            "background" to colors.background,
            "text_main" to colors.textMain,
            "text_muted" to colors.textMuted,
            "text_dim" to colors.textDim,
            "border_subtle" to colors.borderSubtle,
            "analysis_bg" to colors.analysisBg,
            "analysis_text" to colors.analysisText,
            "ascii" to colors.asciiColor,
        )
        values.forEach { (key, value) ->
            val normalized = HexColor.normalize(value)
            if (normalized == null) {
                editor.remove(KEY_COLOR_PREFIX + key)
            } else {
                editor.putString(KEY_COLOR_PREFIX + key, normalized)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "fain_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME = "theme"
        private const val KEY_ASCII = "ascii_waves"
        private const val KEY_UI_SCALE = "ui_scale"
        private const val KEY_FONT = "font_family"
        private const val KEY_COLOR_PREFIX = "color_"
    }
}
