package cc.liqs.fain.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.CustomColors
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.data.model.HexColor
import java.util.Locale

/**
 * 11 токенов каждой темы перенесены из css/styles.css один в один.
 * [isLight] повторяет проверку `luminance() > 0.5f`, которую использует UI.
 */
data class FainPalette(
    val background: Color,
    val textMain: Color,
    val textMuted: Color,
    val textHover: Color,
    val textDim: Color,
    val asciiColor: Color,
    val borderSubtle: Color,
    val analysisBg: Color,
    val analysisText: Color,
    val panelBg: Color,
    val glow: Color,
) {
    val isLight: Boolean get() = background.luminance() > 0.5f

    fun withOverrides(custom: CustomColors): FainPalette {
        if (custom.isEmpty) return this
        fun Color.overrideWith(hex: String?): Color =
            HexColor.parse(hex)?.let { Color(it) } ?: this

        return copy(
            background = background.overrideWith(custom.background),
            textMain = textMain.overrideWith(custom.textMain),
            textMuted = textMuted.overrideWith(custom.textMuted),
            textDim = textDim.overrideWith(custom.textDim),
            borderSubtle = borderSubtle.overrideWith(custom.borderSubtle),
            analysisBg = analysisBg.overrideWith(custom.analysisBg),
            analysisText = analysisText.overrideWith(custom.analysisText),
            asciiColor = asciiColor.overrideWith(custom.asciiColor),
        )
    }
}

val DarkPalette = FainPalette(
    background = Color(0xFF000000),
    textMain = Color(0xFFFFFFFF),
    textMuted = Color(0xFF9A9A9A),
    textHover = Color(0xFFCCCCCC),
    textDim = Color(0xFF525252),
    asciiColor = Color(0xFF525252),
    borderSubtle = Color(0xFF1F1F1F),
    analysisBg = Color(0xFF0A0A0A),
    analysisText = Color(0xFFD4D4D4),
    panelBg = Color(0xC7000000),
    glow = Color(0xA6FFFFFF),
)

val LightPalette = FainPalette(
    background = Color(0xFFF4F4F0),
    textMain = Color(0xFF121212),
    textMuted = Color(0xFF4A4A46),
    textHover = Color(0xFF000000),
    textDim = Color(0xFF85857F),
    asciiColor = Color(0xFFB8B8B0),
    borderSubtle = Color(0xFFDDDDD5),
    analysisBg = Color(0xFFEAEAE2),
    analysisText = Color(0xFF222220),
    panelBg = Color(0xD1F4F4F0),
    glow = Color(0x40000000),
)

val AmberPalette = FainPalette(
    background = Color(0xFF080500),
    textMain = Color(0xFFFFB000),
    textMuted = Color(0xFFC88700),
    textHover = Color(0xFFFFC94D),
    textDim = Color(0xFF754C00),
    asciiColor = Color(0xFF573800),
    borderSubtle = Color(0xFF261800),
    analysisBg = Color(0xFF120C00),
    analysisText = Color(0xFFE69D00),
    panelBg = Color(0xD1080500),
    glow = Color(0x8CFFB000),
)

val PhosphorPalette = FainPalette(
    background = Color(0xFF020804),
    textMain = Color(0xFF33FF66),
    textMuted = Color(0xFF22B847),
    textHover = Color(0xFF66FF8C),
    textDim = Color(0xFF136928),
    asciiColor = Color(0xFF0F4D1E),
    borderSubtle = Color(0xFF0B2912),
    analysisBg = Color(0xFF061409),
    analysisText = Color(0xFF2BE058),
    panelBg = Color(0xD1020804),
    glow = Color(0x8C33FF66),
)

fun FainPalette.colorFor(token: CustomColorToken): Color = when (token) {
    CustomColorToken.BACKGROUND -> background
    CustomColorToken.TEXT_MAIN -> textMain
    CustomColorToken.TEXT_MUTED -> textMuted
    CustomColorToken.TEXT_DIM -> textDim
    CustomColorToken.BORDER_SUBTLE -> borderSubtle
    CustomColorToken.ANALYSIS_BG -> analysisBg
    CustomColorToken.ANALYSIS_TEXT -> analysisText
    CustomColorToken.ASCII -> asciiColor
}

fun Color.toHexString(): String = String.format(Locale.US, "#%06X", toArgb() and 0xFFFFFF)

/** Палитра темы в виде hex-карты для редактора пользовательских цветов. */
fun FainPalette.toTokenMap(): Map<CustomColorToken, String> =
    CustomColorToken.entries.associateWith { colorFor(it).toHexString() }

fun paletteFor(theme: FainTheme, custom: CustomColors = CustomColors()): FainPalette {
    val base = when (theme) {
        FainTheme.DARK -> DarkPalette
        FainTheme.LIGHT -> LightPalette
        FainTheme.AMBER -> AmberPalette
        FainTheme.PHOSPHOR -> PhosphorPalette
    }
    return base.withOverrides(custom)
}
